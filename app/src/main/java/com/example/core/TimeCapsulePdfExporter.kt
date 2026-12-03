package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.AlshamiraTimeCapsule
import com.example.data.model.CapsuleSlideKind
import com.example.data.model.TimeCapsuleSlide
import java.io.File
import java.io.FileOutputStream

object TimeCapsulePdfExporter {

    fun generateCapsulePdf(
        context: Context,
        capsule: AlshamiraTimeCapsule,
        slides: List<TimeCapsuleSlide>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = capsule.id.ifBlank { System.currentTimeMillis().toString() }
        val outFile = File(dir, "kapsul_alshamira_$safeName.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        val bgPaint = Paint().apply { color = android.graphics.Color.rgb(255, 248, 250) }
        val headerBgPaint = Paint().apply { color = android.graphics.Color.rgb(245, 224, 232) }
        val accentPaint = Paint().apply {
            color = android.graphics.Color.rgb(176, 98, 128)
            strokeWidth = 2f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(68, 34, 48)
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(122, 82, 98)
            textSize = 11.5f
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(154, 72, 104)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(55, 40, 48)
            textSize = 11.5f
        }

        fun drawPageChrome(c: Canvas) {
            c.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
        }

        fun nextPage(): Float {
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            drawPageChrome(canvas)
            return 48f
        }

        drawPageChrome(canvas)
        canvas.drawRoundRect(32f, 32f, pageWidth - 32f, 134f, 18f, 18f, headerBgPaint)
        canvas.drawText("KAPSUL WAKTU OUR LITTLE HOME", 48f, 60f, sectionPaint)
        canvas.drawText(capsule.title.take(46), 48f, 86f, titlePaint)
        canvas.drawText(
            "Dari: ${capsule.authorName} (${capsule.authorRole}) • Target: ${capsule.targetAgeLabel} (${formatDateId(capsule.unlockAtMillis)})",
            48f,
            110f,
            subtitlePaint
        )

        var y = 158f

        fun drawWrappedText(text: String, paint: TextPaint, left: Float = 42f, width: Int = pageWidth - 84): Float {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.15f)
                .build()
            if (y + layout.height > pageHeight - 52f) {
                y = nextPage()
            }
            canvas.save()
            canvas.translate(left, y)
            layout.draw(canvas)
            canvas.restore()
            return y + layout.height + 10f
        }

        canvas.drawText("Surat Untuk Alshamira", 42f, y, sectionPaint)
        y += 16f
        y = drawWrappedText(capsule.openingMessage, bodyPaint)

        if (!capsule.closingPrayer.isNullOrBlank()) {
            canvas.drawText("Doa & Harapan", 42f, y, sectionPaint)
            y += 16f
            y = drawWrappedText("\"${capsule.closingPrayer}\"", bodyPaint)
        }

        if (slides.isNotEmpty()) {
            y += 6f
            canvas.drawLine(42f, y, pageWidth - 42f, y, accentPaint)
            y += 20f
            canvas.drawText("Rangkaian Slide Kenangan (${slides.size})", 42f, y, sectionPaint)
            y += 18f

            slides.forEachIndexed { idx, slide ->
                val kindLabel = CapsuleSlideKind.entries
                    .firstOrNull { it.name == slide.mediaKind }?.labelId ?: slide.mediaKind
                val fileInfo = slide.fileName?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                val headerLine = "Slide #${idx + 1} • $kindLabel$fileInfo"
                if (y > pageHeight - 90f) {
                    y = nextPage()
                }
                canvas.drawText(headerLine, 42f, y, sectionPaint)
                y += 16f
                val caption = slide.captionText.ifBlank { "Kenangan tersimpan untuk Alshamira." }
                y = drawWrappedText(caption, bodyPaint, left = 52f, width = pageWidth - 94)
            }
        }

        pdf.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        return outFile
    }

    fun sharePdf(context: Context, pdfFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Arsip Kapsul Waktu Alshamira")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Simpan atau Bagikan Arsip Kapsul PDF"))
    }
}
