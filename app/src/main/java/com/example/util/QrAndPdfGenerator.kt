package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.CertificateRecord
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

object QrAndPdfGenerator {

    fun verificationUrlFor(verificationCode: String): String =
        "https://debelsacademy.com/verify/$verificationCode"

    fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.parseColor("#0B1D3A") else Color.WHITE)
            }
        }
        return bitmap
    }

    fun generateCertificatePdf(context: Context, cert: CertificateRecord): File {
        val document = PdfDocument()
        // Landscape A4-like proportion (842 x 595 pt)
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        // Background
        canvas.drawColor(Color.WHITE)

        // Outer Navy Border
        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1D3A")
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        canvas.drawRect(24f, 24f, 818f, 571f, navyPaint)

        // Inner Electric Blue & Gold Accent Border
        val bluePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRect(36f, 36f, 806f, 559f, bluePaint)

        // Top Navy Banner
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1723")
            style = Paint.Style.FILL
        }
        canvas.drawRect(36f, 36f, 806f, 128f, headerFill)

        // Official Debels ICT Solutions Logo Mark in top-left of certificate banner
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.debels_logo_mark)
        }.getOrNull()?.let { logoBitmap ->
            canvas.drawBitmap(logoBitmap, null, RectF(54f, 48f, 122f, 116f), null)
        }

        val orgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("DEBELS TECH ACADEMY", 421f, 78f, orgPaint)

        val subOrgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#93C5FD")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${cert.organizationName} • Learn Technology. Build Skills. Earn Recognition.", 421f, 104f, subOrgPaint)

        // Certificate Title
        val certTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7C3AED")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("CERTIFICATE OF ${cert.certificateLevel} ACHIEVEMENT", 421f, 174f, certTitlePaint)

        val certifyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 14f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("This is to certify that", 421f, 206f, certifyPaint)

        // Student Full Name
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1D3A")
            textSize = 32f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cert.studentName, 421f, 254f, namePaint)

        // Divider under name
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D97706")
            strokeWidth = 2f
        }
        canvas.drawLine(210f, 270f, 632f, 270f, goldPaint)

        // Course & Academy
        canvas.drawText("has successfully completed all coursework, practical labs, and examinations for", 421f, 304f, certifyPaint)

        val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cert.courseName, 421f, 340f, coursePaint)

        val academyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Academy: ${cert.academyName}", 421f, 370f, academyPaint)

        // Status Stamp
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (cert.status == "VALID") Color.parseColor("#059669") else Color.parseColor("#DC2626")
            textSize = 13f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("STATUS: ${cert.status}  |  CERT NO: ${cert.certificateNumber}", 421f, 405f, statusPaint)

        // Signature Block (Left)
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            strokeWidth = 1.5f
        }
        canvas.drawLine(80f, 495f, 260f, 495f, sigLinePaint)
        val sigTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Director of Academics", 80f, 514f, sigTextPaint)
        val metaTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText("Issued: ${cert.issuedDateText}", 80f, 532f, metaTextPaint)
        canvas.drawText("Verify: ${verificationUrlFor(cert.verificationCode)}", 80f, 546f, metaTextPaint)

        // QR Code (Right)
        val qrBitmap = generateQrBitmap(verificationUrlFor(cert.verificationCode), 110)
        canvas.drawBitmap(qrBitmap, null, RectF(676f, 428f, 786f, 538f), null)
        canvas.drawText("Scan to Verify", 696f, 550f, metaTextPaint)

        document.finishPage(page)

        val outDir = File(context.cacheDir, "certificates").apply { mkdirs() }
        val safeName = cert.certificateNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(outDir, "$safeName.pdf")
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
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
            putExtra(Intent.EXTRA_SUBJECT, "Debels Tech Academy Certificate - ${cert.certificateNumber}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Verify ${cert.studentName}'s certificate (${cert.certificateNumber}): ${verificationUrlFor(cert.verificationCode)}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Download or Share Certificate PDF"))
    }
}
