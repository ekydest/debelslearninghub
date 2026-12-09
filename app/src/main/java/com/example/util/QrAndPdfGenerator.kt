package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.CertificateRecord
import com.example.security.AppSecurityHardening
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object QrAndPdfGenerator {

    const val OFFICIAL_WEBSITE_URL = "https://debelsictsolutions.com.ng"

    fun verificationUrlFor(verificationCode: String): String {
        val clean = verificationCode.trim()
        if (clean.isBlank()) return OFFICIAL_WEBSITE_URL
        val encoded = URLEncoder.encode(clean, "UTF-8").replace("+", "%20")
        return "$OFFICIAL_WEBSITE_URL/?verify=$encoded"
    }

    fun openWebsiteVerification(context: Context, codeOrQuery: String = "") {
        val targetUrl = verificationUrlFor(codeOrQuery)
        if (!AppSecurityHardening.verifyOfficialWebsiteUrl(targetUrl)) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.parseColor("#0A192F") else Color.WHITE)
            }
        }
        return bitmap
    }

    fun generateCertificatePdf(context: Context, cert: CertificateRecord): File {
        val document = PdfDocument()
        // Landscape A4 proportion (842 x 595 pt)
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val centerX = 421f
        val navyDark = Color.parseColor("#0A192F")
        val navyRich = Color.parseColor("#132D54")
        val burnishedGold = Color.parseColor("#B8860B")
        val brightGold = Color.parseColor("#D4AF37")
        val crimsonSeal = Color.parseColor("#7F1D1D")
        val slateText = Color.parseColor("#334155")

        // 1. Warm Ivory Parchment Base
        canvas.drawColor(Color.parseColor("#FCF8EE"))

        // Subtle inner parchment warm tint rectangle
        val innerParchmentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF4E4")
            style = Paint.Style.FILL
        }
        canvas.drawRect(48f, 48f, 794f, 547f, innerParchmentPaint)

        // Subtle diagonal guilloche watermark lines across parchment
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(12, 10, 25, 47)
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.save()
        canvas.rotate(-22f, centerX, 297f)
        for (wy in 80..620 step 92) {
            canvas.drawText("DEBELS TECH ACADEMY  •  ACADEMIC SENATE  •  OFFICIAL DIPLOMA", centerX, wy.toFloat(), watermarkPaint)
        }
        canvas.restore()

        // 2. Layered University Diplomatic Borders
        val outerNavyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            style = Paint.Style.STROKE
            strokeWidth = 9f
        }
        canvas.drawRect(20f, 20f, 822f, 575f, outerNavyPaint)

        val outerGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = burnishedGold
            style = Paint.Style.STROKE
            strokeWidth = 2.8f
        }
        canvas.drawRect(31f, 31f, 811f, 564f, outerGoldPaint)

        val innerNavyHairline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRect(39f, 39f, 803f, 556f, innerNavyHairline)

        val innerGoldHairline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brightGold
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRect(45f, 45f, 797f, 550f, innerGoldHairline)

        // Corner ornamental filigree rosettes
        drawCornerFiligree(canvas, 45f, 45f, 1f, 1f, navyDark, burnishedGold)
        drawCornerFiligree(canvas, 797f, 45f, -1f, 1f, navyDark, burnishedGold)
        drawCornerFiligree(canvas, 45f, 550f, 1f, -1f, navyDark, burnishedGold)
        drawCornerFiligree(canvas, 797f, 550f, -1f, -1f, navyDark, burnishedGold)

        // 3. Top Crest Medallion + Flanking Gold Ornamental Rules
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = burnishedGold
            strokeWidth = 1.6f
        }
        canvas.drawLine(145f, 86f, 368f, 86f, rulePaint)
        canvas.drawLine(474f, 86f, 697f, 86f, rulePaint)
        canvas.drawLine(175f, 91f, 368f, 91f, innerGoldHairline)
        canvas.drawLine(474f, 91f, 667f, 91f, innerGoldHairline)

        val crestBackdropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1723")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(centerX, 86f, 33f, crestBackdropPaint)
        canvas.drawCircle(centerX, 86f, 34f, outerGoldPaint)

        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.debels_logo_mark)
        }.getOrNull()?.let { logoBitmap ->
            canvas.drawBitmap(logoBitmap, null, RectF(centerX - 27f, 59f, centerX + 27f, 113f), null)
        }

        // 4. Institutional Typography
        val universityTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            textSize = 21f
            letterSpacing = 0.16f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("DEBELS TECH ACADEMY", centerX, 146f, universityTitlePaint)

        val senatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B6508")
            textSize = 9.5f
            letterSpacing = 0.15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${cert.organizationName.uppercase()}  •  ACADEMIC SENATE & EXAMINATION BOARD", centerX, 165f, senatePaint)

        val degreeBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimsonSeal
            textSize = 12.5f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("CONFERMENT OF ${cert.certificateLevel} ACADEMIC DIPLOMA", centerX, 196f, degreeBannerPaint)

        val italicCitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateText
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Upon the recommendation of the Faculty and by authority of the Academic Senate, be it known that", centerX, 224f, italicCitePaint)

        // 5. Recipient Name + Tapered Gold Rule
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            textSize = 33f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cert.studentName, centerX, 272f, namePaint)

        canvas.drawLine(205f, 286f, 637f, 286f, outerGoldPaint)
        canvas.drawCircle(centerX, 286f, 3.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimsonSeal
            style = Paint.Style.FILL
        })

        // 6. Citation & Program Details
        canvas.drawText(
            "having completed all prescribed coursework, practical laboratory units, and rigorous examinations, is conferred this credential in",
            centerX,
            316f,
            italicCitePaint
        )

        val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyRich
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cert.courseName, centerX, 350f, coursePaint)

        val schoolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#78350F")
            textSize = 12f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Faculty & School of ${cert.academyName}   •   Honours Tier: ${cert.certificateLevel}", centerX, 374f, schoolPaint)

        val statusColor = if (cert.status == "VALID") Color.parseColor("#065F46") else Color.parseColor("#991B1B")
        val registryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 9.5f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "REGISTRY NO: ${cert.certificateNumber}   |   CONFERRED: ${cert.issuedDateText}   |   STATUS: ${cert.status}",
            centerX,
            402f,
            registryPaint
        )

        // 7. Signatures (Left & Center-Right), Embossed Academic Wax Seal (Center), Framed QR (Far Right)
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            strokeWidth = 1.2f
        }
        val flourishPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A8A")
            style = Paint.Style.STROKE
            strokeWidth = 1.7f
            strokeCap = Paint.Cap.ROUND
        }
        val sigNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyDark
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sigRolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateText
            textSize = 9f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }

        // Left Signature: Academic Director
        val leftSigCenterX = 165f
        val leftFlourish = Path().apply {
            moveTo(106f, 474f)
            cubicTo(126f, 446f, 145f, 488f, 168f, 458f)
            cubicTo(186f, 444f, 198f, 476f, 224f, 464f)
        }
        canvas.drawPath(leftFlourish, flourishPaint)
        canvas.drawLine(82f, 484f, 248f, 484f, sigLinePaint)
        canvas.drawText("Engr. Destiny Abels", leftSigCenterX, 500f, sigNamePaint)
        canvas.drawText("Director of Academic Affairs", leftSigCenterX, 514f, sigRolePaint)

        // Center Embossed Academic Wax Seal
        drawUniversityWaxSeal(canvas, 355f, 478f, burnishedGold, brightGold, crimsonSeal)

        // Right-Center Signature: Chief Registrar
        val rightSigCenterX = 540f
        val rightFlourish = Path().apply {
            moveTo(482f, 472f)
            cubicTo(504f, 450f, 520f, 484f, 542f, 456f)
            cubicTo(562f, 446f, 576f, 476f, 598f, 465f)
        }
        canvas.drawPath(rightFlourish, flourishPaint)
        canvas.drawLine(457f, 484f, 623f, 484f, sigLinePaint)
        canvas.drawText("Office of the Registrar", rightSigCenterX, 500f, sigNamePaint)
        canvas.drawText("Chief Examination Officer", rightSigCenterX, 514f, sigRolePaint)

        // Far-Right Framed QR Code Verification Box
        val qrBox = RectF(676f, 424f, 774f, 522f)
        val qrCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(qrBox, qrCardPaint)
        canvas.drawRect(qrBox, outerGoldPaint)
        val qrBitmap = generateQrBitmap(verificationUrlFor(cert.verificationCode), 160)
        canvas.drawBitmap(qrBitmap, null, RectF(681f, 429f, 769f, 517f), null)

        val verifyFootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateText
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SCAN TO VERIFY", 725f, 535f, verifyFootPaint)

        // Subtle verification URL bottom-left
        val urlFootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateText
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("Verify Authenticity: ${verificationUrlFor(cert.verificationCode)}", 64f, 540f, urlFootPaint)

        document.finishPage(page)

        val outDir = File(context.cacheDir, "certificates").apply { mkdirs() }
        val safeName = cert.certificateNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(outDir, "$safeName.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    private fun drawCornerFiligree(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        dirX: Float,
        dirY: Float,
        navyColor: Int,
        goldColor: Int
    ) {
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val navyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navyColor
            style = Paint.Style.FILL
        }
        val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            style = Paint.Style.FILL
        }
        val rx = cx + dirX * 14f
        val ry = cy + dirY * 14f
        canvas.drawCircle(rx, ry, 10f, goldStroke)
        canvas.drawCircle(rx, ry, 5f, navyFill)
        canvas.drawCircle(rx, ry, 2.2f, goldFill)
        canvas.drawLine(cx, cy + dirY * 28f, cx + dirX * 28f, cy, goldStroke)
    }

    private fun drawUniversityWaxSeal(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        burnishedGold: Int,
        brightGold: Int,
        crimson: Int
    ) {
        // Two velvet ribbon tails descending behind the seal
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson
            style = Paint.Style.FILL
        }
        val leftRibbon = Path().apply {
            moveTo(cx - 18f, cy + 14f)
            lineTo(cx - 32f, cy + 56f)
            lineTo(cx - 18f, cy + 48f)
            lineTo(cx - 6f, cy + 58f)
            lineTo(cx - 2f, cy + 16f)
            close()
        }
        val rightRibbon = Path().apply {
            moveTo(cx + 2f, cy + 16f)
            lineTo(cx + 6f, cy + 58f)
            lineTo(cx + 18f, cy + 48f)
            lineTo(cx + 32f, cy + 56f)
            lineTo(cx + 18f, cy + 14f)
            close()
        }
        canvas.drawPath(leftRibbon, ribbonPaint)
        canvas.drawPath(rightRibbon, ribbonPaint)

        // 24-point scalloped gold seal perimeter
        val points = 24
        val outerR = 36f
        val innerR = 31.5f
        val sealPath = Path()
        for (i in 0 until points * 2) {
            val angle = (i * PI / points)
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) sealPath.moveTo(px, py) else sealPath.lineTo(px, py)
        }
        sealPath.close()

        canvas.drawPath(sealPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = burnishedGold
            style = Paint.Style.FILL
        })
        canvas.drawCircle(cx, cy, 27f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brightGold
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })
        canvas.drawCircle(cx, cy, 23f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson
            style = Paint.Style.FILL
        })
        canvas.drawCircle(cx, cy, 19f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        })

        val sealTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FEF3C7")
            textSize = 7.5f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("DEBELS", cx, cy - 2f, sealTextPaint)
        canvas.drawText("SENATE", cx, cy + 8f, sealTextPaint)
    }

    fun shareCertificatePdf(context: Context, cert: CertificateRecord) {
        val pdfFile = generateCertificatePdf(context, cert)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Debels Tech Academy Diploma - ${cert.certificateNumber}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Verify ${cert.studentName}'s university-grade diploma (${cert.certificateNumber}): ${verificationUrlFor(cert.verificationCode)}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Download or Share Official Diploma PDF"))
    }
}
