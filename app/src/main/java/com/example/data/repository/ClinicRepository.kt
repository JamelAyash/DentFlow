package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.firestore.isTransientNetworkError
import com.example.data.local.AppointmentCacheEntity
import com.example.data.local.ClinicLocalDao
import com.example.data.local.InventoryCacheEntity
import com.example.data.local.PatientCacheEntity
import com.example.data.local.PaymentCacheEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.TreatmentCacheEntity
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.Clinic
import com.example.data.model.Gender
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.Patient
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.StaffMember
import com.example.data.model.Treatment
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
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

class ClinicRepository(
    private val db: FirebaseFirestore,
    private val localDao: ClinicLocalDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val syncExecutor = ClinicSyncExecutor(db, localDao)
    val extended = ClinicExtendedRepository(db, localDao, syncExecutor, auth)
    val ledger = ClinicLedgerRepository(db, localDao, syncExecutor, auth)

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول عبر Google أولاً.")

    private fun generateDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    // Local Offline-First Flows (Instant UI reads even without internet)
    fun observeLocalPatients(clinicId: String): Flow<List<Patient>> =
        localDao.observePatients(clinicId).map { list -> list.map { it.toDomain() } }

    fun observeLocalAppointments(clinicId: String): Flow<List<Appointment>> =
        localDao.observeAppointments(clinicId).map { list -> list.map { it.toDomain() } }

    fun observeLocalTreatments(clinicId: String): Flow<List<Treatment>> =
        localDao.observeTreatments(clinicId).map { list -> list.map { it.toDomain() } }

    fun observeLocalPayments(clinicId: String): Flow<List<Payment>> =
        localDao.observePayments(clinicId).map { list -> list.map { it.toDomain() } }

    fun observeLocalInventory(clinicId: String): Flow<List<InventoryItem>> =
        localDao.observeInventory(clinicId).map { list -> list.map { it.toDomain() } }

    fun observePendingQueue(clinicId: String): Flow<List<PendingSyncEntity>> =
        localDao.observePendingQueue(clinicId)

    fun observePendingCount(clinicId: String): Flow<Int> =
        localDao.observePendingCount(clinicId)

    // Bootstrap clinic tenant for v1 single clinic (idempotent, multi-clinic ready)
    suspend fun ensureClinicBootstrapped(
        uid: String,
        displayName: String,
        email: String
    ): Result<Clinic> = try {
        val currentUid = requireUserId()
        check(currentUid == uid) { "تغير الحساب النشط" }

        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        val clinicId = if (userSnap.exists()) {
            userSnap.getString("activeClinicId")?.takeIf { it.isNotBlank() } ?: uid
        } else {
            val profilePayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "activeClinicId" to uid,
                "displayName" to displayName.ifBlank { "طبيبة العيادة" }.take(80),
                "role" to UserRole.DOCTOR.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (email.isNotBlank()) profilePayload["email"] = email.take(160)
            userRef.set(profilePayload).await()
            uid
        }

        val clinicRef = db.collection("clinics").document(clinicId)
        val clinicSnap = clinicRef.get().await()
        val clinic = if (clinicSnap.exists()) {
            clinicSnap.toObject(Clinic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: Clinic(id = clinicId, ownerId = clinicId)
        } else {
            val newClinic = mapOf(
                "ownerId" to uid,
                "name" to "عيادة الياسمين لطب الأسنان",
                "city" to "دمشق",
                "phone" to "0944000000",
                "currency" to "SYP",
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            clinicRef.set(newClinic).await()
            Clinic(
                id = uid,
                ownerId = uid,
                name = "عيادة الياسمين لطب الأسنان",
                city = "دمشق",
                phone = "0944000000",
                currency = "SYP",
                memberUids = listOf(uid)
            )
        }
        Result.success(clinic)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "clinics/$uid")
        Result.failure(e)
    }

    suspend fun updateClinicInfo(clinicId: String, name: String, city: String, phone: String): Result<Unit> =
        try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "name" to name.trim().take(100),
                "city" to city.trim().take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.isNotBlank()) payload["phone"] = phone.trim().take(32)
            db.collection("clinics").document(clinicId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "clinics/$clinicId")
            Result.failure(e)
        }

    fun observeClinic(clinicId: String): Flow<Clinic?> =
        db.collection("clinics").document(clinicId)
            .snapshots()
            .map { it.toObject(Clinic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, "clinics/$clinicId")
                emit(null)
            }

    fun observeStaff(clinicId: String, currentUid: String): Flow<List<StaffMember>> =
        db.collection("clinics").document(clinicId).collection("staff")
            .snapshots()
            .map { snap -> snap.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == currentUid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "clinics/$clinicId/staff")
                emit(emptyList())
            }

    // Mirror cloud streams -> Room cache (aligned with allow list memberUids rule)
    fun observeAndCachePatients(clinicId: String, currentUid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("patients")
            .whereArrayContains("memberUids", currentUid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(Patient::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { p ->
                        if (p.id.isBlank() || localDao.hasPendingForDoc(clinicId, "patients", p.id)) null
                        else PatientCacheEntity(
                            id = p.id, clinicId = p.clinicId, ownerId = p.ownerId,
                            memberUidsCsv = p.memberUids.joinToString(","),
                            fileNumber = p.fileNumber, archived = p.archived,
                            fullName = p.fullName, phone = p.phone, age = p.age, gender = p.gender,
                            allergies = p.allergies, medicalNotes = p.medicalNotes,
                            totalChargedSyp = p.totalChargedSyp, totalPaidSyp = p.totalPaidSyp,
                            updatedAtMillis = (p.updatedAt ?: p.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertPatients(entities)
            }
            .catch { error -> handleStreamError(error, currentUid, "clinics/$clinicId/patients") }

    fun observeAndCacheAppointments(clinicId: String, currentUid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("appointments")
            .whereArrayContains("memberUids", currentUid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(Appointment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { a ->
                        if (a.id.isBlank() || localDao.hasPendingForDoc(clinicId, "appointments", a.id)) null
                        else AppointmentCacheEntity(
                            id = a.id, clinicId = a.clinicId, ownerId = a.ownerId,
                            memberUidsCsv = a.memberUids.joinToString(","),
                            patientId = a.patientId, patientName = a.patientName,
                            appointmentDate = a.appointmentDate, timeSlot = a.timeSlot,
                            procedureType = a.procedureType, status = a.status, notes = a.notes,
                            updatedAtMillis = (a.updatedAt ?: a.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertAppointments(entities)
            }
            .catch { error -> handleStreamError(error, currentUid, "clinics/$clinicId/appointments") }

    fun observeAndCacheTreatments(clinicId: String, currentUid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("treatments")
            .whereArrayContains("memberUids", currentUid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(Treatment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { t ->
                        if (t.id.isBlank() || localDao.hasPendingForDoc(clinicId, "treatments", t.id)) null
                        else TreatmentCacheEntity(
                            id = t.id, clinicId = t.clinicId, ownerId = t.ownerId,
                            memberUidsCsv = t.memberUids.joinToString(","),
                            patientId = t.patientId, patientName = t.patientName,
                            toothNumber = t.toothNumber, diagnosis = t.diagnosis,
                            procedure = t.procedure, consumedSummary = t.consumedSummary,
                            notes = t.notes, costSyp = t.costSyp, doctorUid = t.doctorUid,
                            updatedAtMillis = (t.updatedAt ?: t.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertTreatments(entities)
            }
            .catch { error -> handleStreamError(error, currentUid, "clinics/$clinicId/treatments") }

    fun observeAndCachePayments(clinicId: String, currentUid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("payments")
            .whereArrayContains("memberUids", currentUid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(Payment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { p ->
                        if (p.id.isBlank() || localDao.hasPendingForDoc(clinicId, "payments", p.id)) null
                        else PaymentCacheEntity(
                            id = p.id, clinicId = p.clinicId, ownerId = p.ownerId,
                            memberUidsCsv = p.memberUids.joinToString(","),
                            patientId = p.patientId, patientName = p.patientName,
                            amountSyp = p.amountSyp, method = p.method,
                            referenceCode = p.referenceCode, notes = p.notes,
                            recordedByUid = p.recordedByUid, recordedDate = p.recordedDate,
                            updatedAtMillis = (p.updatedAt ?: p.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertPayments(entities)
            }
            .catch { error -> handleStreamError(error, currentUid, "clinics/$clinicId/payments") }

    fun observeAndCacheInventory(clinicId: String, currentUid: String): Flow<Unit> =
        db.collection("clinics").document(clinicId).collection("inventory")
            .whereArrayContains("memberUids", currentUid)
            .snapshots()
            .map { snap ->
                val entities = snap.toObjects(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .mapNotNull { i ->
                        if (i.id.isBlank() || localDao.hasPendingForDoc(clinicId, "inventory", i.id)) null
                        else InventoryCacheEntity(
                            id = i.id, clinicId = i.clinicId, ownerId = i.ownerId,
                            memberUidsCsv = i.memberUids.joinToString(","),
                            name = i.name, category = i.category, quantity = i.quantity,
                            unit = i.unit, minThreshold = i.minThreshold, supplier = i.supplier,
                            updatedAtMillis = (i.updatedAt ?: i.createdAt)?.toDate()?.time ?: System.currentTimeMillis(),
                            pendingSync = false
                        )
                    }
                if (entities.isNotEmpty()) localDao.upsertInventoryItems(entities)
            }
            .catch { error -> handleStreamError(error, currentUid, "clinics/$clinicId/inventory") }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
        }
    }

    // --- Hybrid Write Operations (Local Immediate + Cloud or Queue) ---
    private suspend fun writeWithOfflineFallback(
        clinicId: String,
        collection: String,
        docId: String,
        operation: String,
        labelAr: String,
        payload: Map<String, Any>,
        canSyncNow: Boolean,
        onSynced: suspend () -> Unit
    ): Result<Boolean> {
        // Returns Result<Boolean> where true = synced to cloud immediately, false = queued offline
        if (!canSyncNow) {
            syncExecutor.enqueue(clinicId, collection, docId, operation, labelAr, payload)
            return Result.success(false)
        }
        val docRef = db.collection("clinics").document(clinicId).collection(collection).document(docId)
        return try {
            when (operation) {
                "CREATE" -> docRef.set(payload).await()
                "UPDATE" -> docRef.update(payload).await()
                "DELETE" -> docRef.delete().await()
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
                val opType = when (operation) {
                    "CREATE" -> OperationType.CREATE
                    "UPDATE" -> OperationType.UPDATE
                    "DELETE" -> OperationType.DELETE
                    else -> OperationType.WRITE
                }
                handleFirestoreError(e, opType, docRef.path)
                Result.failure(e)
            }
        }
    }

    suspend fun savePatient(
        clinicId: String,
        memberUids: List<String>,
        existingId: String?,
        fullName: String,
        phone: String,
        age: Long,
        gender: Gender,
        allergies: String,
        medicalNotes: String,
        actorName: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUserId()
        val id = existingId ?: generateDocId("pat")
        val existing = localDao.getPatientById(id)
        val safeName = fullName.trim().take(100)
        val safePhone = phone.trim().take(24)
        val safeAge = age.coerceIn(0L, 125L)
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val fileNo = existing?.fileNumber?.takeIf { it.isNotBlank() }
            ?: "CL-${1001 + localDao.getAllPatientsSnapshot(clinicId).size}"
        val isArchived = existing?.archived ?: false
        val now = System.currentTimeMillis()

        localDao.upsertPatient(
            PatientCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                fileNumber = fileNo, archived = isArchived,
                fullName = safeName, phone = safePhone, age = safeAge, gender = gender.key,
                allergies = allergies.trim().take(300), medicalNotes = medicalNotes.trim().take(1000),
                totalChargedSyp = existing?.totalChargedSyp ?: 0L,
                totalPaidSyp = existing?.totalPaidSyp ?: 0L,
                updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "fileNumber" to fileNo,
            "archived" to isArchived,
            "fullName" to safeName,
            "phone" to safePhone,
            "age" to safeAge,
            "gender" to gender.key,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (allergies.isNotBlank()) payload["allergies"] = allergies.trim().take(300)
        if (medicalNotes.isNotBlank()) payload["medicalNotes"] = medicalNotes.trim().take(1000)

        if (existingId == null) {
            payload["clinicId"] = clinicId
            payload["ownerId"] = clinicId
            payload["memberUids"] = safeMembers
            payload["totalChargedSyp"] = 0L
            payload["totalPaidSyp"] = 0L
            payload["createdAt"] = FieldValue.serverTimestamp()
        }

        val res = writeWithOfflineFallback(
            clinicId, "patients", id,
            if (existingId == null) "CREATE" else "UPDATE",
            if (existingId == null) "إضافة مريض: $safeName" else "تعديل بيانات: $safeName",
            payload, canSyncNow
        ) { localDao.markPatientSynced(id) }

        extended.logAudit(
            clinicId, safeMembers, id,
            if (existingId == null) "create" else "update",
            actorName,
            if (existingId == null) "إنشاء ملف المريض $safeName ($fileNo)" else "تعديل بيانات المريض $safeName",
            canSyncNow
        )
        return res
    }

    suspend fun saveAppointment(
        clinicId: String,
        memberUids: List<String>,
        existingId: String?,
        patientId: String,
        patientName: String,
        dateIso: String,
        timeSlot: String,
        procedureType: String,
        status: AppointmentStatus,
        notes: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUserId()
        // Prevent overlapping non-cancelled appointments on the same date & time slot
        val overlap = hasAppointmentOverlap(
            appointments = localDao.getAllAppointmentsSnapshot(clinicId),
            existingId = existingId,
            dateIso = dateIso,
            timeSlot = timeSlot
        )
        if (overlap) {
            return Result.failure(IllegalStateException("يوجد موعد آخر محجوز في نفس التاريخ والوقت ($dateIso • $timeSlot)"))
        }
        val id = existingId ?: generateDocId("apt")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeProc = procedureType.trim().take(80)
        val now = System.currentTimeMillis()

        localDao.upsertAppointment(
            AppointmentCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                patientId = patientId, patientName = patientName.take(100),
                appointmentDate = dateIso, timeSlot = timeSlot,
                procedureType = safeProc, status = status.key,
                notes = notes.trim().take(500), updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "patientId" to patientId,
            "patientName" to patientName.take(100),
            "appointmentDate" to dateIso,
            "timeSlot" to timeSlot,
            "procedureType" to safeProc,
            "status" to status.key,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (notes.isNotBlank()) payload["notes"] = notes.trim().take(500)
        if (existingId == null) {
            payload["clinicId"] = clinicId
            payload["ownerId"] = clinicId
            payload["memberUids"] = safeMembers
            payload["createdAt"] = FieldValue.serverTimestamp()
        }

        return writeWithOfflineFallback(
            clinicId, "appointments", id,
            if (existingId == null) "CREATE" else "UPDATE",
            "موعد: $patientName ($timeSlot)",
            payload, canSyncNow
        ) { localDao.markAppointmentSynced(id) }
    }

    suspend fun updateAppointmentStatus(
        clinicId: String,
        appointment: Appointment,
        newStatus: AppointmentStatus,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUserId()
        localDao.upsertAppointment(
            AppointmentCacheEntity(
                id = appointment.id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = appointment.memberUids.joinToString(","),
                patientId = appointment.patientId, patientName = appointment.patientName,
                appointmentDate = appointment.appointmentDate, timeSlot = appointment.timeSlot,
                procedureType = appointment.procedureType, status = newStatus.key,
                notes = appointment.notes, updatedAtMillis = System.currentTimeMillis(),
                pendingSync = true
            )
        )
        val payload = mapOf<String, Any>(
            "status" to newStatus.key,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return writeWithOfflineFallback(
            clinicId, "appointments", appointment.id, "UPDATE",
            "تحديث حالة موعد: ${appointment.patientName}",
            payload, canSyncNow
        ) { localDao.markAppointmentSynced(appointment.id) }
    }

    suspend fun addTreatment(
        clinicId: String,
        memberUids: List<String>,
        patient: Patient,
        toothNumber: String,
        diagnosis: String,
        procedure: String,
        costSyp: Long,
        notes: String,
        consumedMaterials: List<ConsumedMaterialRequest> = emptyList(),
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUserId()
        val id = generateDocId("tr")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeCost = costSyp.coerceIn(0L, 1_000_000_000L)
        val now = System.currentTimeMillis()

        // Safe duplicate-free, non-negative material deduction before persisting executed treatment
        val consumedSummary = if (consumedMaterials.isNotEmpty()) {
            val deductRes = extended.deductMaterialsForTreatment(clinicId, id, consumedMaterials, canSyncNow)
            if (deductRes.isFailure) {
                return Result.failure(deductRes.exceptionOrNull() ?: IllegalStateException("خطأ في خصم المخزون"))
            }
            deductRes.getOrDefault("").take(400)
        } else ""

        localDao.upsertTreatment(
            TreatmentCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                patientId = patient.id, patientName = patient.fullName,
                toothNumber = toothNumber.trim().take(20),
                diagnosis = diagnosis.trim().take(200),
                procedure = procedure.trim().take(200),
                consumedSummary = consumedSummary,
                notes = notes.trim().take(1000),
                costSyp = safeCost, doctorUid = uid, updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "clinicId" to clinicId,
            "ownerId" to clinicId,
            "memberUids" to safeMembers,
            "patientId" to patient.id,
            "patientName" to patient.fullName.take(100),
            "toothNumber" to toothNumber.trim().take(20),
            "diagnosis" to diagnosis.trim().take(200),
            "procedure" to procedure.trim().take(200),
            "costSyp" to safeCost,
            "doctorUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (consumedSummary.isNotBlank()) payload["consumedSummary"] = consumedSummary
        if (notes.isNotBlank()) payload["notes"] = notes.trim().take(1000)

        val trRes = writeWithOfflineFallback(
            clinicId, "treatments", id, "CREATE",
            "علاج: ${patient.fullName} (سن $toothNumber)", payload, canSyncNow
        ) { localDao.markTreatmentSynced(id) }

        if (safeCost > 0L) {
            val newCharged = patient.totalChargedSyp + safeCost
            localDao.upsertPatient(
                PatientCacheEntity(
                    id = patient.id, clinicId = clinicId, ownerId = clinicId,
                    memberUidsCsv = safeMembers.joinToString(","),
                    fileNumber = patient.fileNumber, archived = patient.archived,
                    fullName = patient.fullName, phone = patient.phone, age = patient.age,
                    gender = patient.gender, allergies = patient.allergies,
                    medicalNotes = patient.medicalNotes, totalChargedSyp = newCharged,
                    totalPaidSyp = patient.totalPaidSyp, updatedAtMillis = now, pendingSync = true
                )
            )
            writeWithOfflineFallback(
                clinicId, "patients", patient.id, "UPDATE",
                "تحديث رصيد المريض: ${patient.fullName}",
                mapOf("totalChargedSyp" to newCharged, "updatedAt" to FieldValue.serverTimestamp()),
                canSyncNow
            ) { localDao.markPatientSynced(patient.id) }
        }
        return trRes
    }

    suspend fun recordPayment(
        clinicId: String,
        memberUids: List<String>,
        patient: Patient,
        amountSyp: Long,
        method: PaymentMethod,
        referenceCode: String,
        notes: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        val uid = requireUserId()
        val payOpKey = buildPaymentIdempotencyKey(
            patientId = patient.id,
            amountSyp = amountSyp,
            method = method,
            referenceCode = referenceCode,
            nowMillis = System.currentTimeMillis()
        )
        if (!ledger.tryClaimIdempotencyKey(payOpKey)) {
            return Result.failure(IllegalStateException("تم تسجيل نفس الدفعة قبل لحظات (منع التكرار)"))
        }
        val id = generateDocId("pay")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeAmount = amountSyp.coerceIn(1L, 1_000_000_000L)
        val today = ClinicDateUtils.todayIso()
        val now = System.currentTimeMillis()

        localDao.upsertPayment(
            PaymentCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                patientId = patient.id, patientName = patient.fullName,
                amountSyp = safeAmount, method = method.key,
                referenceCode = referenceCode.trim().take(64),
                notes = notes.trim().take(400),
                recordedByUid = uid, recordedDate = today,
                updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "clinicId" to clinicId,
            "ownerId" to clinicId,
            "memberUids" to safeMembers,
            "patientId" to patient.id,
            "patientName" to patient.fullName.take(100),
            "amountSyp" to safeAmount,
            "method" to method.key,
            "recordedByUid" to uid,
            "recordedDate" to today,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (referenceCode.isNotBlank() && method == PaymentMethod.SHAM_CASH) {
            payload["referenceCode"] = referenceCode.trim().take(64)
        }
        if (notes.isNotBlank()) payload["notes"] = notes.trim().take(400)

        val payRes = writeWithOfflineFallback(
            clinicId, "payments", id, "CREATE",
            "دفعة (${method.labelAr}): ${patient.fullName}", payload, canSyncNow
        ) { localDao.markPaymentSynced(id) }

        val newPaid = patient.totalPaidSyp + safeAmount
        localDao.upsertPatient(
            PatientCacheEntity(
                id = patient.id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                fileNumber = patient.fileNumber, archived = patient.archived,
                fullName = patient.fullName, phone = patient.phone, age = patient.age,
                gender = patient.gender, allergies = patient.allergies,
                medicalNotes = patient.medicalNotes, totalChargedSyp = patient.totalChargedSyp,
                totalPaidSyp = newPaid, updatedAtMillis = now, pendingSync = true
            )
        )
        writeWithOfflineFallback(
            clinicId, "patients", patient.id, "UPDATE",
            "تحديث مدفوعات: ${patient.fullName}",
            mapOf("totalPaidSyp" to newPaid, "updatedAt" to FieldValue.serverTimestamp()),
            canSyncNow
        ) { localDao.markPatientSynced(patient.id) }

        return payRes
    }

    suspend fun saveInventoryItem(
        clinicId: String,
        memberUids: List<String>,
        existingId: String?,
        name: String,
        category: InventoryCategory,
        quantity: Long,
        unit: String,
        minThreshold: Long,
        supplier: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUserId()
        val id = existingId ?: generateDocId("inv")
        val safeMembers = (memberUids + clinicId).distinct().take(10)
        val safeName = name.trim().take(100)
        val safeQty = quantity.coerceIn(0L, 100_000L)
        val safeMin = minThreshold.coerceIn(0L, 10_000L)
        val safeUnit = unit.trim().ifBlank { "قطعة" }.take(30)
        val now = System.currentTimeMillis()

        localDao.upsertInventoryItem(
            InventoryCacheEntity(
                id = id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = safeMembers.joinToString(","),
                name = safeName, category = category.key, quantity = safeQty,
                unit = safeUnit, minThreshold = safeMin, supplier = supplier.trim().take(100),
                updatedAtMillis = now, pendingSync = true
            )
        )

        val payload = mutableMapOf<String, Any>(
            "name" to safeName,
            "category" to category.key,
            "quantity" to safeQty,
            "unit" to safeUnit,
            "minThreshold" to safeMin,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (supplier.isNotBlank()) payload["supplier"] = supplier.trim().take(100)
        if (existingId == null) {
            payload["clinicId"] = clinicId
            payload["ownerId"] = clinicId
            payload["memberUids"] = safeMembers
            payload["createdAt"] = FieldValue.serverTimestamp()
        }

        return writeWithOfflineFallback(
            clinicId, "inventory", id,
            if (existingId == null) "CREATE" else "UPDATE",
            "مادة مخزون: $safeName", payload, canSyncNow
        ) { localDao.markInventorySynced(id) }
    }

    suspend fun adjustInventoryQuantity(
        clinicId: String,
        item: InventoryItem,
        delta: Long,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUserId()
        val newQty = (item.quantity + delta).coerceIn(0L, 100_000L)
        localDao.upsertInventoryItem(
            InventoryCacheEntity(
                id = item.id, clinicId = clinicId, ownerId = clinicId,
                memberUidsCsv = item.memberUids.joinToString(","),
                name = item.name, category = item.category, quantity = newQty,
                unit = item.unit, minThreshold = item.minThreshold, supplier = item.supplier,
                updatedAtMillis = System.currentTimeMillis(), pendingSync = true
            )
        )
        return writeWithOfflineFallback(
            clinicId, "inventory", item.id, "UPDATE",
            "تعديل كمية: ${item.name}",
            mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp()),
            canSyncNow
        ) { localDao.markInventorySynced(item.id) }
    }

    suspend fun deleteDocument(
        clinicId: String,
        collection: String,
        docId: String,
        labelAr: String,
        canSyncNow: Boolean
    ): Result<Boolean> {
        requireUserId()
        when (collection) {
            "patients" -> localDao.deletePatient(docId)
            "appointments" -> localDao.deleteAppointment(docId)
            "diagnoses" -> localDao.deleteDiagnosis(docId)
            "treatment_plans" -> localDao.deleteTreatmentPlan(docId)
            "treatments" -> localDao.deleteTreatment(docId)
            "payments" -> localDao.deletePayment(docId)
            "expenses" -> localDao.deleteExpense(docId)
            "attachments" -> localDao.deleteAttachment(docId)
            "inventory" -> localDao.deleteInventoryItem(docId)
        }
        return writeWithOfflineFallback(
            clinicId, collection, docId, "DELETE", "حذف: $labelAr",
            emptyMap(), canSyncNow
        ) {}
    }

    suspend fun addStaffMember(
        clinicId: String,
        memberUid: String,
        displayName: String,
        email: String,
        role: UserRole
    ): Result<Unit> = try {
        requireUserId()
        val cleanUid = memberUid.trim()
        require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{4,128}$"))) { "معرّف الموظف غير صالح" }
        val payload = mutableMapOf<String, Any>(
            "userId" to cleanUid,
            "clinicId" to clinicId,
            "ownerId" to clinicId,
            "displayName" to displayName.trim().take(80),
            "role" to role.key,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (email.isNotBlank()) payload["email"] = email.trim().take(160)
        db.collection("clinics").document(clinicId).collection("staff").document(cleanUid).set(payload).await()
        db.collection("clinics").document(clinicId).update(
            mapOf(
                "memberUids" to FieldValue.arrayUnion(cleanUid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "clinics/$clinicId/staff/$memberUid")
        Result.failure(e)
    }

    suspend fun syncPendingQueue(clinicId: String): ClinicSyncExecutor.SyncSummary =
        syncExecutor.drainQueue(clinicId)

    companion object {
        const val PAYMENT_DEDUP_WINDOW_MS = 15_000L

        fun hasAppointmentOverlap(
            appointments: List<AppointmentCacheEntity>,
            existingId: String?,
            dateIso: String,
            timeSlot: String
        ): Boolean = appointments.any { apt ->
            apt.id != existingId &&
                apt.status != AppointmentStatus.CANCELLED.key &&
                apt.appointmentDate == dateIso &&
                apt.timeSlot == timeSlot
        }

        fun buildPaymentIdempotencyKey(
            patientId: String,
            amountSyp: Long,
            method: PaymentMethod,
            referenceCode: String,
            nowMillis: Long
        ): String {
            val bucket = nowMillis / PAYMENT_DEDUP_WINDOW_MS
            return "pay_${patientId}_${amountSyp}_${method.key}_${referenceCode.trim()}_$bucket"
        }
    }
}
