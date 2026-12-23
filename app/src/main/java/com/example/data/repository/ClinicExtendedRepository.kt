package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.firestore.isTransientNetworkError
import com.example.data.local.AttachmentCacheEntity
import com.example.data.local.ClinicLocalDao
import com.example.data.local.DiagnosisCacheEntity
import com.example.data.local.ExpenseCacheEntity
import com.example.data.local.InventoryCacheEntity
import com.example.data.local.MaterialDeductionEntity
import com.example.data.local.PatientAuditLogCacheEntity
import com.example.data.local.PatientCacheEntity
import com.example.data.local.PlanItemsJsonCodec
import com.example.data.local.TreatmentPlanCacheEntity
import com.example.data.model.AttachmentCategory
import com.example.data.model.ClinicExpense
import com.example.data.model.DiagnosisRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.InventoryItem
import com.example.data.model.MedicalAttachment
import com.example.data.model.Patient
import com.example.data.model.PatientAuditLog
import com.example.data.model.PaymentMethod
import com.example.data.model.PlanItemStatus
import com.example.data.model.TreatmentPlan
import com.example.data.model.TreatmentPlanItem
import com.example.util.ClinicDateUtils
import com.example.util.CsvImportRow
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class ConsumedMaterialRequest(
    val item: InventoryItem,
    val quantity: Long
)

class ClinicExtendedRepository(
    private val db: FirebaseFirestore,
    private val localDao: ClinicLocalDao,
    private val syncExecutor: ClinicSyncExecutor,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required")

    private fun genId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private suspend fun writeFallback(
        clinicId: String,
        collection: String,
        docId: String,
        operation: String,
        labelAr: String,
        payload: Map<String, Any>,
        canSyncNow: Boolean,
        onSynced: suspend () -> Unit
    ): Result<Boolean> {
        if (!canSyncNow) {
            syncExecutor.enqueue(clinicId, collection, docId, operation, labelAr, payload)
            return Result.success(false)
        }
        val ref = db.collection("clinics").document(clinicId).collection(collection).document(docId)
        return try {
            when (operation) {
                "CREATE" -> ref.set(payload).await()
                "UPDATE" -> ref.update(payload).await()
                "DELETE" -> ref.delete().await()
            }
            onSynced()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isTransientNetworkError(e)) {
                syncExecutor.enqueue(clinicId, collection, docId, operation, labelAr, payload)
                Result.success(false)
            } else {
                handleFirestoreError(e, OperationType.WRITE, ref.path)
                Result.failure(e)
            }
        }
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
        }
    }

    // --- Local Flows ---
    fun observeDiagnoses(clinicId: String): Flow<List<DiagnosisRecord>> =
        localDao.observeDiagnoses(clinicId).map { it.map(DiagnosisCacheEntity::toDomain) }

    fun observeTreatmentPlans(clinicId: String): Flow<List<TreatmentPlan>> =
        localDao.observeTreatmentPlans(clinicId).map { it.map(TreatmentPlanCacheEntity::toDomain) }

    fun observeExpenses(clinicId: String): Flow<List<ClinicExpense>> =
        localDao.observeExpenses(clinicId).map { it.map(ExpenseCacheEntity::toDomain) }

    fun observeAttachments(clinicId: String): Flow<List<MedicalAttachment>> =
        localDao.observeAttachments(clinicId).map { it.map(AttachmentCacheEntity::toDomain) }

    fun observeAuditLogs(clinicId: String): Flow<List<PatientAuditLog>> =
        localDao.observeAuditLogs(clinicId).map { it.map(PatientAuditLogCacheEntity::toDomain) }

    // --- Cloud Mirrors ---
    fun mirrorDiagnoses(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("diagnoses")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(DiagnosisRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { d ->
                        if (d.id.isBlank() || localDao.hasPendingForDoc(clinicId, "diagnoses", d.id)) null
                        else DiagnosisCacheEntity(
                            id = d.id, clinicId = d.clinicId, ownerId = d.ownerId,
                            memberUidsCsv = d.memberUids.joinToString(","),
                            patientId = d.patientId, toothNumber = d.toothNumber,
                            findings = d.findings, notes = d.notes, doctorUid = d.doctorUid,
                            recordedDate = d.recordedDate,
                            updatedAtMillis = (d.updatedAt ?: d.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (list.isNotEmpty()) localDao.upsertDiagnoses(list)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/diagnoses") }

    fun mirrorTreatmentPlans(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("treatment_plans")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(TreatmentPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { p ->
                        if (p.id.isBlank() || localDao.hasPendingForDoc(clinicId, "treatment_plans", p.id)) null
                        else TreatmentPlanCacheEntity(
                            id = p.id, clinicId = p.clinicId, ownerId = p.ownerId,
                            memberUidsCsv = p.memberUids.joinToString(","),
                            patientId = p.patientId, title = p.title, status = p.status,
                            itemsJson = PlanItemsJsonCodec.encode(p.items),
                            doctorUid = p.doctorUid,
                            updatedAtMillis = (p.updatedAt ?: p.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (list.isNotEmpty()) localDao.upsertTreatmentPlans(list)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/treatment_plans") }

    fun mirrorExpenses(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("expenses")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(ClinicExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { e ->
                        if (e.id.isBlank() || localDao.hasPendingForDoc(clinicId, "expenses", e.id)) null
                        else ExpenseCacheEntity(
                            id = e.id, clinicId = e.clinicId, ownerId = e.ownerId,
                            memberUidsCsv = e.memberUids.joinToString(","),
                            title = e.title, category = e.category, amountSyp = e.amountSyp,
                            paymentStatus = e.paymentStatus, method = e.method,
                            expenseDate = e.expenseDate, notes = e.notes, recordedByUid = e.recordedByUid,
                            updatedAtMillis = (e.updatedAt ?: e.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (list.isNotEmpty()) localDao.upsertExpenses(list)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/expenses") }

    fun mirrorAttachments(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("attachments")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(MedicalAttachment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { a ->
                        if (a.id.isBlank() || localDao.hasPendingForDoc(clinicId, "attachments", a.id)) null
                        else AttachmentCacheEntity(
                            id = a.id, clinicId = a.clinicId, ownerId = a.ownerId,
                            memberUidsCsv = a.memberUids.joinToString(","),
                            patientId = a.patientId, category = a.category, title = a.title,
                            fileName = a.fileName, mimeType = a.mimeType, linkedTo = a.linkedTo,
                            localUri = a.localUri, addedByName = a.addedByName, addedDate = a.addedDate,
                            updatedAtMillis = (a.updatedAt ?: a.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (list.isNotEmpty()) localDao.upsertAttachments(list)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/attachments") }

    fun mirrorAuditLogs(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("patient_audit_logs")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(PatientAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { l ->
                        if (l.id.isBlank() || localDao.hasPendingForDoc(clinicId, "patient_audit_logs", l.id)) null
                        else PatientAuditLogCacheEntity(
                            id = l.id, clinicId = l.clinicId, ownerId = l.ownerId,
                            memberUidsCsv = l.memberUids.joinToString(","),
                            patientId = l.patientId, action = l.action, actorName = l.actorName,
                            actorUid = l.actorUid, details = l.details,
                            timestampMillis = l.timestampMillis, pendingSync = false
                        )
                    }
                if (list.isNotEmpty()) localDao.upsertAuditLogs(list)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/patient_audit_logs") }

    // --- Audit Log (Immutable append-only) ---
    suspend fun logAudit(
        clinicId: String,
        memberUids: List<String>,
        patientId: String,
        action: String,
        actorName: String,
        details: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUid()
        val id = genId("log")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val now = System.currentTimeMillis()
        val safeDetails = details.trim().take(500)
        val safeActor = actorName.trim().ifBlank { "Staff" }.take(80)
        val safePatientId = patientId.ifBlank { "clinic_batch" }

        localDao.upsertAuditLog(
            PatientAuditLogCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                patientId = safePatientId, action = action, actorName = safeActor,
                actorUid = uid, details = safeDetails, timestampMillis = now, pendingSync = true
            )
        )
        val payload = mapOf<String, Any>(
            "clinicId" to clinicId,
            "ownerId" to clinicId,
            "memberUids" to safeMembers,
            "patientId" to safePatientId,
            "action" to action,
            "actorName" to safeActor,
            "actorUid" to uid,
            "details" to safeDetails,
            "timestampMillis" to now,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return writeFallback(
            clinicId, "patient_audit_logs", id, "CREATE",
            "سجل عملية: $action", payload, canSyncNow
        ) { localDao.markAuditLogSynced(id) }
    }

    // --- Diagnoses ---
    suspend fun saveDiagnosis(
        clinicId: String,
        memberUids: List<String>,
        existing: DiagnosisRecord?,
        patientId: String,
        toothNumber: String,
        findings: String,
        notes: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUid()
        val id = existing?.id ?: genId("diag")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val now = System.currentTimeMillis()
        val recordedDate = existing?.recordedDate?.ifBlank { ClinicDateUtils.todayIso() } ?: ClinicDateUtils.todayIso()
        val safeTooth = toothNumber.trim().take(20)
        val safeFindings = findings.trim().take(300)
        val safeNotes = notes.trim().take(1000)

        localDao.upsertDiagnosis(
            DiagnosisCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                patientId = patientId, toothNumber = safeTooth,
                findings = safeFindings, notes = safeNotes,
                doctorUid = existing?.doctorUid?.ifBlank { uid } ?: uid,
                recordedDate = recordedDate, updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "toothNumber" to safeTooth,
            "findings" to safeFindings,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (safeNotes.isNotBlank()) payload["notes"] = safeNotes
        if (existing == null) {
            payload["clinicId"] = clinicId
            payload["ownerId"] = clinicId
            payload["memberUids"] = safeMembers
            payload["patientId"] = patientId
            payload["doctorUid"] = uid
            payload["recordedDate"] = recordedDate
            payload["createdAt"] = FieldValue.serverTimestamp()
        }

        return writeFallback(
            clinicId, "diagnoses", id,
            if (existing == null) "CREATE" else "UPDATE",
            if (existing == null) "تشخيص جديد (سن $safeTooth)" else "تعديل تشخيص (سن $safeTooth)",
            payload, canSyncNow
        ) { localDao.markDiagnosisSynced(id) }
    }

    // --- Treatment Plans (Max 1 active per patient) ---
    suspend fun saveTreatmentPlan(
        clinicId: String,
        memberUids: List<String>,
        existing: TreatmentPlan?,
        patientId: String,
        title: String,
        items: List<TreatmentPlanItem>,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUid()
        val id = existing?.id ?: genId("plan")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val now = System.currentTimeMillis()
        val safeTitle = title.trim().take(120)
        val safeItems = items.take(40)
        val allClosed = safeItems.isNotEmpty() && safeItems.all {
            it.status == PlanItemStatus.COMPLETED.key || it.status == PlanItemStatus.CANCELLED.key
        }
        val resolvedStatus = if (allClosed) "completed" else "active"

        localDao.upsertTreatmentPlan(
            TreatmentPlanCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                patientId = patientId, title = safeTitle, status = resolvedStatus,
                itemsJson = PlanItemsJsonCodec.encode(safeItems),
                doctorUid = existing?.doctorUid?.ifBlank { uid } ?: uid,
                updatedAtMillis = now, pendingSync = true
            )
        )

        val itemsMaps = safeItems.map { item ->
            mapOf<String, Any>(
                "id" to item.id.ifBlank { genId("pi") },
                "toothNumber" to item.toothNumber.trim().take(20),
                "procedureName" to item.procedureName.trim().take(120),
                "estimatedCostSyp" to item.estimatedCostSyp.coerceIn(0L, 1_000_000_000L),
                "status" to item.status
            )
        }

        val payload = mutableMapOf<String, Any>(
            "title" to safeTitle,
            "status" to resolvedStatus,
            "items" to itemsMaps,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existing == null) {
            payload["clinicId"] = clinicId
            payload["ownerId"] = clinicId
            payload["memberUids"] = safeMembers
            payload["patientId"] = patientId
            payload["doctorUid"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()
        }

        return writeFallback(
            clinicId, "treatment_plans", id,
            if (existing == null) "CREATE" else "UPDATE",
            if (existing == null) "خطة علاجية: $safeTitle" else "تحديث خطة: $safeTitle",
            payload, canSyncNow
        ) { localDao.markTreatmentPlanSynced(id) }
    }

    // --- Safe Material Deduction (Prevents negative stock & duplicate deduction) ---
    suspend fun deductMaterialsForTreatment(
        clinicId: String,
        treatmentId: String,
        requests: List<ConsumedMaterialRequest>,
        canSyncNow: Boolean
    ): Result<String> {
        val summaryParts = mutableListOf<String>()
        for (req in requests) {
            if (req.quantity <= 0L) continue
            val key = "${treatmentId}_${req.item.id}"
            if (localDao.hasDeduction(key)) continue
            val latest = localDao.getInventoryItemById(req.item.id) ?: continue
            if (latest.quantity < req.quantity) {
                return Result.failure(IllegalStateException("الكمية غير كافية لـ ${latest.name} (المتوفر: ${latest.quantity})"))
            }
        }
        val now = System.currentTimeMillis()
        for (req in requests) {
            if (req.quantity <= 0L) continue
            val key = "${treatmentId}_${req.item.id}"
            if (localDao.recordDeduction(MaterialDeductionEntity(key, treatmentId, req.item.id, req.quantity, now)) == -1L) {
                continue
            }
            val latest = localDao.getInventoryItemById(req.item.id) ?: continue
            val newQty = (latest.quantity - req.quantity).coerceAtLeast(0L)
            localDao.upsertInventoryItem(latest.copy(quantity = newQty, updatedAtMillis = now, pendingSync = true))
            writeFallback(
                clinicId, "inventory", latest.id, "UPDATE",
                "خصم مخزون: ${latest.name} (-${req.quantity})",
                mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp()),
                canSyncNow
            ) { localDao.markInventorySynced(latest.id) }
            summaryParts.add("${latest.name} ×${req.quantity}")
        }
        return Result.success(summaryParts.joinToString("، "))
    }

    // --- Expenses ---
    suspend fun saveExpense(
        clinicId: String,
        memberUids: List<String>,
        existing: ClinicExpense?,
        title: String,
        category: ExpenseCategory,
        amountSyp: Long,
        paymentStatus: String,
        method: PaymentMethod,
        expenseDate: String,
        notes: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUid()
        val id = existing?.id ?: genId("exp")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeTitle = title.trim().take(120)
        val safeAmount = amountSyp.coerceIn(1L, 1_000_000_000L)
        val safeDate = expenseDate.ifBlank { ClinicDateUtils.todayIso() }
        val safeNotes = notes.trim().take(400)
        val now = System.currentTimeMillis()

        localDao.upsertExpense(
            ExpenseCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                title = safeTitle, category = category.key, amountSyp = safeAmount,
                paymentStatus = paymentStatus, method = method.key,
                expenseDate = safeDate, notes = safeNotes,
                recordedByUid = existing?.recordedByUid?.ifBlank { uid } ?: uid,
                updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "title" to safeTitle,
            "category" to category.key,
            "amountSyp" to safeAmount,
            "paymentStatus" to paymentStatus,
            "method" to method.key,
            "expenseDate" to safeDate,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (safeNotes.isNotBlank()) payload["notes"] = safeNotes
        if (existing == null) {
            payload["clinicId"] = clinicId
            payload["ownerId"] = clinicId
            payload["memberUids"] = safeMembers
            payload["recordedByUid"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()
        }

        return writeFallback(
            clinicId, "expenses", id,
            if (existing == null) "CREATE" else "UPDATE",
            "مصروف: $safeTitle", payload, canSyncNow
        ) { localDao.markExpenseSynced(id) }
    }

    // --- Medical Attachments ---
    suspend fun addAttachment(
        clinicId: String,
        memberUids: List<String>,
        patientId: String,
        category: AttachmentCategory,
        title: String,
        fileName: String,
        mimeType: String,
        linkedTo: String,
        localUri: String,
        addedByName: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUid()
        val id = genId("att")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeTitle = title.trim().take(120)
        val safeFile = fileName.trim().ifBlank { "file" }.take(160)
        val today = ClinicDateUtils.todayIso()
        val now = System.currentTimeMillis()
        val safeActor = addedByName.trim().ifBlank { "Staff" }.take(80)

        localDao.upsertAttachment(
            AttachmentCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                patientId = patientId, category = category.key, title = safeTitle,
                fileName = safeFile, mimeType = mimeType.take(100),
                linkedTo = linkedTo.trim().take(120), localUri = localUri.take(600),
                addedByName = safeActor, addedDate = today,
                updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "clinicId" to clinicId,
            "ownerId" to clinicId,
            "memberUids" to safeMembers,
            "patientId" to patientId,
            "category" to category.key,
            "title" to safeTitle,
            "fileName" to safeFile,
            "addedByName" to safeActor,
            "addedDate" to today,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (mimeType.isNotBlank()) payload["mimeType"] = mimeType.take(100)
        if (linkedTo.isNotBlank()) payload["linkedTo"] = linkedTo.trim().take(120)
        if (localUri.isNotBlank()) payload["localUri"] = localUri.take(600)

        return writeFallback(
            clinicId, "attachments", id, "CREATE",
            "مرفق طبي: $safeTitle", payload, canSyncNow
        ) { localDao.markAttachmentSynced(id) }
    }

    // --- Patient Archive / Reactivate / Merge / Bulk Import ---
    suspend fun setPatientArchived(
        clinicId: String,
        patient: Patient,
        archived: Boolean,
        actorName: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUid()
        val existing = localDao.getPatientById(patient.id) ?: return Result.failure(IllegalStateException("Patient missing"))
        localDao.upsertPatient(existing.copy(archived = archived, updatedAtMillis = System.currentTimeMillis(), pendingSync = true))
        val res = writeFallback(
            clinicId, "patients", patient.id, "UPDATE",
            if (archived) "أرشفة مريض: ${patient.fullName}" else "تفعيل مريض: ${patient.fullName}",
            mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp()),
            canSyncNow
        ) { localDao.markPatientSynced(patient.id) }
        logAudit(
            clinicId, patient.memberUids, patient.id,
            if (archived) "archive" else "reactivate",
            actorName,
            if (archived) "أرشفة الملف ${patient.fileNumber}" else "إعادة تفعيل الملف ${patient.fileNumber}",
            canSyncNow
        )
        return res
    }

    suspend fun mergePatients(
        clinicId: String,
        source: Patient,
        target: Patient,
        actorName: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUid()
        if (source.id == target.id) return Result.failure(IllegalArgumentException("Same patient"))
        val now = System.currentTimeMillis()

        // Reassign local + cloud records from source -> target
        localDao.getAppointmentsByPatient(clinicId, source.id).forEach { apt ->
            localDao.upsertAppointment(apt.copy(patientId = target.id, patientName = target.fullName, updatedAtMillis = now, pendingSync = true))
            writeFallback(clinicId, "appointments", apt.id, "UPDATE", "دمج موعد", mapOf("patientId" to target.id, "patientName" to target.fullName, "updatedAt" to FieldValue.serverTimestamp()), canSyncNow) { localDao.markAppointmentSynced(apt.id) }
        }
        localDao.getTreatmentsByPatient(clinicId, source.id).forEach { tr ->
            localDao.upsertTreatment(tr.copy(patientId = target.id, patientName = target.fullName, updatedAtMillis = now, pendingSync = true))
            writeFallback(clinicId, "treatments", tr.id, "UPDATE", "دمج علاج", mapOf("patientId" to target.id, "patientName" to target.fullName, "updatedAt" to FieldValue.serverTimestamp()), canSyncNow) { localDao.markTreatmentSynced(tr.id) }
        }
        localDao.getPaymentsByPatient(clinicId, source.id).forEach { pay ->
            localDao.upsertPayment(pay.copy(patientId = target.id, patientName = target.fullName, updatedAtMillis = now, pendingSync = true))
            writeFallback(clinicId, "payments", pay.id, "UPDATE", "دمج دفعة", mapOf("patientId" to target.id, "patientName" to target.fullName, "updatedAt" to FieldValue.serverTimestamp()), canSyncNow) { localDao.markPaymentSynced(pay.id) }
        }
        localDao.getTreatmentPlansByPatient(clinicId, source.id).forEach { plan ->
            localDao.upsertTreatmentPlan(plan.copy(patientId = target.id, updatedAtMillis = now, pendingSync = true))
            writeFallback(clinicId, "treatment_plans", plan.id, "UPDATE", "دمج خطة", mapOf("patientId" to target.id, "updatedAt" to FieldValue.serverTimestamp()), canSyncNow) { localDao.markTreatmentPlanSynced(plan.id) }
        }
        localDao.getAttachmentsByPatient(clinicId, source.id).forEach { att ->
            localDao.upsertAttachment(att.copy(patientId = target.id, updatedAtMillis = now, pendingSync = true))
            writeFallback(clinicId, "attachments", att.id, "UPDATE", "دمج مرفق", mapOf("patientId" to target.id, "updatedAt" to FieldValue.serverTimestamp()), canSyncNow) { localDao.markAttachmentSynced(att.id) }
        }

        val targetEntity = localDao.getPatientById(target.id)
        if (targetEntity != null) {
            val mergedCharged = target.totalChargedSyp + source.totalChargedSyp
            val mergedPaid = target.totalPaidSyp + source.totalPaidSyp
            localDao.upsertPatient(targetEntity.copy(totalChargedSyp = mergedCharged, totalPaidSyp = mergedPaid, updatedAtMillis = now, pendingSync = true))
            writeFallback(
                clinicId, "patients", target.id, "UPDATE", "تحديث رصيد بعد الدمج",
                mapOf("totalChargedSyp" to mergedCharged, "totalPaidSyp" to mergedPaid, "updatedAt" to FieldValue.serverTimestamp()),
                canSyncNow
            ) { localDao.markPatientSynced(target.id) }
        }

        // Archive source patient with note
        val sourceEntity = localDao.getPatientById(source.id)
        if (sourceEntity != null) {
            localDao.upsertPatient(sourceEntity.copy(archived = true, medicalNotes = "${source.medicalNotes}\n[تم دمجه مع ${target.fullName}]".trim(), updatedAtMillis = now, pendingSync = true))
            writeFallback(
                clinicId, "patients", source.id, "UPDATE", "أرشفة ملف مدموج",
                mapOf("archived" to true, "totalChargedSyp" to 0L, "totalPaidSyp" to 0L, "updatedAt" to FieldValue.serverTimestamp()),
                canSyncNow
            ) { localDao.markPatientSynced(source.id) }
        }

        return logAudit(
            clinicId, target.memberUids, target.id, "merge", actorName,
            "دمج الملف ${source.fullName} (${source.fileNumber}) داخل ${target.fullName} (${target.fileNumber})",
            canSyncNow
        )
    }

    suspend fun bulkImportPatients(
        clinicId: String,
        memberUids: List<String>,
        rows: List<CsvImportRow>,
        actorName: String,
        canSyncNow: Boolean
    ): Result<Int> {
        requireUid()
        val existingCount = localDao.getAllPatientsSnapshot(clinicId).size
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val now = System.currentTimeMillis()
        var imported = 0
        rows.forEachIndexed { idx, row ->
            val id = genId("pat")
            val fileNo = row.fileNumber.ifBlank { "CL-${1001 + existingCount + idx}" }.take(32)
            localDao.upsertPatient(
                PatientCacheEntity(
                    id = id, clinicId = clinicId, ownerId = clinicId,
                    memberUidsCsv = safeMembers.joinToString(","),
                    fileNumber = fileNo, archived = false,
                    fullName = row.fullName.take(100), phone = row.phone.take(24),
                    age = row.age.coerceIn(0L, 125L), gender = row.gender.key,
                    allergies = row.allergies.take(300), medicalNotes = row.medicalNotes.take(1000),
                    totalChargedSyp = 0L, totalPaidSyp = 0L,
                    updatedAtMillis = now, pendingSync = true
                )
            )
            val payload = mutableMapOf<String, Any>(
                "clinicId" to clinicId, "ownerId" to clinicId, "memberUids" to safeMembers,
                "fileNumber" to fileNo, "archived" to false,
                "fullName" to row.fullName.take(100), "phone" to row.phone.take(24),
                "age" to row.age.coerceIn(0L, 125L), "gender" to row.gender.key,
                "totalChargedSyp" to 0L, "totalPaidSyp" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (row.allergies.isNotBlank()) payload["allergies"] = row.allergies.take(300)
            if (row.medicalNotes.isNotBlank()) payload["medicalNotes"] = row.medicalNotes.take(1000)
            writeFallback(clinicId, "patients", id, "CREATE", "استيراد مريض: ${row.fullName}", payload, canSyncNow) {
                localDao.markPatientSynced(id)
            }
            imported++
        }
        if (imported > 0) {
            logAudit(clinicId, safeMembers, "bulk_import", "import", actorName, "استيراد $imported مريض من ملف Excel/CSV", canSyncNow)
        }
        return Result.success(imported)
    }
}
