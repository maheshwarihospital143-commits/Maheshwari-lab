package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class LabRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    fun observeLabProfile(userId: String): Flow<LabProfile> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/lab_profile/default"
        val docRef = db.collection("users").document(userId)
            .collection("lab_profile").document("default")
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            LabProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: LabProfile()
                    } else {
                        LabProfile()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveLabProfile(profile: LabProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lab_profile/default"
        return try {
            val uid = requireUserId()
            val labName = profile.labName.trim().take(120)
            val hospitalName = profile.hospitalName.trim().take(120)
            val techName = profile.technicianName.trim().take(100)
            val qualification = profile.qualification.trim().take(60)
            val phone = profile.phone.trim().take(30)
            require(labName.isNotEmpty() && hospitalName.isNotEmpty() && techName.isNotEmpty() && qualification.isNotEmpty() && phone.isNotEmpty()) {
                "Lab name, nursing home, technician, qualification, and phone are required."
            }

            val docRef = db.collection("users").document(uid)
                .collection("lab_profile").document("default")
            docPath = docRef.path
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "labName" to labName,
                    "hospitalName" to hospitalName,
                    "technicianName" to techName,
                    "qualification" to qualification,
                    "phone" to phone,
                    "address" to profile.address.trim().take(240),
                    "regNumber" to profile.regNumber.trim().take(60),
                    "footerNote" to profile.footerNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.update(updates as Map<String, Any>).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "labName" to labName,
                    "hospitalName" to hospitalName,
                    "technicianName" to techName,
                    "qualification" to qualification,
                    "phone" to phone,
                    "address" to profile.address.trim().take(240),
                    "regNumber" to profile.regNumber.trim().take(60),
                    "footerNote" to profile.footerNote.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.set(payload as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeReports(userId: String): Flow<List<LabReport>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/reports"
        emitAll(
            db.collection("users").document(userId)
                .collection("reports")
                .orderBy("reportDateMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { doc -> parseReportDocument(doc) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun parseReportDocument(doc: DocumentSnapshot): LabReport {
        val data = doc.data.orEmpty()
        val rawResults = (data["results"] as? List<*>)
            ?.mapNotNull { entry -> (entry as? Map<*, *>)?.let { TestResultItem.fromMap(it) } }
            ?: emptyList()
        val rawPanels = (data["panelNames"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?: emptyList()
        return LabReport(
            id = doc.id,
            reportNumber = (data["reportNumber"] as? String).orEmpty(),
            patientName = (data["patientName"] as? String).orEmpty(),
            patientAge = (data["patientAge"] as? String).orEmpty(),
            patientGender = (data["patientGender"] as? String) ?: "Male",
            patientPhone = (data["patientPhone"] as? String).orEmpty(),
            referredBy = (data["referredBy"] as? String).orEmpty(),
            sampleType = (data["sampleType"] as? String) ?: "Blood (EDTA & Serum)",
            panelNames = rawPanels,
            results = rawResults,
            abnormalCount = (data["abnormalCount"] as? Number)?.toLong() ?: 0L,
            highCount = (data["highCount"] as? Number)?.toLong() ?: 0L,
            lowCount = (data["lowCount"] as? Number)?.toLong() ?: 0L,
            subtotalAmount = (data["subtotalAmount"] as? Number)?.toDouble() ?: 0.0,
            discountAmount = (data["discountAmount"] as? Number)?.toDouble() ?: 0.0,
            totalAmount = (data["totalAmount"] as? Number)?.toDouble() ?: 0.0,
            paidAmount = (data["paidAmount"] as? Number)?.toDouble() ?: 0.0,
            balanceAmount = (data["balanceAmount"] as? Number)?.toDouble() ?: 0.0,
            paymentStatus = (data["paymentStatus"] as? String) ?: PaymentStatus.DUE.code,
            clinicalNotes = (data["clinicalNotes"] as? String).orEmpty(),
            reportDateMillis = (data["reportDateMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    suspend fun saveReport(report: LabReport, isEdit: Boolean): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports"
        return try {
            val uid = requireUserId()
            val patientName = report.patientName.trim().take(100)
            val patientAge = report.patientAge.trim().take(30)
            val reportNumber = report.reportNumber.trim().take(40)
            val sampleType = report.sampleType.trim().ifEmpty { "Blood (EDTA & Serum)" }.take(60)
            val gender = if (report.patientGender in listOf("Male", "Female", "Other")) {
                report.patientGender
            } else {
                "Male"
            }

            require(patientName.isNotEmpty()) { "Patient name is required." }
            require(patientAge.isNotEmpty()) { "Patient age is required." }
            require(reportNumber.isNotEmpty()) { "Report number is required." }
            require(report.results.isNotEmpty() && report.results.size <= 80) {
                "Add between 1 and 80 test parameters."
            }

            val highCount = report.results.count { it.parsedStatus().isHighFlag() }.toLong()
            val lowCount = report.results.count { it.parsedStatus().isLowFlag() }.toLong()
            val abnormalCount = (highCount + lowCount).coerceIn(0L, 80L)

            val subtotal = report.subtotalAmount.coerceIn(0.0, 1_000_000.0)
            val discount = report.discountAmount.coerceIn(0.0, subtotal)
            val total = max(0.0, subtotal - discount).coerceIn(0.0, 1_000_000.0)
            val paid = report.paidAmount.coerceIn(0.0, 1_000_000.0)
            val balance = max(0.0, total - paid).coerceIn(0.0, 1_000_000.0)
            val paymentStatus = PaymentStatus.compute(total, paid).code

            val collectionRef = db.collection("users").document(uid).collection("reports")
            val docRef = if (isEdit && report.id.isNotBlank()) {
                collectionRef.document(report.id)
            } else {
                collectionRef.document()
            }
            docPath = docRef.path

            val baseFields = mutableMapOf<String, Any?>(
                "reportNumber" to reportNumber,
                "patientName" to patientName,
                "patientAge" to patientAge,
                "patientGender" to gender,
                "patientPhone" to report.patientPhone.trim().take(30),
                "referredBy" to report.referredBy.trim().take(100),
                "sampleType" to sampleType,
                "panelNames" to report.panelNames.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(20),
                "results" to report.results.take(80).map { it.toFirestoreMap() },
                "abnormalCount" to abnormalCount,
                "highCount" to highCount,
                "lowCount" to lowCount,
                "subtotalAmount" to subtotal,
                "discountAmount" to discount,
                "totalAmount" to total,
                "paidAmount" to paid,
                "balanceAmount" to balance,
                "paymentStatus" to paymentStatus,
                "clinicalNotes" to report.clinicalNotes.trim().take(600),
                "reportDateMillis" to report.reportDateMillis.coerceAtLeast(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isEdit && report.id.isNotBlank()) {
                @Suppress("UNCHECKED_CAST")
                docRef.update(baseFields.filterValues { it != null } as Map<String, Any>).await()
            } else {
                baseFields["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                docRef.set(baseFields.filterValues { it != null } as Map<String, Any>).await()
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReportPayment(
        reportId: String,
        paidAmount: Double,
        totalAmount: Double
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank()) { "Report ID is required." }
            val safeTotal = totalAmount.coerceIn(0.0, 1_000_000.0)
            val safePaid = paidAmount.coerceIn(0.0, 1_000_000.0)
            val balance = max(0.0, safeTotal - safePaid)
            val status = PaymentStatus.compute(safeTotal, safePaid).code

            val docRef = db.collection("users").document(uid)
                .collection("reports").document(reportId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "paidAmount" to safePaid,
                    "balanceAmount" to balance,
                    "paymentStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reports/$reportId"
        return try {
            val uid = requireUserId()
            require(reportId.isNotBlank()) { "Report ID is required." }
            val docRef = db.collection("users").document(uid)
                .collection("reports").document(reportId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeCustomTests(userId: String): Flow<List<CustomTestItem>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/custom_tests"
        emitAll(
            db.collection("users").document(userId)
                .collection("custom_tests")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomTestItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCustomTest(item: CustomTestItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_tests"
        return try {
            val uid = requireUserId()
            val name = item.name.trim().take(100)
            val category = item.category.trim().ifEmpty { "Biochemistry" }.take(60)
            val unit = item.unit.trim().take(30)
            val price = item.price.coerceIn(0.0, 100_000.0)
            val rangeText = item.refRangeText.trim().ifEmpty {
                MeasurementEvaluator.formatRange(item.maleMin, item.maleMax, "")
            }.take(60)

            require(name.isNotEmpty()) { "Test name is required." }

            val colRef = db.collection("users").document(uid).collection("custom_tests")
            val isEdit = item.id.isNotBlank()
            val docRef = if (isEdit) colRef.document(item.id) else colRef.document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "name" to name,
                "category" to category,
                "unit" to unit,
                "maleMin" to item.maleMin,
                "maleMax" to item.maleMax,
                "femaleMin" to item.femaleMin,
                "femaleMax" to item.femaleMax,
                "refRangeText" to rangeText,
                "price" to price,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit) {
                @Suppress("UNCHECKED_CAST")
                docRef.update(payload.filterValues { it != null } as Map<String, Any>).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                docRef.set(payload.filterValues { it != null } as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomTest(testId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_tests/$testId"
        return try {
            val uid = requireUserId()
            require(testId.isNotBlank()) { "Test ID is required." }
            val docRef = db.collection("users").document(uid)
                .collection("custom_tests").document(testId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
