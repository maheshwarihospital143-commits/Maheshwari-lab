package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.barcode.ScannableBarcodeCard
import com.example.data.LabProfile
import com.example.data.LabReport
import com.example.data.MeasurementEvaluator
import com.example.data.MeasurementStatus
import com.example.data.PaymentStatus
import com.example.data.TestResultItem
import com.example.pdf.LabReportPdfGenerator
import com.example.ui.components.LabBrandLogo3D
import com.example.ui.components.MeasurementRangeBar
import com.example.ui.components.MeasurementStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.ClinicalNavy
import com.example.ui.theme.DiagnosticAqua
import com.example.ui.theme.DiagnosticTeal
import com.example.ui.theme.MedicalGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusHighBg
import com.example.ui.theme.StatusHighFg
import com.example.ui.theme.StatusLowBg
import com.example.ui.theme.StatusLowFg
import com.example.ui.theme.StatusNormalBg
import com.example.ui.theme.StatusNormalFg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    report: LabReport?,
    profile: LabProfile,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSettlePayment: (LabReport, Double) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = report?.reportNumber?.ifBlank { "Complete Report" } ?: "Report Details",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back)
                        )
                    }
                },
                actions = {
                    if (report != null) {
                        IconButton(
                            onClick = { onEdit(report.id) },
                            modifier = Modifier.testTag("detail_edit_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit report")
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("detail_delete_button")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete report")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (report == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Report not found.", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        val formattedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
            .format(Date(report.reportDateMillis))
        val normalCount = (report.results.size - report.abnormalCount).coerceAtLeast(0L)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Official Letterhead Banner with 3D Logo
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(ClinicalNavy, Color(0xFF0E416D), Color(0xFF0A5F69))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    LabBrandLogo3D(size = 60.dp, cornerRadius = 16.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.labName,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.LocalHospital,
                                                contentDescription = null,
                                                tint = DiagnosticAqua,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = profile.hospitalName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = DiagnosticAqua
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${profile.technicianName}, ${profile.qualification}  •  ${profile.phone}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            LabReportPdfGenerator.generatePdfUri(context, report, profile)
                                                .onSuccess { uri ->
                                                    LabReportPdfGenerator.openPdf(context, uri)
                                                }
                                                .onFailure { err ->
                                                    onShowMessage(err.message ?: "Failed to build PDF report")
                                                }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DiagnosticAqua,
                                            contentColor = ClinicalNavy
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_pdf_button")
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open PDF", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            LabReportPdfGenerator.generatePdfUri(context, report, profile)
                                                .onSuccess { uri ->
                                                    LabReportPdfGenerator.sharePdf(context, uri, report, profile)
                                                }
                                                .onFailure { err ->
                                                    onShowMessage(err.message ?: "Failed to share PDF report")
                                                }
                                        },
                                        border = BorderStroke(1.dp, MedicalGold),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("share_pdf_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share PDF", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 1b. Scannable Code-128B Specimen & Report Barcode
                item {
                    ScannableBarcodeCard(
                        barcodeValue = report.reportNumber,
                        patientLabel = report.patientName,
                        sampleLabel = report.sampleType
                    )
                }

                // 2. Patient Metadata Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = report.patientName,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                PaymentStatusBadge(status = report.parsedPaymentStatus())
                            }
                            Text(
                                text = "${report.patientAge}  •  ${report.patientGender}  •  $formattedDate",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 6.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            InfoRowPair("Referred By", report.referredBy.ifBlank { "Self / Walk-in" })
                            InfoRowPair("Specimen", report.sampleType)
                            if (report.patientPhone.isNotBlank()) {
                                InfoRowPair("Patient Phone", report.patientPhone)
                            }
                            if (report.panelNames.isNotEmpty()) {
                                InfoRowPair("Panels", report.panelNames.joinToString(", "))
                            }
                        }
                    }
                }

                // 3. High / Low / Normal Alert Summary Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AlertCountPill(
                            label = "HIGH",
                            count = report.highCount,
                            bg = StatusHighBg,
                            fg = StatusHighFg,
                            modifier = Modifier.weight(1f)
                        )
                        AlertCountPill(
                            label = "LOW",
                            count = report.lowCount,
                            bg = StatusLowBg,
                            fg = StatusLowFg,
                            modifier = Modifier.weight(1f)
                        )
                        AlertCountPill(
                            label = "NORMAL",
                            count = normalCount,
                            bg = StatusNormalBg,
                            fg = StatusNormalFg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 4. Complete Diagnostic Measurement Breakdown
                item {
                    Text(
                        text = "Diagnostic Measurements (${report.results.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                items(report.results) { item ->
                    ResultDetailRowCard(item = item)
                }

                // 5. Complete Billing & Amount Receipt Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Amount & Billing Receipt",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                PaymentStatusBadge(status = report.parsedPaymentStatus())
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AmountLine("Subtotal Charges", MeasurementEvaluator.formatRupees(report.subtotalAmount))
                            AmountLine("Discount", "- ${MeasurementEvaluator.formatRupees(report.discountAmount)}")
                            AmountLine(
                                label = "Net Total Amount",
                                value = MeasurementEvaluator.formatRupees(report.totalAmount),
                                bold = true
                            )
                            AmountLine("Amount Paid", MeasurementEvaluator.formatRupees(report.paidAmount))
                            AmountLine(
                                label = "Balance Due",
                                value = MeasurementEvaluator.formatRupees(report.balanceAmount),
                                bold = report.balanceAmount > 0.0
                            )

                            if (report.parsedPaymentStatus() != PaymentStatus.PAID) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { showPaymentDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settle_payment_button")
                                ) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Record Payment / Mark Paid")
                                }
                            }
                        }
                    }
                }

                // 6. Clinical Notes & Authorized Signatory Footer
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (report.clinicalNotes.isNotBlank()) {
                                Text(
                                    text = "Clinical Remarks",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = report.clinicalNotes,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            }
                            Text(
                                text = "Authorized Signatory",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Text(
                                text = "${profile.technicianName}, ${profile.qualification}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = DiagnosticTeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${profile.labName} • ${profile.hospitalName} • ${profile.phone}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && report != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Pathology Report?") },
            text = { Text("This will permanently delete report ${report.reportNumber} for ${report.patientName}.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(report.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showPaymentDialog && report != null) {
        var newPaidInput by remember {
            mutableStateOf(MeasurementEvaluator.trimNumber(report.totalAmount))
        }
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Update Payment Received") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Net Total: ${MeasurementEvaluator.formatRupees(report.totalAmount)} | Currently Paid: ${MeasurementEvaluator.formatRupees(report.paidAmount)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = newPaidInput,
                        onValueChange = { newPaidInput = it },
                        label = { Text("Total Paid Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedPaid = newPaidInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: report.paidAmount
                        showPaymentDialog = false
                        onSettlePayment(report, updatedPaid)
                    }
                ) {
                    Text("Save Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InfoRowPair(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
        )
    }
}

@Composable
private fun AlertCountPill(
    label: String,
    count: Long,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun ResultDetailRowCard(item: TestResultItem) {
    val status = item.parsedStatus()
    val valueColor = when (status) {
        MeasurementStatus.HIGH, MeasurementStatus.CRITICAL_HIGH -> StatusHighFg
        MeasurementStatus.LOW, MeasurementStatus.CRITICAL_LOW -> StatusLowFg
        MeasurementStatus.NORMAL -> StatusNormalFg
        MeasurementStatus.INFO -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (status.isAbnormal()) 1.4.dp else 1.dp,
            color = if (status.isAbnormal()) valueColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.parameterName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${item.category} • Ref: ${item.refRangeText} ${item.unit}".trim(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                MeasurementStatusBadge(status = status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.measuredValue.ifBlank { "—" },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MonoFontFamily,
                        color = valueColor,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (item.unit.isNotBlank()) {
                    Text(
                        text = item.unit,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }

            if (item.numericValue != null && item.refMin != null && item.refMax != null) {
                Spacer(modifier = Modifier.height(8.dp))
                MeasurementRangeBar(
                    value = item.numericValue,
                    refMin = item.refMin,
                    refMax = item.refMax,
                    status = status
                )
            }
        }
    }
}

@Composable
private fun AmountLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium).copy(
                fontFamily = MonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}
