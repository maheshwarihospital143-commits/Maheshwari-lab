package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LabReport
import com.example.data.MeasurementEvaluator
import com.example.data.MeasurementStatus
import com.example.data.PaymentStatus
import com.example.ui.theme.MedicalGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PaymentDueBg
import com.example.ui.theme.PaymentDueFg
import com.example.ui.theme.PaymentPaidBg
import com.example.ui.theme.PaymentPaidFg
import com.example.ui.theme.PaymentPartialBg
import com.example.ui.theme.PaymentPartialFg
import com.example.ui.theme.StatusCriticalBg
import com.example.ui.theme.StatusCriticalFg
import com.example.ui.theme.StatusHighBg
import com.example.ui.theme.StatusHighFg
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusLowBg
import com.example.ui.theme.StatusLowFg
import com.example.ui.theme.StatusNormalBg
import com.example.ui.theme.StatusNormalFg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LabBrandLogo3D(
    size: Dp = 56.dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .size(size)
            .border(1.5.dp, MedicalGold.copy(alpha = 0.78f), RoundedCornerShape(cornerRadius)),
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = 6.dp,
        color = Color(0xFF0B2545)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_lab_logo_3d_1796231370836),
            contentDescription = stringResource(id = R.string.cd_lab_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.clip(RoundedCornerShape(cornerRadius))
        )
    }
}

@Composable
fun MeasurementStatusBadge(
    status: MeasurementStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        MeasurementStatus.NORMAL -> Triple(StatusNormalBg, StatusNormalFg, Icons.Rounded.CheckCircle)
        MeasurementStatus.HIGH -> Triple(StatusHighBg, StatusHighFg, Icons.Rounded.ArrowUpward)
        MeasurementStatus.LOW -> Triple(StatusLowBg, StatusLowFg, Icons.Rounded.ArrowDownward)
        MeasurementStatus.CRITICAL_HIGH -> Triple(StatusCriticalBg, StatusCriticalFg, Icons.Rounded.PriorityHigh)
        MeasurementStatus.CRITICAL_LOW -> Triple(StatusLowBg, StatusLowFg, Icons.Rounded.Warning)
        MeasurementStatus.INFO -> Triple(StatusInfoBg, StatusInfoFg, Icons.Rounded.Description)
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun PaymentStatusBadge(
    status: PaymentStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        PaymentStatus.PAID -> PaymentPaidBg to PaymentPaidFg
        PaymentStatus.PARTIAL -> PaymentPartialBg to PaymentPartialFg
        PaymentStatus.DUE -> PaymentDueBg to PaymentDueFg
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = fg,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MeasurementRangeBar(
    value: Double?,
    refMin: Double?,
    refMax: Double?,
    status: MeasurementStatus,
    modifier: Modifier = Modifier
) {
    val ratio = MeasurementEvaluator.gaugePosition(value, refMin, refMax) ?: return
    val markerColor = when (status) {
        MeasurementStatus.HIGH, MeasurementStatus.CRITICAL_HIGH -> StatusHighFg
        MeasurementStatus.LOW, MeasurementStatus.CRITICAL_LOW -> StatusLowFg
        MeasurementStatus.NORMAL -> StatusNormalFg
        MeasurementStatus.INFO -> StatusInfoFg
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val barHeight = 6.dp.toPx()
            val topY = (size.height - barHeight) / 2f
            val lowW = size.width * 0.28f
            val normW = size.width * 0.44f
            val highW = size.width * 0.28f

            drawRoundRect(
                color = StatusLowFg.copy(alpha = 0.26f),
                topLeft = Offset(0f, topY),
                size = Size(lowW - 2f, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )
            drawRoundRect(
                color = StatusNormalFg.copy(alpha = 0.36f),
                topLeft = Offset(lowW + 2f, topY),
                size = Size(normW - 4f, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )
            drawRoundRect(
                color = StatusHighFg.copy(alpha = 0.26f),
                topLeft = Offset(lowW + normW + 2f, topY),
                size = Size(highW - 2f, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )

            val cx = (size.width * ratio).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
            val cy = size.height / 2f
            drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = markerColor, radius = 4.8.dp.toPx(), center = Offset(cx, cy))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Low (<${refMin?.let { MeasurementEvaluator.trimNumber(it) } ?: "-"})",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    color = StatusLowFg
                )
            )
            Text(
                text = "Normal",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    color = StatusNormalFg
                )
            )
            Text(
                text = "High (>${refMax?.let { MeasurementEvaluator.trimNumber(it) } ?: "-"})",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    color = StatusHighFg
                )
            )
        }
    }
}

@Composable
fun ReportSummaryCard(
    report: LabReport,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedDate = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        .format(Date(report.reportDateMillis))

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_card_${report.id}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = report.patientName.take(1).uppercase(Locale.US).ifBlank { "P" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = report.patientName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${report.reportNumber} • ${report.patientAge} • ${report.patientGender}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                PaymentStatusBadge(status = report.parsedPaymentStatus())
            }

            Spacer(modifier = Modifier.height(10.dp))

            val panelsText = report.panelNames.joinToString(" • ").ifBlank {
                "${report.results.size} Parameters"
            }
            Text(
                text = panelsText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (report.highCount > 0L) {
                        Surface(
                            color = StatusHighBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "↑ ${report.highCount} High",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = StatusHighFg,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (report.lowCount > 0L) {
                        Surface(
                            color = StatusLowBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "↓ ${report.lowCount} Low",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = StatusLowFg,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (report.abnormalCount == 0L) {
                        Surface(
                            color = StatusNormalBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "✓ All Normal",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = StatusNormalFg,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = MeasurementEvaluator.formatRupees(report.totalAmount),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}
