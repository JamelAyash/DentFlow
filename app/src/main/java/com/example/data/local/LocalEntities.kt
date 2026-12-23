package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ActivityLog
import com.example.data.model.Appointment
import com.example.data.model.ClinicExpense
import com.example.data.model.ClinicInvoice
import com.example.data.model.DiagnosisRecord
import com.example.data.model.InventoryItem
import com.example.data.model.MedicalAttachment
import com.example.data.model.Patient
import com.example.data.model.PatientAuditLog
import com.example.data.model.Payment
import com.example.data.model.PlanItemStatus
import com.example.data.model.PurchaseRecord
import com.example.data.model.Treatment
import com.example.data.model.TreatmentPlan
import com.example.data.model.TreatmentPlanItem
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject

private fun tsFromMillis(ms: Long): Timestamp =
    Timestamp(ms / 1000, ((ms % 1000) * 1_000_000).toInt())

object PlanItemsJsonCodec {
    fun encode(items: List<TreatmentPlanItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("toothNumber", item.toothNumber)
                    put("procedureName", item.procedureName)
                    put("estimatedCostSyp", item.estimatedCostSyp)
                    put("status", item.status)
                }
            )
        }
        return arr.toString()
    }

    fun decode(raw: String): List<TreatmentPlanItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        TreatmentPlanItem(
                            id = obj.optString("id", "item_$i"),
                            toothNumber = obj.optString("toothNumber", ""),
                            procedureName = obj.optString("procedureName", ""),
                            estimatedCostSyp = obj.optLong("estimatedCostSyp", 0L),
                            status = obj.optString("status", PlanItemStatus.REQUIRED.key)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

@Entity(tableName = "patients_cache")
data class PatientCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val fileNumber: String = "",
    val archived: Boolean = false,
    val fullName: String,
    val phone: String,
    val age: Long,
    val gender: String,
    val allergies: String,
    val medicalNotes: String,
    val totalChargedSyp: Long,
    val totalPaidSyp: Long,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): Patient = Patient(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        fileNumber = fileNumber,
        archived = archived,
        fullName = fullName,
        phone = phone,
        age = age,
        gender = gender,
        allergies = allergies,
        medicalNotes = medicalNotes,
        totalChargedSyp = totalChargedSyp,
        totalPaidSyp = totalPaidSyp,
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "appointments_cache")
data class AppointmentCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val patientId: String,
    val patientName: String,
    val appointmentDate: String,
    val timeSlot: String,
    val procedureType: String,
    val status: String,
    val notes: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): Appointment = Appointment(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        patientId = patientId,
        patientName = patientName,
        appointmentDate = appointmentDate,
        timeSlot = timeSlot,
        procedureType = procedureType,
        status = status,
        notes = notes,
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "diagnoses_cache")
data class DiagnosisCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val patientId: String,
    val toothNumber: String,
    val findings: String,
    val notes: String,
    val doctorUid: String,
    val recordedDate: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): DiagnosisRecord = DiagnosisRecord(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        patientId = patientId,
        toothNumber = toothNumber,
        findings = findings,
        notes = notes,
        doctorUid = doctorUid,
        recordedDate = recordedDate,
        pendingSync = pendingSync,
        createdAt = tsFromMillis(updatedAtMillis),
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "treatment_plans_cache")
data class TreatmentPlanCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val patientId: String,
    val title: String,
    val status: String,
    val itemsJson: String,
    val doctorUid: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): TreatmentPlan = TreatmentPlan(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        patientId = patientId,
        title = title,
        status = status,
        items = PlanItemsJsonCodec.decode(itemsJson),
        doctorUid = doctorUid,
        pendingSync = pendingSync,
        createdAt = tsFromMillis(updatedAtMillis),
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "treatments_cache")
data class TreatmentCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val patientId: String,
    val patientName: String,
    val toothNumber: String,
    val diagnosis: String,
    val procedure: String,
    val consumedSummary: String = "",
    val notes: String,
    val costSyp: Long,
    val doctorUid: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): Treatment = Treatment(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        patientId = patientId,
        patientName = patientName,
        toothNumber = toothNumber,
        diagnosis = diagnosis,
        procedure = procedure,
        consumedSummary = consumedSummary,
        notes = notes,
        costSyp = costSyp,
        doctorUid = doctorUid,
        pendingSync = pendingSync,
        createdAt = tsFromMillis(updatedAtMillis),
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "payments_cache")
data class PaymentCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val patientId: String,
    val patientName: String,
    val amountSyp: Long,
    val method: String,
    val referenceCode: String,
    val notes: String,
    val recordedByUid: String,
    val recordedDate: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): Payment = Payment(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        patientId = patientId,
        patientName = patientName,
        amountSyp = amountSyp,
        method = method,
        referenceCode = referenceCode,
        notes = notes,
        recordedByUid = recordedByUid,
        recordedDate = recordedDate,
        pendingSync = pendingSync,
        createdAt = tsFromMillis(updatedAtMillis),
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "expenses_cache")
data class ExpenseCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val title: String,
    val category: String,
    val amountSyp: Long,
    val paymentStatus: String,
    val method: String,
    val expenseDate: String,
    val notes: String,
    val recordedByUid: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): ClinicExpense = ClinicExpense(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        title = title,
        category = category,
        amountSyp = amountSyp,
        paymentStatus = paymentStatus,
        method = method,
        expenseDate = expenseDate,
        notes = notes,
        recordedByUid = recordedByUid,
        pendingSync = pendingSync,
        createdAt = tsFromMillis(updatedAtMillis),
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "attachments_cache")
data class AttachmentCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val patientId: String,
    val category: String,
    val title: String,
    val fileName: String,
    val mimeType: String,
    val linkedTo: String,
    val localUri: String,
    val addedByName: String,
    val addedDate: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): MedicalAttachment = MedicalAttachment(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        patientId = patientId,
        category = category,
        title = title,
        fileName = fileName,
        mimeType = mimeType,
        linkedTo = linkedTo,
        localUri = localUri,
        addedByName = addedByName,
        addedDate = addedDate,
        createdAt = tsFromMillis(updatedAtMillis),
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "patient_audit_logs_cache")
data class PatientAuditLogCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val patientId: String,
    val action: String,
    val actorName: String,
    val actorUid: String,
    val details: String,
    val timestampMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): PatientAuditLog = PatientAuditLog(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        patientId = patientId,
        action = action,
        actorName = actorName,
        actorUid = actorUid,
        details = details,
        timestampMillis = timestampMillis,
        createdAt = tsFromMillis(timestampMillis)
    )
}

@Entity(tableName = "inventory_cache")
data class InventoryCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val name: String,
    val category: String,
    val quantity: Long,
    val unit: String,
    val minThreshold: Long,
    val supplier: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): InventoryItem = InventoryItem(
        id = id,
        clinicId = clinicId,
        ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        name = name,
        category = category,
        quantity = quantity,
        unit = unit,
        minThreshold = minThreshold,
        supplier = supplier,
        updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "material_deductions")
data class MaterialDeductionEntity(
    @PrimaryKey val deductionKey: String,
    val treatmentId: String,
    val inventoryItemId: String,
    val quantityDeducted: Long,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "invoices_cache")
data class InvoiceCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val invoiceNumber: String,
    val patientId: String,
    val patientName: String,
    val description: String,
    val totalSyp: Long,
    val paidSyp: Long,
    val status: String,
    val invoiceDate: String,
    val notes: String,
    val recordedByUid: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): ClinicInvoice = ClinicInvoice(
        id = id, clinicId = clinicId, ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        invoiceNumber = invoiceNumber, patientId = patientId, patientName = patientName,
        description = description, totalSyp = totalSyp, paidSyp = paidSyp, status = status,
        invoiceDate = invoiceDate, notes = notes, recordedByUid = recordedByUid,
        pendingSync = pendingSync,
        createdAt = tsFromMillis(updatedAtMillis), updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "purchases_cache")
data class PurchaseCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val inventoryItemId: String,
    val itemName: String,
    val quantity: Long,
    val unitCostSyp: Long,
    val totalCostSyp: Long,
    val supplier: String,
    val method: String,
    val purchaseDate: String,
    val notes: String,
    val recordedByUid: String,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): PurchaseRecord = PurchaseRecord(
        id = id, clinicId = clinicId, ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        inventoryItemId = inventoryItemId, itemName = itemName, quantity = quantity,
        unitCostSyp = unitCostSyp, totalCostSyp = totalCostSyp, supplier = supplier,
        method = method, purchaseDate = purchaseDate, notes = notes,
        recordedByUid = recordedByUid, pendingSync = pendingSync,
        createdAt = tsFromMillis(updatedAtMillis), updatedAt = tsFromMillis(updatedAtMillis)
    )
}

@Entity(tableName = "activity_logs_cache")
data class ActivityLogCacheEntity(
    @PrimaryKey val id: String,
    val clinicId: String,
    val ownerId: String,
    val memberUidsCsv: String,
    val section: String,
    val action: String,
    val actorName: String,
    val actorUid: String,
    val details: String,
    val recordedDate: String,
    val timestampMillis: Long,
    val pendingSync: Boolean = false
) {
    fun toDomain(): ActivityLog = ActivityLog(
        id = id, clinicId = clinicId, ownerId = ownerId,
        memberUids = memberUidsCsv.split(",").filter { it.isNotBlank() },
        section = section, action = action, actorName = actorName, actorUid = actorUid,
        details = details, recordedDate = recordedDate, timestampMillis = timestampMillis,
        pendingSync = pendingSync, createdAt = tsFromMillis(timestampMillis)
    )
}

@Entity(tableName = "idempotency_keys")
data class IdempotencyKeyEntity(
    @PrimaryKey val opKey: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "pending_sync_queue")
data class PendingSyncEntity(
    @PrimaryKey(autoGenerate = true) val queueId: Long = 0L,
    val clinicId: String,
    val collectionName: String,
    val documentId: String,
    val operation: String, // CREATE, UPDATE, DELETE
    val labelAr: String,
    val payloadJson: String,
    val status: String = "PENDING", // PENDING, FAILED
    val retryCount: Int = 0,
    val lastError: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
