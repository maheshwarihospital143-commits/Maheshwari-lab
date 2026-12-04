package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.barcode.Code128BarcodeGenerator
import com.example.data.LabProfile
import com.example.data.LabReport
import com.example.data.MeasurementEvaluator
import com.example.data.MeasurementStatus
import com.example.data.PaymentStatus
import com.example.data.TestResultItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LabReportPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f

    fun generatePdfUri(
        context: Context,
        report: LabReport,
        profile: LabProfile
    ): Result<Uri> {
        return try {
            val document = PdfDocument()
            val logoBitmap = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.img_lab_logo_3d_1796231370836
            )

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            var y = drawLetterhead(canvas, profile, report, logoBitmap)
            y = drawPatientInfoCard(canvas, report, y)
            y = drawTableHeader(canvas, y)

            val groupedResults = report.results.groupBy { it.category.ifBlank { "Pathology" } }
            val maxContentY = PAGE_HEIGHT - 165f

            for ((category, items) in groupedResults) {
                if (y > maxContentY - 30f) {
                    drawFooter(canvas, profile, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = drawCompactHeader(canvas, profile, report)
                    y = drawTableHeader(canvas, y)
                }
                y = drawCategoryBanner(canvas, category, y)

                for ((idx, item) in items.withIndex()) {
                    if (y > maxContentY) {
                        drawFooter(canvas, profile, pageNumber)
                        document.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = document.startPage(pageInfo)
                        canvas = page.canvas
                        y = drawCompactHeader(canvas, profile, report)
                        y = drawTableHeader(canvas, y)
                    }
                    y = drawResultRow(canvas, item, y, shaded = idx % 2 == 1)
                }
            }

            if (y > PAGE_HEIGHT - 230f) {
                drawFooter(canvas, profile, pageNumber)
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = drawCompactHeader(canvas, profile, report)
            }

            y = drawBillingAndSummaryBox(canvas, report, y + 10f)
            if (report.clinicalNotes.isNotBlank()) {
                drawClinicalNotes(canvas, report.clinicalNotes, y + 8f)
            }
            drawFooter(canvas, profile, pageNumber)
            document.finishPage(page)

            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeNum = report.reportNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(reportsDir, "Maheshwari_Lab_${safeNum}.pdf")
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
            document.close()
            logoBitmap?.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sharePdf(context: Context, uri: Uri, report: LabReport, profile: LabProfile) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "${profile.labName} - Report ${report.reportNumber} (${report.patientName})"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                "Pathology Report for ${report.patientName} (Barcode ID: ${report.reportNumber})\n" +
                    "Total Amount: ${MeasurementEvaluator.formatRupees(report.totalAmount)} | " +
                    "Status: ${report.parsedPaymentStatus().label}\n" +
                    "${profile.labName} (${profile.hospitalName})\n" +
                    "Technician: ${profile.technicianName} (${profile.qualification}) | ${profile.phone}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Pathology Report PDF"))
    }

    fun openPdf(context: Context, uri: Uri) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(viewIntent, "Open / Print Pathology Report PDF")
        context.startActivity(chooser)
    }

    private fun drawLetterhead(
        canvas: Canvas,
        profile: LabProfile,
        report: LabReport,
        logoBitmap: android.graphics.Bitmap?
    ): Float {
        val bannerPaint = Paint().apply { color = Color.parseColor("#0B2545") }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 114f, bannerPaint)

        val goldPaint = Paint().apply { color = Color.parseColor("#D4A037") }
        canvas.drawRect(0f, 114f, PAGE_WIDTH.toFloat(), 118f, goldPaint)

        if (logoBitmap != null) {
            val logoRect = RectF(MARGIN, 18f, MARGIN + 72f, 90f)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D4A037")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.drawRoundRect(logoRect, 8f, 8f, borderPaint)
        }

        val textStartX = MARGIN + 84f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(profile.labName.uppercase(Locale.US).take(30), textStartX, 38f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7CE8DF")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(profile.hospitalName.take(36), textStartX, 55f, subPaint)

        val techPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "${profile.technicianName} (${profile.qualification})  |  ${profile.phone}",
            textStartX,
            73f,
            techPaint
        )

        val addrLine = listOf(profile.address, "Reg: ${profile.regNumber}")
            .filter { it.isNotBlank() }
            .joinToString(" • ")
        canvas.drawText(addrLine.take(46), textStartX, 89f, techPaint)

        // Razor-sharp scannable Code-128B Barcode in top-right of letterhead
        val barcodeRect = RectF(PAGE_WIDTH - MARGIN - 146f, 22f, PAGE_WIDTH - MARGIN, 86f)
        Code128BarcodeGenerator.drawOnPdfCanvas(
            canvas = canvas,
            value = report.reportNumber,
            bounds = barcodeRect,
            showHumanReadable = true
        )

        return 130f
    }

    private fun drawCompactHeader(canvas: Canvas, profile: LabProfile, report: LabReport): Float {
        val bgPaint = Paint().apply { color = Color.parseColor("#0B2545") }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 44f, bgPaint)
        val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            "${profile.labName}  |  Patient: ${report.patientName}  |  Barcode: ${report.reportNumber}",
            MARGIN,
            27f,
            txtPaint
        )
        return 56f
    }

    private fun drawPatientInfoCard(canvas: Canvas, report: LabReport, startY: Float): Float {
        val boxRect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 76f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F4F8FB") }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CAD8E6")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(boxRect, 8f, 8f, strokePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475C70")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1B2A")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val leftX = MARGIN + 12f
        val midX = PAGE_WIDTH / 2f + 12f
        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
            .format(Date(report.reportDateMillis))

        canvas.drawText("PATIENT NAME", leftX, startY + 18f, labelPaint)
        canvas.drawText(report.patientName.take(32), leftX + 76f, startY + 18f, valuePaint)
        canvas.drawText("BARCODE ID", midX, startY + 18f, labelPaint)
        canvas.drawText(report.reportNumber, midX + 68f, startY + 18f, valuePaint)

        canvas.drawText("AGE / GENDER", leftX, startY + 38f, labelPaint)
        canvas.drawText("${report.patientAge} / ${report.patientGender}", leftX + 76f, startY + 38f, valuePaint)
        canvas.drawText("REPORT DATE", midX, startY + 38f, labelPaint)
        canvas.drawText(dateText, midX + 68f, startY + 38f, valuePaint)

        canvas.drawText("REFERRED BY", leftX, startY + 58f, labelPaint)
        canvas.drawText(report.referredBy.ifBlank { "Self / Walk-in" }.take(30), leftX + 76f, startY + 58f, valuePaint)
        canvas.drawText("SPECIMEN", midX, startY + 58f, labelPaint)
        canvas.drawText(report.sampleType.take(26), midX + 68f, startY + 58f, valuePaint)

        return startY + 88f
    }

    private fun drawTableHeader(canvas: Canvas, startY: Float): Float {
        val headerRect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 24f)
        val bgPaint = Paint().apply { color = Color.parseColor("#0E4D7B") }
        canvas.drawRect(headerRect, bgPaint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("TEST PARAMETER", MARGIN + 8f, startY + 15.5f, paint)
        canvas.drawText("RESULT", MARGIN + 220f, startY + 15.5f, paint)
        canvas.drawText("UNIT", MARGIN + 292f, startY + 15.5f, paint)
        canvas.drawText("REFERENCE RANGE", MARGIN + 356f, startY + 15.5f, paint)
        canvas.drawText("STATUS", MARGIN + 462f, startY + 15.5f, paint)
        return startY + 26f
    }

    private fun drawCategoryBanner(canvas: Canvas, category: String, startY: Float): Float {
        val rect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 18f)
        val bgPaint = Paint().apply { color = Color.parseColor("#E9F1F7") }
        canvas.drawRect(rect, bgPaint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2545")
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(category.uppercase(Locale.US), MARGIN + 8f, startY + 12.5f, paint)
        return startY + 20f
    }

    private fun drawResultRow(
        canvas: Canvas,
        item: TestResultItem,
        startY: Float,
        shaded: Boolean
    ): Float {
        val rowHeight = 22f
        if (shaded) {
            val bg = Paint().apply { color = Color.parseColor("#F8FAFC") }
            canvas.drawRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + rowHeight, bg)
        }

        val status = item.parsedStatus()
        val normalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1B2A")
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valueColor = when (status) {
            MeasurementStatus.HIGH, MeasurementStatus.CRITICAL_HIGH -> Color.parseColor("#DC2626")
            MeasurementStatus.LOW, MeasurementStatus.CRITICAL_LOW -> Color.parseColor("#1D4ED8")
            MeasurementStatus.NORMAL -> Color.parseColor("#0F766E")
            MeasurementStatus.INFO -> Color.parseColor("#0D1B2A")
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val textY = startY + 14.5f
        canvas.drawText(item.parameterName.take(36), MARGIN + 8f, textY, normalTextPaint)
        canvas.drawText(item.measuredValue.ifBlank { "-" }.take(14), MARGIN + 220f, textY, valuePaint)
        canvas.drawText(item.unit.take(12), MARGIN + 292f, textY, normalTextPaint)
        canvas.drawText(item.refRangeText.take(20), MARGIN + 356f, textY, normalTextPaint)

        val badgeText = when (status) {
            MeasurementStatus.HIGH -> "↑ HIGH"
            MeasurementStatus.CRITICAL_HIGH -> "▲ CRIT HI"
            MeasurementStatus.LOW -> "↓ LOW"
            MeasurementStatus.CRITICAL_LOW -> "▼ CRIT LO"
            MeasurementStatus.NORMAL -> "NORMAL"
            MeasurementStatus.INFO -> "RECORDED"
        }
        val badgeBgColor = when (status) {
            MeasurementStatus.HIGH, MeasurementStatus.CRITICAL_HIGH -> Color.parseColor("#FEE2E2")
            MeasurementStatus.LOW, MeasurementStatus.CRITICAL_LOW -> Color.parseColor("#DBEAFE")
            MeasurementStatus.NORMAL -> Color.parseColor("#D1FAE5")
            MeasurementStatus.INFO -> Color.parseColor("#E2E8F0")
        }
        val badgeRect = RectF(MARGIN + 458f, startY + 3f, PAGE_WIDTH - MARGIN - 4f, startY + 19f)
        canvas.drawRoundRect(
            badgeRect,
            6f,
            6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBgColor }
        )
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = valueColor
            textSize = 7.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(badgeText, badgeRect.centerX(), startY + 13.8f, badgeTextPaint)

        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.6f
        }
        canvas.drawLine(MARGIN, startY + rowHeight, PAGE_WIDTH - MARGIN, startY + rowHeight, linePaint)

        return startY + rowHeight
    }

    private fun drawBillingAndSummaryBox(canvas: Canvas, report: LabReport, startY: Float): Float {
        val boxHeight = 84f
        val rect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + boxHeight)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F4F8FB") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E4D7B")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2545")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 9f
        }
        val boldValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2545")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val leftX = MARGIN + 12f
        canvas.drawText("MEASUREMENT SUMMARY", leftX, startY + 18f, headPaint)
        canvas.drawText("Total Parameters Tested: ${report.results.size}", leftX, startY + 36f, bodyPaint)
        canvas.drawText(
            "High Flags: ${report.highCount}   |   Low Flags: ${report.lowCount}   |   Normal: ${(report.results.size - report.abnormalCount).coerceAtLeast(0)}",
            leftX,
            startY + 52f,
            boldValPaint
        )
        val panelsSummary = report.panelNames.joinToString(", ").ifBlank { "Custom Pathology Panel" }
        canvas.drawText("Panels: ${panelsSummary.take(48)}", leftX, startY + 68f, bodyPaint)

        val billX = PAGE_WIDTH - MARGIN - 196f
        val divider = Paint().apply {
            color = Color.parseColor("#CAD8E6")
            strokeWidth = 1f
        }
        canvas.drawLine(billX - 10f, startY + 8f, billX - 10f, startY + boxHeight - 8f, divider)

        canvas.drawText("BILLING & AMOUNT RECEIPT", billX, startY + 18f, headPaint)
        canvas.drawText(
            "Subtotal: ${MeasurementEvaluator.formatRupees(report.subtotalAmount)}   Discount: ${MeasurementEvaluator.formatRupees(report.discountAmount)}",
            billX,
            startY + 35f,
            bodyPaint
        )
        canvas.drawText(
            "Net Total: ${MeasurementEvaluator.formatRupees(report.totalAmount)}",
            billX,
            startY + 51f,
            boldValPaint
        )
        canvas.drawText(
            "Paid: ${MeasurementEvaluator.formatRupees(report.paidAmount)}   Due: ${MeasurementEvaluator.formatRupees(report.balanceAmount)}",
            billX,
            startY + 67f,
            bodyPaint
        )

        val payStatus = report.parsedPaymentStatus()
        val payColor = when (payStatus) {
            PaymentStatus.PAID -> Color.parseColor("#15803D")
            PaymentStatus.PARTIAL -> Color.parseColor("#B45309")
            PaymentStatus.DUE -> Color.parseColor("#BE123C")
        }
        val payPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = payColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("[${payStatus.label}]", PAGE_WIDTH - MARGIN - 10f, startY + 18f, payPaint)

        return startY + boxHeight
    }

    private fun drawClinicalNotes(canvas: Canvas, notes: String, startY: Float) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2545")
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 8.8f
        }
        canvas.drawText("Clinical Remarks:", MARGIN, startY + 12f, labelPaint)
        canvas.drawText(notes.take(105), MARGIN + 82f, startY + 12f, bodyPaint)
    }

    private fun drawFooter(canvas: Canvas, profile: LabProfile, pageNumber: Int) {
        val footerTop = PAGE_HEIGHT - 96f
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        canvas.drawLine(MARGIN, footerTop, PAGE_WIDTH - MARGIN, footerTop, linePaint)

        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 7.8f
        }
        canvas.drawText(profile.footerNote.take(96), MARGIN, footerTop + 16f, notePaint)
        canvas.drawText("Page $pageNumber  •  ${profile.labName} (${profile.hospitalName})", MARGIN, PAGE_HEIGHT - 22f, notePaint)

        val sigX = PAGE_WIDTH - MARGIN
        val sigBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2545")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val sigSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D8A82")
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawLine(sigX - 150f, footerTop + 34f, sigX, footerTop + 34f, linePaint)
        canvas.drawText("${profile.technicianName}, ${profile.qualification}", sigX, footerTop + 48f, sigBold)
        canvas.drawText("Lab Technician • ${profile.phone}", sigX, footerTop + 61f, sigSub)
    }
}
