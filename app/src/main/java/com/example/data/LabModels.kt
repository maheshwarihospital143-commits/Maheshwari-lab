package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.abs

enum class MeasurementStatus(val code: String, val label: String) {
    NORMAL("NORMAL", "NORMAL"),
    LOW("LOW", "LOW"),
    HIGH("HIGH", "HIGH"),
    CRITICAL_LOW("CRITICAL_LOW", "CRIT LOW"),
    CRITICAL_HIGH("CRITICAL_HIGH", "CRIT HIGH"),
    INFO("INFO", "RECORDED");

    fun isAbnormal(): Boolean =
        this == LOW || this == HIGH || this == CRITICAL_LOW || this == CRITICAL_HIGH

    fun isHighFlag(): Boolean = this == HIGH || this == CRITICAL_HIGH

    fun isLowFlag(): Boolean = this == LOW || this == CRITICAL_LOW

    companion object {
        fun fromRaw(raw: String?): MeasurementStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: INFO
    }
}

enum class PaymentStatus(val code: String, val label: String) {
    PAID("PAID", "PAID"),
    PARTIAL("PARTIAL", "PARTIAL"),
    DUE("DUE", "DUE");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: DUE

        fun compute(total: Double, paid: Double): PaymentStatus = when {
            total <= 0.0 -> PAID
            paid >= total - 0.01 -> PAID
            paid > 0.01 -> PARTIAL
            else -> DUE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class LabProfile(
    @DocumentId val id: String = "default",
    val labName: String = DEFAULT_LAB_NAME,
    val hospitalName: String = DEFAULT_HOSPITAL_NAME,
    val technicianName: String = DEFAULT_TECHNICIAN_NAME,
    val qualification: String = DEFAULT_QUALIFICATION,
    val phone: String = DEFAULT_PHONE,
    val address: String = DEFAULT_ADDRESS,
    val regNumber: String = DEFAULT_REG_NUMBER,
    val footerNote: String = DEFAULT_FOOTER_NOTE,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_LAB_NAME = "Maheshwari Pathology Lab"
        const val DEFAULT_HOSPITAL_NAME = "Maheshwari Nursing Home"
        const val DEFAULT_TECHNICIAN_NAME = "Rohit Kumar"
        const val DEFAULT_QUALIFICATION = "DMLT"
        const val DEFAULT_PHONE = "+91 6398340539"
        const val DEFAULT_ADDRESS = "Maheshwari Nursing Home Campus"
        const val DEFAULT_REG_NUMBER = "MPL-DMLT-01"
        const val DEFAULT_FOOTER_NOTE =
            "Computerized pathology report verified by Rohit Kumar (DMLT). Please correlate clinically with physician advice."
    }
}

@Keep
@IgnoreExtraProperties
data class TestResultItem(
    val parameterName: String = "",
    val category: String = "",
    val measuredValue: String = "",
    val numericValue: Double? = null,
    val unit: String = "",
    val refMin: Double? = null,
    val refMax: Double? = null,
    val refRangeText: String = "",
    val status: String = MeasurementStatus.INFO.code
) {
    fun parsedStatus(): MeasurementStatus = MeasurementStatus.fromRaw(status)

    fun toFirestoreMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "parameterName" to parameterName.trim().take(100),
            "category" to category.trim().take(60),
            "measuredValue" to measuredValue.trim().take(60),
            "numericValue" to numericValue,
            "unit" to unit.trim().take(30),
            "refMin" to refMin,
            "refMax" to refMax,
            "refRangeText" to refRangeText.trim().take(60),
            "status" to parsedStatus().code
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    companion object {
        fun fromMap(map: Map<*, *>): TestResultItem {
            return TestResultItem(
                parameterName = (map["parameterName"] as? String).orEmpty(),
                category = (map["category"] as? String).orEmpty(),
                measuredValue = (map["measuredValue"] as? String).orEmpty(),
                numericValue = (map["numericValue"] as? Number)?.toDouble(),
                unit = (map["unit"] as? String).orEmpty(),
                refMin = (map["refMin"] as? Number)?.toDouble(),
                refMax = (map["refMax"] as? Number)?.toDouble(),
                refRangeText = (map["refRangeText"] as? String).orEmpty(),
                status = (map["status"] as? String) ?: MeasurementStatus.INFO.code
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class LabReport(
    @DocumentId val id: String = "",
    val reportNumber: String = "",
    val patientName: String = "",
    val patientAge: String = "",
    val patientGender: String = "Male",
    val patientPhone: String = "",
    val referredBy: String = "",
    val sampleType: String = "Blood (EDTA & Serum)",
    val panelNames: List<String> = emptyList(),
    val results: List<TestResultItem> = emptyList(),
    val abnormalCount: Long = 0L,
    val highCount: Long = 0L,
    val lowCount: Long = 0L,
    val subtotalAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val balanceAmount: Double = 0.0,
    val paymentStatus: String = PaymentStatus.DUE.code,
    val clinicalNotes: String = "",
    val reportDateMillis: Long = System.currentTimeMillis(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun parsedPaymentStatus(): PaymentStatus = PaymentStatus.fromRaw(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class CustomTestItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Biochemistry",
    val unit: String = "",
    val maleMin: Double? = null,
    val maleMax: Double? = null,
    val femaleMin: Double? = null,
    val femaleMax: Double? = null,
    val refRangeText: String = "",
    val price: Double = 0.0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

object MeasurementEvaluator {

    fun evaluate(
        measuredText: String,
        refMin: Double?,
        refMax: Double?
    ): Pair<Double?, MeasurementStatus> {
        val cleaned = measuredText.trim()
        if (cleaned.isEmpty()) return null to MeasurementStatus.INFO

        val numeric = cleaned.replace(",", "").toDoubleOrNull()
        if (numeric != null && (refMin != null || refMax != null)) {
            val min = refMin
            val max = refMax
            val span = if (min != null && max != null && max > min) max - min else abs(max ?: min ?: 1.0)
            val criticalMargin = (span * 0.45).coerceAtLeast(0.01)

            val status = when {
                min != null && numeric < min -> {
                    if (numeric < min - criticalMargin) MeasurementStatus.CRITICAL_LOW
                    else MeasurementStatus.LOW
                }
                max != null && numeric > max -> {
                    if (numeric > max + criticalMargin) MeasurementStatus.CRITICAL_HIGH
                    else MeasurementStatus.HIGH
                }
                else -> MeasurementStatus.NORMAL
            }
            return numeric to status
        }

        val lower = cleaned.lowercase()
        val status = when {
            lower.contains("non-reactive") || lower.contains("non reactive") ||
                lower.contains("negative") || lower == "nil" || lower == "absent" ||
                lower == "normal" || lower == "clear" || lower == "pale yellow" -> MeasurementStatus.NORMAL
            lower.contains("reactive") || lower.contains("positive") ||
                lower.contains("present") || lower.contains("trace") ||
                lower.contains("+++") || lower.contains("++") -> MeasurementStatus.HIGH
            else -> MeasurementStatus.INFO
        }
        return numeric to status
    }

    fun gaugePosition(value: Double?, refMin: Double?, refMax: Double?): Float? {
        if (value == null || refMin == null || refMax == null || refMax <= refMin) return null
        val span = refMax - refMin
        val visualMin = refMin - span * 0.65
        val visualMax = refMax + span * 0.65
        val ratio = ((value - visualMin) / (visualMax - visualMin)).toFloat()
        return ratio.coerceIn(0.03f, 0.97f)
    }

    fun formatRange(min: Double?, max: Double?, fallback: String): String {
        if (min != null && max != null) {
            return "${trimNumber(min)} - ${trimNumber(max)}"
        }
        if (min != null) return "> ${trimNumber(min)}"
        if (max != null) return "< ${trimNumber(max)}"
        return fallback.ifBlank { "As per clinical chart" }
    }

    fun trimNumber(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }

    fun formatRupees(amount: Double): String {
        val rounded = if (amount % 1.0 == 0.0) amount.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", amount)
        return "₹$rounded"
    }
}
