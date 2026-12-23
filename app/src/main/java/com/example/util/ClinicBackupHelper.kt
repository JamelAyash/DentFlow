package com.example.util

import android.util.Base64
import com.example.data.local.AppointmentCacheEntity
import com.example.data.local.DiagnosisCacheEntity
import com.example.data.local.ExpenseCacheEntity
import com.example.data.local.InventoryCacheEntity
import com.example.data.local.InvoiceCacheEntity
import com.example.data.local.PatientCacheEntity
import com.example.data.local.PaymentCacheEntity
import com.example.data.local.PurchaseCacheEntity
import com.example.data.local.TreatmentCacheEntity
import com.example.data.local.TreatmentPlanCacheEntity
import com.example.data.model.ClinicExpense
import com.example.data.model.ClinicInvoice
import com.example.data.model.Payment
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class ClinicBackupSnapshot(
    val clinicId: String,
    val createdAtMillis: Long,
    val patients: List<PatientCacheEntity>,
    val appointments: List<AppointmentCacheEntity>,
    val diagnoses: List<DiagnosisCacheEntity>,
    val treatmentPlans: List<TreatmentPlanCacheEntity>,
    val treatments: List<TreatmentCacheEntity>,
    val payments: List<PaymentCacheEntity>,
    val expenses: List<ExpenseCacheEntity>,
    val inventory: List<InventoryCacheEntity>,
    val invoices: List<InvoiceCacheEntity>,
    val purchases: List<PurchaseCacheEntity>
)

data class BackupPreview(
    val clinicId: String,
    val createdAtMillis: Long,
    val wasEncrypted: Boolean,
    val checksumVerified: Boolean,
    val patientsCount: Int,
    val appointmentsCount: Int,
    val clinicalCount: Int,
    val paymentsCount: Int,
    val expensesCount: Int,
    val invoicesCount: Int,
    val inventoryCount: Int,
    val purchasesCount: Int,
    val dataObject: JSONObject
) {
    val totalRecords: Int
        get() = patientsCount + appointmentsCount + clinicalCount + paymentsCount +
            expensesCount + invoicesCount + inventoryCount + purchasesCount
}

object ClinicBackupHelper {
    private const val UTF8_BOM = "\uFEFF"
    private const val ENVELOPE_TYPE = "myclinic_encrypted_backup_v1"
    private const val PBKDF2_ITERATIONS = 65_536
    private const val GCM_TAG_BITS = 128

    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isEncryptedBackup(rawContent: String): Boolean = runCatching {
        JSONObject(rawContent.removePrefix(UTF8_BOM).trim()).optString("type") == ENVELOPE_TYPE
    }.getOrDefault(false)

    fun buildBackupJson(snapshot: ClinicBackupSnapshot, passphrase: String?): String {
        val data = JSONObject().apply {
            put("patients", JSONArray().apply { snapshot.patients.forEach { put(patientToJson(it)) } })
            put("appointments", JSONArray().apply { snapshot.appointments.forEach { put(appointmentToJson(it)) } })
            put("diagnoses", JSONArray().apply { snapshot.diagnoses.forEach { put(diagnosisToJson(it)) } })
            put("treatmentPlans", JSONArray().apply { snapshot.treatmentPlans.forEach { put(planToJson(it)) } })
            put("treatments", JSONArray().apply { snapshot.treatments.forEach { put(treatmentToJson(it)) } })
            put("payments", JSONArray().apply { snapshot.payments.forEach { put(paymentToJson(it)) } })
            put("expenses", JSONArray().apply { snapshot.expenses.forEach { put(expenseToJson(it)) } })
            put("inventory", JSONArray().apply { snapshot.inventory.forEach { put(inventoryToJson(it)) } })
            put("invoices", JSONArray().apply { snapshot.invoices.forEach { put(invoiceToJson(it)) } })
            put("purchases", JSONArray().apply { snapshot.purchases.forEach { put(purchaseToJson(it)) } })
        }
        val canonicalData = data.toString()
        val checksum = sha256Hex(canonicalData)
        val wrapper = JSONObject().apply {
            put("version", 1)
            put("clinicId", snapshot.clinicId)
            put("createdAtMillis", snapshot.createdAtMillis)
            put("sha256", checksum)
            put("data", data)
        }
        val plainJson = wrapper.toString(2)
        val trimmedPass = passphrase?.trim().orEmpty()
        if (trimmedPass.isEmpty()) return plainJson
        return encryptEnvelope(plainJson, trimmedPass)
    }

    fun parseAndVerifyBackup(rawContent: String, passphrase: String?): Result<BackupPreview> = runCatching {
        val clean = rawContent.removePrefix(UTF8_BOM).trim()
        require(clean.isNotEmpty()) { "ملف النسخة الاحتياطية فارغ" }

        val topObj = JSONObject(clean)
        val encrypted = topObj.optString("type") == ENVELOPE_TYPE
        val plainJson = if (encrypted) {
            val pass = passphrase?.trim().orEmpty()
            require(pass.isNotEmpty()) { "هذه النسخة مشفرة؛ يرجى إدخال كلمة المرور" }
            decryptEnvelope(topObj, pass)
        } else {
            clean
        }

        val wrapper = JSONObject(plainJson)
        val data = wrapper.optJSONObject("data") ?: error("بنية ملف النسخة الاحتياطية غير صالحة")
        val expectedHash = wrapper.optString("sha256", "")
        val actualHash = sha256Hex(data.toString())
        require(expectedHash.isNotEmpty() && expectedHash == actualHash) {
            "فشل التحقق من سلامة الملف (Checksum mismatch)"
        }

        BackupPreview(
            clinicId = wrapper.optString("clinicId", ""),
            createdAtMillis = wrapper.optLong("createdAtMillis", 0L),
            wasEncrypted = encrypted,
            checksumVerified = true,
            patientsCount = data.optJSONArray("patients")?.length() ?: 0,
            appointmentsCount = data.optJSONArray("appointments")?.length() ?: 0,
            clinicalCount = (data.optJSONArray("diagnoses")?.length() ?: 0) +
                (data.optJSONArray("treatmentPlans")?.length() ?: 0) +
                (data.optJSONArray("treatments")?.length() ?: 0),
            paymentsCount = data.optJSONArray("payments")?.length() ?: 0,
            expensesCount = data.optJSONArray("expenses")?.length() ?: 0,
            invoicesCount = data.optJSONArray("invoices")?.length() ?: 0,
            inventoryCount = data.optJSONArray("inventory")?.length() ?: 0,
            purchasesCount = data.optJSONArray("purchases")?.length() ?: 0,
            dataObject = data
        )
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun encryptEnvelope(plainJson: String, passphrase: String): String {
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        return JSONObject().apply {
            put("type", ENVELOPE_TYPE)
            put("kdf", "PBKDF2WithHmacSHA256")
            put("iterations", PBKDF2_ITERATIONS)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("payload", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
        }.toString(2)
    }

    private fun decryptEnvelope(envelope: JSONObject, passphrase: String): String {
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val payload = Base64.decode(envelope.getString("payload"), Base64.NO_WRAP)
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = try {
            cipher.doFinal(payload)
        } catch (_: Exception) {
            throw IllegalArgumentException("كلمة المرور غير صحيحة أو الملف تالف")
        }
        return String(plainBytes, Charsets.UTF_8)
    }

    fun exportFinanceReportCsv(
        payments: List<Payment>,
        expenses: List<ClinicExpense>,
        invoices: List<ClinicInvoice>,
        startIso: String,
        endIso: String
    ): String {
        val pList = payments.filter { ClinicDateUtils.isDateInRange(it.recordedDate, startIso, endIso) }
        val eList = expenses.filter { ClinicDateUtils.isDateInRange(it.expenseDate, startIso, endIso) }
        val iList = invoices.filter { ClinicDateUtils.isDateInRange(it.invoiceDate, startIso, endIso) }
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.appendLine("periodStart,periodEnd,type,date,refOrNumber,partyOrTitle,method,status,amountSyp,paidSyp,notes")
        pList.forEach {
            sb.appendLine(
                listOf(startIso, endIso, "payment", it.recordedDate, it.referenceCode, it.patientName, it.method, "paid", it.amountSyp, it.amountSyp, it.notes)
                    .joinToString(",") { v -> escapeCsv(v.toString()) }
            )
        }
        eList.forEach {
            sb.appendLine(
                listOf(startIso, endIso, "expense", it.expenseDate, it.category, it.title, it.method, it.paymentStatus, it.amountSyp, if (it.paymentStatus == "paid") it.amountSyp else 0L, it.notes)
                    .joinToString(",") { v -> escapeCsv(v.toString()) }
            )
        }
        iList.forEach {
            sb.appendLine(
                listOf(startIso, endIso, "invoice", it.invoiceDate, it.invoiceNumber, it.patientName, "", it.status, it.totalSyp, it.paidSyp, it.description)
                    .joinToString(",") { v -> escapeCsv(v.toString()) }
            )
        }
        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val v = raw.replace("\"", "\"\"").replace("\n", " ")
        return if (v.contains(",") || v.contains("\"")) "\"$v\"" else v
    }

    // --- Entity JSON codecs ---
    private fun patientToJson(p: PatientCacheEntity) = JSONObject().apply {
        put("id", p.id); put("clinicId", p.clinicId); put("ownerId", p.ownerId)
        put("memberUidsCsv", p.memberUidsCsv); put("fileNumber", p.fileNumber); put("archived", p.archived)
        put("fullName", p.fullName); put("phone", p.phone); put("age", p.age); put("gender", p.gender)
        put("allergies", p.allergies); put("medicalNotes", p.medicalNotes)
        put("totalChargedSyp", p.totalChargedSyp); put("totalPaidSyp", p.totalPaidSyp)
        put("updatedAtMillis", p.updatedAtMillis)
    }

    private fun appointmentToJson(a: AppointmentCacheEntity) = JSONObject().apply {
        put("id", a.id); put("clinicId", a.clinicId); put("ownerId", a.ownerId)
        put("memberUidsCsv", a.memberUidsCsv); put("patientId", a.patientId); put("patientName", a.patientName)
        put("appointmentDate", a.appointmentDate); put("timeSlot", a.timeSlot)
        put("procedureType", a.procedureType); put("status", a.status); put("notes", a.notes)
        put("updatedAtMillis", a.updatedAtMillis)
    }

    private fun diagnosisToJson(d: DiagnosisCacheEntity) = JSONObject().apply {
        put("id", d.id); put("clinicId", d.clinicId); put("ownerId", d.ownerId)
        put("memberUidsCsv", d.memberUidsCsv); put("patientId", d.patientId)
        put("toothNumber", d.toothNumber); put("findings", d.findings); put("notes", d.notes)
        put("doctorUid", d.doctorUid); put("recordedDate", d.recordedDate); put("updatedAtMillis", d.updatedAtMillis)
    }

    private fun planToJson(p: TreatmentPlanCacheEntity) = JSONObject().apply {
        put("id", p.id); put("clinicId", p.clinicId); put("ownerId", p.ownerId)
        put("memberUidsCsv", p.memberUidsCsv); put("patientId", p.patientId); put("title", p.title)
        put("status", p.status); put("itemsJson", p.itemsJson); put("doctorUid", p.doctorUid)
        put("updatedAtMillis", p.updatedAtMillis)
    }

    private fun treatmentToJson(t: TreatmentCacheEntity) = JSONObject().apply {
        put("id", t.id); put("clinicId", t.clinicId); put("ownerId", t.ownerId)
        put("memberUidsCsv", t.memberUidsCsv); put("patientId", t.patientId); put("patientName", t.patientName)
        put("toothNumber", t.toothNumber); put("diagnosis", t.diagnosis); put("procedure", t.procedure)
        put("consumedSummary", t.consumedSummary); put("notes", t.notes); put("costSyp", t.costSyp)
        put("doctorUid", t.doctorUid); put("updatedAtMillis", t.updatedAtMillis)
    }

    private fun paymentToJson(p: PaymentCacheEntity) = JSONObject().apply {
        put("id", p.id); put("clinicId", p.clinicId); put("ownerId", p.ownerId)
        put("memberUidsCsv", p.memberUidsCsv); put("patientId", p.patientId); put("patientName", p.patientName)
        put("amountSyp", p.amountSyp); put("method", p.method); put("referenceCode", p.referenceCode)
        put("notes", p.notes); put("recordedByUid", p.recordedByUid); put("recordedDate", p.recordedDate)
        put("updatedAtMillis", p.updatedAtMillis)
    }

    private fun expenseToJson(e: ExpenseCacheEntity) = JSONObject().apply {
        put("id", e.id); put("clinicId", e.clinicId); put("ownerId", e.ownerId)
        put("memberUidsCsv", e.memberUidsCsv); put("title", e.title); put("category", e.category)
        put("amountSyp", e.amountSyp); put("paymentStatus", e.paymentStatus); put("method", e.method)
        put("expenseDate", e.expenseDate); put("notes", e.notes); put("recordedByUid", e.recordedByUid)
        put("updatedAtMillis", e.updatedAtMillis)
    }

    private fun inventoryToJson(i: InventoryCacheEntity) = JSONObject().apply {
        put("id", i.id); put("clinicId", i.clinicId); put("ownerId", i.ownerId)
        put("memberUidsCsv", i.memberUidsCsv); put("name", i.name); put("category", i.category)
        put("quantity", i.quantity); put("unit", i.unit); put("minThreshold", i.minThreshold)
        put("supplier", i.supplier); put("updatedAtMillis", i.updatedAtMillis)
    }

    private fun invoiceToJson(v: InvoiceCacheEntity) = JSONObject().apply {
        put("id", v.id); put("clinicId", v.clinicId); put("ownerId", v.ownerId)
        put("memberUidsCsv", v.memberUidsCsv); put("invoiceNumber", v.invoiceNumber)
        put("patientId", v.patientId); put("patientName", v.patientName)
        put("description", v.description); put("totalSyp", v.totalSyp); put("paidSyp", v.paidSyp)
        put("status", v.status); put("invoiceDate", v.invoiceDate); put("notes", v.notes)
        put("recordedByUid", v.recordedByUid); put("updatedAtMillis", v.updatedAtMillis)
    }

    private fun purchaseToJson(r: PurchaseCacheEntity) = JSONObject().apply {
        put("id", r.id); put("clinicId", r.clinicId); put("ownerId", r.ownerId)
        put("memberUidsCsv", r.memberUidsCsv); put("inventoryItemId", r.inventoryItemId)
        put("itemName", r.itemName); put("quantity", r.quantity); put("unitCostSyp", r.unitCostSyp)
        put("totalCostSyp", r.totalCostSyp); put("supplier", r.supplier); put("method", r.method)
        put("purchaseDate", r.purchaseDate); put("notes", r.notes); put("recordedByUid", r.recordedByUid)
        put("updatedAtMillis", r.updatedAtMillis)
    }

    fun decodePatients(arr: JSONArray?, clinicId: String): List<PatientCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(PatientCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                fileNumber = o.optString("fileNumber", ""), archived = o.optBoolean("archived", false),
                fullName = o.optString("fullName", ""), phone = o.optString("phone", ""),
                age = o.optLong("age", 0L), gender = o.optString("gender", "female"),
                allergies = o.optString("allergies", ""), medicalNotes = o.optString("medicalNotes", ""),
                totalChargedSyp = o.optLong("totalChargedSyp", 0L), totalPaidSyp = o.optLong("totalPaidSyp", 0L),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodeAppointments(arr: JSONArray?, clinicId: String): List<AppointmentCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(AppointmentCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                patientId = o.optString("patientId", ""), patientName = o.optString("patientName", ""),
                appointmentDate = o.optString("appointmentDate", ""), timeSlot = o.optString("timeSlot", "10:00"),
                procedureType = o.optString("procedureType", ""), status = o.optString("status", "scheduled"),
                notes = o.optString("notes", ""), updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodeDiagnoses(arr: JSONArray?, clinicId: String): List<DiagnosisCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(DiagnosisCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                patientId = o.optString("patientId", ""), toothNumber = o.optString("toothNumber", ""),
                findings = o.optString("findings", ""), notes = o.optString("notes", ""),
                doctorUid = o.optString("doctorUid", clinicId), recordedDate = o.optString("recordedDate", ""),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodePlans(arr: JSONArray?, clinicId: String): List<TreatmentPlanCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(TreatmentPlanCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                patientId = o.optString("patientId", ""), title = o.optString("title", ""),
                status = o.optString("status", "active"), itemsJson = o.optString("itemsJson", "[]"),
                doctorUid = o.optString("doctorUid", clinicId),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodeTreatments(arr: JSONArray?, clinicId: String): List<TreatmentCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(TreatmentCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                patientId = o.optString("patientId", ""), patientName = o.optString("patientName", ""),
                toothNumber = o.optString("toothNumber", ""), diagnosis = o.optString("diagnosis", ""),
                procedure = o.optString("procedure", ""), consumedSummary = o.optString("consumedSummary", ""),
                notes = o.optString("notes", ""), costSyp = o.optLong("costSyp", 0L),
                doctorUid = o.optString("doctorUid", clinicId),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodePayments(arr: JSONArray?, clinicId: String): List<PaymentCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(PaymentCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                patientId = o.optString("patientId", ""), patientName = o.optString("patientName", ""),
                amountSyp = o.optLong("amountSyp", 0L), method = o.optString("method", "cash"),
                referenceCode = o.optString("referenceCode", ""), notes = o.optString("notes", ""),
                recordedByUid = o.optString("recordedByUid", clinicId), recordedDate = o.optString("recordedDate", ""),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodeExpenses(arr: JSONArray?, clinicId: String): List<ExpenseCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(ExpenseCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                title = o.optString("title", ""), category = o.optString("category", "other"),
                amountSyp = o.optLong("amountSyp", 0L), paymentStatus = o.optString("paymentStatus", "paid"),
                method = o.optString("method", "cash"), expenseDate = o.optString("expenseDate", ""),
                notes = o.optString("notes", ""), recordedByUid = o.optString("recordedByUid", clinicId),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodeInventory(arr: JSONArray?, clinicId: String): List<InventoryCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(InventoryCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                name = o.optString("name", ""), category = o.optString("category", "consumables"),
                quantity = o.optLong("quantity", 0L), unit = o.optString("unit", "قطعة"),
                minThreshold = o.optLong("minThreshold", 5L), supplier = o.optString("supplier", ""),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodeInvoices(arr: JSONArray?, clinicId: String): List<InvoiceCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(InvoiceCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                invoiceNumber = o.optString("invoiceNumber", "INV-1001"),
                patientId = o.optString("patientId", ""), patientName = o.optString("patientName", ""),
                description = o.optString("description", ""), totalSyp = o.optLong("totalSyp", 0L),
                paidSyp = o.optLong("paidSyp", 0L), status = o.optString("status", "unpaid"),
                invoiceDate = o.optString("invoiceDate", ""), notes = o.optString("notes", ""),
                recordedByUid = o.optString("recordedByUid", clinicId),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }

    fun decodePurchases(arr: JSONArray?, clinicId: String): List<PurchaseCacheEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(PurchaseCacheEntity(
                id = o.getString("id"), clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = o.optString("memberUidsCsv", clinicId),
                inventoryItemId = o.optString("inventoryItemId", ""), itemName = o.optString("itemName", ""),
                quantity = o.optLong("quantity", 1L), unitCostSyp = o.optLong("unitCostSyp", 0L),
                totalCostSyp = o.optLong("totalCostSyp", 0L), supplier = o.optString("supplier", ""),
                method = o.optString("method", "cash"), purchaseDate = o.optString("purchaseDate", ""),
                notes = o.optString("notes", ""), recordedByUid = o.optString("recordedByUid", clinicId),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()), pendingSync = true
            ))
        }
    }
}
