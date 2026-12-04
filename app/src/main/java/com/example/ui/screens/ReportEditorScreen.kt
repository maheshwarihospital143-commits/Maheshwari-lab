package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.barcode.ScannableBarcodeCard
import com.example.data.CustomTestItem
import com.example.data.LabReport
import com.example.data.MeasurementEvaluator
import com.example.data.MeasurementStatus
import com.example.data.PathologyCatalog
import com.example.data.PaymentStatus
import com.example.data.TestResultItem
import com.example.ui.components.MeasurementRangeBar
import com.example.ui.components.MeasurementStatusBadge
import com.example.ui.components.PaymentStatusBadge
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusHighBg
import com.example.ui.theme.StatusHighFg
import com.example.ui.theme.StatusLowBg
import com.example.ui.theme.StatusLowFg
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportEditorScreen(
    existingReport: LabReport?,
    preselectedPanelId: String?,
    defaultReportNumber: String,
    customTests: List<CustomTestItem>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (report: LabReport, isEdit: Boolean) -> Unit
) {
    val isEdit = existingReport != null

    var reportNumber by remember {
        mutableStateOf(existingReport?.reportNumber?.ifBlank { defaultReportNumber } ?: defaultReportNumber)
    }
    var patientName by remember { mutableStateOf(existingReport?.patientName.orEmpty()) }
    var patientAge by remember { mutableStateOf(existingReport?.patientAge.orEmpty()) }
    var patientGender by remember { mutableStateOf(existingReport?.patientGender ?: "Male") }
    var patientPhone by remember { mutableStateOf(existingReport?.patientPhone.orEmpty()) }
    var referredBy by remember { mutableStateOf(existingReport?.referredBy.orEmpty()) }
    var sampleType by remember { mutableStateOf(existingReport?.sampleType ?: "Blood (EDTA & Serum)") }
    var clinicalNotes by remember { mutableStateOf(existingReport?.clinicalNotes.orEmpty()) }

    val selectedPanelIds = remember {
        mutableStateListOf<String>().apply {
            if (existingReport != null) {
                PathologyCatalog.standardPanels
                    .filter { it.name in existingReport.panelNames }
                    .forEach { add(it.id) }
            } else if (preselectedPanelId != null) {
                add(preselectedPanelId)
            }
        }
    }

    val resultRows = remember {
        mutableStateListOf<TestResultItem>().apply {
            if (existingReport != null) {
                addAll(existingReport.results)
            } else if (preselectedPanelId != null) {
                val panel = PathologyCatalog.standardPanels.firstOrNull { it.id == preselectedPanelId }
                if (panel != null) {
                    sampleType = panel.sampleType
                    panel.parameters.forEach { param ->
                        add(
                            TestResultItem(
                                parameterName = param.name,
                                category = panel.name,
                                measuredValue = "",
                                numericValue = null,
                                unit = param.unit,
                                refMin = param.refMinFor(patientGender),
                                refMax = param.refMaxFor(patientGender),
                                refRangeText = param.rangeTextFor(patientGender),
                                status = MeasurementStatus.INFO.code
                            )
                        )
                    }
                }
            }
        }
    }

    val initialSubtotal = remember {
        existingReport?.subtotalAmount
            ?: PathologyCatalog.standardPanels
                .filter { it.id in selectedPanelIds }
                .sumOf { it.panelPrice }
    }
    var subtotalText by remember {
        mutableStateOf(if (initialSubtotal > 0.0) MeasurementEvaluator.trimNumber(initialSubtotal) else "")
    }
    var discountText by remember {
        mutableStateOf(
            if ((existingReport?.discountAmount ?: 0.0) > 0.0) {
                MeasurementEvaluator.trimNumber(existingReport!!.discountAmount)
            } else ""
        )
    }
    var paidText by remember {
        mutableStateOf(
            if ((existingReport?.paidAmount ?: 0.0) > 0.0) {
                MeasurementEvaluator.trimNumber(existingReport!!.paidAmount)
            } else ""
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showCustomParamDialog by remember { mutableStateOf(false) }

    val subtotal = subtotalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discount = (discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0).coerceAtMost(subtotal)
    val netTotal = max(0.0, subtotal - discount)
    val paid = paidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val balanceDue = max(0.0, netTotal - paid)
    val paymentStatus = PaymentStatus.compute(netTotal, paid)

    val highCount = resultRows.count { it.parsedStatus().isHighFlag() }
    val lowCount = resultRows.count { it.parsedStatus().isLowFlag() }

    fun recalculateReferenceRangesForGender(newGender: String) {
        patientGender = newGender
        for (i in resultRows.indices) {
            val row = resultRows[i]
            val template = PathologyCatalog.standardPanels
                .flatMap { it.parameters }
                .firstOrNull { it.name == row.parameterName }
            if (template != null) {
                val rMin = template.refMinFor(newGender)
                val rMax = template.refMaxFor(newGender)
                val (num, st) = MeasurementEvaluator.evaluate(row.measuredValue, rMin, rMax)
                resultRows[i] = row.copy(
                    numericValue = num,
                    refMin = rMin,
                    refMax = rMax,
                    refRangeText = template.rangeTextFor(newGender),
                    status = st.code
                )
            }
        }
    }

    fun togglePanel(panelId: String) {
        val panel = PathologyCatalog.standardPanels.firstOrNull { it.id == panelId } ?: return
        if (panelId in selectedPanelIds) {
            selectedPanelIds.remove(panelId)
            resultRows.removeAll { it.category == panel.name }
            val updatedSubtotal = max(0.0, (subtotalText.toDoubleOrNull() ?: 0.0) - panel.panelPrice)
            subtotalText = if (updatedSubtotal > 0.0) MeasurementEvaluator.trimNumber(updatedSubtotal) else ""
        } else {
            if (resultRows.size + panel.parameters.size > 80) {
                validationError = "Maximum 80 test parameters allowed per report."
                return
            }
            selectedPanelIds.add(panelId)
            if (resultRows.isEmpty()) {
                sampleType = panel.sampleType
            }
            panel.parameters.forEach { param ->
                resultRows.add(
                    TestResultItem(
                        parameterName = param.name,
                        category = panel.name,
                        measuredValue = "",
                        numericValue = null,
                        unit = param.unit,
                        refMin = param.refMinFor(patientGender),
                        refMax = param.refMaxFor(patientGender),
                        refRangeText = param.rangeTextFor(patientGender),
                        status = MeasurementStatus.INFO.code
                    )
                )
            }
            val updatedSubtotal = (subtotalText.toDoubleOrNull() ?: 0.0) + panel.panelPrice
            subtotalText = MeasurementEvaluator.trimNumber(updatedSubtotal)
        }
    }

    fun addSavedCustomTest(test: CustomTestItem) {
        if (resultRows.size >= 80) {
            validationError = "Maximum 80 test parameters allowed per report."
            return
        }
        val rMin = if (patientGender.equals("Female", true)) (test.femaleMin ?: test.maleMin) else test.maleMin
        val rMax = if (patientGender.equals("Female", true)) (test.femaleMax ?: test.maleMax) else test.maleMax
        resultRows.add(
            TestResultItem(
                parameterName = test.name,
                category = test.category,
                measuredValue = "",
                numericValue = null,
                unit = test.unit,
                refMin = rMin,
                refMax = rMax,
                refRangeText = MeasurementEvaluator.formatRange(rMin, rMax, test.refRangeText),
                status = MeasurementStatus.INFO.code
            )
        )
        val updatedSubtotal = (subtotalText.toDoubleOrNull() ?: 0.0) + test.price
        subtotalText = MeasurementEvaluator.trimNumber(updatedSubtotal)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "Edit Pathology Report" else "New Complete Lab Report",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (validationError != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = validationError!!,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // SECTION 1: Patient & Sample Information
                item {
                    EditorSectionCard(
                        title = "Patient & Specimen Details",
                        icon = Icons.Rounded.Person
                    ) {
                        OutlinedTextField(
                            value = patientName,
                            onValueChange = { patientName = it; validationError = null },
                            label = { Text("Patient Full Name *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("patient_name_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = patientAge,
                                onValueChange = { patientAge = it; validationError = null },
                                label = { Text("Age (e.g. 32 Yrs) *") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("patient_age_input")
                            )
                            OutlinedTextField(
                                value = reportNumber,
                                onValueChange = { reportNumber = it },
                                label = { Text("Report / Barcode ID") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("report_number_input")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Gender (adjusts Male / Female reference ranges)",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Male", "Female", "Other").forEach { genderOption ->
                                FilterChip(
                                    selected = patientGender == genderOption,
                                    onClick = { recalculateReferenceRangesForGender(genderOption) },
                                    label = { Text(genderOption) },
                                    leadingIcon = if (patientGender == genderOption) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    modifier = Modifier.testTag("gender_chip_${genderOption.lowercase()}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = patientPhone,
                                onValueChange = { patientPhone = it },
                                label = { Text("Patient Phone") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = referredBy,
                                onValueChange = { referredBy = it },
                                label = { Text("Referred By Doctor") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = sampleType,
                            onValueChange = { sampleType = it },
                            label = { Text("Sample / Specimen Type") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ScannableBarcodeCard(
                            barcodeValue = reportNumber.ifBlank { defaultReportNumber },
                            patientLabel = patientName.ifBlank { "New Patient" },
                            sampleLabel = sampleType,
                            barHeight = 42.dp
                        )
                    }
                }

                // SECTION 2: Select Pathology Panels & Custom Tests
                item {
                    EditorSectionCard(
                        title = "Select Pathology Panels & Tests",
                        icon = Icons.Rounded.Science
                    ) {
                        Text(
                            text = "Tap panels to auto-load parameters, reference ranges, and ₹ charges:",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PathologyCatalog.standardPanels.forEach { panel ->
                                val selected = panel.id in selectedPanelIds
                                FilterChip(
                                    selected = selected,
                                    onClick = { togglePanel(panel.id) },
                                    label = {
                                        Text("${panel.shortCode} • ${MeasurementEvaluator.formatRupees(panel.panelPrice)}")
                                    },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    modifier = Modifier.testTag("panel_chip_${panel.id}")
                                )
                            }
                        }

                        if (customTests.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Your Saved Custom Tests (tap to add):",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                customTests.forEach { custom ->
                                    OutlinedButton(
                                        onClick = { addSavedCustomTest(custom) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${custom.name} (${MeasurementEvaluator.formatRupees(custom.price)})")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showCustomParamDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_custom_parameter_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Ad-hoc Test Parameter")
                        }
                    }
                }

                // SECTION 3: Live High / Low Measurement Entry
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Test Measurements (${resultRows.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (highCount > 0) {
                                Surface(color = StatusHighBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "↑ $highCount High",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = StatusHighFg,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (lowCount > 0) {
                                Surface(color = StatusLowBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "↓ $lowCount Low",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = StatusLowFg,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (resultRows.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Select one or more pathology panels above (like CBC, Sugar, LFT, KFT) or add a custom parameter to enter patient results.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(resultRows) { index, row ->
                        ParameterMeasurementInputCard(
                            item = row,
                            index = index,
                            onValueChange = { newVal ->
                                val (num, status) = MeasurementEvaluator.evaluate(
                                    measuredText = newVal,
                                    refMin = row.refMin,
                                    refMax = row.refMax
                                )
                                resultRows[index] = row.copy(
                                    measuredValue = newVal,
                                    numericValue = num,
                                    status = status.code
                                )
                            },
                            onRemove = {
                                resultRows.removeAt(index)
                            }
                        )
                    }
                }

                // SECTION 4: Billing & Amount Summary
                item {
                    EditorSectionCard(
                        title = "Billing & Amount Details (INR ₹)",
                        icon = Icons.Rounded.CurrencyRupee
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = subtotalText,
                                onValueChange = { subtotalText = it },
                                label = { Text("Gross Amount (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("subtotal_amount_input")
                            )
                            OutlinedTextField(
                                value = discountText,
                                onValueChange = { discountText = it },
                                label = { Text("Discount (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discount_amount_input")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = paidText,
                                onValueChange = { paidText = it },
                                label = { Text("Amount Paid (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("paid_amount_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    paidText = MeasurementEvaluator.trimNumber(netTotal)
                                },
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("mark_full_paid_button")
                            ) {
                                Text("Full Paid")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Net Payable Total",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Text(
                                    text = MeasurementEvaluator.formatRupees(netTotal),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                PaymentStatusBadge(status = paymentStatus)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Balance Due: ${MeasurementEvaluator.formatRupees(balanceDue)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }

                // SECTION 5: Clinical Remarks & Save Button
                item {
                    OutlinedTextField(
                        value = clinicalNotes,
                        onValueChange = { clinicalNotes = it },
                        label = { Text("Technician / Clinical Remarks (Optional)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clinical_notes_input")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (patientName.trim().isEmpty()) {
                                validationError = "Please enter the patient's full name."
                                return@Button
                            }
                            if (patientAge.trim().isEmpty()) {
                                validationError = "Please enter the patient's age."
                                return@Button
                            }
                            if (resultRows.isEmpty()) {
                                validationError = "Please select at least one test panel or add a test parameter."
                                return@Button
                            }
                            val panelNamesList = selectedPanelIds.mapNotNull { id ->
                                PathologyCatalog.standardPanels.firstOrNull { it.id == id }?.name
                            }.ifEmpty {
                                resultRows.map { it.category }.distinct().filter { it.isNotBlank() }
                            }
                            val report = LabReport(
                                id = existingReport?.id.orEmpty(),
                                reportNumber = reportNumber.ifBlank { defaultReportNumber },
                                patientName = patientName.trim(),
                                patientAge = patientAge.trim(),
                                patientGender = patientGender,
                                patientPhone = patientPhone.trim(),
                                referredBy = referredBy.trim(),
                                sampleType = sampleType.trim().ifBlank { "Blood (EDTA & Serum)" },
                                panelNames = panelNamesList,
                                results = resultRows.toList(),
                                abnormalCount = (highCount + lowCount).toLong(),
                                highCount = highCount.toLong(),
                                lowCount = lowCount.toLong(),
                                subtotalAmount = subtotal,
                                discountAmount = discount,
                                totalAmount = netTotal,
                                paidAmount = paid,
                                balanceAmount = balanceDue,
                                paymentStatus = paymentStatus.code,
                                clinicalNotes = clinicalNotes.trim(),
                                reportDateMillis = existingReport?.reportDateMillis ?: System.currentTimeMillis(),
                                createdAt = existingReport?.createdAt
                            )
                            onSave(report, isEdit)
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_complete_report_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Saving Report...")
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isEdit) "Update Complete Report" else "Save Complete Report",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomParamDialog) {
        AddAdhocParameterDialog(
            onDismiss = { showCustomParamDialog = false },
            onAdd = { item, charge ->
                resultRows.add(item)
                if (charge > 0.0) {
                    val updated = (subtotalText.toDoubleOrNull() ?: 0.0) + charge
                    subtotalText = MeasurementEvaluator.trimNumber(updated)
                }
                showCustomParamDialog = false
            }
        )
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ParameterMeasurementInputCard(
    item: TestResultItem,
    index: Int,
    onValueChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val status = item.parsedStatus()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (status.isAbnormal()) 1.5.dp else 1.dp,
            color = when {
                status.isHighFlag() -> StatusHighFg.copy(alpha = 0.5f)
                status.isLowFlag() -> StatusLowFg.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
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
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_param_$index")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove ${item.parameterName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = item.measuredValue,
                    onValueChange = onValueChange,
                    label = {
                        Text(if (item.unit.isNotBlank()) "Value (${item.unit})" else "Measured Result")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (item.refMin != null || item.refMax != null) {
                            KeyboardType.Decimal
                        } else {
                            KeyboardType.Text
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("param_value_input_$index")
                )
                MeasurementStatusBadge(status = status)
            }

            if (item.numericValue != null && item.refMin != null && item.refMax != null) {
                Spacer(modifier = Modifier.height(10.dp))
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
private fun AddAdhocParameterDialog(
    onDismiss: () -> Unit,
    onAdd: (TestResultItem, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Biochemistry") }
    var unit by remember { mutableStateOf("") }
    var minText by remember { mutableStateOf("") }
    var maxText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Parameter") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Test Name *") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit (mg/dL)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Charge (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it },
                        label = { Text("Ref Low Min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxText,
                        onValueChange = { maxText = it },
                        label = { Text("Ref High Max") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Department / Category") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        val rMin = minText.toDoubleOrNull()
                        val rMax = maxText.toDoubleOrNull()
                        val price = priceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onAdd(
                            TestResultItem(
                                parameterName = trimmed,
                                category = category.trim().ifBlank { "Custom Pathology" },
                                measuredValue = "",
                                numericValue = null,
                                unit = unit.trim(),
                                refMin = rMin,
                                refMax = rMax,
                                refRangeText = MeasurementEvaluator.formatRange(rMin, rMax, "Reference chart"),
                                status = MeasurementStatus.INFO.code
                            ),
                            price
                        )
                    }
                }
            ) {
                Text("Add Test")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
