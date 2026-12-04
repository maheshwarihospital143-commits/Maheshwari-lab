package com.example.barcode

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoFontFamily

/**
 * Pure ISO/IEC 15417 Code-128B scannable barcode encoder & vector renderer
 * for pathology specimen tracking, report verification, and A4 PDF printing.
 */
object Code128BarcodeGenerator {

    private val PATTERNS = arrayOf(
        "212222", "222122", "222221", "121223", "121322", "131222", "122213", "122312", "132212", "221213",
        "221312", "231212", "112232", "122132", "122231", "113222", "123122", "123221", "223211", "221132",
        "221231", "213212", "223112", "312131", "311222", "321122", "321221", "312212", "322112", "322211",
        "212123", "212321", "232121", "111323", "131123", "131321", "112313", "132113", "132311", "211313",
        "231113", "231311", "112133", "112331", "132131", "113123", "113321", "133121", "313121", "211331",
        "231131", "213113", "213311", "213131", "311123", "311321", "331121", "312113", "312311", "332111",
        "314111", "221411", "431111", "111224", "111422", "121124", "121421", "141122", "141221", "112214",
        "112412", "122114", "122411", "142112", "142211", "241211", "221114", "413111", "241112", "134111",
        "111242", "121142", "121241", "114212", "124112", "124211", "411212", "421112", "421211", "212141",
        "214121", "412121", "111143", "111341", "131141", "114113", "114311", "411113", "411311", "113141",
        "114131", "311141", "411131", "211412", "211214", "211232", "2331112"
    )

    private const val START_CODE_B = 104
    private const val STOP_CODE = 106

    /**
     * Encodes an ASCII string (chars 32..126) into a boolean module array (true = black bar, false = space)
     * with standard quiet zones on both ends.
     */
    fun encodeCode128B(rawText: String): BooleanArray {
        val sanitized = rawText.trim()
            .filter { it.code in 32..126 }
            .ifEmpty { "MPL-0001" }

        val codes = mutableListOf<Int>()
        codes.add(START_CODE_B)
        var checksum = START_CODE_B

        sanitized.forEachIndexed { index, ch ->
            val value = ch.code - 32
            codes.add(value)
            checksum += value * (index + 1)
        }
        codes.add(checksum % 103)
        codes.add(STOP_CODE)

        val quietZoneModules = 10
        val modules = mutableListOf<Boolean>()
        repeat(quietZoneModules) { modules.add(false) }

        for (code in codes) {
            val pattern = PATTERNS[code]
            var isBar = true
            for (digitChar in pattern) {
                val width = digitChar - '0'
                repeat(width) { modules.add(isBar) }
                isBar = !isBar
            }
        }

        repeat(quietZoneModules) { modules.add(false) }
        return modules.toBooleanArray()
    }

    /**
     * Renders a razor-sharp vector Code-128B barcode inside [bounds] on an Android PDF Canvas.
     */
    fun drawOnPdfCanvas(
        canvas: Canvas,
        value: String,
        bounds: RectF,
        showHumanReadable: Boolean = true
    ) {
        val modules = encodeCode128B(value)
        if (modules.isEmpty()) return

        // Pure white high-contrast background for reliable clinical scanner reads
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(bounds, 5f, 5f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRoundRect(bounds, 5f, 5f, borderPaint)

        val padX = 6f
        val padTop = 5f
        val labelReserve = if (showHumanReadable) 13f else 5f
        val drawWidth = (bounds.width() - padX * 2f).coerceAtLeast(10f)
        val barTop = bounds.top + padTop
        val barBottom = (bounds.bottom - labelReserve).coerceAtLeast(barTop + 8f)
        val moduleWidth = drawWidth / modules.size.toFloat()

        val barPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
            isAntiAlias = false
        }

        var idx = 0
        while (idx < modules.size) {
            if (modules[idx]) {
                val startIdx = idx
                while (idx < modules.size && modules[idx]) idx++
                val left = bounds.left + padX + startIdx * moduleWidth
                val right = bounds.left + padX + idx * moduleWidth
                canvas.drawRect(left, barTop, right, barBottom, barPaint)
            } else {
                idx++
            }
        }

        if (showHumanReadable) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 7.8f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                value.trim().ifEmpty { "MPL-0001" },
                bounds.centerX(),
                bounds.bottom - 3.2f,
                textPaint
            )
        }
    }
}

@Composable
fun ScannableBarcodeCard(
    barcodeValue: String,
    patientLabel: String? = null,
    sampleLabel: String? = null,
    barHeight: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val safeCode = barcodeValue.trim().ifEmpty { "MPL-0001" }
    val modules = remember(safeCode) { Code128BarcodeGenerator.encodeCode128B(safeCode) }

    Surface(
        color = ComposeColor.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ComposeColor(0xFFCBD5E1)),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("scannable_barcode_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!patientLabel.isNullOrBlank() || !sampleLabel.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = patientLabel.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = ComposeColor(0xFF0F172A),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = sampleLabel.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ComposeColor(0xFF475569)
                        )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            ComposeCanvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
            ) {
                if (modules.isEmpty()) return@ComposeCanvas
                val moduleWidth = size.width / modules.size.toFloat()
                var i = 0
                while (i < modules.size) {
                    if (modules[i]) {
                        val start = i
                        while (i < modules.size && modules[i]) i++
                        drawRect(
                            color = ComposeColor.Black,
                            topLeft = Offset(start * moduleWidth, 0f),
                            size = Size((i - start) * moduleWidth, size.height)
                        )
                    } else {
                        i++
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "* $safeCode *",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = MonoFontFamily,
                    color = ComposeColor(0xFF0F172A),
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = "CODE-128 SPECIMEN & REPORT BARCODE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    color = ComposeColor(0xFF64748B),
                    letterSpacing = 0.8.sp
                )
            )
        }
    }
}
