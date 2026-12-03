package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.core.calculateBabyAgeLabel
import com.example.core.formatDateId
import com.example.core.monthLabelId
import com.example.data.model.BabyGrowth
import com.example.data.model.BabyHealthCategory
import com.example.data.model.BabyHealthLog
import com.example.data.model.BabyMilestone
import com.example.data.model.BabyProfile
import com.example.data.model.BabyVaccination
import com.example.data.model.VaccineStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AlshamiraMonthlyRecapSummary(
    val monthKey: String,
    val monthLabel: String,
    val babyName: String,
    val nickname: String,
    val ageLabel: String,
    val bloodType: String,
    val latestWeightKg: Double?,
    val latestHeightCm: Double?,
    val latestHeadCm: Double?,
    val completedVaccinesTotal: Int,
    val scheduledVaccinesTotal: Int,
    val milestonesThisMonth: List<BabyMilestone>,
    val healthLogsThisMonth: List<BabyHealthLog>,
    val familyQuote: String
)

object AlshamiraRecapExporter {

    private fun monthKeyForMillis(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date(millis))
    }

    fun buildSummary(
        monthKey: String,
        profile: BabyProfile?,
        growthList: List<BabyGrowth>,
        vaccinations: List<BabyVaccination>,
        milestones: List<BabyMilestone>,
        healthLogs: List<BabyHealthLog>,
        familyQuote: String?
    ): AlshamiraMonthlyRecapSummary {
        val sortedGrowth = growthList.sortedBy { it.measuredAtMillis }
        val monthGrowth = sortedGrowth.filter { monthKeyForMillis(it.measuredAtMillis) == monthKey }
        val latestGrowth = monthGrowth.lastOrNull() ?: sortedGrowth.lastOrNull()

        val monthMilestones = milestones.filter { monthKeyForMillis(it.achievedAtMillis) == monthKey }
        val monthHealth = healthLogs.filter { monthKeyForMillis(it.loggedAtMillis) == monthKey }

        val completedVax = vaccinations.count { it.status == VaccineStatus.SELESAI.name }
        val scheduledVax = vaccinations.count { it.status == VaccineStatus.TERJADWAL.name }

        val ageText = if (profile != null && profile.birthDateMillis > 0L) {
            calculateBabyAgeLabel(profile.birthDateMillis)
        } else {
            "Buah Hati Tercinta"
        }

        return AlshamiraMonthlyRecapSummary(
            monthKey = monthKey,
            monthLabel = monthLabelId(monthKey),
            babyName = profile?.fullName?.ifBlank { "Alshamira" } ?: "Alshamira",
            nickname = profile?.nickname?.ifBlank { "Shamira" } ?: "Shamira",
            ageLabel = ageText,
            bloodType = profile?.bloodType?.ifBlank { "-" } ?: "-",
            latestWeightKg = latestGrowth?.weightKg ?: profile?.birthWeightKg,
            latestHeightCm = latestGrowth?.heightCm ?: profile?.birthHeightCm,
            latestHeadCm = latestGrowth?.headCircumferenceCm,
            completedVaccinesTotal = completedVax,
            scheduledVaccinesTotal = scheduledVax,
            milestonesThisMonth = monthMilestones,
            healthLogsThisMonth = monthHealth,
            familyQuote = familyQuote?.takeIf { it.isNotBlank() }
                ?: "Tumbuh sehat, ceria, dan selalu dalam lindungan kasih sayang Ayah Sofyan & Bunda Himmatul."
        )
    }

    suspend fun generatePdfFile(context: Context, summary: AlshamiraMonthlyRecapSummary): File =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "Rekap_Alshamira_${summary.monthKey}.pdf")

            val pageWidth = 595
            val pageHeight = 842
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)

            drawRecapCanvas(
                context = context,
                canvas = page.canvas,
                width = pageWidth.toFloat(),
                height = pageHeight.toFloat(),
                summary = summary
            )

            document.finishPage(page)
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()
            outFile
        }

    suspend fun generatePosterPngFile(context: Context, summary: AlshamiraMonthlyRecapSummary): File =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "Poster_Alshamira_${summary.monthKey}.png")

            val w = 1080
            val h = 1528
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.save()
            val scale = w / 595f
            canvas.scale(scale, scale)
            drawRecapCanvas(
                context = context,
                canvas = canvas,
                width = 595f,
                height = 842f,
                summary = summary
            )
            canvas.restore()

            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()
            outFile
        }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }

    private fun drawRecapCanvas(
        context: Context,
        canvas: Canvas,
        width: Float,
        height: Float,
        summary: AlshamiraMonthlyRecapSummary
    ) {
        // Warm cream background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDFB") }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Header soft blush card
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBE8EE") }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, 198f), 22f, 22f, headerPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = Color.parseColor("#EAC2CE")
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, 198f), 22f, 22f, borderPaint)

        // Circular portrait of Alshamira
        val rawPhoto = BitmapFactory.decodeResource(context.resources, R.drawable.img_baby_alshamira)
        if (rawPhoto != null) {
            val avatarSize = 114
            val scaled = cropCenterSquare(rawPhoto, avatarSize)
            val cx = 96f
            val cy = 113f
            val radius = avatarSize / 2f
            val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            canvas.save()
            canvas.translate(cx - radius, cy - radius)
            canvas.drawCircle(radius, radius, radius, shaderPaint)
            canvas.restore()

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.WHITE
            }
            canvas.drawCircle(cx, cy, radius, ringPaint)
            if (scaled !== rawPhoto) scaled.recycle()
            rawPhoto.recycle()
        }

        // Header typography
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9B4D67")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("OUR LITTLE HOME • REKAP BULANAN", 172f, 66f, badgePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3E2732")
            textSize = 23f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText(summary.babyName, 172f, 96f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D515D")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        canvas.drawText("${summary.monthLabel}  •  Usia: ${summary.ageLabel}", 172f, 120f, subtitlePaint)
        canvas.drawText("Golongan Darah: ${summary.bloodType}", 172f, 140f, subtitlePaint)

        // Small pill on header
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8B4C62") }
        canvas.drawRoundRect(RectF(172f, 152f, 342f, 178f), 13f, 13f, pillBg)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Kenangan Sofyan & Himmatul", 184f, 169f, pillText)

        // Anthropometric Stats Grid (4 cards)
        val cardTop = 220f
        val cardH = 82f
        val gap = 10f
        val cardW = (width - 56f - gap * 3) / 4f
        val statItems = listOf(
            Triple("Berat Badan", summary.latestWeightKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: "-", "#EAF4EE"),
            Triple("Tinggi Badan", summary.latestHeightCm?.let { String.format(Locale.US, "%.1f cm", it) } ?: "-", "#FBE8EE"),
            Triple("Lingkar Kepala", summary.latestHeadCm?.let { String.format(Locale.US, "%.1f cm", it) } ?: "-", "#F2ECF9"),
            Triple("Imunisasi", "${summary.completedVaccinesTotal} Selesai", "#FFF3E2")
        )

        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D515D")
            textSize = 10.5f
        }
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3E2732")
            textSize = 15.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        statItems.forEachIndexed { idx, (label, value, hex) ->
            val left = 28f + idx * (cardW + gap)
            val rect = RectF(left, cardTop, left + cardW, cardTop + cardH)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(hex) }
            canvas.drawRoundRect(rect, 14f, 14f, p)
            canvas.drawText(label, left + 12f, cardTop + 28f, statLabelPaint)
            canvas.drawText(value, left + 12f, cardTop + 56f, statValuePaint)
        }

        // Section: Milestones Bulan Ini
        var cursorY = 336f
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B4C62")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3E2732")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D515D")
            textSize = 10.5f
        }

        canvas.drawText("Pencapaian & Milestone (${summary.milestonesThisMonth.size})", 28f, cursorY, sectionTitlePaint)
        cursorY += 14f

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF6F8") }
        val milestoneEnd = cursorY + 185f
        canvas.drawRoundRect(RectF(28f, cursorY, width - 28f, milestoneEnd), 16f, 16f, boxPaint)
        canvas.drawRoundRect(RectF(28f, cursorY, width - 28f, milestoneEnd), 16f, 16f, borderPaint)

        var innerY = cursorY + 26f
        if (summary.milestonesThisMonth.isEmpty()) {
            canvas.drawText(
                "Belum ada milestone baru yang dicatat di bulan ${summary.monthLabel}.",
                44f,
                innerY,
                itemSubPaint
            )
        } else {
            summary.milestonesThisMonth.take(4).forEach { ms ->
                canvas.drawText("• ${ms.title}", 44f, innerY, itemTitlePaint)
                innerY += 16f
                val sub = "${formatDateId(ms.achievedAtMillis)} — ${ms.story?.take(68) ?: ms.category}"
                canvas.drawText(sub, 54f, innerY, itemSubPaint)
                innerY += 24f
            }
        }

        // Section: Catatan Kesehatan Cepat
        cursorY = milestoneEnd + 28f
        canvas.drawText("Ringkasan Kesehatan (${summary.healthLogsThisMonth.size} catatan)", 28f, cursorY, sectionTitlePaint)
        cursorY += 14f
        val healthEnd = cursorY + 150f
        canvas.drawRoundRect(RectF(28f, cursorY, width - 28f, healthEnd), 16f, 16f, boxPaint)
        canvas.drawRoundRect(RectF(28f, cursorY, width - 28f, healthEnd), 16f, 16f, borderPaint)

        innerY = cursorY + 26f
        if (summary.healthLogsThisMonth.isEmpty()) {
            canvas.drawText(
                "Alhamdulillah Alshamira sehat tanpa catatan keluhan di bulan ${summary.monthLabel}.",
                44f,
                innerY,
                itemSubPaint
            )
        } else {
            summary.healthLogsThisMonth.take(4).forEach { log ->
                val cat = BabyHealthCategory.entries.firstOrNull { it.name == log.category }?.labelId ?: log.category
                val valStr = log.valueLabel?.let { " ($it)" } ?: ""
                canvas.drawText("• [$cat] ${log.title}$valStr", 44f, innerY, itemTitlePaint)
                innerY += 28f
            }
        }

        // Quote Box at Bottom
        val quoteTop = healthEnd + 24f
        val quoteBottom = height - 46f
        val quoteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EAF4EE") }
        canvas.drawRoundRect(RectF(28f, quoteTop, width - 28f, quoteBottom), 18f, 18f, quoteBg)

        canvas.drawText("Catatan Cinta Keluarga", 44f, quoteTop + 26f, sectionTitlePaint)
        val quoteTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3E2732")
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        drawWrappedText(canvas, "\"${summary.familyQuote}\"", 44f, quoteTop + 48f, width - 88f, quoteTextPaint, 16f)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B4C62")
            textSize = 10f
        }
        canvas.drawText(
            "Dicetak dari Our Little Home • Sofyan Hadi & Himmatul Amanah",
            44f,
            quoteBottom - 16f,
            footerPaint
        )
    }

    private fun cropCenterSquare(source: Bitmap, targetSize: Int): Bitmap {
        val minDim = minOf(source.width, source.height)
        val x = (source.width - minDim) / 2
        val y = (source.height - minDim) / 2
        val square = Bitmap.createBitmap(source, x, y, minDim, minDim)
        val scaled = Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
        if (square !== scaled) square.recycle()
        return scaled
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ) {
        val words = text.split(" ")
        var line = StringBuilder()
        var y = startY
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) {
                line = StringBuilder(candidate)
            } else {
                canvas.drawText(line.toString(), x, y, paint)
                y += lineHeight
                line = StringBuilder(word)
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line.toString(), x, y, paint)
        }
    }
}
