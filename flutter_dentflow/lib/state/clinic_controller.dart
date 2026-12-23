import 'dart:async';

import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../core/i18n/app_strings.dart';
import '../core/utils/backup_helper.dart';
import '../core/utils/clinic_formatters.dart';
import '../core/utils/csv_helper.dart';
import '../core/utils/whatsapp_helper.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import '../services/clinic_repository.dart';
import '../services/local_cache_service.dart';
import '../services/pin_manager.dart';

class ClinicController extends ChangeNotifier {
  final ClinicRepository repository;
  final LocalCacheService cache;
  final SharedPreferences prefs;
  final String currentUserId;
  final String displayName;
  final String email;

  late StaffPinManager _pinManager;
  late AppLanguage _language;
  ClinicTab _selectedTab = ClinicTab.home;
  String _globalSearchQuery = '';
  String? _selectedPatientId;
  bool _showActivityLogScreen = false;

  late String _activeClinicId;
  late Clinic _clinic;
  bool _isOwnerDoctor = true;
  UserRole _activeRole = UserRole.doctor;
  late PinConfigState _pinConfig;
  bool _isPinLocked = false;

  bool _isOnline = true;
  bool _isManualOffline = false;
  bool _isSyncing = false;
  String? _lastSyncMessage;
  int _lastOnlineMillis = 0;
  int _lastSyncMillis = 0;
  int _offlineStartedMillis = 0;

  // Domain Collections
  List<Patient> patients = [];
  List<Appointment> appointments = [];
  List<DiagnosisRecord> diagnoses = [];
  List<TreatmentPlan> treatmentPlans = [];
  List<Treatment> treatments = [];
  List<Payment> payments = [];
  List<ClinicExpense> expenses = [];
  List<ClinicInvoice> invoices = [];
  List<InventoryItem> inventory = [];
  List<PurchaseRecord> purchases = [];
  List<MedicalAttachment> attachments = [];
  List<PatientAuditLog> auditLogs = [];
  List<ActivityLog> activityLogs = [];
  List<PendingSyncOperation> pendingQueue = [];

  final StreamController<String> _messagesCtrl =
      StreamController<String>.broadcast();
  Stream<String> get messages => _messagesCtrl.stream;

  StreamSubscription<List<ConnectivityResult>>? _connectivitySub;
  final List<StreamSubscription<dynamic>> _cloudSubs = [];
  Timer? _outageTimer;

  ClinicController({
    required this.repository,
    required this.cache,
    required this.prefs,
    required this.currentUserId,
    required this.displayName,
    required this.email,
  }) {
    _language = cache.getLanguage();
    _activeClinicId = currentUserId;
    _clinic = Clinic(id: currentUserId, ownerId: currentUserId);
    _pinManager = StaffPinManager(prefs, _activeClinicId);
    _pinConfig = _pinManager.getConfig();
    _isPinLocked = _pinConfig.isDoctorPinSet && _pinConfig.lockOnLaunch;
    _lastOnlineMillis = cache.getLastOnlineMillis();
    _lastSyncMillis = cache.getLastSyncMillis();
    _offlineStartedMillis = cache.getOfflineStartedMillis();

    _loadLocalSnapshots(_activeClinicId);
    _initConnectivityAndBootstrap();
  }

  // Getters
  AppLanguage get language => _language;
  bool get isAr => _language == AppLanguage.ar;
  AppStrings get strings => AppStrings(_language);
  ClinicTab get selectedTab => _selectedTab;
  String get globalSearchQuery => _globalSearchQuery;
  String? get selectedPatientId => _selectedPatientId;
  bool get showActivityLogScreen => _showActivityLogScreen;
  String get activeClinicId => _activeClinicId;
  Clinic get clinic => _clinic;
  bool get isOwnerDoctor => _isOwnerDoctor;
  UserRole get activeRole => _activeRole;
  PinConfigState get pinConfig => _pinConfig;
  bool get isPinLocked => _isPinLocked;

  bool get canSyncNow => _isOnline && !_isManualOffline;

  SyncStatusState get syncStatus {
    final now = DateTime.now().millisecondsSinceEpoch;
    final durMin = (!canSyncNow && _offlineStartedMillis > 0)
        ? ((now - _offlineStartedMillis) ~/ 60000).clamp(0, 100000)
        : 0;
    return SyncStatusState(
      isOnline: _isOnline,
      isManualOfflineMode: _isManualOffline,
      isSyncing: _isSyncing,
      pendingCount: pendingQueue.length,
      lastSyncMessage: _lastSyncMessage,
      lastOnlineMillis: _lastOnlineMillis,
      lastSyncMillis: _lastSyncMillis,
      offlineStartedMillis: _offlineStartedMillis,
      offlineDurationMinutes: durMin,
    );
  }

  Patient? get selectedPatient {
    if (_selectedPatientId == null) return null;
    for (final p in patients) {
      if (p.id == _selectedPatientId) return p;
    }
    return null;
  }

  String _actorLabel() => _activeRole == UserRole.doctor
      ? (displayName.trim().isNotEmpty ? displayName.trim() : 'الطبيبة')
      : 'موظف الاستقبال';

  void _emitMessage(String msg) {
    if (!_messagesCtrl.isClosed) _messagesCtrl.add(msg);
  }

  Future<void> _initConnectivityAndBootstrap() async {
    final connectivity = Connectivity();
    try {
      final results = await connectivity.checkConnectivity();
      _isOnline = results.any((r) => r != ConnectivityResult.none);
    } catch (_) {
      _isOnline = true;
    }

    final now = DateTime.now().millisecondsSinceEpoch;
    if (_isOnline) {
      _markOnlineNow(now);
    } else if (_offlineStartedMillis == 0) {
      _markOfflineStarted(now);
    }

    _connectivitySub = connectivity.onConnectivityChanged.listen((results) {
      final online = results.any((r) => r != ConnectivityResult.none);
      final wasOffline = !_isOnline;
      _isOnline = online;
      final ts = DateTime.now().millisecondsSinceEpoch;
      if (online) {
        _markOnlineNow(ts);
        if (!_isManualOffline) {
          _offlineStartedMillis = 0;
          cache.setOfflineStartedMillis(0);
        }
        if (wasOffline && !_isManualOffline) {
          triggerSyncIfPossible(silent: true);
        }
      } else {
        _markOfflineStarted(ts);
      }
      notifyListeners();
    });

    _outageTimer = Timer.periodic(const Duration(minutes: 1), (_) {
      notifyListeners();
    });

    await _bootstrapClinic();
  }

  void _markOnlineNow(int ts) {
    _lastOnlineMillis = ts;
    cache.setLastOnlineMillis(ts);
  }

  void _markOfflineStarted(int ts) {
    if (_offlineStartedMillis == 0) {
      _offlineStartedMillis = ts;
      cache.setOfflineStartedMillis(ts);
    }
  }

  Future<void> _bootstrapClinic() async {
    try {
      final loaded = await repository.ensureClinicBootstrapped(
        uid: currentUserId,
        displayName: displayName,
        email: email,
      );
      _activeClinicId = loaded.id.isNotEmpty ? loaded.id : currentUserId;
      _clinic = loaded;
      _isOwnerDoctor = loaded.ownerId == currentUserId;
      _pinManager = StaffPinManager(prefs, _activeClinicId);
      _pinConfig = _pinManager.getConfig();
      _loadLocalSnapshots(_activeClinicId);
      _markOnlineNow(DateTime.now().millisecondsSinceEpoch);
      _startCloudListeners(_activeClinicId);
      notifyListeners();
      await triggerSyncIfPossible(silent: true);
    } catch (e) {
      _markOfflineStarted(DateTime.now().millisecondsSinceEpoch);
      _lastSyncMessage = e.toString();
      _emitMessage(
        isAr ? 'وضع العمل المحلي مفعّل مؤقتاً' : 'Offline local mode active',
      );
      notifyListeners();
    }
  }

  void _loadLocalSnapshots(String cid) {
    patients = cache
        .loadCollection(cid, 'patients')
        .map((m) => Patient.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    appointments = cache
        .loadCollection(cid, 'appointments')
        .map((m) => Appointment.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    diagnoses = cache
        .loadCollection(cid, 'diagnoses')
        .map((m) => DiagnosisRecord.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    treatmentPlans = cache
        .loadCollection(cid, 'treatment_plans')
        .map((m) => TreatmentPlan.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    treatments = cache
        .loadCollection(cid, 'treatments')
        .map((m) => Treatment.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    payments = cache
        .loadCollection(cid, 'payments')
        .map((m) => Payment.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    expenses = cache
        .loadCollection(cid, 'expenses')
        .map((m) => ClinicExpense.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    invoices = cache
        .loadCollection(cid, 'invoices')
        .map((m) => ClinicInvoice.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    inventory = cache
        .loadCollection(cid, 'inventory')
        .map((m) => InventoryItem.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    purchases = cache
        .loadCollection(cid, 'purchases')
        .map((m) => PurchaseRecord.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    attachments = cache
        .loadCollection(cid, 'attachments')
        .map((m) => MedicalAttachment.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    auditLogs = cache
        .loadCollection(cid, 'patient_audit_logs')
        .map((m) => PatientAuditLog.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    activityLogs = cache
        .loadCollection(cid, 'activity_logs')
        .map((m) => ActivityLog.fromMap(m['id']?.toString() ?? '', m))
        .toList();
    pendingQueue = cache.loadQueue(cid);
  }

  Future<void> _persistAllLocal() async {
    await Future.wait([
      cache.saveCollection(_activeClinicId, 'patients', patients.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'appointments', appointments.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'diagnoses', diagnoses.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'treatment_plans', treatmentPlans.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'treatments', treatments.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'payments', payments.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'expenses', expenses.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'invoices', invoices.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'inventory', inventory.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'purchases', purchases.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'attachments', attachments.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'patient_audit_logs', auditLogs.map((e) => e.toMap()).toList()),
      cache.saveCollection(_activeClinicId, 'activity_logs', activityLogs.map((e) => e.toMap()).toList()),
    ]);
    pendingQueue = cache.loadQueue(_activeClinicId);
  }

  void _startCloudListeners(String cid) {
    for (final s in _cloudSubs) {
      s.cancel();
    }
    _cloudSubs.clear();

    _cloudSubs.add(repository.watchClinic(cid).listen((c) {
      if (c != null) {
        _clinic = c;
        notifyListeners();
      }
    }));

    void bind(String col, void Function(List<Map<String, dynamic>>) onData) {
      _cloudSubs.add(
        repository.watchCollection(cid, col, currentUserId).listen(
          (docs) {
            onData(docs);
            cache.saveCollection(cid, col, docs);
            pendingQueue = cache.loadQueue(cid);
            notifyListeners();
          },
          onError: (_) {},
        ),
      );
    }

    bind('patients', (docs) {
      final pending = patients.where((p) => p.pendingSync && cache.hasPendingForDoc(cid, 'patients', p.id));
      patients = [...pending, ...docs.map((m) => Patient.fromMap(m['id']?.toString() ?? '', m))];
    });
    bind('appointments', (docs) {
      final pending = appointments.where((a) => a.pendingSync && cache.hasPendingForDoc(cid, 'appointments', a.id));
      appointments = [...pending, ...docs.map((m) => Appointment.fromMap(m['id']?.toString() ?? '', m))];
    });
    bind('diagnoses', (docs) {
      diagnoses = docs.map((m) => DiagnosisRecord.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('treatment_plans', (docs) {
      treatmentPlans = docs.map((m) => TreatmentPlan.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('treatments', (docs) {
      treatments = docs.map((m) => Treatment.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('payments', (docs) {
      payments = docs.map((m) => Payment.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('expenses', (docs) {
      expenses = docs.map((m) => ClinicExpense.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('invoices', (docs) {
      invoices = docs.map((m) => ClinicInvoice.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('inventory', (docs) {
      inventory = docs.map((m) => InventoryItem.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('purchases', (docs) {
      purchases = docs.map((m) => PurchaseRecord.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('attachments', (docs) {
      attachments = docs.map((m) => MedicalAttachment.fromMap(m['id']?.toString() ?? '', m)).toList();
    });
    bind('patient_audit_logs', (docs) {
      auditLogs = docs.map((m) => PatientAuditLog.fromMap(m['id']?.toString() ?? '', m)).toList()
        ..sort((a, b) => b.timestampMillis.compareTo(a.timestampMillis));
    });
    if (_isOwnerDoctor) {
      bind('activity_logs', (docs) {
        activityLogs = docs.map((m) => ActivityLog.fromMap(m['id']?.toString() ?? '', m)).toList()
          ..sort((a, b) => b.timestampMillis.compareTo(a.timestampMillis));
      });
    }
  }

  List<String> _memberUids() =>
      {..._clinic.memberUids, currentUserId, _activeClinicId}.toList();

  Future<void> _logActivity(ActivitySection section, String action, String details) async {
    try {
      final entry = await repository.logActivity(
        clinicId: _activeClinicId,
        memberUids: _memberUids(),
        section: section,
        action: action,
        actorName: _actorLabel(),
        details: details,
        canSyncNow: canSyncNow,
      );
      activityLogs = [entry, ...activityLogs];
      await cache.saveCollection(
        _activeClinicId,
        'activity_logs',
        activityLogs.map((e) => e.toMap()).toList(),
      );
      notifyListeners();
    } catch (_) {
      // Non-blocking audit log
    }
  }

  // --- Navigation & Language ---
  void setLanguage(AppLanguage lang) {
    _language = lang;
    cache.setLanguage(lang);
    notifyListeners();
  }

  void selectTab(ClinicTab tab) {
    _selectedTab = tab;
    notifyListeners();
  }

  void setGlobalSearchQuery(String query) {
    _globalSearchQuery = query;
    notifyListeners();
  }

  void openPatientDetail(String patientId) {
    _selectedPatientId = patientId;
    notifyListeners();
  }

  void closePatientDetail() {
    _selectedPatientId = null;
    notifyListeners();
  }

  void openActivityLogScreen() {
    if (_activeRole != UserRole.doctor || !_isOwnerDoctor) {
      _emitMessage(isAr ? 'سجل النشاط متاح للطبيبة فقط' : 'Activity log is Doctor-only');
      return;
    }
    _showActivityLogScreen = true;
    notifyListeners();
  }

  void closeActivityLogScreen() {
    _showActivityLogScreen = false;
    notifyListeners();
  }

  // --- Roles & PIN ---
  void switchRolePreview(UserRole role) {
    if (!_isOwnerDoctor) return;
    if (_pinConfig.isDoctorPinSet &&
        role == UserRole.doctor &&
        _activeRole != UserRole.doctor) {
      _isPinLocked = true;
      _emitMessage(
        isAr
            ? 'أدخل رمز الطبيبة للعودة للصلاحيات الكاملة'
            : 'Enter Doctor PIN to switch back',
      );
      notifyListeners();
      return;
    }
    _activeRole = role;
    _emitMessage(
      isAr ? 'تم التبديل إلى واجهة ${role.labelAr}' : 'Switched to ${role.labelEn} view',
    );
    notifyListeners();
  }

  void lockWorkspace() {
    if (!_pinConfig.isDoctorPinSet) {
      _emitMessage(
        isAr
            ? 'يرجى تعيين رمز PIN للطبيبة أولاً من الإعدادات'
            : 'Please set a Doctor PIN first',
      );
      return;
    }
    _selectedPatientId = null;
    _isPinLocked = true;
    notifyListeners();
  }

  bool verifyPin(UserRole role, String pin) => _pinManager.verifyPin(role, pin);

  void onPinUnlocked(UserRole role) {
    _activeRole = role;
    _isPinLocked = false;
    _emitMessage(isAr ? 'مرحباً • وضع ${role.labelAr}' : 'Welcome • ${role.labelEn}');
    notifyListeners();
  }

  Future<void> saveStaffPin(UserRole role, String pin) async {
    if (_activeRole != UserRole.doctor) return;
    await _pinManager.setPin(role, pin);
    _pinConfig = _pinManager.getConfig();
    await _logActivity(
      ActivitySection.permissions,
      'تعديل رمز PIN',
      'تعيين أو تحديث رمز دخول ${role.labelAr}',
    );
    _emitMessage(
      isAr ? 'تم حفظ رمز دخول ${role.labelAr}' : '${role.labelEn} PIN saved',
    );
    notifyListeners();
  }

  Future<void> clearStaffPin(UserRole role) async {
    if (_activeRole != UserRole.doctor) return;
    await _pinManager.clearPin(role);
    _pinConfig = _pinManager.getConfig();
    if (!_pinConfig.isDoctorPinSet) _isPinLocked = false;
    await _logActivity(
      ActivitySection.permissions,
      'إلغاء رمز PIN',
      'إزالة رمز دخول ${role.labelAr}',
    );
    _emitMessage(
      isAr ? 'تم إلغاء رمز دخول ${role.labelAr}' : '${role.labelEn} PIN removed',
    );
    notifyListeners();
  }

  Future<void> setLockOnLaunch(bool enabled) async {
    if (_activeRole != UserRole.doctor) return;
    await _pinManager.setLockOnLaunch(enabled);
    _pinConfig = _pinManager.getConfig();
    await _logActivity(
      ActivitySection.settings,
      'تعديل إعداد القفل',
      'القفل التلقائي عند الفتح: ${enabled ? 'مفعّل' : 'معطّل'}',
    );
    notifyListeners();
  }

  // --- Sync Controls ---
  Future<void> toggleManualOfflineMode(bool enabled) async {
    _isManualOffline = enabled;
    final ts = DateTime.now().millisecondsSinceEpoch;
    if (enabled) {
      _markOfflineStarted(ts);
      _emitMessage(
        isAr ? 'تم تفعيل وضع عدم الاتصال (Offline Mode)' : 'Offline Mode enabled',
      );
    } else {
      if (_isOnline) {
        _offlineStartedMillis = 0;
        await cache.setOfflineStartedMillis(0);
        _markOnlineNow(ts);
      }
      await triggerSyncIfPossible(silent: false);
    }
    notifyListeners();
  }

  Future<void> triggerSyncIfPossible({bool silent = false}) async {
    if (!_isOnline || _isManualOffline || _isSyncing) {
      if (!silent && (!_isOnline || _isManualOffline)) {
        _emitMessage(
          isAr ? 'لا يوجد اتصال نشط للمزامنة حالياً' : 'No active connection for sync',
        );
      }
      return;
    }
    _isSyncing = true;
    notifyListeners();
    try {
      final summary = await repository.syncPendingQueue(_activeClinicId);
      pendingQueue = cache.loadQueue(_activeClinicId);
      final ts = DateTime.now().millisecondsSinceEpoch;
      if (summary.failedCount == 0) {
        _lastSyncMillis = ts;
        await cache.setLastSyncMillis(ts);
        _markOnlineNow(ts);
      }
      if (summary.syncedCount > 0 && summary.failedCount == 0) {
        final msg = isAr
            ? 'تمت مزامنة ${summary.syncedCount} عملية'
            : 'Synced ${summary.syncedCount} ops';
        _lastSyncMessage = msg;
        if (!silent) _emitMessage(msg);
      } else if (summary.failedCount > 0) {
        _lastSyncMessage = summary.lastErrorMessage;
        if (!silent) {
          _emitMessage(
            isAr
                ? 'تعذرت مزامنة ${summary.failedCount} عملية'
                : 'Failed ${summary.failedCount} ops',
          );
        }
      } else {
        final msg = isAr ? 'البيانات محدثة بالكامل' : 'All data up to date';
        _lastSyncMessage = msg;
        if (!silent) _emitMessage(msg);
      }
    } finally {
      _isSyncing = false;
      notifyListeners();
    }
  }

  // --- Patients ---
  Future<String?> savePatient({
    Patient? existing,
    required String fullName,
    required String phone,
    required int age,
    required Gender gender,
    required String allergies,
    required String medicalNotes,
  }) async {
    final normalizedPhone = WhatsAppHelper.normalizePhoneInput(phone);
    if (fullName.trim().length < 2) {
      return isAr
          ? 'يرجى إدخال اسم المريض (حرفين على الأقل)'
          : 'Enter patient name (at least 2 characters)';
    }
    if (!WhatsAppHelper.isValidSyrianMobile(normalizedPhone)) {
      return isAr
          ? 'صيغة الرقم غير صحيحة — يجب أن تكون مثل: +963936375337'
          : 'Invalid format — must be like +963936375337';
    }
    try {
      final res = await repository.savePatient(
        clinicId: _activeClinicId,
        memberUids: _memberUids(),
        currentPatients: patients,
        existing: existing,
        fullName: fullName,
        phone: normalizedPhone,
        age: age,
        gender: gender,
        allergies: allergies,
        medicalNotes: medicalNotes,
        actorName: _actorLabel(),
        canSyncNow: canSyncNow,
      );
      if (existing == null) {
        patients = [res.patient, ...patients];
      } else {
        patients = patients
            .map((p) => p.id == existing.id ? res.patient : p)
            .toList();
      }
      await _persistAllLocal();
      _emitMessage(
        res.synced
            ? (isAr ? 'تم حفظ بيانات المريض' : 'Patient saved')
            : (isAr ? 'حُفظ محلياً بانتظار المزامنة' : 'Saved locally'),
      );
      notifyListeners();
      return null;
    } catch (_) {
      return isAr ? 'تعذر حفظ بيانات المريض' : 'Failed to save patient';
    }
  }

  Future<void> updatePatientMedicalAlerts({
    required Patient patient,
    required String allergies,
    required String medicalNotes,
  }) async {
    if (_activeRole != UserRole.doctor) {
      _emitMessage(
        isAr ? 'إضافة أو تعديل التنبيهات الطبية متاح للطبيب فقط' : 'Doctor only',
      );
      return;
    }
    final res = await repository.savePatient(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      currentPatients: patients,
      existing: patient,
      fullName: patient.fullName,
      phone: patient.phone,
      age: patient.age,
      gender: Gender.fromKey(patient.gender),
      allergies: allergies.trim(),
      medicalNotes: medicalNotes.trim(),
      actorName: _actorLabel(),
      canSyncNow: canSyncNow,
    );
    patients = patients.map((p) => p.id == patient.id ? res.patient : p).toList();
    await _persistAllLocal();
    _emitMessage(
      res.synced
          ? (isAr ? 'تم تحديث التنبيهات الطبية' : 'Medical alerts updated')
          : (isAr
              ? 'حُفظت التنبيهات محلياً بانتظار المزامنة'
              : 'Alerts saved locally'),
    );
    notifyListeners();
  }

  Future<void> setPatientArchived(Patient patient, bool archived) async {
    if (_activeRole != UserRole.doctor) {
      _emitMessage(isAr ? 'الأرشفة متاحة للطبيبة فقط' : 'Doctor only');
      return;
    }
    await repository.setPatientArchived(
      clinicId: _activeClinicId,
      patient: patient,
      archived: archived,
      actorName: _actorLabel(),
      canSyncNow: canSyncNow,
    );
    patients = patients
        .map((p) => p.id == patient.id ? p.copyWith(archived: archived) : p)
        .toList();
    if (archived && _selectedPatientId == patient.id) {
      _selectedPatientId = null;
    }
    await _persistAllLocal();
    _emitMessage(
      archived
          ? (isAr ? 'تمت أرشفة الملف' : 'Patient archived')
          : (isAr ? 'تمت إعادة تفعيل الملف' : 'Patient reactivated'),
    );
    notifyListeners();
  }

  String buildExportCsv() => ClinicCsvHelper.exportPatientsToExcelCsv(patients);

  Future<int> importPatientsFromCsv(String rawCsv) async {
    if (_activeRole != UserRole.doctor) return 0;
    final preview = ClinicCsvHelper.parseAndValidatePatientsCsv(rawCsv, patients);
    if (preview.validRows.isEmpty) {
      _emitMessage(isAr ? 'لا توجد صفوف صالحة للاستيراد' : 'No valid rows to import');
      return 0;
    }
    final imported = await repository.bulkImportPatients(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      existingPatients: patients,
      rows: preview.validRows,
      actorName: _actorLabel(),
      canSyncNow: canSyncNow,
    );
    _emitMessage(
      isAr ? 'تم استيراد $imported مريض بنجاح' : 'Imported $imported patients',
    );
    notifyListeners();
    return imported;
  }

  // --- Appointments ---
  Future<String?> saveAppointment({
    Appointment? existing,
    required Patient patient,
    required String dateIso,
    required String timeSlot,
    required String procedureType,
    required AppointmentStatus status,
    required String notes,
  }) async {
    if (procedureType.trim().length < 2) {
      final msg = isAr ? 'يرجى تحديد نوع الإجراء' : 'Enter procedure type';
      _emitMessage(msg);
      return msg;
    }
    try {
      final res = await repository.saveAppointment(
        clinicId: _activeClinicId,
        memberUids: _memberUids(),
        currentAppointments: appointments,
        existing: existing,
        patient: patient,
        dateIso: dateIso,
        timeSlot: timeSlot,
        procedureType: procedureType,
        status: status,
        notes: notes,
        canSyncNow: canSyncNow,
      );
      if (existing == null) {
        appointments = [res.appointment, ...appointments];
      } else {
        appointments = appointments
            .map((a) => a.id == existing.id ? res.appointment : a)
            .toList();
      }
      await _persistAllLocal();
      await _logActivity(
        ActivitySection.appointments,
        existing == null ? 'حجز موعد' : 'تعديل موعد',
        'موعد ${patient.fullName} بتاريخ $dateIso الساعة $timeSlot ($procedureType)',
      );
      _emitMessage(
        res.synced
            ? (isAr ? 'تم حفظ الموعد' : 'Appointment saved')
            : (isAr ? 'حُفظ الموعد محلياً' : 'Saved locally'),
      );
      notifyListeners();
      return null;
    } catch (e) {
      final msg = e.toString().replaceFirst('Bad state: ', '');
      _emitMessage(msg);
      return msg;
    }
  }

  Future<void> advanceAppointmentStatus(
    Appointment apt,
    AppointmentStatus target,
  ) async {
    await repository.updateAppointmentStatus(
      clinicId: _activeClinicId,
      appointment: apt,
      newStatus: target,
      canSyncNow: canSyncNow,
    );
    appointments = appointments
        .map((a) => a.id == apt.id ? a.copyWith(status: target.key) : a)
        .toList();
    await _persistAllLocal();
    await _logActivity(
      ActivitySection.appointments,
      'تغيير حالة موعد',
      '${apt.patientName} (${apt.appointmentDate} ${apt.timeSlot}) -> ${target.labelAr}',
    );
    _emitMessage(target.label(isAr));
    notifyListeners();
  }

  Future<void> deleteAppointment(Appointment apt) async {
    await repository.deleteDocument(
      clinicId: _activeClinicId,
      collection: 'appointments',
      docId: apt.id,
      labelAr: apt.patientName,
      canSyncNow: canSyncNow,
    );
    appointments = appointments.where((a) => a.id != apt.id).toList();
    await _persistAllLocal();
    notifyListeners();
  }

  // --- Clinical ---
  Future<void> saveDiagnosis({
    DiagnosisRecord? existing,
    required String patientId,
    required String toothNumber,
    required String findings,
    required String notes,
  }) async {
    if (_activeRole != UserRole.doctor) return;
    if (existing != null && !canSyncNow) {
      _emitMessage(
        isAr
            ? 'لا يمكن تعديل تشخيص سابق أثناء انقطاع الاتصال'
            : 'Cannot edit previous diagnosis offline',
      );
      return;
    }
    if (toothNumber.trim().isEmpty || findings.trim().length < 2) {
      _emitMessage(
        isAr ? 'يرجى تعبئة رقم السن ونتائج التشخيص' : 'Enter tooth # and findings',
      );
      return;
    }
    final res = await repository.saveDiagnosis(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      existing: existing,
      patientId: patientId,
      toothNumber: toothNumber,
      findings: findings,
      notes: notes,
      canSyncNow: canSyncNow,
    );
    if (existing == null) {
      diagnoses = [res.record, ...diagnoses];
    } else {
      diagnoses = diagnoses
          .map((d) => d.id == existing.id ? res.record : d)
          .toList();
    }
    await _persistAllLocal();
    _emitMessage(isAr ? 'تم حفظ التشخيص' : 'Diagnosis saved');
    notifyListeners();
  }

  Future<void> saveTreatmentPlan({
    TreatmentPlan? existing,
    required String patientId,
    required String title,
    required List<TreatmentPlanItem> items,
  }) async {
    if (_activeRole != UserRole.doctor) return;
    if (existing != null && !canSyncNow) {
      _emitMessage(
        isAr
            ? 'لا يمكن تعديل خطة علاجية سابقة أثناء انقطاع الاتصال'
            : 'Cannot edit previous plan offline',
      );
      return;
    }
    if (existing == null &&
        treatmentPlans.any((p) => p.patientId == patientId && p.status == 'active')) {
      _emitMessage(
        isAr ? 'توجد خطة نشطة حالياً؛ أكملها أولاً' : 'Complete the active plan first',
      );
      return;
    }
    final res = await repository.saveTreatmentPlan(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      existing: existing,
      patientId: patientId,
      title: title,
      items: items,
      canSyncNow: canSyncNow,
    );
    if (existing == null) {
      treatmentPlans = [res.plan, ...treatmentPlans];
    } else {
      treatmentPlans = treatmentPlans
          .map((p) => p.id == existing.id ? res.plan : p)
          .toList();
    }
    await _persistAllLocal();
    _emitMessage(isAr ? 'تم حفظ الخطة العلاجية' : 'Plan saved');
    notifyListeners();
  }

  Future<void> updatePlanItemStatus(
    TreatmentPlan plan,
    String itemId,
    PlanItemStatus newStatus,
  ) async {
    final updated = plan.items
        .map((i) => i.id == itemId ? i.copyWith(status: newStatus.key) : i)
        .toList();
    await saveTreatmentPlan(
      existing: plan,
      patientId: plan.patientId,
      title: plan.title,
      items: updated,
    );
  }

  Future<void> addTreatment({
    required Patient patient,
    required String toothNumber,
    required String diagnosis,
    required String procedure,
    required int costSyp,
    required String notes,
    List<ConsumedMaterialRequest> consumed = const [],
  }) async {
    if (_activeRole != UserRole.doctor) return;
    if (toothNumber.trim().isEmpty ||
        diagnosis.trim().length < 2 ||
        procedure.trim().length < 2) {
      _emitMessage(
        isAr
            ? 'يرجى تعبئة رقم السن والتشخيص والإجراء'
            : 'Fill tooth #, diagnosis & procedure',
      );
      return;
    }
    try {
      final res = await repository.addTreatment(
        clinicId: _activeClinicId,
        memberUids: _memberUids(),
        patient: patient,
        toothNumber: toothNumber,
        diagnosis: diagnosis,
        procedure: procedure,
        costSyp: costSyp,
        notes: notes,
        consumedMaterials: consumed,
        canSyncNow: canSyncNow,
      );
      treatments = [res.treatment, ...treatments];
      if (costSyp > 0) {
        patients = patients
            .map((p) => p.id == patient.id
                ? p.copyWith(totalChargedSyp: res.newCharged)
                : p)
            .toList();
      }
      for (final c in consumed) {
        inventory = inventory
            .map((i) => i.id == c.item.id
                ? i.copyWith(quantity: (i.quantity - c.quantity).clamp(0, 100000))
                : i)
            .toList();
      }
      await _persistAllLocal();
      _emitMessage(
        res.synced
            ? (isAr ? 'تم تسجيل العلاج المنفذ' : 'Treatment logged')
            : (isAr ? 'سُجّل محلياً بانتظار المزامنة' : 'Saved locally'),
      );
      notifyListeners();
    } catch (e) {
      _emitMessage(e.toString().replaceFirst('Bad state: ', ''));
    }
  }

  // --- Finance ---
  Future<void> recordPayment({
    required Patient patient,
    required int amountSyp,
    required PaymentMethod method,
    required String referenceCode,
    required String notes,
  }) async {
    if (amountSyp <= 0) {
      _emitMessage(isAr ? 'يرجى إدخال مبلغ صحيح' : 'Enter valid amount');
      return;
    }
    try {
      final res = await repository.recordPayment(
        clinicId: _activeClinicId,
        memberUids: _memberUids(),
        patient: patient,
        amountSyp: amountSyp,
        method: method,
        referenceCode: referenceCode,
        notes: notes,
        canSyncNow: canSyncNow,
      );
      payments = [res.payment, ...payments];
      patients = patients
          .map((p) => p.id == patient.id ? p.copyWith(totalPaidSyp: res.newPaid) : p)
          .toList();
      await _persistAllLocal();
      await _logActivity(
        ActivitySection.payments,
        'تسجيل دفعة',
        'دفعة ${patient.fullName}: $amountSyp ل.س (${method.labelAr})',
      );
      _emitMessage(
        res.synced
            ? (isAr ? 'تم تسجيل دفعة ${method.labelAr}' : 'Payment saved')
            : (isAr
                ? 'دفعة محلية معلّقة للمزامنة'
                : 'Payment pending server sync'),
      );
      notifyListeners();
    } catch (e) {
      _emitMessage(e.toString().replaceFirst('Bad state: ', ''));
    }
  }

  Future<void> deletePayment(Payment payment) async {
    await repository.deleteDocument(
      clinicId: _activeClinicId,
      collection: 'payments',
      docId: payment.id,
      labelAr: payment.patientName,
      canSyncNow: canSyncNow,
    );
    payments = payments.where((p) => p.id != payment.id).toList();
    await _persistAllLocal();
    notifyListeners();
  }

  Future<void> saveExpense({
    ClinicExpense? existing,
    required String title,
    required ExpenseCategory category,
    required int amountSyp,
    required String paymentStatus,
    required PaymentMethod method,
    required String expenseDate,
    required String notes,
  }) async {
    if (_activeRole != UserRole.doctor) return;
    if (title.trim().length < 2 || amountSyp <= 0) {
      _emitMessage(isAr ? 'أدخل بيان المصروف والمبلغ' : 'Enter title and amount');
      return;
    }
    final res = await repository.saveExpense(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      existing: existing,
      title: title,
      category: category,
      amountSyp: amountSyp,
      paymentStatus: paymentStatus,
      method: method,
      expenseDate: expenseDate,
      notes: notes,
      canSyncNow: canSyncNow,
    );
    if (existing == null) {
      expenses = [res.expense, ...expenses];
    } else {
      expenses = expenses
          .map((e) => e.id == existing.id ? res.expense : e)
          .toList();
    }
    await _persistAllLocal();
    _emitMessage(isAr ? 'تم حفظ المصروف' : 'Expense saved');
    notifyListeners();
  }

  Future<void> toggleExpensePaid(ClinicExpense expense) async {
    final next = expense.paymentStatus == 'paid' ? 'unpaid' : 'paid';
    await saveExpense(
      existing: expense,
      title: expense.title,
      category: ExpenseCategory.fromKey(expense.category),
      amountSyp: expense.amountSyp,
      paymentStatus: next,
      method: PaymentMethod.fromKey(expense.method),
      expenseDate: expense.expenseDate,
      notes: expense.notes,
    );
  }

  Future<void> deleteExpense(ClinicExpense expense) async {
    await repository.deleteDocument(
      clinicId: _activeClinicId,
      collection: 'expenses',
      docId: expense.id,
      labelAr: expense.title,
      canSyncNow: canSyncNow,
    );
    expenses = expenses.where((e) => e.id != expense.id).toList();
    await _persistAllLocal();
    notifyListeners();
  }

  Future<void> saveInvoice({
    required Patient patient,
    required String description,
    required int totalSyp,
    required int paidSyp,
    required String invoiceDate,
    required String notes,
  }) async {
    if (description.trim().length < 2 || totalSyp <= 0) {
      _emitMessage(
        isAr ? 'أدخل بيان الفاتورة والمبلغ الإجمالي' : 'Enter description and total',
      );
      return;
    }
    final res = await repository.saveInvoice(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      currentInvoices: invoices,
      patient: patient,
      description: description,
      totalSyp: totalSyp,
      paidSyp: paidSyp,
      invoiceDate: invoiceDate,
      notes: notes,
      canSyncNow: canSyncNow,
    );
    invoices = [res.invoice, ...invoices];
    await _persistAllLocal();
    await _logActivity(
      ActivitySection.invoices,
      'إصدار فاتورة',
      'فاتورة ${res.invoice.invoiceNumber} - ${patient.fullName} ($totalSyp ل.س)',
    );
    _emitMessage(isAr ? 'تم إصدار الفاتورة' : 'Invoice created');
    notifyListeners();
  }

  Future<void> payInvoiceRemaining(ClinicInvoice invoice) async {
    await repository.updateInvoiceFields(
      clinicId: _activeClinicId,
      invoice: invoice,
      paidSyp: invoice.totalSyp,
      status: InvoiceStatus.paid.key,
      canSyncNow: canSyncNow,
    );
    invoices = invoices
        .map((i) => i.id == invoice.id
            ? ClinicInvoice(
                id: i.id,
                clinicId: i.clinicId,
                ownerId: i.ownerId,
                memberUids: i.memberUids,
                invoiceNumber: i.invoiceNumber,
                patientId: i.patientId,
                patientName: i.patientName,
                description: i.description,
                totalSyp: i.totalSyp,
                paidSyp: i.totalSyp,
                status: InvoiceStatus.paid.key,
                invoiceDate: i.invoiceDate,
                notes: i.notes,
                recordedByUid: i.recordedByUid,
              )
            : i)
        .toList();
    await _persistAllLocal();
    _emitMessage(isAr ? 'تم سداد الفاتورة بالكامل' : 'Invoice settled');
    notifyListeners();
  }

  Future<void> voidInvoice(ClinicInvoice invoice) async {
    if (_activeRole != UserRole.doctor) return;
    await repository.updateInvoiceFields(
      clinicId: _activeClinicId,
      invoice: invoice,
      paidSyp: invoice.paidSyp,
      status: InvoiceStatus.voided.key,
      canSyncNow: canSyncNow,
    );
    invoices = invoices
        .map((i) => i.id == invoice.id
            ? ClinicInvoice(
                id: i.id,
                clinicId: i.clinicId,
                ownerId: i.ownerId,
                memberUids: i.memberUids,
                invoiceNumber: i.invoiceNumber,
                patientId: i.patientId,
                patientName: i.patientName,
                description: i.description,
                totalSyp: i.totalSyp,
                paidSyp: i.paidSyp,
                status: InvoiceStatus.voided.key,
                invoiceDate: i.invoiceDate,
                notes: i.notes,
                recordedByUid: i.recordedByUid,
              )
            : i)
        .toList();
    await _persistAllLocal();
    _emitMessage(
      isAr ? 'أُلغيت الفاتورة مع حفظ السجل التاريخي' : 'Invoice voided',
    );
    notifyListeners();
  }

  String buildFinanceReportCsv(String startIso, String endIso) {
    _logActivity(
      ActivitySection.invoices,
      'تصدير تقرير مالي',
      'تصدير تقرير الفترة من $startIso إلى $endIso',
    );
    return ClinicBackupHelper.exportFinanceReportCsv(
      payments: payments,
      expenses: expenses,
      invoices: invoices,
      startIso: startIso,
      endIso: endIso,
    );
  }

  String buildBackupJson() {
    _logActivity(
      ActivitySection.backup,
      'تصدير نسخة احتياطية',
      'تصدير بيانات العيادة بصيغة JSON (${patients.length} مريض)',
    );
    return ClinicBackupHelper.buildClinicBackupJson(
      clinic: _clinic,
      patients: patients,
      appointments: appointments,
      diagnoses: diagnoses,
      treatmentPlans: treatmentPlans,
      treatments: treatments,
      payments: payments,
      expenses: expenses,
      invoices: invoices,
      inventory: inventory,
      purchases: purchases,
    );
  }

  // --- Inventory & Purchases ---
  Future<void> saveInventoryItem({
    InventoryItem? existing,
    required String name,
    required InventoryCategory category,
    required int quantity,
    required String unit,
    required int minThreshold,
    required String supplier,
  }) async {
    if (_activeRole != UserRole.doctor) return;
    if (name.trim().length < 2) {
      _emitMessage(isAr ? 'يرجى إدخال اسم المادة' : 'Enter item name');
      return;
    }
    final res = await repository.saveInventoryItem(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      existing: existing,
      name: name,
      category: category,
      quantity: quantity,
      unit: unit,
      minThreshold: minThreshold,
      supplier: supplier,
      canSyncNow: canSyncNow,
    );
    if (existing == null) {
      inventory = [res.item, ...inventory];
    } else {
      inventory = inventory
          .map((i) => i.id == existing.id ? res.item : i)
          .toList();
    }
    await _persistAllLocal();
    await _logActivity(
      ActivitySection.inventory,
      existing == null ? 'إضافة مادة' : 'تعديل مادة',
      'المادة: $name ($quantity $unit)',
    );
    _emitMessage(isAr ? 'تم حفظ الصنف' : 'Item saved');
    notifyListeners();
  }

  Future<void> adjustInventoryStock(InventoryItem item, int delta) async {
    final newQty = (item.quantity + delta).clamp(0, 100000);
    await repository.adjustInventoryQuantity(
      clinicId: _activeClinicId,
      item: item,
      newQuantity: newQty,
      canSyncNow: canSyncNow,
    );
    inventory = inventory
        .map((i) => i.id == item.id ? i.copyWith(quantity: newQty) : i)
        .toList();
    await _persistAllLocal();
    notifyListeners();
  }

  Future<void> deleteInventoryItem(InventoryItem item) async {
    await repository.deleteDocument(
      clinicId: _activeClinicId,
      collection: 'inventory',
      docId: item.id,
      labelAr: item.name,
      canSyncNow: canSyncNow,
    );
    inventory = inventory.where((i) => i.id != item.id).toList();
    await _persistAllLocal();
    notifyListeners();
  }

  Future<void> savePurchase({
    required InventoryItem item,
    required int quantity,
    required int unitCostSyp,
    required String supplier,
    required PaymentMethod method,
    required bool logAsExpense,
    required String notes,
  }) async {
    if (_activeRole != UserRole.doctor || quantity <= 0) return;
    final today = ClinicDateUtils.todayIso();
    final res = await repository.savePurchase(
      clinicId: _activeClinicId,
      memberUids: _memberUids(),
      item: item,
      quantity: quantity,
      unitCostSyp: unitCostSyp,
      supplier: supplier,
      method: method,
      purchaseDate: today,
      notes: notes,
      canSyncNow: canSyncNow,
    );
    purchases = [res.purchase, ...purchases];
    inventory = inventory
        .map((i) => i.id == item.id ? i.copyWith(quantity: i.quantity + quantity) : i)
        .toList();
    if (logAsExpense && res.purchase.totalCostSyp > 0) {
      await saveExpense(
        title: 'شراء ${item.name} (×$quantity)',
        category: ExpenseCategory.supplies,
        amountSyp: res.purchase.totalCostSyp,
        paymentStatus: 'paid',
        method: method,
        expenseDate: today,
        notes: notes,
      );
    } else {
      await _persistAllLocal();
    }
    await _logActivity(
      ActivitySection.purchases,
      'شراء مخزون',
      'شراء ${item.name} ×$quantity (${res.purchase.totalCostSyp} ل.س)',
    );
    _emitMessage(
      isAr ? 'تم تسجيل الشراء وزيادة المخزون' : 'Purchase logged & stock updated',
    );
    notifyListeners();
  }

  @override
  void dispose() {
    _connectivitySub?.cancel();
    for (final s in _cloudSubs) {
      s.cancel();
    }
    _outageTimer?.cancel();
    _messagesCtrl.close();
    super.dispose();
  }
}
