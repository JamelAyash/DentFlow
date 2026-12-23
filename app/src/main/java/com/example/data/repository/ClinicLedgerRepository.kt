package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.firestore.isTransientNetworkError
import com.example.data.local.ActivityLogCacheEntity
import com.example.data.local.ClinicLocalDao
import com.example.data.local.ExpenseCacheEntity
import com.example.data.local.IdempotencyKeyEntity
import com.example.data.local.InvoiceCacheEntity
import com.example.data.local.PurchaseCacheEntity
import com.example.data.model.ActivityLog
import com.example.data.model.ActivitySection
import com.example.data.model.ClinicInvoice
import com.example.data.model.ExpenseCategory
import com.example.data.model.InventoryItem
import com.example.data.model.InvoiceStatus
import com.example.data.model.Patient
import com.example.data.model.PaymentMethod
import com.example.data.model.PurchaseRecord
import com.example.util.BackupPreview
import com.example.util.ClinicBackupHelper
import com.example.util.ClinicBackupSnapshot
import com.example.util.ClinicDateUtils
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

class ClinicLedgerRepository(
    private val db: FirebaseFirestore,
    private val localDao: ClinicLocalDao,
    private val syncExecutor: ClinicSyncExecutor,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required")

    private fun genId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    suspend fun tryClaimIdempotencyKey(opKey: String): Boolean {
        val inserted = localDao.recordIdempotencyKey(IdempotencyKeyEntity(opKey = opKey))
        return inserted != -1L
    }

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
    fun observeInvoices(clinicId: String): Flow<List<ClinicInvoice>> =
        localDao.observeInvoices(clinicId).map { it.map(InvoiceCacheEntity::toDomain) }

    fun observePurchases(clinicId: String): Flow<List<PurchaseRecord>> =
        localDao.observePurchases(clinicId).map { it.map(PurchaseCacheEntity::toDomain) }

    fun observeActivityLogs(clinicId: String): Flow<List<ActivityLog>> =
        localDao.observeActivityLogs(clinicId).map { it.map(ActivityLogCacheEntity::toDomain) }

    // --- Cloud Mirrors ---
    fun mirrorInvoices(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("invoices")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(ClinicInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { v ->
                        if (v.id.isBlank() || localDao.hasPendingForDoc(clinicId, "invoices", v.id)) null
                        else InvoiceCacheEntity(
                            id = v.id, clinicId = v.clinicId, ownerId = v.ownerId,
                            memberUidsCsv = v.memberUids.joinToString(","),
                            invoiceNumber = v.invoiceNumber, patientId = v.patientId,
                            patientName = v.patientName, description = v.description,
                            totalSyp = v.totalSyp, paidSyp = v.paidSyp, status = v.status,
                            invoiceDate = v.invoiceDate, notes = v.notes,
                            recordedByUid = v.recordedByUid,
                            updatedAtMillis = (v.updatedAt ?: v.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertInvoices(entities)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/invoices") }

    fun mirrorPurchases(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("purchases")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(PurchaseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { r ->
                        if (r.id.isBlank() || localDao.hasPendingForDoc(clinicId, "purchases", r.id)) null
                        else PurchaseCacheEntity(
                            id = r.id, clinicId = r.clinicId, ownerId = r.ownerId,
                            memberUidsCsv = r.memberUids.joinToString(","),
                            inventoryItemId = r.inventoryItemId, itemName = r.itemName,
                            quantity = r.quantity, unitCostSyp = r.unitCostSyp,
                            totalCostSyp = r.totalCostSyp, supplier = r.supplier,
                            method = r.method, purchaseDate = r.purchaseDate, notes = r.notes,
                            recordedByUid = r.recordedByUid,
                            updatedAtMillis = (r.updatedAt ?: r.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertPurchases(entities)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/purchases") }

    /** Must ONLY be subscribed when current user is the clinic owner/doctor (matches firestore.rules). */
    fun mirrorActivityLogs(clinicId: String, uid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("activity_logs")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { l ->
                        if (l.id.isBlank() || localDao.hasPendingForDoc(clinicId, "activity_logs", l.id)) null
                        else ActivityLogCacheEntity(
                            id = l.id, clinicId = l.clinicId, ownerId = l.ownerId,
                            memberUidsCsv = l.memberUids.joinToString(","),
                            section = l.section, action = l.action, actorName = l.actorName,
                            actorUid = l.actorUid, details = l.details,
                            recordedDate = l.recordedDate, timestampMillis = l.timestampMillis,
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertActivityLogs(entities)
            }.catch { handleStreamError(it, uid, "clinics/$clinicId/activity_logs") }

    // --- System Activity Log (Immutable, append-only) ---
    suspend fun logActivity(
        clinicId: String,
        memberUids: List<String>,
        section: ActivitySection,
        action: String,
        actorName: String,
        details: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val id = genId("act")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val now = System.currentTimeMillis()
        val today = ClinicDateUtils.todayIso()
        val safeAction = action.trim().ifBlank { "update" }.take(60)
        val safeActor = actorName.trim().ifBlank { "Staff" }.take(80)
        val safeDetails = details.trim().take(500)

        localDao.upsertActivityLog(
            ActivityLogCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                section = section.key, action = safeAction, actorName = safeActor,
                actorUid = uid, details = safeDetails, recordedDate = today,
                timestampMillis = now, pendingSync = true
            )
        )
        val payload = mapOf<String, Any>(
            "clinicId" to clinicId,
            "ownerId" to clinicId,
            "memberUids" to safeMembers,
            "section" to section.key,
            "action" to safeAction,
            "actorName" to safeActor,
            "actorUid" to uid,
            "details" to safeDetails,
            "recordedDate" to today,
            "timestampMillis" to now,
            "createdAt" to FieldValue.serverTimestamp()
        )
        return writeFallback(
            clinicId, "activity_logs", id, "CREATE",
            "سجل نشاط: ${section.labelAr}", payload, canSyncNow
        ) { localDao.markActivityLogSynced(id) }
    }

    // --- Invoices (No deletion; use VOIDED status) ---
    suspend fun saveInvoice(
        clinicId: String,
        memberUids: List<String>,
        patient: Patient,
        description: String,
        totalSyp: Long,
        paidSyp: Long,
        invoiceDate: String,
        notes: String,
        actorName: String,
        idempotencyKey: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUid()
        if (!tryClaimIdempotencyKey(idempotencyKey)) {
            return Result.failure(IllegalStateException("تم تسجيل هذه الفاتورة مسبقاً (منع التكرار)"))
        }
        val id = genId("invdoc")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeTotal = totalSyp.coerceIn(1L, 1_000_000_000L)
        val safePaid = paidSyp.coerceIn(0L, safeTotal)
        val status = when {
            safePaid >= safeTotal -> InvoiceStatus.PAID
            safePaid > 0L -> InvoiceStatus.PARTIAL
            else -> InvoiceStatus.UNPAID
        }
        val safeDesc = description.trim().take(240)
        val safeDate = invoiceDate.ifBlank { ClinicDateUtils.todayIso() }
        val safeNotes = notes.trim().take(400)
        val invNo = "INV-${1001 + localDao.getAllInvoicesSnapshot(clinicId).size}"
        val now = System.currentTimeMillis()

        localDao.upsertInvoice(
            InvoiceCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                invoiceNumber = invNo, patientId = patient.id, patientName = patient.fullName,
                description = safeDesc, totalSyp = safeTotal, paidSyp = safePaid,
                status = status.key, invoiceDate = safeDate, notes = safeNotes,
                recordedByUid = uid, updatedAtMillis = now, pendingSync = true
            )
        )
        val payload = mutableMapOf<String, Any>(
            "clinicId" to clinicId, "ownerId" to clinicId, "memberUids" to safeMembers,
            "invoiceNumber" to invNo, "patientId" to patient.id,
            "patientName" to patient.fullName.take(100),
            "description" to safeDesc, "totalSyp" to safeTotal, "paidSyp" to safePaid,
            "status" to status.key, "invoiceDate" to safeDate,
            "recordedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (safeNotes.isNotBlank()) payload["notes"] = safeNotes

        val res = writeFallback(
            clinicId, "invoices", id, "CREATE",
            "فاتورة $invNo: ${patient.fullName}", payload, canSyncNow
        ) { localDao.markInvoiceSynced(id) }

        logActivity(
            clinicId, safeMembers, ActivitySection.INVOICES, "إنشاء فاتورة",
            actorName, "فاتورة $invNo للمريض ${patient.fullName} بمبلغ $safeTotal ل.س (${status.labelAr})",
            canSyncNow
        )
        return res
    }

    suspend fun recordInvoicePayment(
        clinicId: String,
        invoice: ClinicInvoice,
        addPaidSyp: Long,
        actorName: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUid()
        if (invoice.status == InvoiceStatus.VOIDED.key) {
            return Result.failure(IllegalStateException("لا يمكن تعديل فاتورة ملغاة تاريخياً"))
        }
        val safeAdd = addPaidSyp.coerceAtLeast(1L)
        val newPaid = (invoice.paidSyp + safeAdd).coerceAtMost(invoice.totalSyp)
        val newStatus = if (newPaid >= invoice.totalSyp) InvoiceStatus.PAID else InvoiceStatus.PARTIAL
        val now = System.currentTimeMillis()
        localDao.upsertInvoice(
            InvoiceCacheEntity(
                id = invoice.id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = invoice.memberUids.joinToString(","),
                invoiceNumber = invoice.invoiceNumber, patientId = invoice.patientId,
                patientName = invoice.patientName, description = invoice.description,
                totalSyp = invoice.totalSyp, paidSyp = newPaid, status = newStatus.key,
                invoiceDate = invoice.invoiceDate, notes = invoice.notes,
                recordedByUid = invoice.recordedByUid, updatedAtMillis = now, pendingSync = true
            )
        )
        val res = writeFallback(
            clinicId, "invoices", invoice.id, "UPDATE",
            "سداد فاتورة ${invoice.invoiceNumber}",
            mapOf("paidSyp" to newPaid, "status" to newStatus.key, "updatedAt" to FieldValue.serverTimestamp()),
            canSyncNow
        ) { localDao.markInvoiceSynced(invoice.id) }

        logActivity(
            clinicId, invoice.memberUids, ActivitySection.INVOICES, "سداد فاتورة",
            actorName, "تحصيل $safeAdd ل.س على الفاتورة ${invoice.invoiceNumber} (${newStatus.labelAr})",
            canSyncNow
        )
        return res
    }

    suspend fun voidInvoice(
        clinicId: String,
        invoice: ClinicInvoice,
        reason: String,
        actorName: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUid()
        val now = System.currentTimeMillis()
        val updatedNotes = if (reason.isNotBlank()) "${invoice.notes}\n[ملغاة: ${reason.trim()}]".trim().take(400) else invoice.notes
        localDao.upsertInvoice(
            InvoiceCacheEntity(
                id = invoice.id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = invoice.memberUids.joinToString(","),
                invoiceNumber = invoice.invoiceNumber, patientId = invoice.patientId,
                patientName = invoice.patientName, description = invoice.description,
                totalSyp = invoice.totalSyp, paidSyp = invoice.paidSyp, status = InvoiceStatus.VOIDED.key,
                invoiceDate = invoice.invoiceDate, notes = updatedNotes,
                recordedByUid = invoice.recordedByUid, updatedAtMillis = now, pendingSync = true
            )
        )
        val payload = mutableMapOf<String, Any>(
            "status" to InvoiceStatus.VOIDED.key,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (updatedNotes.isNotBlank()) payload["notes"] = updatedNotes
        val res = writeFallback(
            clinicId, "invoices", invoice.id, "UPDATE",
            "إلغاء فاتورة تاريخياً: ${invoice.invoiceNumber}", payload, canSyncNow
        ) { localDao.markInvoiceSynced(invoice.id) }

        logActivity(
            clinicId, invoice.memberUids, ActivitySection.INVOICES, "إلغاء فاتورة",
            actorName, "إلغاء الفاتورة ${invoice.invoiceNumber} مع حفظ السجل التاريخي. ${reason.trim()}",
            canSyncNow
        )
        return res
    }

    // --- Purchases (Immutable ledger, auto-increments inventory, optional expense) ---
    suspend fun savePurchase(
        clinicId: String,
        memberUids: List<String>,
        item: InventoryItem,
        quantity: Long,
        unitCostSyp: Long,
        supplier: String,
        method: PaymentMethod,
        purchaseDate: String,
        notes: String,
        logAsExpense: Boolean,
        actorName: String,
        idempotencyKey: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUid()
        if (!tryClaimIdempotencyKey(idempotencyKey)) {
            return Result.failure(IllegalStateException("تم تسجيل عملية الشراء مسبقاً (منع التكرار)"))
        }
        val id = genId("pur")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeQty = quantity.coerceIn(1L, 100_000L)
        val safeUnit = unitCostSyp.coerceIn(0L, 100_000_000L)
        val totalCost = (safeQty * safeUnit).coerceIn(0L, 1_000_000_000L)
        val safeDate = purchaseDate.ifBlank { ClinicDateUtils.todayIso() }
        val safeSupplier = supplier.trim().take(100)
        val safeNotes = notes.trim().take(400)
        val now = System.currentTimeMillis()

        localDao.upsertPurchase(
            PurchaseCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                inventoryItemId = item.id, itemName = item.name,
                quantity = safeQty, unitCostSyp = safeUnit, totalCostSyp = totalCost,
                supplier = safeSupplier, method = method.key,
                purchaseDate = safeDate, notes = safeNotes,
                recordedByUid = uid, updatedAtMillis = now, pendingSync = true
            )
        )
        val payload = mutableMapOf<String, Any>(
            "clinicId" to clinicId, "ownerId" to clinicId, "memberUids" to safeMembers,
            "inventoryItemId" to item.id, "itemName" to item.name.take(100),
            "quantity" to safeQty, "unitCostSyp" to safeUnit, "totalCostSyp" to totalCost,
            "method" to method.key, "purchaseDate" to safeDate,
            "recordedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (safeSupplier.isNotBlank()) payload["supplier"] = safeSupplier
        if (safeNotes.isNotBlank()) payload["notes"] = safeNotes

        val purRes = writeFallback(
            clinicId, "purchases", id, "CREATE",
            "شراء ${item.name} (+$safeQty)", payload, canSyncNow
        ) { localDao.markPurchaseSynced(id) }

        // Increment stock safely
        val latest = localDao.getInventoryItemById(item.id)
        if (latest != null) {
            val newQty = (latest.quantity + safeQty).coerceAtMost(100_000L)
            localDao.upsertInventoryItem(latest.copy(quantity = newQty, updatedAtMillis = now, pendingSync = true))
            writeFallback(
                clinicId, "inventory", latest.id, "UPDATE",
                "توريد مخزون: ${latest.name} (+$safeQty)",
                mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp()),
                canSyncNow
            ) { localDao.markInventorySynced(latest.id) }
        }

        // Optionally record paid clinic expense
        if (logAsExpense && totalCost > 0L) {
            val expId = genId("exp")
            val expTitle = "شراء: ${item.name} ×$safeQty".take(120)
            localDao.upsertExpense(
                ExpenseCacheEntity(
                    id = expId, clinicId = clinicId, ownerId = clinicId,
                    memberUidsCsv = safeMembers.joinToString(","),
                    title = expTitle, category = ExpenseCategory.SUPPLIES.key,
                    amountSyp = totalCost, paymentStatus = "paid",
                    method = method.key, expenseDate = safeDate, notes = safeNotes,
                    recordedByUid = uid, updatedAtMillis = now, pendingSync = true
                )
            )
            val expPayload = mutableMapOf<String, Any>(
                "clinicId" to clinicId, "ownerId" to clinicId, "memberUids" to safeMembers,
                "title" to expTitle, "category" to ExpenseCategory.SUPPLIES.key,
                "amountSyp" to totalCost, "paymentStatus" to "paid",
                "method" to method.key, "expenseDate" to safeDate,
                "recordedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safeNotes.isNotBlank()) expPayload["notes"] = safeNotes
            writeFallback(clinicId, "expenses", expId, "CREATE", "مصروف شراء: ${item.name}", expPayload, canSyncNow) {
                localDao.markExpenseSynced(expId)
            }
        }

        logActivity(
            clinicId, safeMembers, ActivitySection.PURCHASES, "تسجيل عملية شراء",
            actorName, "شراء $safeQty من ${item.name} بتكلفة $totalCost ل.س (${method.labelAr})",
            canSyncNow
        )
        return purRes
    }

    // --- Backup & Restore ---
    suspend fun exportBackupJson(
        clinicId: String,
        memberUids: List<String>,
        passphrase: String?,
        actorName: String,
        canSyncNow: Boolean
    ): String {
        val snapshot = ClinicBackupSnapshot(
            clinicId = clinicId,
            createdAtMillis = System.currentTimeMillis(),
            patients = localDao.getAllPatientsSnapshot(clinicId),
            appointments = localDao.getAllAppointmentsSnapshot(clinicId),
            diagnoses = localDao.getAllDiagnosesSnapshot(clinicId),
            treatmentPlans = localDao.getAllTreatmentPlansSnapshot(clinicId),
            treatments = localDao.getAllTreatmentsSnapshot(clinicId),
            payments = localDao.getAllPaymentsSnapshot(clinicId),
            expenses = localDao.getAllExpensesSnapshot(clinicId),
            inventory = localDao.getAllInventorySnapshot(clinicId),
            invoices = localDao.getAllInvoicesSnapshot(clinicId),
            purchases = localDao.getAllPurchasesSnapshot(clinicId)
        )
        val json = ClinicBackupHelper.buildBackupJson(snapshot, passphrase)
        val encryptedLabel = if (!passphrase.isNullOrBlank()) "مشفرة AES-256" else "غير مشفرة"
        logActivity(
            clinicId, memberUids, ActivitySection.BACKUP, "نسخ احتياطي",
            actorName, "تصدير نسخة احتياطية ($encryptedLabel) - ${snapshot.patients.size} مريض",
            canSyncNow
        )
        return json
    }

    suspend fun restoreFromBackup(
        clinicId: String,
        memberUids: List<String>,
        preview: BackupPreview,
        actorName: String,
        canSyncNow: Boolean
    ): Result<Int> = runCatching {
        val d = preview.dataObject
        val patients = ClinicBackupHelper.decodePatients(d.optJSONArray("patients"), clinicId)
        val appointments = ClinicBackupHelper.decodeAppointments(d.optJSONArray("appointments"), clinicId)
        val diagnoses = ClinicBackupHelper.decodeDiagnoses(d.optJSONArray("diagnoses"), clinicId)
        val plans = ClinicBackupHelper.decodePlans(d.optJSONArray("treatmentPlans"), clinicId)
        val treatments = ClinicBackupHelper.decodeTreatments(d.optJSONArray("treatments"), clinicId)
        val payments = ClinicBackupHelper.decodePayments(d.optJSONArray("payments"), clinicId)
        val expenses = ClinicBackupHelper.decodeExpenses(d.optJSONArray("expenses"), clinicId)
        val inventory = ClinicBackupHelper.decodeInventory(d.optJSONArray("inventory"), clinicId)
        val invoices = ClinicBackupHelper.decodeInvoices(d.optJSONArray("invoices"), clinicId)
        val purchases = ClinicBackupHelper.decodePurchases(d.optJSONArray("purchases"), clinicId)

        if (patients.isNotEmpty()) localDao.upsertPatients(patients)
        if (appointments.isNotEmpty()) localDao.upsertAppointments(appointments)
        if (diagnoses.isNotEmpty()) localDao.upsertDiagnoses(diagnoses)
        if (plans.isNotEmpty()) localDao.upsertTreatmentPlans(plans)
        if (treatments.isNotEmpty()) localDao.upsertTreatments(treatments)
        if (payments.isNotEmpty()) localDao.upsertPayments(payments)
        if (expenses.isNotEmpty()) localDao.upsertExpenses(expenses)
        if (inventory.isNotEmpty()) localDao.upsertInventoryItems(inventory)
        if (invoices.isNotEmpty()) localDao.upsertInvoices(invoices)
        if (purchases.isNotEmpty()) localDao.upsertPurchases(purchases)

        val total = patients.size + appointments.size + diagnoses.size + plans.size +
            treatments.size + payments.size + expenses.size + inventory.size +
            invoices.size + purchases.size

        logActivity(
            clinicId, memberUids, ActivitySection.BACKUP, "استعادة نسخة احتياطية",
            actorName, "استعادة $total سجل بعد التحقق من سلامة الملف (SHA-256)",
            canSyncNow
        )
        total
    }
}
