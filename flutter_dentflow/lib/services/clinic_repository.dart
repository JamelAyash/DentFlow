import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:uuid/uuid.dart';

import '../core/utils/clinic_formatters.dart';
import '../core/utils/csv_helper.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import 'local_cache_service.dart';

class SyncSummary {
  final int syncedCount;
  final int failedCount;
  final String? lastErrorMessage;

  const SyncSummary({
    required this.syncedCount,
    required this.failedCount,
    this.lastErrorMessage,
  });
}

class ClinicRepository {
  static const String _serverTsSentinel = '__DENTFLOW_SERVER_TS__';
  static const int paymentDedupWindowMs = 15000;

  final FirebaseFirestore _db;
  final FirebaseAuth _auth;
  final LocalCacheService cache;
  final Uuid _uuid = const Uuid();
  final Map<String, int> _idempotencyKeys = {};

  ClinicRepository({
    required FirebaseFirestore db,
    required FirebaseAuth auth,
    required this.cache,
  })  : _db = db,
        _auth = auth;

  String _requireUserId() {
    final uid = _auth.currentUser?.uid;
    if (uid == null || uid.isEmpty) {
      throw StateError('يجب تسجيل الدخول عبر Google أولاً.');
    }
    return uid;
  }

  String _generateDocId(String prefix) =>
      '${prefix}_${_uuid.v4().replaceAll('-', '').substring(0, 16)}';

  DocumentReference<Map<String, dynamic>> _clinicDoc(String clinicId) =>
      _db.collection('clinics').doc(clinicId);

  CollectionReference<Map<String, dynamic>> _col(String clinicId, String name) =>
      _clinicDoc(clinicId).collection(name);

  // --- Idempotency & Overlap Helpers (unit-testable pure functions) ---
  static bool hasAppointmentOverlap({
    required List<Appointment> appointments,
    String? existingId,
    required String dateIso,
    required String timeSlot,
  }) {
    return appointments.any((apt) =>
        apt.id != existingId &&
        apt.status != AppointmentStatus.cancelled.key &&
        apt.appointmentDate == dateIso &&
        apt.timeSlot == timeSlot);
  }

  static String buildPaymentIdempotencyKey({
    required String patientId,
    required int amountSyp,
    required PaymentMethod method,
    required String referenceCode,
    required int nowMillis,
  }) {
    final bucket = nowMillis ~/ paymentDedupWindowMs;
    return 'pay_${patientId}_${amountSyp}_${method.key}_${referenceCode.trim()}_$bucket';
  }

  bool tryClaimIdempotencyKey(String key) {
    final now = DateTime.now().millisecondsSinceEpoch;
    _idempotencyKeys.removeWhere((_, ts) => now - ts > paymentDedupWindowMs * 2);
    if (_idempotencyKeys.containsKey(key)) return false;
    _idempotencyKeys[key] = now;
    return true;
  }

  // --- Bootstrap Clinic ---
  Future<Clinic> ensureClinicBootstrapped({
    required String uid,
    required String displayName,
    required String email,
  }) async {
    final currentUid = _requireUserId();
    if (currentUid != uid) throw StateError('تغير الحساب النشط');

    final userRef = _db.collection('users').doc(uid);
    final userSnap = await userRef.get();
    String clinicId = uid;

    if (userSnap.exists) {
      final raw = userSnap.data()?['activeClinicId'] as String?;
      if (raw != null && raw.trim().isNotEmpty) {
        clinicId = raw.trim();
      }
    } else {
      final profile = <String, dynamic>{
        'userId': uid,
        'activeClinicId': uid,
        'displayName':
            displayName.trim().isNotEmpty ? displayName.trim() : 'طبيبة العيادة',
        'role': UserRole.doctor.key,
        'createdAt': FieldValue.serverTimestamp(),
        'updatedAt': FieldValue.serverTimestamp(),
      };
      if (email.trim().isNotEmpty) profile['email'] = email.trim();
      await userRef.set(profile);
    }

    final clinicSnap = await _clinicDoc(clinicId).get();
    if (clinicSnap.exists && clinicSnap.data() != null) {
      return Clinic.fromMap(clinicId, clinicSnap.data()!);
    }

    const defaultClinicName = 'عيادة DentFlow لطب الأسنان';
    await _clinicDoc(clinicId).set({
      'ownerId': uid,
      'name': defaultClinicName,
      'city': 'دمشق',
      'phone': '+963944000000',
      'currency': 'SYP',
      'memberUids': [uid],
      'createdAt': FieldValue.serverTimestamp(),
      'updatedAt': FieldValue.serverTimestamp(),
    });
    return Clinic(
      id: clinicId,
      ownerId: uid,
      name: defaultClinicName,
      city: 'دمشق',
      phone: '+963944000000',
      currency: 'SYP',
      memberUids: [uid],
    );
  }

  Future<void> updateClinicInfo({
    required String clinicId,
    required String name,
    required String city,
    required String phone,
  }) async {
    _requireUserId();
    final payload = <String, dynamic>{
      'name': name.trim(),
      'city': city.trim(),
      'updatedAt': FieldValue.serverTimestamp(),
    };
    if (phone.trim().isNotEmpty) payload['phone'] = phone.trim();
    await _clinicDoc(clinicId).update(payload);
  }

  // --- Cloud Realtime Streams ---
  Stream<Clinic?> watchClinic(String clinicId) => _clinicDoc(clinicId)
      .snapshots()
      .map((snap) => snap.exists && snap.data() != null
          ? Clinic.fromMap(snap.id, snap.data()!)
          : null);

  Stream<List<Map<String, dynamic>>> watchCollection(
    String clinicId,
    String collection,
    String currentUid,
  ) {
    return _col(clinicId, collection)
        .where('memberUids', arrayContains: currentUid)
        .snapshots()
        .map((snap) {
      final list = <Map<String, dynamic>>[];
      for (final doc in snap.docs) {
        if (cache.hasPendingForDoc(clinicId, collection, doc.id)) continue;
        final raw = Map<String, dynamic>.from(doc.data());
        // Strip Firestore Timestamps before JSON serialization
        raw.remove('createdAt');
        raw.remove('updatedAt');
        raw['id'] = doc.id;
        raw['pendingSync'] = false;
        list.add(raw);
      }
      return list;
    });
  }

  // --- Offline Fallback Queue ---
  Map<String, dynamic> _hydrateServerTimestamps(Map<String, dynamic> input) {
    final result = <String, dynamic>{};
    input.forEach((k, v) {
      result[k] = v == _serverTsSentinel ? FieldValue.serverTimestamp() : v;
    });
    return result;
  }

  bool _isTransientError(Object e) {
    if (e is FirebaseException) {
      return e.code == 'unavailable' ||
          e.code == 'deadline-exceeded' ||
          e.code == 'network-request-failed';
    }
    return false;
  }

  Future<bool> _writeWithOfflineFallback({
    required String clinicId,
    required String collection,
    required String docId,
    required String operation, // CREATE | UPDATE | DELETE
    required String labelAr,
    required Map<String, dynamic> jsonSafePayload,
    required bool canSyncNow,
  }) async {
    Future<void> enqueue() async {
      final q = cache.loadQueue(clinicId);
      q.removeWhere((op) => op.collection == collection && op.docId == docId);
      q.add(PendingSyncOperation(
        id: _generateDocId('op'),
        clinicId: clinicId,
        collection: collection,
        docId: docId,
        operation: operation,
        labelAr: labelAr,
        payload: jsonSafePayload,
        createdAtMillis: DateTime.now().millisecondsSinceEpoch,
      ));
      await cache.saveQueue(clinicId, q);
    }

    if (!canSyncNow) {
      await enqueue();
      return false;
    }

    final docRef = _col(clinicId, collection).doc(docId);
    final hydrated = _hydrateServerTimestamps(jsonSafePayload);
    try {
      if (operation == 'CREATE') {
        await docRef.set(hydrated);
      } else if (operation == 'UPDATE') {
        await docRef.update(hydrated);
      } else if (operation == 'DELETE') {
        await docRef.delete();
      }
      return true;
    } catch (e) {
      if (_isTransientError(e)) {
        await enqueue();
        return false;
      }
      rethrow;
    }
  }

  Future<SyncSummary> syncPendingQueue(String clinicId) async {
    final queue = cache.loadQueue(clinicId);
    if (queue.isEmpty) {
      return const SyncSummary(syncedCount: 0, failedCount: 0);
    }

    var synced = 0;
    var failed = 0;
    String? lastError;
    final remaining = <PendingSyncOperation>[];

    for (final op in queue) {
      try {
        final ref = _col(clinicId, op.collection).doc(op.docId);
        final hydrated = _hydrateServerTimestamps(op.payload);
        if (op.operation == 'CREATE') {
          await ref.set(hydrated);
        } else if (op.operation == 'UPDATE') {
          await ref.update(hydrated);
        } else if (op.operation == 'DELETE') {
          await ref.delete();
        }
        synced++;
      } catch (e) {
        failed++;
        lastError = e.toString();
        remaining.add(op);
      }
    }

    await cache.saveQueue(clinicId, remaining);
    return SyncSummary(
      syncedCount: synced,
      failedCount: failed,
      lastErrorMessage: lastError,
    );
  }

  // --- Patients ---
  Future<({Patient patient, bool synced})> savePatient({
    required String clinicId,
    required List<String> memberUids,
    required List<Patient> currentPatients,
    Patient? existing,
    required String fullName,
    required String phone,
    required int age,
    required Gender gender,
    required String allergies,
    required String medicalNotes,
    required String actorName,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    final id = existing?.id ?? _generateDocId('pat');
    final safeMembers = {...memberUids, clinicId}.toList();
    final fileNo = (existing?.fileNumber.isNotEmpty ?? false)
        ? existing!.fileNumber
        : 'CL-${1001 + currentPatients.length}';

    final payload = <String, dynamic>{
      'fileNumber': fileNo,
      'archived': existing?.archived ?? false,
      'fullName': fullName.trim(),
      'phone': phone.trim(),
      'age': age.clamp(0, 125),
      'gender': gender.key,
      'allergies': allergies.trim(),
      'medicalNotes': medicalNotes.trim(),
      'updatedAt': _serverTsSentinel,
    };
    if (existing == null) {
      payload.addAll({
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'totalChargedSyp': 0,
        'totalPaidSyp': 0,
        'createdAt': _serverTsSentinel,
      });
    }

    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'patients',
      docId: id,
      operation: existing == null ? 'CREATE' : 'UPDATE',
      labelAr: existing == null
          ? 'إضافة مريض: ${fullName.trim()}'
          : 'تعديل بيانات: ${fullName.trim()}',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );

    await logPatientAudit(
      clinicId: clinicId,
      memberUids: safeMembers,
      patientId: id,
      action: existing == null ? 'create' : 'update',
      actorName: actorName,
      details: existing == null
          ? 'إنشاء ملف المريض ${fullName.trim()} ($fileNo)'
          : 'تعديل بيانات المريض ${fullName.trim()}',
      canSyncNow: canSyncNow,
    );

    final model = Patient(
      id: id,
      clinicId: clinicId,
      ownerId: clinicId,
      memberUids: safeMembers,
      fileNumber: fileNo,
      archived: existing?.archived ?? false,
      fullName: fullName.trim(),
      phone: phone.trim(),
      age: age.clamp(0, 125),
      gender: gender.key,
      allergies: allergies.trim(),
      medicalNotes: medicalNotes.trim(),
      totalChargedSyp: existing?.totalChargedSyp ?? 0,
      totalPaidSyp: existing?.totalPaidSyp ?? 0,
      pendingSync: !synced,
    );
    return (patient: model, synced: synced);
  }

  Future<bool> setPatientArchived({
    required String clinicId,
    required Patient patient,
    required bool archived,
    required String actorName,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'patients',
      docId: patient.id,
      operation: 'UPDATE',
      labelAr: archived ? 'أرشفة: ${patient.fullName}' : 'تفعيل: ${patient.fullName}',
      jsonSafePayload: {
        'archived': archived,
        'updatedAt': _serverTsSentinel,
      },
      canSyncNow: canSyncNow,
    );
    await logPatientAudit(
      clinicId: clinicId,
      memberUids: patient.memberUids,
      patientId: patient.id,
      action: archived ? 'archive' : 'reactivate',
      actorName: actorName,
      details: archived ? 'أرشفة ملف ${patient.fullName}' : 'إعادة تفعيل ملف ${patient.fullName}',
      canSyncNow: canSyncNow,
    );
    return synced;
  }

  Future<int> bulkImportPatients({
    required String clinicId,
    required List<String> memberUids,
    required List<Patient> existingPatients,
    required List<CsvImportRow> rows,
    required String actorName,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    var count = 0;
    final list = List<Patient>.from(existingPatients);
    for (final row in rows) {
      final res = await savePatient(
        clinicId: clinicId,
        memberUids: memberUids,
        currentPatients: list,
        fullName: row.fullName,
        phone: row.phone,
        age: row.age,
        gender: row.gender,
        allergies: row.allergies,
        medicalNotes: row.medicalNotes,
        actorName: actorName,
        canSyncNow: canSyncNow,
      );
      list.add(res.patient);
      count++;
    }
    return count;
  }

  // --- Appointments ---
  Future<({Appointment appointment, bool synced})> saveAppointment({
    required String clinicId,
    required List<String> memberUids,
    required List<Appointment> currentAppointments,
    Appointment? existing,
    required Patient patient,
    required String dateIso,
    required String timeSlot,
    required String procedureType,
    required AppointmentStatus status,
    required String notes,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    if (hasAppointmentOverlap(
      appointments: currentAppointments,
      existingId: existing?.id,
      dateIso: dateIso,
      timeSlot: timeSlot,
    )) {
      throw StateError(
        'يوجد موعد آخر محجوز في نفس التاريخ والوقت ($dateIso • $timeSlot)',
      );
    }

    final id = existing?.id ?? _generateDocId('apt');
    final safeMembers = {...memberUids, clinicId}.toList();
    final payload = <String, dynamic>{
      'patientId': patient.id,
      'patientName': patient.fullName,
      'appointmentDate': dateIso,
      'timeSlot': timeSlot,
      'procedureType': procedureType.trim(),
      'status': status.key,
      'notes': notes.trim(),
      'updatedAt': _serverTsSentinel,
    };
    if (existing == null) {
      payload.addAll({
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'createdAt': _serverTsSentinel,
      });
    }

    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'appointments',
      docId: id,
      operation: existing == null ? 'CREATE' : 'UPDATE',
      labelAr: 'موعد: ${patient.fullName} ($timeSlot)',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );

    final model = Appointment(
      id: id,
      clinicId: clinicId,
      ownerId: clinicId,
      memberUids: safeMembers,
      patientId: patient.id,
      patientName: patient.fullName,
      appointmentDate: dateIso,
      timeSlot: timeSlot,
      procedureType: procedureType.trim(),
      status: status.key,
      notes: notes.trim(),
      pendingSync: !synced,
    );
    return (appointment: model, synced: synced);
  }

  Future<bool> updateAppointmentStatus({
    required String clinicId,
    required Appointment appointment,
    required AppointmentStatus newStatus,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    return _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'appointments',
      docId: appointment.id,
      operation: 'UPDATE',
      labelAr: 'تحديث حالة موعد: ${appointment.patientName}',
      jsonSafePayload: {
        'status': newStatus.key,
        'updatedAt': _serverTsSentinel,
      },
      canSyncNow: canSyncNow,
    );
  }

  // --- Diagnoses, Plans & Treatments ---
  Future<({DiagnosisRecord record, bool synced})> saveDiagnosis({
    required String clinicId,
    required List<String> memberUids,
    DiagnosisRecord? existing,
    required String patientId,
    required String toothNumber,
    required String findings,
    required String notes,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = existing?.id ?? _generateDocId('diag');
    final safeMembers = {...memberUids, clinicId}.toList();
    final dateIso = existing?.recordedDate ?? ClinicDateUtils.todayIso();
    final payload = <String, dynamic>{
      'patientId': patientId,
      'toothNumber': toothNumber.trim(),
      'findings': findings.trim(),
      'notes': notes.trim(),
      'doctorUid': uid,
      'recordedDate': dateIso,
      'updatedAt': _serverTsSentinel,
    };
    if (existing == null) {
      payload.addAll({
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'createdAt': _serverTsSentinel,
      });
    }
    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'diagnoses',
      docId: id,
      operation: existing == null ? 'CREATE' : 'UPDATE',
      labelAr: 'تشخيص سن $toothNumber',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );
    return (
      record: DiagnosisRecord(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        patientId: patientId,
        toothNumber: toothNumber.trim(),
        findings: findings.trim(),
        notes: notes.trim(),
        doctorUid: uid,
        recordedDate: dateIso,
        pendingSync: !synced,
      ),
      synced: synced,
    );
  }

  Future<({TreatmentPlan plan, bool synced})> saveTreatmentPlan({
    required String clinicId,
    required List<String> memberUids,
    TreatmentPlan? existing,
    required String patientId,
    required String title,
    required List<TreatmentPlanItem> items,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = existing?.id ?? _generateDocId('plan');
    final safeMembers = {...memberUids, clinicId}.toList();
    final allClosed = items.isNotEmpty &&
        items.every((i) =>
            i.status == PlanItemStatus.completed.key ||
            i.status == PlanItemStatus.cancelled.key);
    final status = allClosed ? 'completed' : 'active';
    final payload = <String, dynamic>{
      'patientId': patientId,
      'title': title.trim(),
      'status': status,
      'items': items.map((e) => e.toMap()).toList(),
      'doctorUid': uid,
      'updatedAt': _serverTsSentinel,
    };
    if (existing == null) {
      payload.addAll({
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'createdAt': _serverTsSentinel,
      });
    }
    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'treatment_plans',
      docId: id,
      operation: existing == null ? 'CREATE' : 'UPDATE',
      labelAr: 'خطة علاجية: $title',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );
    return (
      plan: TreatmentPlan(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        patientId: patientId,
        title: title.trim(),
        status: status,
        items: items,
        doctorUid: uid,
        pendingSync: !synced,
      ),
      synced: synced,
    );
  }

  Future<({Treatment treatment, bool synced, int newCharged})> addTreatment({
    required String clinicId,
    required List<String> memberUids,
    required Patient patient,
    required String toothNumber,
    required String diagnosis,
    required String procedure,
    required int costSyp,
    required String notes,
    required List<ConsumedMaterialRequest> consumedMaterials,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = _generateDocId('tr');
    final safeMembers = {...memberUids, clinicId}.toList();
    final safeCost = costSyp.clamp(0, 1000000000);

    final summaryParts = <String>[];
    for (final req in consumedMaterials) {
      if (req.quantity <= 0) continue;
      if (req.quantity > req.item.quantity) {
        throw StateError('الكمية غير كافية في المخزون: ${req.item.name}');
      }
      final newQty = req.item.quantity - req.quantity;
      await adjustInventoryQuantity(
        clinicId: clinicId,
        item: req.item,
        newQuantity: newQty,
        canSyncNow: canSyncNow,
      );
      summaryParts.add('${req.item.name} ×${req.quantity}');
    }
    final consumedSummary = summaryParts.join('، ');

    final payload = <String, dynamic>{
      'clinicId': clinicId,
      'ownerId': clinicId,
      'memberUids': safeMembers,
      'patientId': patient.id,
      'patientName': patient.fullName,
      'toothNumber': toothNumber.trim(),
      'diagnosis': diagnosis.trim(),
      'procedure': procedure.trim(),
      'costSyp': safeCost,
      'consumedSummary': consumedSummary,
      'notes': notes.trim(),
      'doctorUid': uid,
      'createdAt': _serverTsSentinel,
      'updatedAt': _serverTsSentinel,
    };

    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'treatments',
      docId: id,
      operation: 'CREATE',
      labelAr: 'علاج: ${patient.fullName} (سن $toothNumber)',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );

    final newCharged = patient.totalChargedSyp + safeCost;
    if (safeCost > 0) {
      await _writeWithOfflineFallback(
        clinicId: clinicId,
        collection: 'patients',
        docId: patient.id,
        operation: 'UPDATE',
        labelAr: 'تحديث رصيد المريض: ${patient.fullName}',
        jsonSafePayload: {
          'totalChargedSyp': newCharged,
          'updatedAt': _serverTsSentinel,
        },
        canSyncNow: canSyncNow,
      );
    }

    return (
      treatment: Treatment(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        patientId: patient.id,
        patientName: patient.fullName,
        toothNumber: toothNumber.trim(),
        diagnosis: diagnosis.trim(),
        procedure: procedure.trim(),
        notes: notes.trim(),
        costSyp: safeCost,
        consumedSummary: consumedSummary,
        doctorUid: uid,
        pendingSync: !synced,
      ),
      synced: synced,
      newCharged: newCharged,
    );
  }

  // --- Payments, Expenses, Invoices, Purchases ---
  Future<({Payment payment, bool synced, int newPaid})> recordPayment({
    required String clinicId,
    required List<String> memberUids,
    required Patient patient,
    required int amountSyp,
    required PaymentMethod method,
    required String referenceCode,
    required String notes,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final opKey = buildPaymentIdempotencyKey(
      patientId: patient.id,
      amountSyp: amountSyp,
      method: method,
      referenceCode: referenceCode,
      nowMillis: DateTime.now().millisecondsSinceEpoch,
    );
    if (!tryClaimIdempotencyKey(opKey)) {
      throw StateError('تم تسجيل نفس الدفعة قبل لحظات (منع التكرار)');
    }

    final id = _generateDocId('pay');
    final safeMembers = {...memberUids, clinicId}.toList();
    final safeAmount = amountSyp.clamp(1, 1000000000);
    final today = ClinicDateUtils.todayIso();
    final refClean = method == PaymentMethod.shamCash ? referenceCode.trim() : '';

    final payload = <String, dynamic>{
      'clinicId': clinicId,
      'ownerId': clinicId,
      'memberUids': safeMembers,
      'patientId': patient.id,
      'patientName': patient.fullName,
      'amountSyp': safeAmount,
      'method': method.key,
      'referenceCode': refClean,
      'notes': notes.trim(),
      'recordedByUid': uid,
      'recordedDate': today,
      'createdAt': _serverTsSentinel,
      'updatedAt': _serverTsSentinel,
    };

    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'payments',
      docId: id,
      operation: 'CREATE',
      labelAr: 'دفعة (${method.labelAr}): ${patient.fullName}',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );

    final newPaid = patient.totalPaidSyp + safeAmount;
    await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'patients',
      docId: patient.id,
      operation: 'UPDATE',
      labelAr: 'تحديث مدفوعات: ${patient.fullName}',
      jsonSafePayload: {
        'totalPaidSyp': newPaid,
        'updatedAt': _serverTsSentinel,
      },
      canSyncNow: canSyncNow,
    );

    return (
      payment: Payment(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        patientId: patient.id,
        patientName: patient.fullName,
        amountSyp: safeAmount,
        method: method.key,
        referenceCode: refClean,
        notes: notes.trim(),
        recordedByUid: uid,
        recordedDate: today,
        pendingSync: !synced,
      ),
      synced: synced,
      newPaid: newPaid,
    );
  }

  Future<({ClinicExpense expense, bool synced})> saveExpense({
    required String clinicId,
    required List<String> memberUids,
    ClinicExpense? existing,
    required String title,
    required ExpenseCategory category,
    required int amountSyp,
    required String paymentStatus,
    required PaymentMethod method,
    required String expenseDate,
    required String notes,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = existing?.id ?? _generateDocId('exp');
    final safeMembers = {...memberUids, clinicId}.toList();
    final payload = <String, dynamic>{
      'title': title.trim(),
      'category': category.key,
      'amountSyp': amountSyp.clamp(1, 1000000000),
      'paymentStatus': paymentStatus,
      'method': method.key,
      'expenseDate': expenseDate,
      'notes': notes.trim(),
      'recordedByUid': uid,
      'updatedAt': _serverTsSentinel,
    };
    if (existing == null) {
      payload.addAll({
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'createdAt': _serverTsSentinel,
      });
    }
    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'expenses',
      docId: id,
      operation: existing == null ? 'CREATE' : 'UPDATE',
      labelAr: 'مصروف: ${title.trim()}',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );
    return (
      expense: ClinicExpense(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        title: title.trim(),
        category: category.key,
        amountSyp: amountSyp.clamp(1, 1000000000),
        paymentStatus: paymentStatus,
        method: method.key,
        expenseDate: expenseDate,
        notes: notes.trim(),
        recordedByUid: uid,
        pendingSync: !synced,
      ),
      synced: synced,
    );
  }

  Future<({ClinicInvoice invoice, bool synced})> saveInvoice({
    required String clinicId,
    required List<String> memberUids,
    required List<ClinicInvoice> currentInvoices,
    required Patient patient,
    required String description,
    required int totalSyp,
    required int paidSyp,
    required String invoiceDate,
    required String notes,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = _generateDocId('invdoc');
    final safeMembers = {...memberUids, clinicId}.toList();
    final invoiceNo = 'INV-${2001 + currentInvoices.length}';
    final safePaid = paidSyp.clamp(0, totalSyp);
    final status = safePaid >= totalSyp
        ? InvoiceStatus.paid.key
        : (safePaid > 0 ? InvoiceStatus.partial.key : InvoiceStatus.unpaid.key);

    final payload = <String, dynamic>{
      'clinicId': clinicId,
      'ownerId': clinicId,
      'memberUids': safeMembers,
      'invoiceNumber': invoiceNo,
      'patientId': patient.id,
      'patientName': patient.fullName,
      'description': description.trim(),
      'totalSyp': totalSyp,
      'paidSyp': safePaid,
      'status': status,
      'invoiceDate': invoiceDate,
      'notes': notes.trim(),
      'recordedByUid': uid,
      'createdAt': _serverTsSentinel,
      'updatedAt': _serverTsSentinel,
    };

    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'invoices',
      docId: id,
      operation: 'CREATE',
      labelAr: 'فاتورة: $invoiceNo',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );

    return (
      invoice: ClinicInvoice(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        invoiceNumber: invoiceNo,
        patientId: patient.id,
        patientName: patient.fullName,
        description: description.trim(),
        totalSyp: totalSyp,
        paidSyp: safePaid,
        status: status,
        invoiceDate: invoiceDate,
        notes: notes.trim(),
        recordedByUid: uid,
        pendingSync: !synced,
      ),
      synced: synced,
    );
  }

  Future<bool> updateInvoiceFields({
    required String clinicId,
    required ClinicInvoice invoice,
    required int paidSyp,
    required String status,
    String? notes,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    return _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'invoices',
      docId: invoice.id,
      operation: 'UPDATE',
      labelAr: 'تحديث فاتورة: ${invoice.invoiceNumber}',
      jsonSafePayload: {
        'paidSyp': paidSyp,
        'status': status,
        if (notes != null) 'notes': notes,
        'updatedAt': _serverTsSentinel,
      },
      canSyncNow: canSyncNow,
    );
  }

  // --- Inventory & Purchases ---
  Future<({InventoryItem item, bool synced})> saveInventoryItem({
    required String clinicId,
    required List<String> memberUids,
    InventoryItem? existing,
    required String name,
    required InventoryCategory category,
    required int quantity,
    required String unit,
    required int minThreshold,
    required String supplier,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    final id = existing?.id ?? _generateDocId('inv');
    final safeMembers = {...memberUids, clinicId}.toList();
    final safeUnit = unit.trim().isEmpty ? 'قطعة' : unit.trim();
    final payload = <String, dynamic>{
      'name': name.trim(),
      'category': category.key,
      'quantity': quantity.clamp(0, 100000),
      'unit': safeUnit,
      'minThreshold': minThreshold.clamp(0, 10000),
      'supplier': supplier.trim(),
      'updatedAt': _serverTsSentinel,
    };
    if (existing == null) {
      payload.addAll({
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'createdAt': _serverTsSentinel,
      });
    }
    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'inventory',
      docId: id,
      operation: existing == null ? 'CREATE' : 'UPDATE',
      labelAr: 'مادة مخزون: ${name.trim()}',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );
    return (
      item: InventoryItem(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        name: name.trim(),
        category: category.key,
        quantity: quantity.clamp(0, 100000),
        unit: safeUnit,
        minThreshold: minThreshold.clamp(0, 10000),
        supplier: supplier.trim(),
        pendingSync: !synced,
      ),
      synced: synced,
    );
  }

  Future<bool> adjustInventoryQuantity({
    required String clinicId,
    required InventoryItem item,
    required int newQuantity,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    final safeQty = newQuantity.clamp(0, 100000);
    return _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'inventory',
      docId: item.id,
      operation: 'UPDATE',
      labelAr: 'تعديل كمية: ${item.name}',
      jsonSafePayload: {
        'quantity': safeQty,
        'updatedAt': _serverTsSentinel,
      },
      canSyncNow: canSyncNow,
    );
  }

  Future<({PurchaseRecord purchase, bool synced})> savePurchase({
    required String clinicId,
    required List<String> memberUids,
    required InventoryItem item,
    required int quantity,
    required int unitCostSyp,
    required String supplier,
    required PaymentMethod method,
    required String purchaseDate,
    required String notes,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = _generateDocId('pur');
    final safeMembers = {...memberUids, clinicId}.toList();
    final total = quantity * unitCostSyp;

    await adjustInventoryQuantity(
      clinicId: clinicId,
      item: item,
      newQuantity: item.quantity + quantity,
      canSyncNow: canSyncNow,
    );

    final payload = <String, dynamic>{
      'clinicId': clinicId,
      'ownerId': clinicId,
      'memberUids': safeMembers,
      'inventoryItemId': item.id,
      'itemName': item.name,
      'quantity': quantity,
      'unitCostSyp': unitCostSyp,
      'totalCostSyp': total,
      'supplier': supplier.trim(),
      'method': method.key,
      'purchaseDate': purchaseDate,
      'notes': notes.trim(),
      'recordedByUid': uid,
      'createdAt': _serverTsSentinel,
      'updatedAt': _serverTsSentinel,
    };

    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'purchases',
      docId: id,
      operation: 'CREATE',
      labelAr: 'شراء: ${item.name} ×$quantity',
      jsonSafePayload: payload,
      canSyncNow: canSyncNow,
    );

    return (
      purchase: PurchaseRecord(
        id: id,
        clinicId: clinicId,
        ownerId: clinicId,
        memberUids: safeMembers,
        inventoryItemId: item.id,
        itemName: item.name,
        quantity: quantity,
        unitCostSyp: unitCostSyp,
        totalCostSyp: total,
        supplier: supplier.trim(),
        method: method.key,
        purchaseDate: purchaseDate,
        notes: notes.trim(),
        recordedByUid: uid,
        pendingSync: !synced,
      ),
      synced: synced,
    );
  }

  // --- Audit & Activity Logs ---
  Future<PatientAuditLog> logPatientAudit({
    required String clinicId,
    required List<String> memberUids,
    required String patientId,
    required String action,
    required String actorName,
    required String details,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = _generateDocId('audit');
    final nowMs = DateTime.now().millisecondsSinceEpoch;
    final safeMembers = {...memberUids, clinicId}.toList();
    await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'patient_audit_logs',
      docId: id,
      operation: 'CREATE',
      labelAr: 'سجل المريض: $action',
      jsonSafePayload: {
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'patientId': patientId,
        'action': action,
        'actorName': actorName,
        'actorUid': uid,
        'details': details,
        'timestampMillis': nowMs,
        'createdAt': _serverTsSentinel,
      },
      canSyncNow: canSyncNow,
    );
    return PatientAuditLog(
      id: id,
      clinicId: clinicId,
      ownerId: clinicId,
      memberUids: safeMembers,
      patientId: patientId,
      action: action,
      actorName: actorName,
      actorUid: uid,
      details: details,
      timestampMillis: nowMs,
    );
  }

  Future<ActivityLog> logActivity({
    required String clinicId,
    required List<String> memberUids,
    required ActivitySection section,
    required String action,
    required String actorName,
    required String details,
    required bool canSyncNow,
  }) async {
    final uid = _requireUserId();
    final id = _generateDocId('act');
    final nowMs = DateTime.now().millisecondsSinceEpoch;
    final today = ClinicDateUtils.todayIso();
    final safeMembers = {...memberUids, clinicId}.toList();
    final synced = await _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: 'activity_logs',
      docId: id,
      operation: 'CREATE',
      labelAr: 'نشاط: $action',
      jsonSafePayload: {
        'clinicId': clinicId,
        'ownerId': clinicId,
        'memberUids': safeMembers,
        'section': section.key,
        'action': action,
        'actorName': actorName,
        'actorUid': uid,
        'details': details,
        'recordedDate': today,
        'timestampMillis': nowMs,
        'createdAt': _serverTsSentinel,
      },
      canSyncNow: canSyncNow,
    );
    return ActivityLog(
      id: id,
      clinicId: clinicId,
      ownerId: clinicId,
      memberUids: safeMembers,
      section: section.key,
      action: action,
      actorName: actorName,
      actorUid: uid,
      details: details,
      recordedDate: today,
      timestampMillis: nowMs,
      pendingSync: !synced,
    );
  }

  Future<bool> deleteDocument({
    required String clinicId,
    required String collection,
    required String docId,
    required String labelAr,
    required bool canSyncNow,
  }) async {
    _requireUserId();
    return _writeWithOfflineFallback(
      clinicId: clinicId,
      collection: collection,
      docId: docId,
      operation: 'DELETE',
      labelAr: 'حذف: $labelAr',
      jsonSafePayload: const {},
      canSyncNow: canSyncNow,
    );
  }
}
