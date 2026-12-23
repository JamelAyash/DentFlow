package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClinicLocalDao {

    // Patients
    @Query("SELECT * FROM patients_cache WHERE clinicId = :clinicId ORDER BY fullName ASC")
    fun observePatients(clinicId: String): Flow<List<PatientCacheEntity>>

    @Query("SELECT * FROM patients_cache WHERE clinicId = :clinicId")
    suspend fun getAllPatientsSnapshot(clinicId: String): List<PatientCacheEntity>

    @Query("SELECT * FROM patients_cache WHERE id = :id LIMIT 1")
    suspend fun getPatientById(id: String): PatientCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPatient(entity: PatientCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPatients(entities: List<PatientCacheEntity>)

    @Query("DELETE FROM patients_cache WHERE id = :id")
    suspend fun deletePatient(id: String)

    @Query("UPDATE patients_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markPatientSynced(id: String)

    // Appointments
    @Query("SELECT * FROM appointments_cache WHERE clinicId = :clinicId ORDER BY appointmentDate ASC, timeSlot ASC")
    fun observeAppointments(clinicId: String): Flow<List<AppointmentCacheEntity>>

    @Query("SELECT * FROM appointments_cache WHERE clinicId = :clinicId AND patientId = :patientId")
    suspend fun getAppointmentsByPatient(clinicId: String, patientId: String): List<AppointmentCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppointment(entity: AppointmentCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppointments(entities: List<AppointmentCacheEntity>)

    @Query("DELETE FROM appointments_cache WHERE id = :id")
    suspend fun deleteAppointment(id: String)

    @Query("UPDATE appointments_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markAppointmentSynced(id: String)

    // Diagnoses
    @Query("SELECT * FROM diagnoses_cache WHERE clinicId = :clinicId ORDER BY updatedAtMillis DESC")
    fun observeDiagnoses(clinicId: String): Flow<List<DiagnosisCacheEntity>>

    @Query("SELECT * FROM diagnoses_cache WHERE clinicId = :clinicId AND patientId = :patientId")
    suspend fun getDiagnosesByPatient(clinicId: String, patientId: String): List<DiagnosisCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiagnosis(entity: DiagnosisCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiagnoses(entities: List<DiagnosisCacheEntity>)

    @Query("DELETE FROM diagnoses_cache WHERE id = :id")
    suspend fun deleteDiagnosis(id: String)

    @Query("UPDATE diagnoses_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markDiagnosisSynced(id: String)

    // Treatment Plans
    @Query("SELECT * FROM treatment_plans_cache WHERE clinicId = :clinicId ORDER BY updatedAtMillis DESC")
    fun observeTreatmentPlans(clinicId: String): Flow<List<TreatmentPlanCacheEntity>>

    @Query("SELECT * FROM treatment_plans_cache WHERE clinicId = :clinicId AND patientId = :patientId")
    suspend fun getTreatmentPlansByPatient(clinicId: String, patientId: String): List<TreatmentPlanCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreatmentPlan(entity: TreatmentPlanCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreatmentPlans(entities: List<TreatmentPlanCacheEntity>)

    @Query("DELETE FROM treatment_plans_cache WHERE id = :id")
    suspend fun deleteTreatmentPlan(id: String)

    @Query("UPDATE treatment_plans_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markTreatmentPlanSynced(id: String)

    // Executed Treatments
    @Query("SELECT * FROM treatments_cache WHERE clinicId = :clinicId ORDER BY updatedAtMillis DESC")
    fun observeTreatments(clinicId: String): Flow<List<TreatmentCacheEntity>>

    @Query("SELECT * FROM treatments_cache WHERE clinicId = :clinicId AND patientId = :patientId")
    suspend fun getTreatmentsByPatient(clinicId: String, patientId: String): List<TreatmentCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreatment(entity: TreatmentCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTreatments(entities: List<TreatmentCacheEntity>)

    @Query("DELETE FROM treatments_cache WHERE id = :id")
    suspend fun deleteTreatment(id: String)

    @Query("UPDATE treatments_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markTreatmentSynced(id: String)

    // Payments
    @Query("SELECT * FROM payments_cache WHERE clinicId = :clinicId ORDER BY updatedAtMillis DESC")
    fun observePayments(clinicId: String): Flow<List<PaymentCacheEntity>>

    @Query("SELECT * FROM payments_cache WHERE clinicId = :clinicId AND patientId = :patientId")
    suspend fun getPaymentsByPatient(clinicId: String, patientId: String): List<PaymentCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(entity: PaymentCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(entities: List<PaymentCacheEntity>)

    @Query("DELETE FROM payments_cache WHERE id = :id")
    suspend fun deletePayment(id: String)

    @Query("UPDATE payments_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markPaymentSynced(id: String)

    // Expenses
    @Query("SELECT * FROM expenses_cache WHERE clinicId = :clinicId ORDER BY expenseDate DESC, updatedAtMillis DESC")
    fun observeExpenses(clinicId: String): Flow<List<ExpenseCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(entity: ExpenseCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(entities: List<ExpenseCacheEntity>)

    @Query("DELETE FROM expenses_cache WHERE id = :id")
    suspend fun deleteExpense(id: String)

    @Query("UPDATE expenses_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markExpenseSynced(id: String)

    // Attachments
    @Query("SELECT * FROM attachments_cache WHERE clinicId = :clinicId ORDER BY updatedAtMillis DESC")
    fun observeAttachments(clinicId: String): Flow<List<AttachmentCacheEntity>>

    @Query("SELECT * FROM attachments_cache WHERE clinicId = :clinicId AND patientId = :patientId")
    suspend fun getAttachmentsByPatient(clinicId: String, patientId: String): List<AttachmentCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachment(entity: AttachmentCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachments(entities: List<AttachmentCacheEntity>)

    @Query("DELETE FROM attachments_cache WHERE id = :id")
    suspend fun deleteAttachment(id: String)

    @Query("UPDATE attachments_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markAttachmentSynced(id: String)

    // Patient Audit Logs
    @Query("SELECT * FROM patient_audit_logs_cache WHERE clinicId = :clinicId ORDER BY timestampMillis DESC")
    fun observeAuditLogs(clinicId: String): Flow<List<PatientAuditLogCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditLog(entity: PatientAuditLogCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditLogs(entities: List<PatientAuditLogCacheEntity>)

    @Query("UPDATE patient_audit_logs_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markAuditLogSynced(id: String)

    // Inventory
    @Query("SELECT * FROM inventory_cache WHERE clinicId = :clinicId ORDER BY name ASC")
    fun observeInventory(clinicId: String): Flow<List<InventoryCacheEntity>>

    @Query("SELECT * FROM inventory_cache WHERE id = :id LIMIT 1")
    suspend fun getInventoryItemById(id: String): InventoryCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(entity: InventoryCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItems(entities: List<InventoryCacheEntity>)

    @Query("DELETE FROM inventory_cache WHERE id = :id")
    suspend fun deleteInventoryItem(id: String)

    @Query("UPDATE inventory_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markInventorySynced(id: String)

    // Duplicate-safe material deductions
    @Query("SELECT EXISTS(SELECT 1 FROM material_deductions WHERE deductionKey = :key)")
    suspend fun hasDeduction(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun recordDeduction(entity: MaterialDeductionEntity): Long

    // Pending Sync Queue
    @Query("SELECT * FROM pending_sync_queue WHERE clinicId = :clinicId ORDER BY createdAtMillis ASC, queueId ASC")
    fun observePendingQueue(clinicId: String): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync_queue WHERE clinicId = :clinicId ORDER BY createdAtMillis ASC, queueId ASC")
    suspend fun getPendingQueueSnapshot(clinicId: String): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSync(item: PendingSyncEntity): Long

    @Query("DELETE FROM pending_sync_queue WHERE queueId = :queueId")
    suspend fun removeSyncItem(queueId: Long)

    @Query("UPDATE pending_sync_queue SET status = :status, retryCount = :retryCount, lastError = :lastError WHERE queueId = :queueId")
    suspend fun updateSyncItemStatus(queueId: Long, status: String, retryCount: Int, lastError: String)

    @Query("SELECT COUNT(*) FROM pending_sync_queue WHERE clinicId = :clinicId")
    fun observePendingCount(clinicId: String): Flow<Int>

    // Invoices
    @Query("SELECT * FROM invoices_cache WHERE clinicId = :clinicId ORDER BY invoiceDate DESC, updatedAtMillis DESC")
    fun observeInvoices(clinicId: String): Flow<List<InvoiceCacheEntity>>

    @Query("SELECT * FROM invoices_cache WHERE clinicId = :clinicId")
    suspend fun getAllInvoicesSnapshot(clinicId: String): List<InvoiceCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoice(entity: InvoiceCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvoices(entities: List<InvoiceCacheEntity>)

    @Query("UPDATE invoices_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markInvoiceSynced(id: String)

    // Purchases
    @Query("SELECT * FROM purchases_cache WHERE clinicId = :clinicId ORDER BY purchaseDate DESC, updatedAtMillis DESC")
    fun observePurchases(clinicId: String): Flow<List<PurchaseCacheEntity>>

    @Query("SELECT * FROM purchases_cache WHERE clinicId = :clinicId")
    suspend fun getAllPurchasesSnapshot(clinicId: String): List<PurchaseCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPurchase(entity: PurchaseCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPurchases(entities: List<PurchaseCacheEntity>)

    @Query("UPDATE purchases_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markPurchaseSynced(id: String)

    // Activity Logs (Doctor-only view, immutable)
    @Query("SELECT * FROM activity_logs_cache WHERE clinicId = :clinicId ORDER BY timestampMillis DESC")
    fun observeActivityLogs(clinicId: String): Flow<List<ActivityLogCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityLog(entity: ActivityLogCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityLogs(entities: List<ActivityLogCacheEntity>)

    @Query("UPDATE activity_logs_cache SET pendingSync = 0 WHERE id = :id")
    suspend fun markActivityLogSynced(id: String)

    // Full Snapshot helpers for Backup & Restore
    @Query("SELECT * FROM appointments_cache WHERE clinicId = :clinicId")
    suspend fun getAllAppointmentsSnapshot(clinicId: String): List<AppointmentCacheEntity>

    @Query("SELECT * FROM diagnoses_cache WHERE clinicId = :clinicId")
    suspend fun getAllDiagnosesSnapshot(clinicId: String): List<DiagnosisCacheEntity>

    @Query("SELECT * FROM treatment_plans_cache WHERE clinicId = :clinicId")
    suspend fun getAllTreatmentPlansSnapshot(clinicId: String): List<TreatmentPlanCacheEntity>

    @Query("SELECT * FROM treatments_cache WHERE clinicId = :clinicId")
    suspend fun getAllTreatmentsSnapshot(clinicId: String): List<TreatmentCacheEntity>

    @Query("SELECT * FROM payments_cache WHERE clinicId = :clinicId")
    suspend fun getAllPaymentsSnapshot(clinicId: String): List<PaymentCacheEntity>

    @Query("SELECT * FROM expenses_cache WHERE clinicId = :clinicId")
    suspend fun getAllExpensesSnapshot(clinicId: String): List<ExpenseCacheEntity>

    @Query("SELECT * FROM inventory_cache WHERE clinicId = :clinicId")
    suspend fun getAllInventorySnapshot(clinicId: String): List<InventoryCacheEntity>

    // Duplicate operation prevention (Idempotency)
    @Query("SELECT EXISTS(SELECT 1 FROM idempotency_keys WHERE opKey = :opKey)")
    suspend fun hasIdempotencyKey(opKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun recordIdempotencyKey(entity: IdempotencyKeyEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM pending_sync_queue WHERE clinicId = :clinicId AND collectionName = :collection AND documentId = :docId)")
    suspend fun hasPendingForDoc(clinicId: String, collection: String, docId: String): Boolean
}
