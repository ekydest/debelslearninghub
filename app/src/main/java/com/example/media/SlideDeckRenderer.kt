package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.ScriptSlideSegment
import java.io.File
import java.io.FileOutputStream

/**
 * Renders crisp 1280x720 (720p) educational presentation slide frames for AI teaching videos
 * and exports a cover thumbnail JPEG.
 */
object SlideDeckRenderer {

    const val WIDTH = 960
    const val HEIGHT = 544

    fun renderSlideBitmap(
        courseTitle: String,
        moduleTitle: String,
        submoduleTitle: String,
        slide: ScriptSlideSegment,
        totalSlides: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(0xFF0A1628.toInt(), 0xFF0F2544.toInt(), 0xFF081220.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle grid accent
        val gridPaint = Paint().apply {
            color = 0x1438BDF8
            strokeWidth = 1f
        }
        for (x in 0..WIDTH step 60) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), HEIGHT.toFloat(), gridPaint)
        }
        for (y in 0..HEIGHT step 60) {
            canvas.drawLine(0f, y.toFloat(), WIDTH.toFloat(), y.toFloat(), gridPaint)
        }

        // Top header bar
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF102A4C.toInt() }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), 66f, headerPaint)
        val accentLine = Paint().apply { color = 0xFF38BDF8.toInt() }
        canvas.drawRect(0f, 64f, WIDTH.toFloat(), 67f, accentLine)

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            "DEBELS TECH ACADEMY  •  ${courseTitle.take(44)}",
            28f,
            30f,
            headerTitlePaint
        )

        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF93C5FD.toInt()
            textSize = 14f
        }
        canvas.drawText(
            "${moduleTitle.take(46)}  ›  ${submoduleTitle.take(42)}",
            28f,
            52f,
            subHeaderPaint
        )

        // Slide badge & counter pill on top-right
        val badgeColor = when (slide.slideType) {
            "INTRO" -> 0xFF2563EB.toInt()
            "DIAGRAM" -> 0xFF0891B2.toInt()
            "EXAMPLE" -> 0xFF059669.toInt()
            "SUMMARY", "CLOSING" -> 0xFFD97706.toInt()
            else -> 0xFF4F46E5.toInt()
        }
        val pillRect = RectF(WIDTH - 196f, 16f, WIDTH - 24f, 50f)
        canvas.drawRoundRect(pillRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            "${slide.slideType}  ${slide.slideIndex}/$totalSlides",
            pillRect.centerX(),
            38f,
            pillTextPaint
        )

        // Slide Main Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (slide.slideType == "INTRO" || slide.slideType == "CLOSING") 28f else 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder
            .obtain(slide.title, 0, slide.title.length, titlePaint, WIDTH - 64)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(32f, 82f)
        titleLayout.draw(canvas)
        canvas.restore()

        var yCursor = 82f + titleLayout.height + 12f

        // Keyword chips
        if (slide.highlightedKeywords.isNotEmpty()) {
            var xChip = 32f
            val chipFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x3338BDF8 }
            val chipStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF38BDF8.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            val chipText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFBAE6FD.toInt()
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            slide.highlightedKeywords.take(5).forEach { kw ->
                val label = kw.take(26)
                val w = chipText.measureText(label) + 20f
                if (xChip + w <= WIDTH - 32f) {
                    val r = RectF(xChip, yCursor, xChip + w, yCursor + 26f)
                    canvas.drawRoundRect(r, 10f, 10f, chipFill)
                    canvas.drawRoundRect(r, 10f, 10f, chipStroke)
                    canvas.drawText(label, xChip + 10f, yCursor + 17f, chipText)
                    xChip += w + 8f
                }
            }
            yCursor += 38f
        }

        val hasSidePanel = slide.diagramSketch.isNotBlank() || slide.practicalExample.isNotBlank()
        val bodyWidth = if (hasSidePanel) (WIDTH - 92) / 2 else WIDTH - 64

        // Bullet points panel
        val bulletText = slide.bulletPoints.take(5).joinToString("\n\n") { "• $it" }
            .ifBlank { slide.narrationText.take(280) }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = 16f
        }
        val bodyLayout = StaticLayout.Builder
            .obtain(bulletText, 0, bulletText.length, bodyPaint, bodyWidth)
            .setLineSpacing(4f, 1.1f)
            .setMaxLines(10)
            .build()
        canvas.save()
        canvas.translate(32f, yCursor)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Right-hand Diagram / Example visual box
        if (hasSidePanel) {
            val boxLeft = 32f + bodyWidth + 28f
            val boxRect = RectF(boxLeft, yCursor, WIDTH - 32f, HEIGHT - 96f)
            canvas.drawRoundRect(
                boxRect,
                14f,
                14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0F172A.toInt() }
            )
            canvas.drawRoundRect(
                boxRect,
                14f,
                14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF38BDF8.toInt()
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
            )
            val panelLabel = if (slide.diagramSketch.isNotBlank()) "VISUAL / DIAGRAM" else "WORKED EXAMPLE"
            val panelHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFBBF24.toInt()
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(panelLabel, boxLeft + 14f, yCursor + 24f, panelHeaderPaint)

            val panelContent = slide.diagramSketch.ifBlank { slide.practicalExample }.take(450)
            val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFA7F3D0.toInt()
                textSize = 13.5f
                typeface = Typeface.MONOSPACE
            }
            val panelLayout = StaticLayout.Builder
                .obtain(panelContent, 0, panelContent.length, monoPaint, (boxRect.width() - 28f).toInt().coerceAtLeast(100))
                .setMaxLines(12)
                .build()
            canvas.save()
            canvas.translate(boxLeft + 14f, yCursor + 36f)
            panelLayout.draw(canvas)
            canvas.restore()
        }

        // Synchronized Lower-Third Caption Bar
        val captionBox = RectF(0f, HEIGHT - 82f, WIDTH.toFloat(), HEIGHT - 8f)
        canvas.drawRect(captionBox, Paint().apply { color = 0xCC020617.toInt() })
        val captionText = slide.captionText.ifBlank { slide.narrationText.take(125) }
        val captionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF8FAFC.toInt()
            textSize = 15f
            textAlign = Paint.Align.CENTER
        }
        val captionLayout = StaticLayout.Builder
            .obtain(captionText, 0, captionText.length, captionPaint, WIDTH - 64)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(WIDTH / 2f, HEIGHT - 68f)
        captionLayout.draw(canvas)
        canvas.restore()

        // Progress bar at very bottom
        val progressFrac = slide.slideIndex.toFloat() / totalSlides.coerceAtLeast(1)
        canvas.drawRect(0f, HEIGHT - 8f, WIDTH.toFloat(), HEIGHT.toFloat(), Paint().apply { color = 0xFF1E293B.toInt() })
        canvas.drawRect(0f, HEIGHT - 8f, WIDTH * progressFrac, HEIGHT.toFloat(), Paint().apply { color = 0xFF38BDF8.toInt() })

        return bmp
    }

    fun saveThumbnailJpeg(bitmap: Bitmap, outFile: File) {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
    }
}
