package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClinicPreferences
import com.example.data.local.PendingSyncEntity
import com.example.data.local.PinConfigState
import com.example.data.local.StaffPinManager
import com.example.data.model.ActivityLog
import com.example.data.model.ActivitySection
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.AttachmentCategory
import com.example.data.model.Clinic
import com.example.data.model.ClinicExpense
import com.example.data.model.ClinicInvoice
import com.example.data.model.DiagnosisRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.Gender
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.MedicalAttachment
import com.example.data.model.Patient
import com.example.data.model.PatientAuditLog
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.PlanItemStatus
import com.example.data.model.PurchaseRecord
import com.example.data.model.StaffMember
import com.example.data.model.Treatment
import com.example.data.model.TreatmentPlan
import com.example.data.model.TreatmentPlanItem
import com.example.data.model.UserRole
import com.example.data.repository.ClinicRepository
import com.example.data.repository.ConsumedMaterialRequest
import com.example.data.sync.NetworkMonitor
import com.example.i18n.AppLanguage
import com.example.util.BackupPreview
import com.example.util.ClinicBackupHelper
import com.example.util.ClinicCsvHelper
import com.example.util.CsvImportPreview
import com.example.util.WhatsAppHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ClinicTab(val labelAr: String, val labelEn: String) {
    HOME("الرئيسية", "Home"),
    PATIENTS("المرضى", "Patients"),
    APPOINTMENTS("المواعيد", "Appointments"),
    FINANCE("المالية", "Finance"),
    INVENTORY("المخزون", "Inventory");

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn
}

data class SyncStatusState(
    val isOnline: Boolean = true,
    val isManualOfflineMode: Boolean = false,
    val isSyncing: Boolean = false,
    val pendingCount: Int = 0,
    val lastSyncMessage: String? = null,
    val lastOnlineMillis: Long = 0L,
    val lastSyncMillis: Long = 0L,
    val offlineStartedMillis: Long = 0L,
    val offlineDurationMinutes: Long = 0L
) {
    val canSyncCloud: Boolean get() = isOnline && !isManualOfflineMode
    val isThirtyMinOutageAlert: Boolean get() = !canSyncCloud && offlineDurationMinutes >= 30L
}

private data class SyncTimeMeta(
    val lastOnline: Long,
    val lastSync: Long,
    val offlineStarted: Long,
    val nowTick: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
class ClinicViewModel(
    private val repository: ClinicRepository,
    private val networkMonitor: NetworkMonitor,
    private val pinManager: StaffPinManager,
    private val preferences: ClinicPreferences,
    val currentUserId: String,
    private val displayName: String,
    private val email: String
) : ViewModel() {

    private val _language = MutableStateFlow(preferences.getLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(ClinicTab.HOME)
    val selectedTab: StateFlow<ClinicTab> = _selectedTab.asStateFlow()

    private val _selectedPatientId = MutableStateFlow<String?>(null)
    val selectedPatientId: StateFlow<String?> = _selectedPatientId.asStateFlow()

    private val _activeClinicId = MutableStateFlow(currentUserId)
    val activeClinicId: StateFlow<String> = _activeClinicId.asStateFlow()

    private val _clinic = MutableStateFlow(Clinic(id = currentUserId, ownerId = currentUserId))
    val clinic: StateFlow<Clinic> = _clinic.asStateFlow()

    private val _staff = MutableStateFlow<List<StaffMember>>(emptyList())
    val staff: StateFlow<List<StaffMember>> = _staff.asStateFlow()

    private val _pinConfig = MutableStateFlow(pinManager.getConfig())
    val pinConfig: StateFlow<PinConfigState> = _pinConfig.asStateFlow()

    private val _isPinLocked = MutableStateFlow(
        pinManager.getConfig().isDoctorPinSet && pinManager.getConfig().lockOnLaunch
    )
    val isPinLocked: StateFlow<Boolean> = _isPinLocked.asStateFlow()

    private val _activeRole = MutableStateFlow(UserRole.DOCTOR)
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _isOwnerDoctor = MutableStateFlow(true)
    val isOwnerDoctor: StateFlow<Boolean> = _isOwnerDoctor.asStateFlow()

    private val _isOnline = MutableStateFlow(networkMonitor.isCurrentlyOnline())
    private val _isManualOffline = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)
    private val _lastSyncMessage = MutableStateFlow<String?>(null)
    private val _lastOnlineMillis = MutableStateFlow(preferences.getLastOnlineMillis())
    private val _lastSyncMillis = MutableStateFlow(preferences.getLastSyncMillis())
    private val _offlineStartedMillis = MutableStateFlow(preferences.getOfflineStartedMillis())
    private val _nowTick = MutableStateFlow(System.currentTimeMillis())

    private val _importPreview = MutableStateFlow<CsvImportPreview?>(null)
    val importPreview: StateFlow<CsvImportPreview?> = _importPreview.asStateFlow()

    private val _restorePreview = MutableStateFlow<BackupPreview?>(null)
    val restorePreview: StateFlow<BackupPreview?> = _restorePreview.asStateFlow()

    private val _showActivityLogScreen = MutableStateFlow(false)
    val showActivityLogScreen: StateFlow<Boolean> = _showActivityLogScreen.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    val patients: StateFlow<List<Patient>> = _activeClinicId
        .flatMapLatest { repository.observeLocalPatients(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appointments: StateFlow<List<Appointment>> = _activeClinicId
        .flatMapLatest { repository.observeLocalAppointments(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val diagnoses: StateFlow<List<DiagnosisRecord>> = _activeClinicId
        .flatMapLatest { repository.extended.observeDiagnoses(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val treatmentPlans: StateFlow<List<TreatmentPlan>> = _activeClinicId
        .flatMapLatest { repository.extended.observeTreatmentPlans(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val treatments: StateFlow<List<Treatment>> = _activeClinicId
        .flatMapLatest { repository.observeLocalTreatments(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val payments: StateFlow<List<Payment>> = _activeClinicId
        .flatMapLatest { repository.observeLocalPayments(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val expenses: StateFlow<List<ClinicExpense>> = _activeClinicId
        .flatMapLatest { repository.extended.observeExpenses(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val attachments: StateFlow<List<MedicalAttachment>> = _activeClinicId
        .flatMapLatest { repository.extended.observeAttachments(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<PatientAuditLog>> = _activeClinicId
        .flatMapLatest { repository.extended.observeAuditLogs(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val inventory: StateFlow<List<InventoryItem>> = _activeClinicId
        .flatMapLatest { repository.observeLocalInventory(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val invoices: StateFlow<List<ClinicInvoice>> = _activeClinicId
        .flatMapLatest { repository.ledger.observeInvoices(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val purchases: StateFlow<List<PurchaseRecord>> = _activeClinicId
        .flatMapLatest { repository.ledger.observePurchases(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> = _activeClinicId
        .flatMapLatest { repository.ledger.observeActivityLogs(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingQueue: StateFlow<List<PendingSyncEntity>> = _activeClinicId
        .flatMapLatest { repository.observePendingQueue(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val syncTimeMetaFlow = combine(
        _lastOnlineMillis, _lastSyncMillis, _offlineStartedMillis, _nowTick
    ) { lo, ls, os, now -> SyncTimeMeta(lo, ls, os, now) }

    val syncStatus: StateFlow<SyncStatusState> = combine(
        combine(_isOnline, _isManualOffline, _isSyncing) { o, m, s -> Triple(o, m, s) },
        _activeClinicId.flatMapLatest { repository.observePendingCount(it) },
        _lastSyncMessage,
        syncTimeMetaFlow
    ) { (online, manualOff, syncing), count, msg, meta ->
        val canSync = online && !manualOff
        val durationMin = if (!canSync && meta.offlineStarted > 0L) {
            ((meta.nowTick - meta.offlineStarted).coerceAtLeast(0L)) / 60_000L
        } else 0L
        SyncStatusState(
            isOnline = online,
            isManualOfflineMode = manualOff,
            isSyncing = syncing,
            pendingCount = count,
            lastSyncMessage = msg,
            lastOnlineMillis = meta.lastOnline,
            lastSyncMillis = meta.lastSync,
            offlineStartedMillis = meta.offlineStarted,
            offlineDurationMinutes = durationMin
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        SyncStatusState(isOnline = networkMonitor.isCurrentlyOnline())
    )

    private var cloudSyncJobs: List<Job> = emptyList()

    init {
        val initiallyOnline = networkMonitor.isCurrentlyOnline()
        val now = System.currentTimeMillis()
        if (initiallyOnline) {
            markOnlineNow(now)
        } else if (_offlineStartedMillis.value == 0L) {
            markOfflineStarted(now)
        }

        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                val wasOffline = !_isOnline.value
                _isOnline.value = online
                val ts = System.currentTimeMillis()
                if (online) {
                    markOnlineNow(ts)
                    if (!_isManualOffline.value) _offlineStartedMillis.value = 0L
                    if (!_isManualOffline.value) preferences.setOfflineStartedMillis(0L)
                    if (wasOffline || !_isManualOffline.value) triggerSyncIfPossible(silent = true)
                } else {
                    markOfflineStarted(ts)
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(60_000L)
                _nowTick.value = System.currentTimeMillis()
            }
        }
        bootstrapAndListen()
    }

    private fun markOnlineNow(ts: Long) {
        _lastOnlineMillis.value = ts
        preferences.setLastOnlineMillis(ts)
    }

    private fun markOfflineStarted(ts: Long) {
        if (_offlineStartedMillis.value == 0L) {
            _offlineStartedMillis.value = ts
            preferences.setOfflineStartedMillis(ts)
        }
        _nowTick.value = ts
    }

    private fun actorLabel(): String =
        if (_activeRole.value == UserRole.DOCTOR) displayName.ifBlank { "الطبيبة" } else "موظف الاستقبال"

    private fun bootstrapAndListen() {
        viewModelScope.launch {
            val res = repository.ensureClinicBootstrapped(currentUserId, displayName, email)
            res.onSuccess { loadedClinic ->
                val resolvedId = loadedClinic.id.ifBlank { currentUserId }
                _activeClinicId.value = resolvedId
                _clinic.value = loadedClinic
                _isOwnerDoctor.value = loadedClinic.ownerId == currentUserId
                markOnlineNow(System.currentTimeMillis())
                startCloudMirrors(resolvedId)
                triggerSyncIfPossible(silent = true)
            }.onFailure { err ->
                markOfflineStarted(System.currentTimeMillis())
                _toastMessages.tryEmit(if (isAr()) "وضع العمل المحلي مفعّل مؤقتاً" else "Offline local mode active")
                _lastSyncMessage.value = err.localizedMessage
            }
        }
    }

    private fun startCloudMirrors(clinicId: String) {
        cloudSyncJobs.forEach { it.cancel() }
        cloudSyncJobs = listOf(
            viewModelScope.launch { repository.observeClinic(clinicId).collect { c -> if (c != null) _clinic.value = c } },
            viewModelScope.launch { repository.observeStaff(clinicId, currentUserId).collect { s -> _staff.value = s } },
            viewModelScope.launch { repository.observeAndCachePatients(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.observeAndCacheAppointments(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.extended.mirrorDiagnoses(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.extended.mirrorTreatmentPlans(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.observeAndCacheTreatments(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.observeAndCachePayments(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.extended.mirrorExpenses(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.extended.mirrorAttachments(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.extended.mirrorAuditLogs(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.observeAndCacheInventory(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.ledger.mirrorInvoices(clinicId, currentUserId).collect {} },
            viewModelScope.launch { repository.ledger.mirrorPurchases(clinicId, currentUserId).collect {} }
        ) + if (_isOwnerDoctor.value) {
            listOf(viewModelScope.launch { repository.ledger.mirrorActivityLogs(clinicId, currentUserId).collect {} })
        } else {
            emptyList()
        }
    }

    private fun logActivityAsync(section: ActivitySection, action: String, details: String) {
        viewModelScope.launch {
            repository.ledger.logActivity(
                _activeClinicId.value, currentMemberUids(),
                section, action, actorLabel(), details, canSyncNow()
            )
        }
    }

    fun openActivityLogScreen() {
        if (_activeRole.value != UserRole.DOCTOR || !_isOwnerDoctor.value) {
            _toastMessages.tryEmit(if (isAr()) "سجل النشاط متاح للطبيبة فقط" else "Activity log is Doctor-only")
            return
        }
        _showActivityLogScreen.value = true
    }

    fun closeActivityLogScreen() {
        _showActivityLogScreen.value = false
    }

    private fun isAr(): Boolean = _language.value == AppLanguage.AR

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        preferences.setLanguage(lang)
    }

    fun setGlobalSearchQuery(query: String) {
        _globalSearchQuery.value = query
    }

    fun selectTab(tab: ClinicTab) { _selectedTab.value = tab }
    fun openPatientDetail(patientId: String) { _selectedPatientId.value = patientId }
    fun closePatientDetail() { _selectedPatientId.value = null }

    fun switchRolePreview(role: UserRole) {
        if (!_isOwnerDoctor.value) return
        if (_pinConfig.value.isDoctorPinSet && role == UserRole.DOCTOR && _activeRole.value != UserRole.DOCTOR) {
            _isPinLocked.value = true
            _toastMessages.tryEmit(if (isAr()) "أدخل رمز الطبيبة للعودة للصلاحيات الكاملة" else "Enter Doctor PIN to switch back")
            return
        }
        _activeRole.value = role
        _toastMessages.tryEmit(if (isAr()) "تم التبديل إلى واجهة ${role.labelAr}" else "Switched to ${role.labelEn} view")
    }

    fun lockWorkspace() {
        if (!_pinConfig.value.isDoctorPinSet) {
            _toastMessages.tryEmit(if (isAr()) "يرجى تعيين رمز PIN للطبيبة أولاً من الإعدادات" else "Please set a Doctor PIN first")
            return
        }
        _selectedPatientId.value = null
        _isPinLocked.value = true
    }

    fun verifyPin(role: UserRole, pin: String): Boolean = pinManager.verifyPin(role, pin)

    fun onPinUnlocked(role: UserRole) {
        _activeRole.value = role
        _isPinLocked.value = false
        _toastMessages.tryEmit(if (isAr()) "مرحباً • وضع ${role.labelAr}" else "Welcome • ${role.labelEn}")
    }

    fun saveStaffPin(role: UserRole, pin: String) {
        if (_activeRole.value != UserRole.DOCTOR) return
        pinManager.setPin(role, pin)
        _pinConfig.value = pinManager.getConfig()
        logActivityAsync(ActivitySection.PERMISSIONS, "تعديل رمز PIN", "تعيين أو تحديث رمز دخول ${role.labelAr}")
        _toastMessages.tryEmit(if (isAr()) "تم حفظ رمز دخول ${role.labelAr}" else "${role.labelEn} PIN saved")
    }

    fun clearStaffPin(role: UserRole) {
        if (_activeRole.value != UserRole.DOCTOR) return
        pinManager.clearPin(role)
        _pinConfig.value = pinManager.getConfig()
        if (!_pinConfig.value.isDoctorPinSet) _isPinLocked.value = false
        logActivityAsync(ActivitySection.PERMISSIONS, "إلغاء رمز PIN", "إزالة رمز دخول ${role.labelAr}")
        _toastMessages.tryEmit(if (isAr()) "تم إلغاء رمز دخول ${role.labelAr}" else "${role.labelEn} PIN removed")
    }

    fun setLockOnLaunch(enabled: Boolean) {
        if (_activeRole.value != UserRole.DOCTOR) return
        pinManager.setLockOnLaunch(enabled)
        _pinConfig.value = pinManager.getConfig()
        logActivityAsync(ActivitySection.SETTINGS, "تعديل إعداد القفل", "القفل التلقائي عند الفتح: ${if (enabled) "مفعّل" else "معطّل"}")
    }

    fun toggleManualOfflineMode(enabled: Boolean) {
        _isManualOffline.value = enabled
        val ts = System.currentTimeMillis()
        if (enabled) {
            markOfflineStarted(ts)
            _toastMessages.tryEmit(if (isAr()) "تم تفعيل وضع عدم الاتصال (Offline Mode)" else "Offline Mode enabled")
        } else {
            if (_isOnline.value) {
                _offlineStartedMillis.value = 0L
                preferences.setOfflineStartedMillis(0L)
                markOnlineNow(ts)
            }
            triggerSyncIfPossible(silent = false)
        }
    }

    fun triggerSyncIfPossible(silent: Boolean = false) {
        if (!_isOnline.value || _isManualOffline.value || _isSyncing.value) {
            if (!silent && (!_isOnline.value || _isManualOffline.value)) {
                _toastMessages.tryEmit(if (isAr()) "لا يوجد اتصال نشط للمزامنة حالياً" else "No active connection for sync")
            }
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val summary = repository.syncPendingQueue(_activeClinicId.value)
                val ts = System.currentTimeMillis()
                if (summary.failedCount == 0) {
                    _lastSyncMillis.value = ts
                    preferences.setLastSyncMillis(ts)
                    markOnlineNow(ts)
                }
                when {
                    summary.syncedCount > 0 && summary.failedCount == 0 -> {
                        val m = if (isAr()) "تمت مزامنة ${summary.syncedCount} عملية" else "Synced ${summary.syncedCount} ops"
                        _lastSyncMessage.value = m
                        if (!silent) _toastMessages.tryEmit(m)
                    }
                    summary.failedCount > 0 -> {
                        _lastSyncMessage.value = summary.lastErrorMessage
                        if (!silent) _toastMessages.tryEmit(if (isAr()) "تعذرت مزامنة ${summary.failedCount} عملية" else "Failed ${summary.failedCount} ops")
                    }
                    else -> {
                        val m = if (isAr()) "البيانات محدثة بالكامل" else "All data up to date"
                        _lastSyncMessage.value = m
                        if (!silent) _toastMessages.tryEmit(m)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private fun currentMemberUids(): List<String> =
        (_clinic.value.memberUids + currentUserId + _activeClinicId.value).distinct()

    private fun canSyncNow(): Boolean = _isOnline.value && !_isManualOffline.value

    // --- Patients, Archive, Merge, CSV Import/Export ---
    fun savePatient(
        existingId: String?, fullName: String, phone: String, age: Long,
        gender: Gender, allergies: String, medicalNotes: String,
        onError: ((String) -> Unit)? = null,
        onDone: () -> Unit = {}
    ) {
        val normalizedPhone = WhatsAppHelper.normalizePhoneInput(phone)
        if (fullName.trim().length < 2 || !WhatsAppHelper.isValidSyrianMobile(normalizedPhone)) {
            val msg = if (isAr()) {
                "صيغة الرقم غير صحيحة — يجب أن تكون مثل: +963936375337"
            } else {
                "Invalid phone format — must be like +963936375337"
            }
            if (onError != null) onError(msg) else _toastMessages.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            repository.savePatient(
                _activeClinicId.value, currentMemberUids(), existingId,
                fullName, normalizedPhone, age, gender, allergies, medicalNotes,
                actorLabel(), canSyncNow()
            ).onSuccess { synced ->
                _toastMessages.tryEmit(if (synced) (if (isAr()) "تم حفظ بيانات المريض" else "Patient saved") else (if (isAr()) "حُفظ محلياً بانتظار المزامنة" else "Saved locally"))
                onDone()
            }.onFailure {
                val msg = if (isAr()) "تعذر حفظ بيانات المريض" else "Failed to save patient"
                if (onError != null) onError(msg) else _toastMessages.tryEmit(msg)
            }
        }
    }

    fun updatePatientMedicalAlerts(
        patient: Patient,
        allergies: String,
        medicalNotes: String,
        onDone: () -> Unit = {}
    ) {
        if (_activeRole.value != UserRole.DOCTOR) {
            _toastMessages.tryEmit(if (isAr()) "إضافة أو تعديل التنبيهات الطبية متاح للطبيب فقط" else "Doctor only")
            return
        }
        viewModelScope.launch {
            repository.savePatient(
                _activeClinicId.value,
                currentMemberUids(),
                patient.id,
                patient.fullName,
                patient.phone,
                patient.age,
                Gender.fromKey(patient.gender),
                allergies.trim(),
                medicalNotes.trim(),
                actorLabel(),
                canSyncNow()
            ).onSuccess { synced ->
                _toastMessages.tryEmit(
                    if (synced) (if (isAr()) "تم تحديث التنبيهات الطبية" else "Medical alerts updated")
                    else (if (isAr()) "حُفظت التنبيهات محلياً بانتظار المزامنة" else "Alerts saved locally")
                )
                onDone()
            }.onFailure {
                _toastMessages.tryEmit(if (isAr()) "تعذر حفظ التنبيهات الطبية" else "Failed to save medical alerts")
            }
        }
    }

    fun setPatientArchived(patient: Patient, archived: Boolean) {
        if (_activeRole.value != UserRole.DOCTOR) {
            _toastMessages.tryEmit(if (isAr()) "الأرشفة متاحة للطبيبة فقط" else "Doctor only")
            return
        }
        viewModelScope.launch {
            repository.extended.setPatientArchived(_activeClinicId.value, patient, archived, actorLabel(), canSyncNow())
                .onSuccess {
                    if (archived && _selectedPatientId.value == patient.id) _selectedPatientId.value = null
                    _toastMessages.tryEmit(if (archived) (if (isAr()) "تمت أرشفة الملف" else "Patient archived") else (if (isAr()) "تمت إعادة تفعيل الملف" else "Patient reactivated"))
                }
        }
    }

    fun mergePatients(source: Patient, target: Patient, onDone: () -> Unit = {}) {
        if (_activeRole.value != UserRole.DOCTOR) return
        viewModelScope.launch {
            repository.extended.mergePatients(_activeClinicId.value, source, target, actorLabel(), canSyncNow())
                .onSuccess {
                    _selectedPatientId.value = target.id
                    _toastMessages.tryEmit(if (isAr()) "تم دمج الملفين بنجاح" else "Files merged successfully")
                    onDone()
                }.onFailure {
                    _toastMessages.tryEmit(if (isAr()) "تعذر دمج الملفين" else "Merge failed")
                }
        }
    }

    fun parseCsvForImport(rawContent: String) {
        if (_activeRole.value != UserRole.DOCTOR) return
        val preview = ClinicCsvHelper.parseAndValidatePatientsCsv(rawContent, patients.value)
        _importPreview.value = preview
    }

    fun dismissCsvImport() { _importPreview.value = null }

    fun confirmCsvImport() {
        val preview = _importPreview.value ?: return
        if (preview.validRows.isEmpty()) {
            _importPreview.value = null
            return
        }
        viewModelScope.launch {
            repository.extended.bulkImportPatients(
                _activeClinicId.value, currentMemberUids(), preview.validRows, actorLabel(), canSyncNow()
            ).onSuccess { count ->
                _importPreview.value = null
                _toastMessages.tryEmit(if (isAr()) "تم استيراد $count مريض بنجاح" else "Imported $count patients")
            }
        }
    }

    fun buildExportCsvAndLog(): String {
        val csv = ClinicCsvHelper.exportPatientsToExcelCsv(patients.value)
        viewModelScope.launch {
            repository.extended.logAudit(
                _activeClinicId.value, currentMemberUids(), "bulk_export", "export",
                actorLabel(), "تصدير ${patients.value.size} مريض إلى Excel/CSV", canSyncNow()
            )
        }
        return csv
    }

    // --- Appointments ---
    fun saveAppointment(
        existingId: String?, patient: Patient, dateIso: String, timeSlot: String,
        procedureType: String, status: AppointmentStatus, notes: String, onDone: () -> Unit = {}
    ) {
        if (procedureType.trim().length < 2) {
            _toastMessages.tryEmit(if (isAr()) "يرجى تحديد نوع الإجراء" else "Enter procedure type")
            return
        }
        viewModelScope.launch {
            repository.saveAppointment(
                _activeClinicId.value, currentMemberUids(), existingId,
                patient.id, patient.fullName, dateIso, timeSlot, procedureType, status, notes, canSyncNow()
            ).onSuccess { synced ->
                logActivityAsync(
                    ActivitySection.APPOINTMENTS,
                    if (existingId == null) "حجز موعد" else "تعديل موعد",
                    "موعد ${patient.fullName} بتاريخ $dateIso الساعة $timeSlot ($procedureType)"
                )
                _toastMessages.tryEmit(if (synced) (if (isAr()) "تم حفظ الموعد" else "Appointment saved") else (if (isAr()) "حُفظ الموعد محلياً" else "Saved locally"))
                onDone()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: (if (isAr()) "تعذر حفظ الموعد (تداخل محتمل)" else "Appointment conflict"))
            }
        }
    }

    fun advanceAppointmentStatus(appointment: Appointment, targetStatus: AppointmentStatus) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(_activeClinicId.value, appointment, targetStatus, canSyncNow())
                .onSuccess {
                    logActivityAsync(
                        ActivitySection.APPOINTMENTS,
                        "تغيير حالة موعد",
                        "${appointment.patientName} (${appointment.appointmentDate} ${appointment.timeSlot}) -> ${targetStatus.labelAr}"
                    )
                    _toastMessages.tryEmit(targetStatus.label(isAr()))
                }
        }
    }

    // --- Clinical Separation: Diagnosis -> Treatment Plan -> Executed Treatment ---
    fun saveDiagnosis(
        existing: DiagnosisRecord?, patientId: String, toothNumber: String,
        findings: String, notes: String, onDone: () -> Unit = {}
    ) {
        if (_activeRole.value != UserRole.DOCTOR) return
        // Offline rule: Doctor CAN add NEW diagnosis offline, CANNOT edit previous one!
        if (existing != null && !canSyncNow()) {
            _toastMessages.tryEmit(if (isAr()) "لا يمكن تعديل تشخيص سابق أثناء انقطاع الاتصال" else "Cannot edit previous diagnosis offline")
            return
        }
        if (toothNumber.isBlank() || findings.trim().length < 2) {
            _toastMessages.tryEmit(if (isAr()) "يرجى تعبئة رقم السن ونتائج التشخيص" else "Enter tooth # and findings")
            return
        }
        viewModelScope.launch {
            repository.extended.saveDiagnosis(
                _activeClinicId.value, currentMemberUids(), existing,
                patientId, toothNumber, findings, notes, canSyncNow()
            ).onSuccess {
                _toastMessages.tryEmit(if (isAr()) "تم حفظ التشخيص" else "Diagnosis saved")
                onDone()
            }
        }
    }

    fun saveTreatmentPlan(
        existing: TreatmentPlan?, patientId: String, title: String,
        items: List<TreatmentPlanItem>, onDone: () -> Unit = {}
    ) {
        if (_activeRole.value != UserRole.DOCTOR) return
        if (existing != null && !canSyncNow()) {
            _toastMessages.tryEmit(if (isAr()) "لا يمكن تعديل خطة علاجية سابقة أثناء انقطاع الاتصال" else "Cannot edit previous plan offline")
            return
        }
        if (existing == null && treatmentPlans.value.any { it.patientId == patientId && it.status == "active" }) {
            _toastMessages.tryEmit(if (isAr()) "توجد خطة نشطة حالياً؛ أكملها أولاً" else "Complete the active plan first")
            return
        }
        if (title.trim().length < 2 || items.isEmpty()) {
            _toastMessages.tryEmit(if (isAr()) "أدخل عنوان الخطة وإجراء واحد على الأقل" else "Enter plan title and at least one item")
            return
        }
        viewModelScope.launch {
            repository.extended.saveTreatmentPlan(
                _activeClinicId.value, currentMemberUids(), existing,
                patientId, title, items, canSyncNow()
            ).onSuccess {
                _toastMessages.tryEmit(if (isAr()) "تم حفظ الخطة العلاجية" else "Plan saved")
                onDone()
            }
        }
    }

    fun updatePlanItemStatus(plan: TreatmentPlan, itemId: String, newStatus: PlanItemStatus) {
        if (_activeRole.value != UserRole.DOCTOR) return
        if (!canSyncNow()) {
            _toastMessages.tryEmit(if (isAr()) "لا يمكن تعديل خطة سابقة أثناء انقطاع الاتصال" else "Cannot modify existing plan offline")
            return
        }
        val updatedItems = plan.items.map { if (it.id == itemId) it.copy(status = newStatus.key) else it }
        viewModelScope.launch {
            repository.extended.saveTreatmentPlan(
                _activeClinicId.value, currentMemberUids(), plan,
                plan.patientId, plan.title, updatedItems, canSyncNow()
            ).onSuccess {
                val closed = updatedItems.all { it.status == PlanItemStatus.COMPLETED.key || it.status == PlanItemStatus.CANCELLED.key }
                if (closed) _toastMessages.tryEmit(if (isAr()) "اكتملت الخطة وحُفظت تاريخياً" else "Plan completed & archived historically")
            }
        }
    }

    fun addTreatment(
        patient: Patient, toothNumber: String, diagnosis: String, procedure: String,
        costSyp: Long, notes: String, consumedMaterials: List<ConsumedMaterialRequest> = emptyList(),
        onDone: () -> Unit = {}
    ) {
        if (_activeRole.value != UserRole.DOCTOR) return
        if (toothNumber.isBlank() || diagnosis.trim().length < 2 || procedure.trim().length < 2) {
            _toastMessages.tryEmit(if (isAr()) "يرجى تعبئة رقم السن والتشخيص والإجراء" else "Fill tooth #, diagnosis & procedure")
            return
        }
        viewModelScope.launch {
            repository.addTreatment(
                _activeClinicId.value, currentMemberUids(), patient,
                toothNumber, diagnosis, procedure, costSyp, notes, consumedMaterials, canSyncNow()
            ).onSuccess { synced ->
                _toastMessages.tryEmit(if (synced) (if (isAr()) "تم تسجيل العلاج المنفذ" else "Treatment logged") else (if (isAr()) "سُجّل محلياً (غير معتمد نهائياً على الخادم)" else "Saved locally (pending server sync)"))
                onDone()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: (if (isAr()) "تعذر تسجيل العلاج" else "Failed to save treatment"))
            }
        }
    }

    // --- Payments & Expenses ---
    fun recordPayment(
        patient: Patient, amountSyp: Long, method: PaymentMethod,
        referenceCode: String, notes: String, onDone: () -> Unit = {}
    ) {
        if (amountSyp <= 0L) {
            _toastMessages.tryEmit(if (isAr()) "يرجى إدخال مبلغ صحيح" else "Enter valid amount")
            return
        }
        viewModelScope.launch {
            repository.recordPayment(
                _activeClinicId.value, currentMemberUids(), patient,
                amountSyp, method, referenceCode, notes, canSyncNow()
            ).onSuccess { synced ->
                logActivityAsync(
                    ActivitySection.PAYMENTS,
                    "تسجيل دفعة",
                    "دفعة ${patient.fullName}: $amountSyp ل.س (${method.labelAr})"
                )
                _toastMessages.tryEmit(
                    if (synced) (if (isAr()) "تم تسجيل دفعة ${method.labelAr}" else "Payment saved")
                    else (if (isAr()) "دفعة محلية معلّقة للمزامنة (غير معتمدة نهائياً)" else "Payment pending server sync")
                )
                onDone()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: (if (isAr()) "تعذر تسجيل الدفعة" else "Failed to record payment"))
            }
        }
    }

    // --- Invoices & Purchases ---
    fun saveInvoice(
        patient: Patient, description: String, totalSyp: Long,
        paidSyp: Long, invoiceDate: String, notes: String, onDone: () -> Unit = {}
    ) {
        if (description.trim().length < 2 || totalSyp <= 0L) {
            _toastMessages.tryEmit(if (isAr()) "أدخل بيان الفاتورة والمبلغ الإجمالي" else "Enter invoice description and total")
            return
        }
        val bucket = System.currentTimeMillis() / 15_000L
        val opKey = "inv_${patient.id}_${totalSyp}_${description.trim().take(20)}_$bucket"
        viewModelScope.launch {
            repository.ledger.saveInvoice(
                _activeClinicId.value, currentMemberUids(), patient,
                description, totalSyp, paidSyp, invoiceDate, notes,
                actorLabel(), opKey, canSyncNow()
            ).onSuccess { synced ->
                _toastMessages.tryEmit(if (synced) (if (isAr()) "تم إصدار الفاتورة" else "Invoice created") else (if (isAr()) "حُفظت الفاتورة محلياً" else "Invoice saved locally"))
                onDone()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: (if (isAr()) "تعذر حفظ الفاتورة" else "Failed to save invoice"))
            }
        }
    }

    fun recordInvoicePayment(invoice: ClinicInvoice, amountSyp: Long) {
        viewModelScope.launch {
            repository.ledger.recordInvoicePayment(_activeClinicId.value, invoice, amountSyp, actorLabel(), canSyncNow())
                .onSuccess { _toastMessages.tryEmit(if (isAr()) "تم تحديث سداد الفاتورة" else "Invoice payment recorded") }
                .onFailure { err -> _toastMessages.tryEmit(err.localizedMessage ?: "Error") }
        }
    }

    fun voidInvoice(invoice: ClinicInvoice, reason: String) {
        if (_activeRole.value != UserRole.DOCTOR) return
        viewModelScope.launch {
            repository.ledger.voidInvoice(_activeClinicId.value, invoice, reason, actorLabel(), canSyncNow())
                .onSuccess { _toastMessages.tryEmit(if (isAr()) "أُلغيت الفاتورة مع حفظ السجل التاريخي" else "Invoice voided (history preserved)") }
        }
    }

    fun savePurchase(
        item: InventoryItem, quantity: Long, unitCostSyp: Long,
        supplier: String, method: PaymentMethod, purchaseDate: String,
        notes: String, logAsExpense: Boolean, onDone: () -> Unit = {}
    ) {
        if (_activeRole.value != UserRole.DOCTOR) return
        if (quantity <= 0L) {
            _toastMessages.tryEmit(if (isAr()) "أدخل كمية صحيحة" else "Enter valid quantity")
            return
        }
        val bucket = System.currentTimeMillis() / 15_000L
        val opKey = "pur_${item.id}_${quantity}_${unitCostSyp}_${method.key}_$bucket"
        viewModelScope.launch {
            repository.ledger.savePurchase(
                _activeClinicId.value, currentMemberUids(), item, quantity,
                unitCostSyp, supplier, method, purchaseDate, notes, logAsExpense,
                actorLabel(), opKey, canSyncNow()
            ).onSuccess {
                _toastMessages.tryEmit(if (isAr()) "تم تسجيل الشراء وزيادة المخزون" else "Purchase logged & stock updated")
                onDone()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: (if (isAr()) "تعذر تسجيل الشراء" else "Purchase failed"))
            }
        }
    }

    // --- Backup, Restore & Finance Report Export ---
    suspend fun exportBackupJson(passphrase: String?): String =
        repository.ledger.exportBackupJson(
            _activeClinicId.value, currentMemberUids(), passphrase, actorLabel(), canSyncNow()
        )

    fun previewRestoreJson(rawContent: String, passphrase: String?) {
        if (_activeRole.value != UserRole.DOCTOR || !_isOwnerDoctor.value) return
        ClinicBackupHelper.parseAndVerifyBackup(rawContent, passphrase)
            .onSuccess { preview -> _restorePreview.value = preview }
            .onFailure { err -> _toastMessages.tryEmit(err.localizedMessage ?: (if (isAr()) "ملف النسخة الاحتياطية غير صالح" else "Invalid backup file")) }
    }

    fun dismissRestorePreview() { _restorePreview.value = null }

    fun confirmRestoreBackup() {
        val preview = _restorePreview.value ?: return
        viewModelScope.launch {
            repository.ledger.restoreFromBackup(
                _activeClinicId.value, currentMemberUids(), preview, actorLabel(), canSyncNow()
            ).onSuccess { total ->
                _restorePreview.value = null
                _toastMessages.tryEmit(if (isAr()) "تمت استعادة $total سجل بنجاح" else "Restored $total records")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: (if (isAr()) "فشلت الاستعادة" else "Restore failed"))
            }
        }
    }

    fun buildFinanceReportCsv(startIso: String, endIso: String): String {
        logActivityAsync(ActivitySection.INVOICES, "تصدير تقرير مالي", "تصدير تقرير الفترة من $startIso إلى $endIso")
        return ClinicBackupHelper.exportFinanceReportCsv(
            payments.value, expenses.value, invoices.value, startIso, endIso
        )
    }

    fun saveExpense(
        existing: ClinicExpense?, title: String, category: ExpenseCategory,
        amountSyp: Long, paymentStatus: String, method: PaymentMethod,
        expenseDate: String, notes: String, onDone: () -> Unit = {}
    ) {
        if (_activeRole.value != UserRole.DOCTOR) return
        if (title.trim().length < 2 || amountSyp <= 0L) {
            _toastMessages.tryEmit(if (isAr()) "أدخل بيان المصروف والمبلغ" else "Enter title and amount")
            return
        }
        viewModelScope.launch {
            repository.extended.saveExpense(
                _activeClinicId.value, currentMemberUids(), existing,
                title, category, amountSyp, paymentStatus, method, expenseDate, notes, canSyncNow()
            ).onSuccess { synced ->
                _toastMessages.tryEmit(
                    if (synced) (if (isAr()) "تم حفظ المصروف" else "Expense saved")
                    else (if (isAr()) "حُفظ محلياً (معلّق للمزامنة)" else "Saved locally (pending sync)")
                )
                onDone()
            }
        }
    }

    fun toggleExpensePaid(expense: ClinicExpense) {
        val next = if (expense.paymentStatus == "paid") "unpaid" else "paid"
        saveExpense(
            existing = expense, title = expense.title,
            category = ExpenseCategory.fromKey(expense.category),
            amountSyp = expense.amountSyp, paymentStatus = next,
            method = PaymentMethod.fromKey(expense.method),
            expenseDate = expense.expenseDate, notes = expense.notes
        )
    }

    // --- Attachments ---
    fun addAttachment(
        patientId: String, category: AttachmentCategory, title: String,
        fileName: String, mimeType: String, linkedTo: String, localUri: String, onDone: () -> Unit = {}
    ) {
        if (title.trim().length < 2) {
            _toastMessages.tryEmit(if (isAr()) "يرجى إدخال عنوان المرفق" else "Enter attachment title")
            return
        }
        viewModelScope.launch {
            repository.extended.addAttachment(
                _activeClinicId.value, currentMemberUids(), patientId,
                category, title, fileName, mimeType, linkedTo, localUri, actorLabel(), canSyncNow()
            ).onSuccess {
                _toastMessages.tryEmit(if (isAr()) "تم حفظ المرفق" else "Attachment added")
                onDone()
            }
        }
    }

    // --- Inventory ---
    fun saveInventoryItem(
        existingId: String?, name: String, category: InventoryCategory,
        quantity: Long, unit: String, minThreshold: Long, supplier: String, onDone: () -> Unit = {}
    ) {
        if (_activeRole.value != UserRole.DOCTOR) return
        if (name.trim().length < 2) {
            _toastMessages.tryEmit(if (isAr()) "يرجى إدخال اسم المادة" else "Enter item name")
            return
        }
        viewModelScope.launch {
            repository.saveInventoryItem(
                _activeClinicId.value, currentMemberUids(), existingId,
                name, category, quantity, unit, minThreshold, supplier, canSyncNow()
            ).onSuccess {
                logActivityAsync(ActivitySection.INVENTORY, if (existingId == null) "إضافة مادة" else "تعديل مادة", "المادة: $name ($quantity $unit)")
                _toastMessages.tryEmit(if (isAr()) "تم حفظ الصنف" else "Item saved")
                onDone()
            }
        }
    }

    fun adjustStock(item: InventoryItem, delta: Long) {
        if (item.quantity + delta < 0L) {
            _toastMessages.tryEmit(if (isAr()) "لا يمكن أن يصبح المخزون سالباً" else "Stock cannot go negative")
            return
        }
        viewModelScope.launch {
            repository.adjustInventoryQuantity(_activeClinicId.value, item, delta, canSyncNow())
                .onSuccess {
                    logActivityAsync(ActivitySection.INVENTORY, "تعديل كمية", "${item.name}: ${if (delta >= 0) "+$delta" else delta} ${item.unit}")
                }
        }
    }

    fun deleteItem(collection: String, docId: String, labelAr: String) {
        if (_activeRole.value != UserRole.DOCTOR) return
        viewModelScope.launch {
            repository.deleteDocument(_activeClinicId.value, collection, docId, labelAr, canSyncNow())
                .onSuccess {
                    if (collection == "patients" && _selectedPatientId.value == docId) _selectedPatientId.value = null
                    val section = when (collection) {
                        "appointments" -> ActivitySection.APPOINTMENTS
                        "payments" -> ActivitySection.PAYMENTS
                        "inventory" -> ActivitySection.INVENTORY
                        else -> ActivitySection.SETTINGS
                    }
                    logActivityAsync(section, "حذف سجل", "حذف من $collection: $labelAr")
                    _toastMessages.tryEmit(if (isAr()) "تم حذف $labelAr" else "Deleted $labelAr")
                }
        }
    }

    fun updateClinicInfo(name: String, city: String, phone: String, onDone: () -> Unit = {}) {
        if (_activeRole.value != UserRole.DOCTOR) return
        viewModelScope.launch {
            repository.updateClinicInfo(_activeClinicId.value, name, city, phone)
                .onSuccess {
                    logActivityAsync(ActivitySection.SETTINGS, "تحديث بيانات العيادة", "$name • $city")
                    _toastMessages.tryEmit(if (isAr()) "تم تحديث بيانات العيادة" else "Clinic updated"); onDone()
                }
        }
    }

    fun addStaffMember(memberUid: String, displayName: String, email: String, role: UserRole, onDone: () -> Unit = {}) {
        if (_activeRole.value != UserRole.DOCTOR) return
        viewModelScope.launch {
            repository.addStaffMember(_activeClinicId.value, memberUid, displayName, email, role)
                .onSuccess {
                    logActivityAsync(ActivitySection.PERMISSIONS, "إضافة موظف", "إضافة $displayName بصلاحية ${role.labelAr}")
                    _toastMessages.tryEmit(if (isAr()) "تمت إضافة عضو الفريق" else "Staff added"); onDone()
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cloudSyncJobs.forEach { it.cancel() }
    }
}
