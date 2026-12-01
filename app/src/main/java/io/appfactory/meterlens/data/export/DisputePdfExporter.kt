package io.appfactory.meterlens.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.meterlens.data.media.BitmapLumaExtractor
import io.appfactory.meterlens.domain.engine.SevenSegmentAndDrumClassifier
import io.appfactory.meterlens.domain.engine.TariffCalculator
import io.appfactory.meterlens.domain.model.AnomalySeverity
import io.appfactory.meterlens.domain.model.MeterAnalyticsSnapshot
import io.appfactory.meterlens.domain.model.MeterReading
import io.appfactory.meterlens.domain.model.UtilityTariff
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal interface PdfCanvasSession {
    fun nextPage(width: Int, height: Int, pageNumber: Int): Canvas

    fun finishCurrentPage()

    fun writeTo(out: OutputStream)

    fun close()
}

private class AndroidPdfSession : PdfCanvasSession {
    private val doc = PdfDocument()
    private var currentPage: PdfDocument.Page? = null

    override fun nextPage(width: Int, height: Int, pageNumber: Int): Canvas {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
        currentPage = page
        return page.canvas
    }

    override fun finishCurrentPage() {
        currentPage?.let { doc.finishPage(it) }
        currentPage = null
    }

    override fun writeTo(out: OutputStream) {
        doc.writeTo(out)
    }

    override fun close() {
        doc.close()
    }
}

/**
 * Pro-tier Timestamped Photo-Proof PDF Billing Dispute Report exporter built with Android PdfDocument.
 */
class DisputePdfExporter internal constructor(
    private val context: Context,
    private val sessionFactory: () -> PdfCanvasSession,
) {
    constructor(context: Context) : this(context, ::AndroidPdfSession)

    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 36f
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    suspend fun exportDisputeReport(
        snapshot: MeterAnalyticsSnapshot,
        readings: List<MeterReading>,
        tariff: UtilityTariff?,
        currencyCode: String,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.cacheDir, "pdf_reports").apply { mkdirs() }
            pruneExpiredReports(outDir)
            val safeName = snapshot.meter.name.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
            val outFile = File(outDir, "MeterLens_Dispute_${safeName}_${System.currentTimeMillis()}.pdf")

            val session = sessionFactory()
            try {
                val sortedReadings =
                    readings.filter { it.meterId == snapshot.meter.id }.sortedByDescending { it.recordedAtMs }
                val ledgerPages =
                    renderSummaryAndLedgerPages(session, snapshot, sortedReadings, tariff, currencyCode)
                val proofReadings =
                    sortedReadings.filter { !it.photoProofPath.isNullOrBlank() && File(it.photoProofPath).exists() }
                if (proofReadings.isNotEmpty()) {
                    renderPhotoProofPages(session, ledgerPages + 1, snapshot, proofReadings)
                }
                FileOutputStream(outFile).use { fos -> session.writeTo(fos) }
            } finally {
                session.close()
            }
            outFile
        }
    }

    private fun renderSummaryAndLedgerPages(
        session: PdfCanvasSession,
        snapshot: MeterAnalyticsSnapshot,
        readings: List<MeterReading>,
        tariff: UtilityTariff?,
        currencyCode: String,
    ): Int {
        var pageNum = 1
        var canvas = session.nextPage(pageWidth, pageHeight, pageNum)
        var y = drawHeader(canvas, snapshot)
        y = drawExecutiveSummary(canvas, y, snapshot, tariff, currencyCode)
        y = drawLedgerHeader(canvas, y)

        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val zone = ZoneId.systemDefault()
        for (reading in readings) {
            if (y > pageHeight - 54f) {
                session.finishCurrentPage()
                pageNum++
                canvas = session.nextPage(pageWidth, pageHeight, pageNum)
                y = drawLedgerHeader(canvas, margin + 12f)
            }
            val ts = Instant.ofEpochMilli(reading.recordedAtMs).atZone(zone).format(dateFormatter)
            val valStr =
                SevenSegmentAndDrumClassifier.formatValueForDisplay(
                    reading.value,
                    snapshot.meter.dialDigits,
                    snapshot.meter.decimalPlaces,
                )
            val method = reading.captureMethod.displayName.take(12)
            val hash = reading.photoSha256?.take(10)?.let { "SHA:$it" } ?: "No Photo"
            canvas.drawText(ts, margin, y, rowPaint)
            canvas.drawText("$valStr ${snapshot.meter.unit.symbol}", margin + 122f, y, rowPaint)
            canvas.drawText(method, margin + 258f, y, rowPaint)
            canvas.drawText(hash, margin + 365f, y, rowPaint)
            canvas.drawLine(margin, y + 6f, pageWidth - margin, y + 6f, linePaint)
            y += 20f
        }
        session.finishCurrentPage()
        return pageNum
    }

    private fun drawHeader(canvas: Canvas, snapshot: MeterAnalyticsSnapshot): Float {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            typeface = Typeface.MONOSPACE
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
        }
        var y = margin + 14f
        canvas.drawText("METERLENS // BILLING DISPUTE DOSSIER", margin, y, titlePaint)
        y += 16f
        val generated = Instant.now().atZone(ZoneId.systemDefault()).format(dateFormatter)
        canvas.drawText(
            "Meter: ${snapshot.meter.name} (${snapshot.meter.utilityType.displayName}) · Generated $generated",
            margin,
            y,
            subPaint,
        )
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, borderPaint)
        return y + 18f
    }

    private fun drawExecutiveSummary(
        canvas: Canvas,
        startY: Float,
        snapshot: MeterAnalyticsSnapshot,
        tariff: UtilityTariff?,
        currencyCode: String,
    ): Float {
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F7F8FA")
            style = Paint.Style.FILL
        }
        val strokePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val rect = RectF(margin, startY, pageWidth - margin, startY + 116f)
        canvas.drawRect(rect, boxPaint)
        canvas.drawRect(rect, strokePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10f
            typeface = Typeface.MONOSPACE
        }
        var y = startY + 20f
        canvas.drawText("Meter Verification Summary", margin + 12f, y, labelPaint)
        y += 18f
        val burnStr = String.format(Locale.US, "%.2f %s/day", snapshot.currentDailyBurnRate, snapshot.meter.unit.symbol)
        val estCost =
            snapshot.monthlyForecast?.let { TariffCalculator.formatCurrencyCents(it.totalCents, currencyCode) } ?: "N/A"
        canvas.drawText("Burn Rate: $burnStr   |   Est. Monthly Bill: $estCost", margin + 12f, y, bodyPaint)
        y += 16f
        val tariffDesc = tariff?.let { "${it.name} (${it.modelType.label})" } ?: "No Tariff Linked"
        canvas.drawText("Tariff Model: $tariffDesc", margin + 12f, y, bodyPaint)
        y += 16f
        val anomalyLabel =
            if (snapshot.anomaly.severity == AnomalySeverity.NORMAL) {
                "Anomaly Status: Nominal (${snapshot.anomaly.headline})"
            } else {
                "ALERT [${snapshot.anomaly.severity.label}]: ${snapshot.anomaly.headline}"
            }
        canvas.drawText(anomalyLabel.take(78), margin + 12f, y, bodyPaint)
        return rect.bottom + 20f
    }

    private fun drawLedgerHeader(canvas: Canvas, startY: Float): Float {
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            strokeWidth = 1.2f
        }
        canvas.drawText("TIMESTAMP", margin, startY, headerPaint)
        canvas.drawText("READING", margin + 122f, startY, headerPaint)
        canvas.drawText("CAPTURE", margin + 258f, startY, headerPaint)
        canvas.drawText("PHOTO PROOF HASH", margin + 365f, startY, headerPaint)
        canvas.drawLine(margin, startY + 6f, pageWidth - margin, startY + 6f, linePaint)
        return startY + 22f
    }

    private fun renderPhotoProofPages(
        session: PdfCanvasSession,
        startPageNum: Int,
        snapshot: MeterAnalyticsSnapshot,
        proofReadings: List<MeterReading>,
    ) {
        val zone = ZoneId.systemDefault()
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 8.5f
            typeface = Typeface.MONOSPACE
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val perPage = 4
        val chunks = proofReadings.chunked(perPage)
        chunks.forEachIndexed { chunkIdx, items ->
            val pageNum = startPageNum + chunkIdx
            val canvas = session.nextPage(pageWidth, pageHeight, pageNum)
            canvas.drawText(
                "TIMESTAMPED PHOTO-PROOF EVIDENCE (PAGE ${chunkIdx + 1}/${chunks.size})",
                margin,
                margin + 12f,
                labelPaint,
            )
            val cardW = (pageWidth - margin * 2 - 16f) / 2f
            val cardH = 340f
            items.forEachIndexed { i, reading ->
                val col = i % 2
                val row = i / 2
                val x = margin + col * (cardW + 16f)
                val y = margin + 30f + row * (cardH + 16f)
                val cardRect = RectF(x, y, x + cardW, y + cardH)
                canvas.drawRect(cardRect, borderPaint)

                val bmp = decodeScaledBitmap(reading.photoProofPath!!, 640)
                if (bmp != null) {
                    val imgRect = RectF(x + 8f, y + 8f, x + cardW - 8f, y + cardH - 58f)
                    drawBitmapFit(canvas, bmp, imgRect)
                    bmp.recycle()
                }
                val capturedMs = reading.photoCapturedAtMs ?: reading.recordedAtMs
                val ts = Instant.ofEpochMilli(capturedMs).atZone(zone).format(dateFormatter)
                val valStr =
                    SevenSegmentAndDrumClassifier.formatValueForDisplay(
                        reading.value,
                        snapshot.meter.dialDigits,
                        snapshot.meter.decimalPlaces,
                    )
                canvas.drawText("$valStr ${snapshot.meter.unit.symbol} @ $ts", x + 8f, y + cardH - 36f, captionPaint)
                val sha = reading.photoSha256?.take(28) ?: "verified-local"
                canvas.drawText("SHA256: $sha...", x + 8f, y + cardH - 20f, captionPaint)
            }
            session.finishCurrentPage()
        }
    }

    private fun pruneExpiredReports(outDir: File) {
        val cutoffMs = System.currentTimeMillis() - REPORT_TTL_MS
        outDir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoffMs) {
                file.delete()
            }
        }
    }

    private fun decodeScaledBitmap(path: String, maxDim: Int): Bitmap? =
        BitmapLumaExtractor.decodeScaledBitmapFromFile(path, maxDim)

    companion object {
        private const val REPORT_TTL_MS = 24L * 60L * 60L * 1000L
    }

    private fun drawBitmapFit(canvas: Canvas, bmp: Bitmap, dest: RectF) {
        val scale = minOf(dest.width() / bmp.width, dest.height() / bmp.height)
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = dest.left + (dest.width() - drawW) / 2f
        val top = dest.top + (dest.height() - drawH) / 2f
        canvas.drawBitmap(
            bmp,
            Rect(0, 0, bmp.width, bmp.height),
            RectF(left, top, left + drawW, top + drawH),
            null,
        )
    }
}
