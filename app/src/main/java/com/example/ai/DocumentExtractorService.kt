package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.data.model.LearningMaterial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.StringReader
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

data class ExtractedDocumentResult(
    val fileFormat: String,
    val extractedText: String,
    val headings: List<String>,
    val summary: String,
    val usedMultimodalVision: Boolean = false
)

/**
 * Validates, persists locally, and extracts educational content (text, headings, tables,
 * slides, and diagrams) from PDF, DOC, DOCX, PPT, PPTX, TXT, and image lesson notes.
 */
class DocumentExtractorService(
    private val context: Context,
    private val aiArchitect: AiLessonArchitectService = AiLessonArchitectService()
) {

    suspend fun importAndExtractFromUri(
        uri: Uri,
        courseId: String,
        moduleId: String,
        submoduleId: String,
        uploadedBy: String,
        explicitMimeType: String? = null
    ): Result<LearningMaterial> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val resolvedName = queryDisplayName(uri) ?: "lesson_notes_${System.currentTimeMillis()}.txt"
            val mimeType = explicitMimeType ?: resolver.getType(uri) ?: guessMimeFromFileName(resolvedName)
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalArgumentException("Could not open the selected document.")

            validateInputFile(resolvedName, mimeType, bytes.size.toLong())

            val format = detectSupportedFormat(resolvedName, mimeType)
            val materialId = "mat_${UUID.randomUUID().toString().take(8)}"
            val storageDir = File(context.filesDir, "learning_materials").apply { mkdirs() }
            val safeName = resolvedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(storageDir, "${materialId}_$safeName")
            destFile.writeBytes(bytes)

            val extraction = extractContentForSavedFile(
                file = destFile,
                fileName = resolvedName,
                format = format,
                rawBytes = bytes,
                allowCloudVision = true
            )

            val aiSummary = if (!extraction.usedMultimodalVision && extraction.extractedText.length >= 40) {
                runCatching {
                    aiArchitect.summarizeLessonNotes(
                        courseTitle = "Course Notes",
                        moduleTitle = resolvedName,
                        submoduleTitle = resolvedName.substringBeforeLast('.'),
                        sourceNotes = extraction.extractedText
                    ).summary
                }.getOrNull()
            } else {
                null
            }

            LearningMaterial(
                id = materialId,
                courseId = courseId,
                moduleId = moduleId,
                submoduleId = submoduleId,
                fileName = resolvedName.take(180),
                fileFormat = extraction.fileFormat,
                mimeType = mimeType.take(120),
                localFilePath = destFile.absolutePath,
                fileSizeBytes = bytes.size.toLong(),
                extractedText = extraction.extractedText.take(40_000),
                extractedHeadings = extraction.headings.take(25),
                extractedSummary = (aiSummary ?: extraction.summary).take(1200),
                downloadableByStudents = true,
                uploadedBy = uploadedBy.take(150)
            )
        }
    }

    suspend fun extractContentForSavedFile(
        file: File?,
        fileName: String,
        format: String,
        rawBytes: ByteArray,
        allowCloudVision: Boolean
    ): ExtractedDocumentResult = when (format) {
        "TXT" -> extractPlainText(rawBytes)
        "DOCX" -> extractDocx(rawBytes)
        "PPTX" -> extractPptx(rawBytes)
        "DOC", "PPT" -> extractLegacyBinaryText(rawBytes, format)
        "IMAGE" -> extractImageNotes(rawBytes, fileName, allowCloudVision)
        "PDF" -> extractPdfNotes(file, rawBytes, fileName, allowCloudVision)
        else -> throw IllegalArgumentException("Unsupported format '$format'.")
    }

    private suspend fun extractImageNotes(
        bytes: ByteArray,
        fileName: String,
        allowCloudVision: Boolean
    ): ExtractedDocumentResult {
        val bmp = decodeScaledBitmap(bytes, maxDimPx = 1600)
            ?: throw IllegalArgumentException("Could not decode image file '$fileName'.")
        if (!allowCloudVision) {
            throw IllegalStateException("Cloud vision OCR is required for image notes.")
        }
        return try {
            aiArchitect.extractFromVisualPages(
                pages = listOf(bmp),
                fileName = fileName,
                formatLabel = "IMAGE"
            )
        } finally {
            bmp.recycle()
        }
    }

    private suspend fun extractPdfNotes(
        file: File?,
        bytes: ByteArray,
        fileName: String,
        allowCloudVision: Boolean
    ): ExtractedDocumentResult {
        val renderedPages = if (file != null && file.exists()) {
            renderPdfPagesToBitmaps(file, maxPages = 6, maxWidthPx = 1280)
        } else emptyList()

        var cloudVisionError: Throwable? = null
        if (renderedPages.isNotEmpty() && allowCloudVision) {
            try {
                val aiExtracted = aiArchitect.extractFromVisualPages(
                    pages = renderedPages,
                    fileName = fileName,
                    formatLabel = "PDF"
                )
                if (aiExtracted.extractedText.isNotBlank()) {
                    return aiExtracted
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                cloudVisionError = e
            } finally {
                renderedPages.forEach { it.recycle() }
            }
        } else {
            renderedPages.forEach { it.recycle() }
        }

        // Pure-Kotlin PDF text stream fallback when page rendering or cloud vision yields no output
        val fallback = extractPdfTextHeuristic(bytes)
        if (fallback.extractedText.length < 20) {
            if (cloudVisionError != null) {
                throw AiLessonArchitectService.classifyError(cloudVisionError)
            }
            throw IllegalStateException("Could not extract readable text or diagrams from PDF '$fileName'.")
        }
        return fallback
    }

    private fun renderPdfPagesToBitmaps(
        pdfFile: File,
        maxPages: Int,
        maxWidthPx: Int
    ): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        var totalEstimatedBytes = 0L
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val pageCount = renderer.pageCount.coerceAtMost(maxPages)
                    for (idx in 0 until pageCount) {
                        renderer.openPage(idx).use { page ->
                            val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceAtMost(2.0f)
                            val targetW = (page.width * scale).toInt().coerceIn(320, maxWidthPx)
                            val targetH = (page.height * scale).toInt().coerceIn(240, 1800)
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val jpegCheck = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, 75, jpegCheck)
                            val payloadBytes = jpegCheck.size().toLong()
                            if (totalEstimatedBytes + payloadBytes > 16L * 1024L * 1024L) {
                                bmp.recycle()
                                return@use
                            }
                            totalEstimatedBytes += payloadBytes
                            bitmaps.add(bmp)
                        }
                    }
                }
            }
        }
        return bitmaps
    }

    private fun decodeScaledBitmap(bytes: ByteArray, maxDimPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > maxDimPx || (bounds.outHeight / sampleSize) > maxDimPx) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    companion object {
        const val MAX_FILE_SIZE_BYTES = 25L * 1024L * 1024L
        val SUPPORTED_EXTENSIONS = setOf("pdf", "doc", "docx", "ppt", "pptx", "txt", "png", "jpg", "jpeg", "webp")

        fun validateInputFile(fileName: String, mimeType: String, sizeBytes: Long) {
            if (sizeBytes <= 0L) {
                throw IllegalArgumentException("The selected file '$fileName' is empty.")
            }
            if (sizeBytes > MAX_FILE_SIZE_BYTES) {
                throw IllegalArgumentException("File exceeds the 25 MB upload limit.")
            }
            detectSupportedFormat(fileName, mimeType)
        }

        fun detectSupportedFormat(fileName: String, mimeType: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
            return when {
                ext == "pdf" || mimeType == "application/pdf" -> "PDF"
                ext == "docx" || mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "DOCX"
                ext == "doc" || mimeType == "application/msword" -> "DOC"
                ext == "pptx" || mimeType == "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> "PPTX"
                ext == "ppt" || mimeType == "application/vnd.ms-powerpoint" -> "PPT"
                ext == "txt" || mimeType.startsWith("text/") -> "TXT"
                ext in setOf("png", "jpg", "jpeg", "webp") || mimeType.startsWith("image/") -> "IMAGE"
                else -> throw IllegalArgumentException(
                    "Unsupported file format '$ext'. Supported: PDF, DOC, DOCX, PPT, PPTX, TXT, PNG, JPG, WEBP."
                )
            }
        }

        fun guessMimeFromFileName(fileName: String): String {
            return when (fileName.substringAfterLast('.', "").lowercase(Locale.US)) {
                "pdf" -> "application/pdf"
                "doc" -> "application/msword"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "ppt" -> "application/vnd.ms-powerpoint"
                "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                "txt" -> "text/plain"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "webp" -> "image/webp"
                else -> "application/octet-stream"
            }
        }

        fun extractPlainText(bytes: ByteArray): ExtractedDocumentResult {
            val raw = bytes.toString(Charsets.UTF_8).replace("\r\n", "\n").trim()
            if (raw.isBlank()) {
                throw IllegalArgumentException("Text note file contains no readable content.")
            }
            val headings = extractHeadingsFromLines(raw.lines())
            val summary = raw.lines().filter { it.isNotBlank() }.take(4).joinToString(" ").take(320)
            return ExtractedDocumentResult("TXT", raw, headings, summary)
        }

        fun extractDocx(bytes: ByteArray): ExtractedDocumentResult {
            val paragraphs = mutableListOf<String>()
            val headings = mutableListOf<String>()
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xml = zis.readBytes().toString(Charsets.UTF_8)
                        parseWordXml(xml, paragraphs, headings)
                        break
                    }
                    entry = zis.nextEntry
                }
            }
            val text = paragraphs.joinToString("\n\n").trim()
            if (text.isBlank()) {
                throw IllegalArgumentException("No readable text found inside DOCX document.")
            }
            val resolvedHeadings = headings.ifEmpty { extractHeadingsFromLines(paragraphs) }
            return ExtractedDocumentResult(
                fileFormat = "DOCX",
                extractedText = text,
                headings = resolvedHeadings.distinct(),
                summary = paragraphs.take(3).joinToString(" ").take(320)
            )
        }

        fun extractPptx(bytes: ByteArray): ExtractedDocumentResult {
            val slideXmlEntries = mutableListOf<Pair<Int, String>>()
            val notesXmlEntries = mutableMapOf<Int, String>()
            val slideNumRegex = Regex("""ppt/slides/slide(\d+)\.xml""")
            val notesNumRegex = Regex("""ppt/notesSlides/notesSlide(\d+)\.xml""")

            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    slideNumRegex.matchEntire(name)?.let { m ->
                        val num = m.groupValues[1].toIntOrNull() ?: 0
                        slideXmlEntries.add(num to zis.readBytes().toString(Charsets.UTF_8))
                    }
                    notesNumRegex.matchEntire(name)?.let { m ->
                        val num = m.groupValues[1].toIntOrNull() ?: 0
                        notesXmlEntries[num] = zis.readBytes().toString(Charsets.UTF_8)
                    }
                    entry = zis.nextEntry
                }
            }

            if (slideXmlEntries.isEmpty()) {
                throw IllegalArgumentException("No slides found inside PPTX presentation.")
            }

            val headings = mutableListOf<String>()
            val blocks = mutableListOf<String>()
            slideXmlEntries.sortedBy { it.first }.forEach { (slideNum, xml) ->
                val texts = extractAllXmlTextNodes(xml)
                if (texts.isNotEmpty()) {
                    val slideTitle = texts.first()
                    headings.add("Slide $slideNum: $slideTitle")
                    val body = texts.joinToString("\n")
                    val speakerNotes = notesXmlEntries[slideNum]?.let { nXml ->
                        extractAllXmlTextNodes(nXml)
                            .filter { it.length > 2 && it != slideNum.toString() }
                            .joinToString(" ")
                    }.orEmpty()
                    val combined = if (speakerNotes.isNotBlank()) {
                        "Slide $slideNum — $body\nSpeaker Notes: $speakerNotes"
                    } else {
                        "Slide $slideNum — $body"
                    }
                    blocks.add(combined)
                }
            }

            val fullText = blocks.joinToString("\n\n").trim()
            if (fullText.isBlank()) {
                throw IllegalArgumentException("No readable slide text found in PPTX presentation.")
            }
            return ExtractedDocumentResult(
                fileFormat = "PPTX",
                extractedText = fullText,
                headings = headings.distinct(),
                summary = blocks.take(2).joinToString(" ").take(320)
            )
        }

        fun extractLegacyBinaryText(bytes: ByteArray, format: String): ExtractedDocumentResult {
            // Extract contiguous printable ASCII/UTF-8 runs and clean UTF-16LE runs from legacy .doc / .ppt binaries
            val ascii = StringBuilder()
            val run = StringBuilder()
            for (b in bytes) {
                val c = b.toInt() and 0xFF
                if (c in 32..126 || c == 10 || c == 13 || c == 9) {
                    run.append(c.toChar())
                } else {
                    if (run.length >= 6) {
                        val candidate = run.toString().trim()
                        if (candidate.count { it.isLetterOrDigit() || it == ' ' } > candidate.length * 0.65) {
                            ascii.append(candidate).append('\n')
                        }
                    }
                    run.clear()
                }
            }
            if (run.length >= 6) ascii.append(run.toString().trim())

            val cleaned = ascii.toString()
                .lines()
                .map { it.trim() }
                .filter { line ->
                    line.length >= 4 &&
                        !line.contains("Microsoft", ignoreCase = true) &&
                        !line.contains("Root Entry", ignoreCase = true) &&
                        !line.contains("Word.Document", ignoreCase = true) &&
                        !line.contains("Times New Roman", ignoreCase = true)
                }
                .distinct()
                .joinToString("\n")

            if (cleaned.length < 20) {
                throw IllegalArgumentException("Legacy $format file has insufficient extractable text; save as DOCX/PPTX or PDF for best fidelity.")
            }
            val lines = cleaned.lines()
            return ExtractedDocumentResult(
                fileFormat = format,
                extractedText = cleaned,
                headings = extractHeadingsFromLines(lines),
                summary = lines.take(3).joinToString(" ").take(320)
            )
        }

        fun extractPdfTextHeuristic(bytes: ByteArray): ExtractedDocumentResult {
            val raw = bytes.toString(Charsets.ISO_8859_1)
            val literals = Regex("""\(([^()\\]{3,160})\)""")
                .findAll(raw)
                .map { it.groupValues[1].trim() }
                .filter { chunk ->
                    chunk.count { ch -> ch.isLetterOrDigit() || ch == ' ' } > chunk.length * 0.7
                }
                .toList()
            val joined = literals.joinToString(" ").trim()
            return ExtractedDocumentResult(
                fileFormat = "PDF",
                extractedText = joined,
                headings = extractHeadingsFromLines(literals),
                summary = joined.take(320)
            )
        }

        private fun parseWordXml(
            xml: String,
            paragraphs: MutableList<String>,
            headings: MutableList<String>
        ) {
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            val currentPara = StringBuilder()
            var isHeadingPara = false
            var insideTextTag = false

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name
                        when {
                            name == "w:p" || name == "p" -> {
                                currentPara.clear()
                                isHeadingPara = false
                            }
                            name == "w:pStyle" || name == "pStyle" -> {
                                val styleVal = parser.getAttributeValue(null, "w:val")
                                    ?: parser.getAttributeValue(null, "val")
                                    ?: ""
                                if (styleVal.contains("Heading", ignoreCase = true) || styleVal.contains("Title", ignoreCase = true)) {
                                    isHeadingPara = true
                                }
                            }
                            name == "w:t" || name == "t" -> insideTextTag = true
                            name == "w:tab" || name == "tab" -> currentPara.append(" ")
                            name == "w:tc" || name == "tc" -> if (currentPara.isNotEmpty()) currentPara.append(" | ")
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (insideTextTag) currentPara.append(parser.text.orEmpty())
                    }
                    XmlPullParser.END_TAG -> {
                        val name = parser.name
                        when {
                            name == "w:t" || name == "t" -> insideTextTag = false
                            name == "w:p" || name == "p" -> {
                                val line = currentPara.toString().trim()
                                if (line.isNotBlank()) {
                                    paragraphs.add(line)
                                    if (isHeadingPara) headings.add(line)
                                }
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        }

        private fun extractAllXmlTextNodes(xml: String): List<String> {
            val result = mutableListOf<String>()
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = false
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            val current = StringBuilder()
            var inText = false
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "a:t" || parser.name == "t" || parser.name == "w:t") {
                            inText = true
                        }
                    }
                    XmlPullParser.TEXT -> if (inText) current.append(parser.text.orEmpty())
                    XmlPullParser.END_TAG -> {
                        val name = parser.name
                        if (name == "a:t" || name == "t" || name == "w:t") {
                            inText = false
                        } else if (name == "a:p" || name == "p") {
                            val line = current.toString().trim()
                            if (line.isNotBlank()) result.add(line)
                            current.clear()
                        }
                    }
                }
                eventType = parser.next()
            }
            if (current.isNotBlank()) result.add(current.toString().trim())
            return result
        }

        private fun extractHeadingsFromLines(lines: List<String>): List<String> {
            return lines.map { it.trim() }
                .filter { line ->
                    line.length in 4..100 && (
                        line.startsWith("#") ||
                            line.matches(Regex("""^(\d+\.|Module|Submodule|Chapter|Section|Unit)\b.*""", RegexOption.IGNORE_CASE)) ||
                            (line.none { it == '.' } && line.split(" ").size in 2..9 && line.first().isUpperCase())
                        )
                }
                .map { it.removePrefix("#").removePrefix("##").removePrefix("###").trim() }
                .distinct()
                .take(15)
        }
    }
}
