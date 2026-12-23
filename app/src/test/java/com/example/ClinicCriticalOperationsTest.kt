package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppointmentCacheEntity
import com.example.data.local.ClinicLocalDao
import com.example.data.local.ClinicLocalDatabase
import com.example.data.local.DiagnosisCacheEntity
import com.example.data.local.ExpenseCacheEntity
import com.example.data.local.IdempotencyKeyEntity
import com.example.data.local.InventoryCacheEntity
import com.example.data.local.InvoiceCacheEntity
import com.example.data.local.MaterialDeductionEntity
import com.example.data.local.PatientCacheEntity
import com.example.data.local.PaymentCacheEntity
import com.example.data.local.PurchaseCacheEntity
import com.example.data.local.StaffPinManager
import com.example.data.local.TreatmentCacheEntity
import com.example.data.local.TreatmentPlanCacheEntity
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.ClinicExpense
import com.example.data.model.ClinicInvoice
import com.example.data.model.Gender
import com.example.data.model.Patient
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.UserRole
import com.example.data.repository.ClinicRepository
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.util.ClinicBackupHelper
import com.example.util.ClinicBackupSnapshot
import com.example.util.ClinicCsvHelper
import com.example.util.WhatsAppHelper
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClinicCriticalOperationsTest {

    private lateinit var context: Context
    private lateinit var db: ClinicLocalDatabase
    private lateinit var dao: ClinicLocalDao

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ClinicLocalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.clinicDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    // -------------------------------------------------------------------------
    // 1. Appointment Overlap Prevention Tests
    // -------------------------------------------------------------------------

    @Test
    fun appointmentOverlap_blocksSameDateAndTimeSlot_inRoom() = runTest {
        val existing = AppointmentCacheEntity(
            id = "apt_1", clinicId = "clinic_a", ownerId = "clinic_a", memberUidsCsv = "clinic_a",
            patientId = "pat_1", patientName = "سارة أحمد",
            appointmentDate = "2026-12-25", timeSlot = "10:00",
            procedureType = "حشوة كومبوزيت", status = AppointmentStatus.SCHEDULED.key,
            notes = "", updatedAtMillis = 1L, pendingSync = true
        )
        dao.upsertAppointment(existing)

        val snapshot = dao.getAllAppointmentsSnapshot("clinic_a")
        assertTrue(
            "Same date & time must be rejected as overlapping",
            ClinicRepository.hasAppointmentOverlap(snapshot, null, "2026-12-25", "10:00")
        )
        assertFalse(
            "Different time slot on same date must be allowed",
            ClinicRepository.hasAppointmentOverlap(snapshot, null, "2026-12-25", "11:30")
        )
        assertFalse(
            "Same time slot on different date must be allowed",
            ClinicRepository.hasAppointmentOverlap(snapshot, null, "2026-12-26", "10:00")
        )
        assertFalse(
            "Editing the same appointment ID at its own slot must be allowed",
            ClinicRepository.hasAppointmentOverlap(snapshot, "apt_1", "2026-12-25", "10:00")
        )
    }

    @Test
    fun appointmentOverlap_allowsBookingSlotOfCancelledAppointment() = runTest {
        val cancelled = AppointmentCacheEntity(
            id = "apt_cancel", clinicId = "clinic_a", ownerId = "clinic_a", memberUidsCsv = "clinic_a",
            patientId = "pat_1", patientName = "خالد عمر",
            appointmentDate = "2026-12-25", timeSlot = "15:00",
            procedureType = "معاينة", status = AppointmentStatus.CANCELLED.key,
            notes = "", updatedAtMillis = 1L, pendingSync = false
        )
        dao.upsertAppointment(cancelled)

        val snapshot = dao.getAllAppointmentsSnapshot("clinic_a")
        assertFalse(
            "Cancelled appointment must free up its slot for new bookings",
            ClinicRepository.hasAppointmentOverlap(snapshot, null, "2026-12-25", "15:00")
        )
    }

    // -------------------------------------------------------------------------
    // 2. Duplicate Payment & Material Deduction Idempotency Tests
    // -------------------------------------------------------------------------

    @Test
    fun paymentIdempotency_blocksDuplicateWithinWindow_andAllowsDistinctPayments() = runTest {
        val t0 = 1_700_000_000_000L
        val key1 = ClinicRepository.buildPaymentIdempotencyKey("pat_1", 150_000L, PaymentMethod.CASH, "", t0)
        val keyDup = ClinicRepository.buildPaymentIdempotencyKey("pat_1", 150_000L, PaymentMethod.CASH, "", t0 + 5_000L)
        val keyDifferentAmount = ClinicRepository.buildPaymentIdempotencyKey("pat_1", 200_000L, PaymentMethod.CASH, "", t0)
        val keyDifferentMethod = ClinicRepository.buildPaymentIdempotencyKey("pat_1", 150_000L, PaymentMethod.SHAM_CASH, "SC-123", t0)
        val keyAfterWindow = ClinicRepository.buildPaymentIdempotencyKey("pat_1", 150_000L, PaymentMethod.CASH, "", t0 + 20_000L)

        assertTrue("First payment claim must succeed", dao.recordIdempotencyKey(IdempotencyKeyEntity(opKey = key1)) != -1L)
        assertEquals("Duplicate payment inside 15s window must be blocked", -1L, dao.recordIdempotencyKey(IdempotencyKeyEntity(opKey = keyDup)))
        assertTrue("Different amount must be allowed", dao.recordIdempotencyKey(IdempotencyKeyEntity(opKey = keyDifferentAmount)) != -1L)
        assertTrue("Different payment method must be allowed", dao.recordIdempotencyKey(IdempotencyKeyEntity(opKey = keyDifferentMethod)) != -1L)
        assertTrue("Same amount in next time bucket must be allowed", dao.recordIdempotencyKey(IdempotencyKeyEntity(opKey = keyAfterWindow)) != -1L)
    }

    @Test
    fun materialDeduction_blocksDuplicateStockDeductionForSameTreatment() = runTest {
        val first = dao.recordDeduction(
            MaterialDeductionEntity(
                deductionKey = "tr_1:inv_composite",
                treatmentId = "tr_1",
                inventoryItemId = "inv_composite",
                quantityDeducted = 1L
            )
        )
        val duplicate = dao.recordDeduction(
            MaterialDeductionEntity(
                deductionKey = "tr_1:inv_composite",
                treatmentId = "tr_1",
                inventoryItemId = "inv_composite",
                quantityDeducted = 1L
            )
        )
        assertTrue("First deduction must succeed", first != -1L)
        assertEquals("Duplicate deduction for same treatment & material must be blocked", -1L, duplicate)
        assertTrue("Recorded deduction must be discoverable", dao.hasDeduction("tr_1:inv_composite"))
    }

    // -------------------------------------------------------------------------
    // 3. Encrypted Backup & Restore Integrity Tests
    // -------------------------------------------------------------------------

    private fun sampleSnapshot(clinicId: String = "clinic_test"): ClinicBackupSnapshot = ClinicBackupSnapshot(
        clinicId = clinicId,
        createdAtMillis = 1_766_000_000_000L,
        patients = listOf(
            PatientCacheEntity(
                id = "p1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                fileNumber = "CL-1001", archived = false, fullName = "ريم محمد العلي",
                phone = "0944112233", age = 29L, gender = "female",
                allergies = "بنسلين", medicalNotes = "ضغط طبيعي",
                totalChargedSyp = 300_000L, totalPaidSyp = 150_000L,
                updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        appointments = listOf(
            AppointmentCacheEntity(
                id = "a1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                patientId = "p1", patientName = "ريم محمد العلي",
                appointmentDate = "2026-12-23", timeSlot = "11:30",
                procedureType = "علاج عصب", status = "scheduled",
                notes = "سن 16", updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        diagnoses = listOf(
            DiagnosisCacheEntity(
                id = "d1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                patientId = "p1", toothNumber = "16", findings = "تسوس عميق",
                notes = "", doctorUid = clinicId, recordedDate = "2026-12-20",
                updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        treatmentPlans = listOf(
            TreatmentPlanCacheEntity(
                id = "tp1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                patientId = "p1", title = "خطة علاجية أولية", status = "active",
                itemsJson = "[]", doctorUid = clinicId,
                updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        treatments = listOf(
            TreatmentCacheEntity(
                id = "t1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                patientId = "p1", patientName = "ريم محمد العلي", toothNumber = "14",
                diagnosis = "نخر بسيط", procedure = "حشوة كومبوزيت",
                consumedSummary = "كومبوزيت (1)", notes = "", costSyp = 150_000L,
                doctorUid = clinicId, updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        payments = listOf(
            PaymentCacheEntity(
                id = "pay1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                patientId = "p1", patientName = "ريم محمد العلي", amountSyp = 150_000L,
                method = "sham_cash", referenceCode = "SC-9876", notes = "دفعة أولى",
                recordedByUid = clinicId, recordedDate = "2026-12-21",
                updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        expenses = listOf(
            ExpenseCacheEntity(
                id = "e1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                title = "مواد تخدير", category = "supplies", amountSyp = 80_000L,
                paymentStatus = "paid", method = "cash", expenseDate = "2026-12-21",
                notes = "", recordedByUid = clinicId,
                updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        inventory = listOf(
            InventoryCacheEntity(
                id = "i1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                name = "كومبوزيت A2", category = "fillings", quantity = 12L,
                unit = "حقنة", minThreshold = 4L, supplier = "مستودع دمشق",
                updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        invoices = listOf(
            InvoiceCacheEntity(
                id = "inv1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                invoiceNumber = "INV-1001", patientId = "p1", patientName = "ريم محمد العلي",
                description = "معالجة سن 14 و 16", totalSyp = 300_000L, paidSyp = 150_000L,
                status = "partial", invoiceDate = "2026-12-21", notes = "",
                recordedByUid = clinicId, updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        ),
        purchases = listOf(
            PurchaseCacheEntity(
                id = "pur1", clinicId = clinicId, ownerId = clinicId, memberUidsCsv = clinicId,
                inventoryItemId = "i1", itemName = "كومبوزيت A2", quantity = 5L,
                unitCostSyp = 20_000L, totalCostSyp = 100_000L, supplier = "مستودع دمشق",
                method = "cash", purchaseDate = "2026-12-19", notes = "",
                recordedByUid = clinicId, updatedAtMillis = 1_766_000_000_000L, pendingSync = false
            )
        )
    )

    @Test
    fun encryptedBackup_roundTrip_preservesAllEntitiesAndArabicText() {
        val snapshot = sampleSnapshot()
        val encrypted = ClinicBackupHelper.buildBackupJson(snapshot, "StrongPass#2026")

        assertTrue("Envelope must be detected as encrypted", ClinicBackupHelper.isEncryptedBackup(encrypted))
        assertFalse("Arabic patient name must not appear in plaintext ciphertext", encrypted.contains("ريم محمد العلي"))

        val result = ClinicBackupHelper.parseAndVerifyBackup(encrypted, "StrongPass#2026")
        assertTrue("Encrypted backup must decrypt and pass SHA-256 checksum", result.isSuccess)
        val preview = result.getOrThrow()
        assertTrue(preview.wasEncrypted)
        assertTrue(preview.checksumVerified)
        assertEquals(10, preview.totalRecords)
        assertEquals("clinic_test", preview.clinicId)

        val decodedPatients = ClinicBackupHelper.decodePatients(preview.dataObject.optJSONArray("patients"), "clinic_restored")
        assertEquals(1, decodedPatients.size)
        assertEquals("ريم محمد العلي", decodedPatients.first().fullName)
        assertEquals("بنسلين", decodedPatients.first().allergies)
        assertEquals(300_000L, decodedPatients.first().totalChargedSyp)
        assertEquals("clinic_restored", decodedPatients.first().clinicId)
        assertTrue("Restored entities must be marked pendingSync=true", decodedPatients.first().pendingSync)

        val decodedInvoices = ClinicBackupHelper.decodeInvoices(preview.dataObject.optJSONArray("invoices"), "clinic_restored")
        assertEquals("INV-1001", decodedInvoices.first().invoiceNumber)
        assertEquals("partial", decodedInvoices.first().status)
    }

    @Test
    fun encryptedBackup_rejectsWrongPassphraseMissingPassphraseAndTampering() {
        val encrypted = ClinicBackupHelper.buildBackupJson(sampleSnapshot(), "CorrectPass99")

        val missing = ClinicBackupHelper.parseAndVerifyBackup(encrypted, "")
        assertTrue("Missing passphrase must fail", missing.isFailure)

        val wrong = ClinicBackupHelper.parseAndVerifyBackup(encrypted, "WrongPass00")
        assertTrue("Wrong passphrase must fail", wrong.isFailure)

        // Tamper with ciphertext payload byte
        val envObj = JSONObject(encrypted)
        val payload = envObj.getString("payload")
        val flippedChar = if (payload.last() == 'A') 'B' else 'A'
        envObj.put("payload", payload.dropLast(1) + flippedChar)
        val tampered = ClinicBackupHelper.parseAndVerifyBackup(envObj.toString(), "CorrectPass99")
        assertTrue("Tampered AES-GCM ciphertext must fail", tampered.isFailure)
    }

    @Test
    fun plainBackup_verifiesSha256_andRejectsTamperedData() {
        val plain = ClinicBackupHelper.buildBackupJson(sampleSnapshot(), null)
        assertFalse(ClinicBackupHelper.isEncryptedBackup(plain))

        val ok = ClinicBackupHelper.parseAndVerifyBackup(plain, null)
        assertTrue(ok.isSuccess)
        assertEquals(10, ok.getOrThrow().totalRecords)

        // Tamper a patient name inside data without updating sha256
        val obj = JSONObject(plain)
        obj.getJSONObject("data").getJSONArray("patients").getJSONObject(0).put("fullName", "اسم مزوّر")
        val tampered = ClinicBackupHelper.parseAndVerifyBackup(obj.toString(), null)
        assertTrue("SHA-256 checksum mismatch must fail restore", tampered.isFailure)

        assertTrue("Empty content must fail", ClinicBackupHelper.parseAndVerifyBackup("   ", null).isFailure)
    }

    @Test
    fun financeCsvExport_filtersStrictlyByDateRange() {
        val payments = listOf(
            Payment(id = "p_in", patientName = "داخل الفترة", amountSyp = 100_000L, method = "cash", recordedDate = "2026-12-15"),
            Payment(id = "p_out", patientName = "خارج الفترة", amountSyp = 50_000L, method = "sham_cash", recordedDate = "2026-11-01")
        )
        val expenses = listOf(
            ClinicExpense(id = "e_in", title = "كهرباء", category = "utilities", amountSyp = 20_000L, paymentStatus = "paid", expenseDate = "2026-12-16")
        )
        val invoices = listOf(
            ClinicInvoice(id = "i_in", invoiceNumber = "INV-2001", patientName = "ريم", totalSyp = 100_000L, paidSyp = 100_000L, status = "paid", invoiceDate = "2026-12-17")
        )
        val csv = ClinicBackupHelper.exportFinanceReportCsv(payments, expenses, invoices, "2026-12-01", "2026-12-31")
        assertTrue("Finance CSV must start with UTF-8 BOM for Excel", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("داخل الفترة"))
        assertFalse(csv.contains("خارج الفترة"))
        assertTrue(csv.contains("كهرباء"))
        assertTrue(csv.contains("INV-2001"))
    }

    // -------------------------------------------------------------------------
    // 4. WhatsApp Syrian Phone Normalization & Reminder Message Tests
    // -------------------------------------------------------------------------

    @Test
    fun whatsapp_normalizesSyrianAndInternationalPhones() {
        assertEquals("963944123456", WhatsAppHelper.normalizePhoneForWhatsApp("0944123456"))
        assertEquals("963944123456", WhatsAppHelper.normalizePhoneForWhatsApp("0944 123 456"))
        assertEquals("963944123456", WhatsAppHelper.normalizePhoneForWhatsApp("944123456"))
        assertEquals("963944123456", WhatsAppHelper.normalizePhoneForWhatsApp("+963 944-123-456"))
        assertEquals("963944123456", WhatsAppHelper.normalizePhoneForWhatsApp("00963944123456"))
        assertEquals("963944123456", WhatsAppHelper.normalizePhoneForWhatsApp("9630944123456"))
        assertEquals("963944123456", WhatsAppHelper.normalizePhoneForWhatsApp("٠٩٤٤١٢٣٤٥٦"))
        assertEquals("963112233445", WhatsAppHelper.normalizePhoneForWhatsApp("0112233445"))
        assertEquals("4917612345678", WhatsAppHelper.normalizePhoneForWhatsApp("+49 176 12345678"))
        assertNull(WhatsAppHelper.normalizePhoneForWhatsApp("1234"))
        assertNull(WhatsAppHelper.normalizePhoneForWhatsApp(""))
    }

    @Test
    fun syrianMobileValidation_acceptsOnlyExactFormats() {
        assertTrue(WhatsAppHelper.isValidSyrianMobile("+963936375337"))
        assertTrue(WhatsAppHelper.isValidSyrianMobile("+963 936 375 337"))
        assertTrue(WhatsAppHelper.isValidSyrianMobile("+963-936-375-337"))
        assertTrue(WhatsAppHelper.isValidSyrianMobile("+٩٦٣٩٣٦٣٧٥٣٣٧"))

        assertFalse(WhatsAppHelper.isValidSyrianMobile("0936375337"))
        assertFalse(WhatsAppHelper.isValidSyrianMobile("0936-375-337"))
        assertFalse(WhatsAppHelper.isValidSyrianMobile("996"))
        assertFalse(WhatsAppHelper.isValidSyrianMobile("963936375337"))
        assertFalse(WhatsAppHelper.isValidSyrianMobile("+963836375337"))
        assertFalse(WhatsAppHelper.isValidSyrianMobile("+96393637533"))
        assertFalse(WhatsAppHelper.isValidSyrianMobile("+9639363753377"))
        assertFalse(WhatsAppHelper.isValidSyrianMobile(""))
    }

    @Test
    fun whatsapp_buildsBilingualReminderMessages() {
        val apt = Appointment(
            id = "a1",
            patientName = "لينا حسن",
            appointmentDate = "2026-12-25",
            timeSlot = "14:30",
            procedureType = "تنظيف لثة"
        )
        val arMsg = WhatsAppHelper.buildAppointmentReminderMessage(apt, "عيادة الياسمين", isAr = true)
        assertTrue(arMsg.contains("لينا حسن"))
        assertTrue(arMsg.contains("عيادة الياسمين"))
        assertTrue(arMsg.contains("2:30 م"))
        assertTrue(arMsg.contains("تنظيف لثة"))

        val enMsg = WhatsAppHelper.buildAppointmentReminderMessage(apt, "Jasmine Clinic", isAr = false)
        assertTrue(enMsg.contains("Jasmine Clinic"))
        assertTrue(enMsg.contains("2:30 PM"))
        assertTrue(enMsg.contains("friendly reminder"))
    }

    // -------------------------------------------------------------------------
    // 5. Patient CSV Import Validation Tests
    // -------------------------------------------------------------------------

    @Test
    fun csvImport_detectsValidDuplicatesAndErrors() {
        val existing = listOf(
            Patient(id = "p1", fileNumber = "CL-1001", fullName = "سعيد", phone = "0944000111")
        )
        val csv = """
            fileNumber,fullName,phone,age,gender,allergies,medicalNotes
            CL-2001,"علي, دمشق",0955111222,35,male,,
            CL-1001,مريض مكرر برقم الملف,0966222333,22,female,,
            CL-2002,مريض مكرر بالهاتف,+963944000111,40,male,,
            CL-2003,أ,0933,200,unknown,,
        """.trimIndent()

        val preview = ClinicCsvHelper.parseAndValidatePatientsCsv(csv, existing)
        assertEquals(1, preview.validRows.size)
        assertEquals("علي, دمشق", preview.validRows.first().fullName)
        assertEquals(2, preview.duplicateRows.size)
        assertEquals(1, preview.errorRows.size)
        assertNotNull(preview.errorRows.first().error)
    }

    // -------------------------------------------------------------------------
    // 6. Staff PIN Security Tests
    // -------------------------------------------------------------------------

    @Test
    fun staffPinManager_hashesIsolatesRolesAndRejectsWrongOrInvalidPins() {
        val manager = StaffPinManager(context, "clinic_pin_test")
        manager.clearPin(UserRole.DOCTOR)
        manager.clearPin(UserRole.RECEPTIONIST)

        manager.setPin(UserRole.DOCTOR, "4829")
        manager.setPin(UserRole.RECEPTIONIST, "1357")

        assertTrue(manager.verifyPin(UserRole.DOCTOR, "4829"))
        assertFalse(manager.verifyPin(UserRole.DOCTOR, "1357"))
        assertFalse(manager.verifyPin(UserRole.DOCTOR, "0000"))
        assertTrue(manager.verifyPin(UserRole.RECEPTIONIST, "1357"))
        assertFalse(manager.verifyPin(UserRole.RECEPTIONIST, "4829"))

        manager.clearPin(UserRole.RECEPTIONIST)
        assertFalse(manager.isPinSet(UserRole.RECEPTIONIST))
        assertTrue(manager.isPinSet(UserRole.DOCTOR))
    }

    // -------------------------------------------------------------------------
    // 7. Full English Localization Integrity Check
    // -------------------------------------------------------------------------

    @Test
    fun appStrings_englishLocaleContainsNoArabicText() {
        val en = AppStrings(AppLanguage.EN)
        val arabicRegex = Regex("[\\u0600-\\u06FF]")
        val leaks = mutableListOf<String>()
        en.javaClass.declaredMethods
            .filter { it.parameterCount == 0 && it.returnType == String::class.java && it.name.startsWith("get") }
            .forEach { method ->
                val value = method.invoke(en) as? String ?: return@forEach
                if (arabicRegex.containsMatchIn(value)) {
                    leaks.add("${method.name}=$value")
                }
            }
        assertTrue("English AppStrings must not contain Arabic text: $leaks", leaks.isEmpty())
        assertEquals("Try again in 15s", en.pinCooldownMessage(15))
        assertEquals("Move to: Waiting", en.moveToStatus(AppointmentStatus.CHECKED_IN.label(false)))
    }
}
