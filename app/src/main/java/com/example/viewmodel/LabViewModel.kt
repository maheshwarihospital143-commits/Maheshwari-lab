package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomTestItem
import com.example.data.LabProfile
import com.example.data.LabReport
import com.example.data.LabRepository
import com.example.data.PaymentStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ReportFilter(val label: String) {
    ALL("All"),
    ABNORMAL("High / Low"),
    DUE("Due Balance")
}

data class DashboardMetrics(
    val totalReports: Int = 0,
    val todayReports: Int = 0,
    val totalBilled: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalDue: Double = 0.0,
    val abnormalReportsCount: Int = 0,
    val totalHighFlags: Long = 0L,
    val totalLowFlags: Long = 0L
)

class LabViewModel(
    private val repository: LabRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ReportFilter.ALL)
    val selectedFilter: StateFlow<ReportFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val labProfile: StateFlow<LabProfile> = repository.observeLabProfile(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing lab profile", firestoreError ?: error)
            emit(LabProfile())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = LabProfile()
        )

    val reportsState: StateFlow<UiState<List<LabReport>>> = repository.observeReports(currentUserId)
        .map<List<LabReport>, UiState<List<LabReport>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing lab reports", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load pathology reports"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val customTestsState: StateFlow<UiState<List<CustomTestItem>>> =
        repository.observeCustomTests(currentUserId)
            .map<List<CustomTestItem>, UiState<List<CustomTestItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing custom tests", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load custom tests"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val filteredReports: StateFlow<UiState<List<LabReport>>> = combine(
        reportsState,
        searchQuery,
        selectedFilter
    ) { state, query, filter ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.data.filter { report ->
                    val matchesFilter = when (filter) {
                        ReportFilter.ALL -> true
                        ReportFilter.ABNORMAL -> report.abnormalCount > 0L
                        ReportFilter.DUE -> report.parsedPaymentStatus() != PaymentStatus.PAID
                    }
                    val matchesQuery = q.isEmpty() ||
                        report.patientName.lowercase().contains(q) ||
                        report.reportNumber.lowercase().contains(q) ||
                        report.patientPhone.lowercase().contains(q) ||
                        report.referredBy.lowercase().contains(q) ||
                        report.panelNames.any { it.lowercase().contains(q) }
                    matchesFilter && matchesQuery
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val dashboardMetrics: StateFlow<DashboardMetrics> = reportsState
        .map { state ->
            val reports = (state as? UiState.Success)?.data.orEmpty()
            val startOfToday = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            DashboardMetrics(
                totalReports = reports.size,
                todayReports = reports.count { it.reportDateMillis >= startOfToday },
                totalBilled = reports.sumOf { it.totalAmount },
                totalCollected = reports.sumOf { it.paidAmount },
                totalDue = reports.sumOf { it.balanceAmount },
                abnormalReportsCount = reports.count { it.abnormalCount > 0L },
                totalHighFlags = reports.sumOf { it.highCount },
                totalLowFlags = reports.sumOf { it.lowCount }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DashboardMetrics()
        )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: ReportFilter) {
        _selectedFilter.value = filter
    }

    fun generateNextReportNumber(): String {
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val currentReports = (reportsState.value as? UiState.Success)?.data.orEmpty()
        val seq = currentReports.size + 1
        return "MPL-$dateStamp-${seq.toString().padStart(3, '0')}"
    }

    fun getReportById(reportId: String): LabReport? {
        return (reportsState.value as? UiState.Success)?.data?.firstOrNull { it.id == reportId }
    }

    fun saveReport(report: LabReport, isEdit: Boolean, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveReport(report, isEdit)
            _isSaving.value = false
            result.onSuccess { savedId ->
                _events.tryEmit(if (isEdit) "Report updated successfully" else "Complete lab report saved")
                onSaved(savedId)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save report")
            }
        }
    }

    fun settlePayment(report: LabReport, newPaidAmount: Double) {
        viewModelScope.launch {
            val result = repository.updateReportPayment(
                reportId = report.id,
                paidAmount = newPaidAmount,
                totalAmount = report.totalAmount
            )
            result.onSuccess {
                _events.tryEmit("Payment status updated")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update payment")
            }
        }
    }

    fun deleteReport(reportId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteReport(reportId)
            result.onSuccess {
                _events.tryEmit("Report deleted")
                onDeleted()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not delete report")
            }
        }
    }

    fun saveLabProfile(profile: LabProfile) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveLabProfile(profile)
            _isSaving.value = false
            result.onSuccess {
                _events.tryEmit("Lab details updated")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save lab details")
            }
        }
    }

    fun saveCustomTest(item: CustomTestItem, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveCustomTest(item)
            _isSaving.value = false
            result.onSuccess {
                _events.tryEmit("Test saved to rate card")
                onSaved()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save test")
            }
        }
    }

    fun deleteCustomTest(testId: String) {
        viewModelScope.launch {
            val result = repository.deleteCustomTest(testId)
            result.onSuccess {
                _events.tryEmit("Custom test removed")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to delete test")
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "LabViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
