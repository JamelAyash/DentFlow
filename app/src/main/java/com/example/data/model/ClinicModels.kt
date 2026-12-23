package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val key: String, val labelAr: String, val labelEn: String) {
    DOCTOR("doctor", "الطبيبة", "Doctor"),
    RECEPTIONIST("receptionist", "الاستقبال", "Receptionist");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key == raw } ?: DOCTOR
    }
}

enum class Gender(val key: String, val labelAr: String, val labelEn: String) {
    FEMALE("female", "أنثى", "Female"),
    MALE("male", "ذكر", "Male");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): Gender =
            entries.firstOrNull { it.key == raw } ?: FEMALE
    }
}

enum class AppointmentStatus(val key: String, val labelAr: String, val labelEn: String) {
    SCHEDULED("scheduled", "محجوز", "Scheduled"),
    CHECKED_IN("checked_in", "وصل المريض", "Waiting"),
    IN_PROGRESS("in_progress", "قيد الفحص", "In Chair"),
    COMPLETED("completed", "مكتمل", "Completed"),
    CANCELLED("cancelled", "ملغى", "Cancelled");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    fun nextStatus(): AppointmentStatus? = when (this) {
        SCHEDULED -> CHECKED_IN
        CHECKED_IN -> IN_PROGRESS
        IN_PROGRESS -> COMPLETED
        COMPLETED, CANCELLED -> null
    }

    companion object {
        fun fromKey(raw: String?): AppointmentStatus =
            entries.firstOrNull { it.key == raw } ?: SCHEDULED
    }
}

enum class PaymentMethod(val key: String, val labelAr: String, val labelEn: String) {
    CASH("cash", "نقداً", "Cash"),
    SHAM_CASH("sham_cash", "شام كاش", "Sham Cash");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): PaymentMethod =
            entries.firstOrNull { it.key == raw } ?: CASH
    }
}

enum class PlanItemStatus(val key: String, val labelAr: String, val labelEn: String) {
    REQUIRED("required", "مطلوب", "Required"),
    IN_PROGRESS("in_progress", "قيد التنفيذ", "In Progress"),
    COMPLETED("completed", "مكتمل", "Completed"),
    CANCELLED("cancelled", "ملغي", "Cancelled");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): PlanItemStatus =
            entries.firstOrNull { it.key == raw } ?: REQUIRED
    }
}

enum class AttachmentCategory(val key: String, val labelAr: String, val labelEn: String) {
    XRAY("xray", "صور أشعة", "X-Ray"),
    BEFORE_AFTER("before_after", "قبل وبعد", "Before / After"),
    REPORT("report", "تقرير", "Report"),
    DOCUMENT("document", "مستند", "Document"),
    OTHER("other", "ملف آخر", "Other");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): AttachmentCategory =
            entries.firstOrNull { it.key == raw } ?: DOCUMENT
    }
}

enum class ExpenseCategory(val key: String, val labelAr: String, val labelEn: String) {
    SUPPLIES("supplies", "مواد طبية", "Supplies"),
    LAB("lab", "مخبر أسنان", "Dental Lab"),
    UTILITIES("utilities", "كهرباء ومياه", "Utilities"),
    RENT("rent", "إيجار", "Rent"),
    SALARIES("salaries", "رواتب", "Salaries"),
    MAINTENANCE("maintenance", "صيانة", "Maintenance"),
    OTHER("other", "أخرى", "Other");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.key == raw } ?: OTHER
    }
}

enum class InventoryCategory(val key: String, val labelAr: String, val labelEn: String) {
    FILLINGS("fillings", "حشوات ومواد", "Fillings"),
    STERILIZATION("sterilization", "تعقيم", "Sterilization"),
    ANESTHESIA("anesthesia", "تخدير", "Anesthesia"),
    INSTRUMENTS("instruments", "أدوات", "Instruments"),
    CONSUMABLES("consumables", "مستهلكات", "Consumables");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): InventoryCategory =
            entries.firstOrNull { it.key == raw } ?: CONSUMABLES
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activeClinicId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.DOCTOR.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Clinic(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "عيادة DentFlow لطب الأسنان",
    val city: String = "دمشق",
    val phone: String = "",
    val currency: String = "SYP",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = UserRole.RECEPTIONIST.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Patient(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val fileNumber: String = "",
    val archived: Boolean = false,
    val fullName: String = "",
    val phone: String = "",
    val age: Long = 0L,
    val gender: String = Gender.FEMALE.key,
    val allergies: String = "",
    val medicalNotes: String = "",
    val totalChargedSyp: Long = 0L,
    val totalPaidSyp: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val balanceSyp: Long get() = (totalChargedSyp - totalPaidSyp).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val patientId: String = "",
    val patientName: String = "",
    val appointmentDate: String = "",
    val timeSlot: String = "",
    val procedureType: String = "",
    val status: String = AppointmentStatus.SCHEDULED.key,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DiagnosisRecord(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val patientId: String = "",
    val toothNumber: String = "",
    val findings: String = "",
    val notes: String = "",
    val doctorUid: String = "",
    val recordedDate: String = "",
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TreatmentPlanItem(
    val id: String = "",
    val toothNumber: String = "",
    val procedureName: String = "",
    val estimatedCostSyp: Long = 0L,
    val status: String = PlanItemStatus.REQUIRED.key
)

@Keep
@IgnoreExtraProperties
data class TreatmentPlan(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val patientId: String = "",
    val title: String = "",
    val status: String = "active", // active | completed
    val items: List<TreatmentPlanItem> = emptyList(),
    val doctorUid: String = "",
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val estimatedTotalSyp: Long
        get() = items.filter { it.status != PlanItemStatus.CANCELLED.key }.sumOf { it.estimatedCostSyp }
}

@Keep
@IgnoreExtraProperties
data class Treatment(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val patientId: String = "",
    val patientName: String = "",
    val toothNumber: String = "",
    val diagnosis: String = "",
    val procedure: String = "",
    val notes: String = "",
    val costSyp: Long = 0L,
    val consumedSummary: String = "",
    val doctorUid: String = "",
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val patientId: String = "",
    val patientName: String = "",
    val amountSyp: Long = 0L,
    val method: String = PaymentMethod.CASH.key,
    val referenceCode: String = "",
    val notes: String = "",
    val recordedByUid: String = "",
    val recordedDate: String = "",
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClinicExpense(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val category: String = ExpenseCategory.SUPPLIES.key,
    val amountSyp: Long = 0L,
    val paymentStatus: String = "paid", // paid | unpaid
    val method: String = PaymentMethod.CASH.key,
    val expenseDate: String = "",
    val notes: String = "",
    val recordedByUid: String = "",
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MedicalAttachment(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val patientId: String = "",
    val category: String = AttachmentCategory.XRAY.key,
    val title: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val linkedTo: String = "",
    val localUri: String = "",
    val addedByName: String = "",
    val addedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PatientAuditLog(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val patientId: String = "",
    val action: String = "", // create, update, archive, reactivate, merge, import, export
    val actorName: String = "",
    val actorUid: String = "",
    val details: String = "",
    val timestampMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val category: String = InventoryCategory.CONSUMABLES.key,
    val quantity: Long = 0L,
    val unit: String = "قطعة",
    val minThreshold: Long = 5L,
    val supplier: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lowStock: Boolean get() = quantity <= minThreshold
}

enum class InvoiceStatus(val key: String, val labelAr: String, val labelEn: String) {
    UNPAID("unpaid", "غير مدفوعة", "Unpaid"),
    PARTIAL("partial", "مدفوعة جزئياً", "Partial"),
    PAID("paid", "مدفوعة", "Paid"),
    VOIDED("voided", "ملغاة تاريخياً", "Voided");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): InvoiceStatus =
            entries.firstOrNull { it.key == raw } ?: UNPAID
    }
}

enum class ActivitySection(val key: String, val labelAr: String, val labelEn: String) {
    APPOINTMENTS("appointments", "المواعيد", "Appointments"),
    INVOICES("invoices", "الفواتير", "Invoices"),
    PAYMENTS("payments", "الدفعات", "Payments"),
    INVENTORY("inventory", "المخزون", "Inventory"),
    PURCHASES("purchases", "المشتريات", "Purchases"),
    SETTINGS("settings", "الإعدادات", "Settings"),
    PERMISSIONS("permissions", "الصلاحيات", "Permissions"),
    BACKUP("backup", "النسخ الاحتياطي", "Backup & Restore");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    companion object {
        fun fromKey(raw: String?): ActivitySection =
            entries.firstOrNull { it.key == raw } ?: SETTINGS
    }
}

@Keep
@IgnoreExtraProperties
data class ClinicInvoice(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val invoiceNumber: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val description: String = "",
    val totalSyp: Long = 0L,
    val paidSyp: Long = 0L,
    val status: String = InvoiceStatus.UNPAID.key,
    val invoiceDate: String = "",
    val notes: String = "",
    val recordedByUid: String = "",
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingSyp: Long get() = (totalSyp - paidSyp).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class PurchaseRecord(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val inventoryItemId: String = "",
    val itemName: String = "",
    val quantity: Long = 0L,
    val unitCostSyp: Long = 0L,
    val totalCostSyp: Long = 0L,
    val supplier: String = "",
    val method: String = PaymentMethod.CASH.key,
    val purchaseDate: String = "",
    val notes: String = "",
    val recordedByUid: String = "",
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val clinicId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val section: String = ActivitySection.SETTINGS.key,
    val action: String = "",
    val actorName: String = "",
    val actorUid: String = "",
    val details: String = "",
    val recordedDate: String = "",
    val timestampMillis: Long = 0L,
    val pendingSync: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

