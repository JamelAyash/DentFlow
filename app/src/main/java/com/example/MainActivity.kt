package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutClinicUser
import com.example.data.local.ClinicLocalDatabase
import com.example.data.local.ClinicPreferences
import com.example.data.local.StaffPinManager
import com.example.data.model.AppointmentStatus
import com.example.data.model.ClinicInvoice
import com.example.data.model.DiagnosisRecord
import com.example.data.model.InventoryItem
import com.example.data.model.Patient
import com.example.data.model.UserRole
import com.example.data.repository.ClinicRepository
import com.example.data.sync.NetworkMonitor
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppointmentFormDialog
import com.example.ui.components.AttachmentFormDialog
import com.example.ui.components.BackupPassphraseDialog
import com.example.ui.components.CsvImportPreviewDialog
import com.example.ui.components.DiagnosisFormDialog
import com.example.ui.components.ExpenseFormDialog
import com.example.ui.components.InventoryFormDialog
import com.example.ui.components.InvoiceFormDialog
import com.example.ui.components.MergePatientDialog
import com.example.ui.components.OfflineModeBanner
import com.example.ui.components.MedicalAlertsDialog
import com.example.ui.components.PatientFormDialog
import com.example.ui.components.PaymentFormDialog
import com.example.ui.components.PurchaseFormDialog
import com.example.ui.components.RestorePreviewDialog
import com.example.ui.components.SetPinDialog
import com.example.ui.components.SyncAndSettingsSheet
import com.example.ui.components.TreatmentFormDialog
import com.example.ui.components.TreatmentPlanFormDialog
import com.example.ui.components.VoidInvoiceDialog
import com.example.ui.screens.ActivityLogScreen
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PatientDetailScreen
import com.example.ui.screens.PatientsScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.components.AvatarSourcePickerDialog
import com.example.ui.components.DentFlowWordmark
import com.example.ui.theme.ClinicTheme
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.DentFlowTextGray
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.SubtleOutline
import com.example.util.AvatarStorageHelper
import com.example.util.ClinicBackupHelper
import com.example.viewmodel.ClinicTab
import com.example.viewmodel.ClinicViewModel
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Light mode ONLY in v1 per spec
            ClinicAppRoot()
        }
    }
}

@Composable
private fun ClinicAppRoot() {
    val context = LocalContext.current
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val initialLang = remember { ClinicPreferences(context).getLanguage() }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 360),
        label = "splashCrossfade"
    ) { splashActive ->
        if (splashActive) {
            ClinicTheme(language = initialLang) {
                CompositionLocalProvider(
                    LocalAppLanguage provides initialLang,
                    LocalStrings provides AppStrings(initialLang),
                    LocalLayoutDirection provides if (initialLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    SplashScreen(onFinished = { showSplash = false })
                }
            }
        } else {
            val user = currentUser
            if (user == null) {
                val lang = remember { ClinicPreferences(context).getLanguage() }
                ClinicTheme(language = lang) {
                    CompositionLocalProvider(
                        LocalAppLanguage provides lang,
                        LocalStrings provides AppStrings(lang),
                        LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                    }
                }
            } else {
                key(user.uid) {
                    val viewModel: ClinicViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val dbId = app.getString(R.string.firestore_database_id)
                                val firestore = FirebaseFirestore.getInstance(dbId)
                                val localDb = ClinicLocalDatabase.getInstance(app)
                                val repository = ClinicRepository(firestore, localDb.clinicDao())
                                val monitor = NetworkMonitor(app)
                                val pinManager = StaffPinManager(app, user.uid)
                                val prefs = ClinicPreferences(app)
                                ClinicViewModel(
                                    repository = repository,
                                    networkMonitor = monitor,
                                    pinManager = pinManager,
                                    preferences = prefs,
                                    currentUserId = user.uid,
                                    displayName = user.displayName ?: "طبيبة العيادة",
                                    email = user.email.orEmpty()
                                )
                            }
                        }
                    )
                    val language by viewModel.language.collectAsStateWithLifecycle()
                    ClinicTheme(language = language) {
                        CompositionLocalProvider(
                            LocalAppLanguage provides language,
                            LocalStrings provides AppStrings(language),
                            LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                        ) {
                            ClinicWorkspace(viewModel = viewModel, language = language)
                        }
                    }
                }
            }
        }
    }
}

private data class NavItem(
    val tab: ClinicTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val clinicNavItems = listOf(
    NavItem(ClinicTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItem(ClinicTab.PATIENTS, Icons.Rounded.People, Icons.Outlined.People),
    NavItem(ClinicTab.APPOINTMENTS, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavItem(ClinicTab.FINANCE, Icons.Rounded.Payments, Icons.Outlined.Payments),
    NavItem(ClinicTab.INVENTORY, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2)
)

@Composable
private fun ClinicWorkspace(viewModel: ClinicViewModel, language: AppLanguage) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val isAr = language == AppLanguage.AR

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedPatientId by viewModel.selectedPatientId.collectAsStateWithLifecycle()
    val globalSearchQuery by viewModel.globalSearchQuery.collectAsStateWithLifecycle()
    val clinic by viewModel.clinic.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val isOwnerDoctor by viewModel.isOwnerDoctor.collectAsStateWithLifecycle()
    val pinConfig by viewModel.pinConfig.collectAsStateWithLifecycle()
    val isPinLocked by viewModel.isPinLocked.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val pendingQueue by viewModel.pendingQueue.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()

    val patients by viewModel.patients.collectAsStateWithLifecycle()
    val appointments by viewModel.appointments.collectAsStateWithLifecycle()
    val diagnoses by viewModel.diagnoses.collectAsStateWithLifecycle()
    val treatmentPlans by viewModel.treatmentPlans.collectAsStateWithLifecycle()
    val treatments by viewModel.treatments.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val restorePreview by viewModel.restorePreview.collectAsStateWithLifecycle()
    val showActivityLogScreen by viewModel.showActivityLogScreen.collectAsStateWithLifecycle()

    var showSyncSheet by remember { mutableStateOf(false) }
    var pinDialogRole by remember { mutableStateOf<UserRole?>(null) }
    var showPatientDialog by remember { mutableStateOf(false) }
    var patientDialogError by remember { mutableStateOf<String?>(null) }
    var editingPatient by remember { mutableStateOf<Patient?>(null) }
    var showAppointmentDialog by remember { mutableStateOf(false) }
    var preselectedPatientForApt by remember { mutableStateOf<Patient?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var preselectedPatientForPay by remember { mutableStateOf<Patient?>(null) }
    var showTreatmentDialogFor by remember { mutableStateOf<Patient?>(null) }
    var showDiagnosisDialogFor by remember { mutableStateOf<Pair<Patient, DiagnosisRecord?>?>(null) }
    var showPlanDialogFor by remember { mutableStateOf<Patient?>(null) }
    var prefilledTooth by remember { mutableStateOf<String?>(null) }
    var showAttachmentDialogFor by remember { mutableStateOf<Patient?>(null) }
    var showMedicalAlertDialogFor by remember { mutableStateOf<Patient?>(null) }
    var showMergeDialogFor by remember { mutableStateOf<Patient?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showInvoiceDialog by remember { mutableStateOf(false) }
    var voidingInvoice by remember { mutableStateOf<ClinicInvoice?>(null) }
    var showPurchaseDialog by remember { mutableStateOf(false) }
    var showInventoryDialog by remember { mutableStateOf(false) }
    var editingInventoryItem by remember { mutableStateOf<InventoryItem?>(null) }

    var showExportPassphraseDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingEncryptedRestoreRaw by remember { mutableStateOf<String?>(null) }
    var pendingFinanceReportRange by remember { mutableStateOf<Pair<String, String>?>(null) }

    val strings = LocalStrings.current
    val avatarClinicKey = clinic.id.ifBlank { viewModel.currentUserId }
    var avatarVersion by remember { mutableStateOf(0) }
    var showAvatarPickerDialog by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun saveAvatarUriAsync(uri: Uri) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                AvatarStorageHelper.saveAvatarFromUri(context, uri, avatarClinicKey, activeRole.key)
            }
            if (result.isSuccess) {
                avatarVersion++
                snackbarHostState.showSnackbar(strings.avatarUpdated)
            } else {
                snackbarHostState.showSnackbar(strings.avatarSaveError)
            }
        }
    }

    val galleryAvatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) saveAvatarUriAsync(uri)
    }

    val cameraAvatarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val tempFile = pendingCameraFile
        val tempUri = pendingCameraUri
        if (success && tempUri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    val saved = AvatarStorageHelper.saveAvatarFromUri(context, tempUri, avatarClinicKey, activeRole.key)
                    tempFile?.delete()
                    saved
                }
                if (result.isSuccess) {
                    avatarVersion++
                    snackbarHostState.showSnackbar(strings.avatarUpdated)
                } else {
                    snackbarHostState.showSnackbar(strings.avatarSaveError)
                }
            }
        } else {
            tempFile?.delete()
        }
        pendingCameraFile = null
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        runCatching {
            val (file, uri) = AvatarStorageHelper.createTempCameraUri(context)
            pendingCameraFile = file
            pendingCameraUri = uri
            cameraAvatarLauncher.launch(uri)
        }.onFailure {
            pendingCameraFile?.delete()
            pendingCameraFile = null
            pendingCameraUri = null
            scope.launch { snackbarHostState.showSnackbar(strings.cameraUnavailable) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            scope.launch { snackbarHostState.showSnackbar(strings.cameraPermissionDenied) }
        }
    }

    // Zero-permission SAF Launchers for Excel/CSV Import & Export (Doctor Only)
    val csvImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                viewModel.parseCsvForImport(text)
            }
        }
    }
    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching {
                val csv = viewModel.buildExportCsvAndLog()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(csv) }
            }
        }
    }
    val financeCsvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val range = pendingFinanceReportRange
        if (uri != null && range != null) {
            runCatching {
                val csv = viewModel.buildFinanceReportCsv(range.first, range.second)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(csv) }
            }
        }
        pendingFinanceReportRange = null
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson(pendingExportPassphrase)
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                }.onSuccess {
                    snackbarHostState.showSnackbar(if (isAr) "تم حفظ النسخة الاحتياطية بنجاح" else "Backup exported")
                }.onFailure {
                    snackbarHostState.showSnackbar(if (isAr) "تعذر تصدير النسخة الاحتياطية" else "Backup export failed")
                }
                pendingExportPassphrase = null
            }
        }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (ClinicBackupHelper.isEncryptedBackup(raw)) {
                    pendingEncryptedRestoreRaw = raw
                } else {
                    viewModel.previewRestoreJson(raw, null)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    if (isPinLocked) {
        PinLockScreen(
            clinicName = clinic.name,
            clinicId = avatarClinicKey,
            avatarVersion = avatarVersion,
            pinConfig = pinConfig,
            initialRole = activeRole,
            onVerifyPin = { role, pin -> viewModel.verifyPin(role, pin) },
            onUnlocked = { role -> viewModel.onPinUnlocked(role) },
            onSignOut = { signOutClinicUser(credentialManager, scope) }
        )
        return
    }

    val selectedPatient = remember(patients, selectedPatientId) {
        patients.firstOrNull { it.id == selectedPatientId }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && selectedPatient == null && !showActivityLogScreen) {
                    Column {
                        HorizontalDivider(color = SubtleOutline, thickness = 1.dp)
                        NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                            clinicNavItems.forEach { item ->
                                val selected = selectedTab == item.tab
                                val label = item.tab.label(isAr)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = DentFlowBlue,
                                        selectedTextColor = DentFlowNavy,
                                        indicatorColor = KpiBlueTint,
                                        unselectedIconColor = DentFlowTextGray,
                                        unselectedTextColor = DentFlowTextGray
                                    ),
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (selectedPatient == null && !showActivityLogScreen) {
                    when (selectedTab) {
                        ClinicTab.PATIENTS -> FloatingActionButton(onClick = { editingPatient = null; showPatientDialog = true }, containerColor = DentFlowBlue, contentColor = Color.White, modifier = Modifier.testTag("fab_add_patient")) { Icon(Icons.Rounded.Add, contentDescription = null) }
                        ClinicTab.APPOINTMENTS -> FloatingActionButton(onClick = { preselectedPatientForApt = null; showAppointmentDialog = true }, containerColor = DentFlowBlue, contentColor = Color.White, modifier = Modifier.testTag("fab_add_appointment")) { Icon(Icons.Rounded.Add, contentDescription = null) }
                        ClinicTab.FINANCE -> FloatingActionButton(onClick = { preselectedPatientForPay = null; showPaymentDialog = true }, containerColor = DentFlowBlue, contentColor = Color.White, modifier = Modifier.testTag("fab_add_payment")) { Icon(Icons.Rounded.Add, contentDescription = null) }
                        ClinicTab.INVENTORY -> if (activeRole == UserRole.DOCTOR) {
                            FloatingActionButton(onClick = { editingInventoryItem = null; showInventoryDialog = true }, containerColor = DentFlowBlue, contentColor = Color.White, modifier = Modifier.testTag("fab_add_inventory")) { Icon(Icons.Rounded.Add, contentDescription = null) }
                        }
                        ClinicTab.HOME -> Unit
                    }
                }
            }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                OfflineModeBanner(syncStatus = syncStatus, onOpenDetails = { showSyncSheet = true })

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && selectedPatient == null && !showActivityLogScreen) {
                        NavigationRail(
                            containerColor = DentFlowNavy,
                            header = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_launcher_art_clean),
                                        contentDescription = "DentFlow",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                    DentFlowWordmark(
                                        style = MaterialTheme.typography.labelSmall,
                                        onDarkBackground = true
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            clinicNavItems.forEach { item ->
                                val selected = selectedTab == item.tab
                                val label = item.tab.label(isAr)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = DentFlowAqua,
                                        indicatorColor = DentFlowBlue,
                                        unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                        unselectedTextColor = Color.White.copy(alpha = 0.72f)
                                    )
                                )
                            }
                        }
                    }

                    if (showActivityLogScreen && activeRole == UserRole.DOCTOR && isOwnerDoctor) {
                        ActivityLogScreen(
                            logs = activityLogs,
                            onBack = { viewModel.closeActivityLogScreen() }
                        )
                    } else if (selectedPatient != null) {
                        PatientDetailScreen(
                            patient = selectedPatient,
                            diagnoses = diagnoses.filter { it.patientId == selectedPatient.id },
                            treatmentPlans = treatmentPlans.filter { it.patientId == selectedPatient.id },
                            treatments = treatments.filter { it.patientId == selectedPatient.id },
                            payments = payments.filter { it.patientId == selectedPatient.id },
                            appointments = appointments.filter { it.patientId == selectedPatient.id },
                            attachments = attachments.filter { it.patientId == selectedPatient.id },
                            auditLogs = auditLogs.filter { it.patientId == selectedPatient.id },
                            activeRole = activeRole,
                            canSyncCloud = syncStatus.canSyncCloud,
                            onBack = { viewModel.closePatientDetail() },
                            onEditPatient = { editingPatient = selectedPatient; showPatientDialog = true },
                            onToggleArchive = { viewModel.setPatientArchived(selectedPatient, !selectedPatient.archived) },
                            onOpenMerge = { showMergeDialogFor = selectedPatient },
                            onDeletePatient = { viewModel.deleteItem("patients", selectedPatient.id, selectedPatient.fullName) },
                            onAddDiagnosis = { tooth -> prefilledTooth = tooth; showDiagnosisDialogFor = selectedPatient to null },
                            onEditDiagnosis = { d -> prefilledTooth = null; showDiagnosisDialogFor = selectedPatient to d },
                            onCreatePlan = { tooth -> prefilledTooth = tooth; showPlanDialogFor = selectedPatient },
                            onUpdatePlanItemStatus = { plan, itemId, st -> viewModel.updatePlanItemStatus(plan, itemId, st) },
                            onAddTreatment = { tooth -> prefilledTooth = tooth; showTreatmentDialogFor = selectedPatient },
                            onAddPayment = { preselectedPatientForPay = selectedPatient; showPaymentDialog = true },
                            onBookAppointment = { preselectedPatientForApt = selectedPatient; showAppointmentDialog = true },
                            onAddAttachment = { showAttachmentDialogFor = selectedPatient },
                            onManageMedicalAlerts = if (activeRole == UserRole.DOCTOR) {
                                { showMedicalAlertDialogFor = selectedPatient }
                            } else null,
                            clinicName = clinic.name,
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    } else {
                        when (selectedTab) {
                            ClinicTab.HOME -> HomeDashboardScreen(
                                clinic = clinic,
                                activeRole = activeRole,
                                syncStatus = syncStatus,
                                globalSearchQuery = globalSearchQuery,
                                onGlobalSearchChange = { viewModel.setGlobalSearchQuery(it) },
                                patients = patients,
                                appointments = appointments,
                                payments = payments,
                                expenses = expenses,
                                inventory = inventory,
                                isPinEnabled = pinConfig.isDoctorPinSet,
                                avatarClinicId = avatarClinicKey,
                                avatarVersion = avatarVersion,
                                onOpenPatient = { viewModel.openPatientDetail(it) },
                                onSyncNow = { viewModel.triggerSyncIfPossible(silent = false) },
                                onLockWorkspace = { viewModel.lockWorkspace() },
                                onOpenSyncSheet = { showSyncSheet = true },
                                onNavigateTab = { viewModel.selectTab(it) },
                                onAdvanceAppointment = { apt, status -> viewModel.advanceAppointmentStatus(apt, status) },
                                onQuickAddPatient = { editingPatient = null; showPatientDialog = true },
                                onQuickAddAppointment = { preselectedPatientForApt = null; showAppointmentDialog = true },
                                onQuickAddPayment = { preselectedPatientForPay = null; showPaymentDialog = true },
                                onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )

                            ClinicTab.PATIENTS -> PatientsScreen(
                                patients = patients,
                                activeRole = activeRole,
                                onSelectPatient = { viewModel.openPatientDetail(it.id) },
                                onAddPatientClick = { editingPatient = null; showPatientDialog = true },
                                onImportExcelClick = { csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                                onExportExcelClick = { csvExportLauncher.launch("patients_export.csv") }
                            )

                            ClinicTab.APPOINTMENTS -> AppointmentsScreen(
                                appointments = appointments,
                                patients = patients,
                                clinicName = clinic.name,
                                activeRole = activeRole,
                                onAdvanceStatus = { apt, st -> viewModel.advanceAppointmentStatus(apt, st) },
                                onCancelAppointment = { apt -> viewModel.advanceAppointmentStatus(apt, AppointmentStatus.CANCELLED) },
                                onDeleteAppointment = { apt -> viewModel.deleteItem("appointments", apt.id, apt.patientName) },
                                onBookNewClick = { preselectedPatientForApt = null; showAppointmentDialog = true },
                                onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )

                            ClinicTab.FINANCE -> FinanceScreen(
                                payments = payments,
                                expenses = expenses,
                                invoices = invoices,
                                patients = patients,
                                activeRole = activeRole,
                                onDeletePayment = { pay -> viewModel.deleteItem("payments", pay.id, pay.patientName) },
                                onToggleExpensePaid = { exp -> viewModel.toggleExpensePaid(exp) },
                                onDeleteExpense = { exp -> viewModel.deleteItem("expenses", exp.id, exp.title) },
                                onRecordPaymentClick = { preselectedPatientForPay = null; showPaymentDialog = true },
                                onAddExpenseClick = { showExpenseDialog = true },
                                onAddInvoiceClick = { showInvoiceDialog = true },
                                onPayInvoiceRemaining = { inv -> viewModel.recordInvoicePayment(inv, inv.remainingSyp) },
                                onVoidInvoice = { inv -> voidingInvoice = inv },
                                onExportFinanceReport = { sIso, eIso ->
                                    pendingFinanceReportRange = sIso to eIso
                                    financeCsvExportLauncher.launch("finance_report_${sIso}_${eIso}.csv")
                                }
                            )

                            ClinicTab.INVENTORY -> InventoryScreen(
                                items = inventory,
                                purchases = purchases,
                                activeRole = activeRole,
                                onAdjustStock = { item, delta -> viewModel.adjustStock(item, delta) },
                                onEditItem = { item -> editingInventoryItem = item; showInventoryDialog = true },
                                onDeleteItem = { item -> viewModel.deleteItem("inventory", item.id, item.name) },
                                onAddItemClick = { editingInventoryItem = null; showInventoryDialog = true },
                                onRecordPurchaseClick = { showPurchaseDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSyncSheet) {
        SyncAndSettingsSheet(
            clinic = clinic, staff = staff, activeRole = activeRole, isOwnerDoctor = isOwnerDoctor,
            pinConfig = pinConfig, syncStatus = syncStatus, pendingQueue = pendingQueue,
            currentUserUid = viewModel.currentUserId, language = language,
            onSetLanguage = { viewModel.setLanguage(it) },
            onDismiss = { showSyncSheet = false },
            onSyncNow = { viewModel.triggerSyncIfPossible(silent = false) },
            onToggleOfflineMode = { viewModel.toggleManualOfflineMode(it) },
            onSwitchRole = { viewModel.switchRolePreview(it) },
            onOpenPinSetup = { role -> showSyncSheet = false; pinDialogRole = role },
            onToggleLockOnLaunch = { viewModel.setLockOnLaunch(it) },
            onLockWorkspace = { showSyncSheet = false; viewModel.lockWorkspace() },
            onUpdateClinicInfo = { name, city, phone -> viewModel.updateClinicInfo(name, city, phone) },
            onAddStaff = { uid, name, email, role -> viewModel.addStaffMember(uid, name, email, role) },
            onOpenActivityLog = { showSyncSheet = false; viewModel.openActivityLogScreen() },
            onExportBackup = { showSyncSheet = false; showExportPassphraseDialog = true },
            onImportBackup = { showSyncSheet = false; backupImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            onEditAvatarClick = { showAvatarPickerDialog = true },
            avatarVersion = avatarVersion,
            onSignOut = { showSyncSheet = false; signOutClinicUser(credentialManager, scope) }
        )
    }

    if (showAvatarPickerDialog) {
        val hasCustomAvatar = remember(avatarClinicKey, activeRole.key, avatarVersion) {
            AvatarStorageHelper.getExistingAvatarPath(context, avatarClinicKey, activeRole.key) != null
        }
        AvatarSourcePickerDialog(
            hasCustomAvatar = hasCustomAvatar,
            onDismiss = { showAvatarPickerDialog = false },
            onPickGallery = {
                galleryAvatarLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickCamera = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    launchCameraCapture()
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onResetDefault = {
                AvatarStorageHelper.deleteAvatar(context, avatarClinicKey, activeRole.key)
                avatarVersion++
                scope.launch { snackbarHostState.showSnackbar(strings.avatarResetDone) }
            }
        )
    }

    pinDialogRole?.let { targetRole ->
        SetPinDialog(
            initialRole = targetRole, pinConfig = pinConfig, onDismiss = { pinDialogRole = null },
            onSave = { role, pin -> viewModel.saveStaffPin(role, pin); pinDialogRole = null },
            onClear = { role -> viewModel.clearStaffPin(role); pinDialogRole = null }
        )
    }

    if (showPatientDialog) {
        PatientFormDialog(
            initialPatient = editingPatient,
            canEditMedicalNotes = activeRole == UserRole.DOCTOR,
            externalError = patientDialogError,
            onClearExternalError = { patientDialogError = null },
            onDismiss = { showPatientDialog = false; patientDialogError = null },
            onSave = { name, phone, age, gender, allergies, notes ->
                viewModel.savePatient(
                    editingPatient?.id, name, phone, age, gender, allergies, notes,
                    onError = { err -> patientDialogError = err }
                ) {
                    patientDialogError = null
                    showPatientDialog = false
                }
            }
        )
    }

    showMedicalAlertDialogFor?.let { targetPatient ->
        if (activeRole == UserRole.DOCTOR) {
            MedicalAlertsDialog(
                patientName = targetPatient.fullName,
                initialAllergies = targetPatient.allergies,
                initialMedicalNotes = targetPatient.medicalNotes,
                isAr = isAr,
                onDismiss = { showMedicalAlertDialogFor = null },
                onSave = { allergies, medicalNotes ->
                    viewModel.updatePatientMedicalAlerts(targetPatient, allergies, medicalNotes) {
                        showMedicalAlertDialogFor = null
                    }
                }
            )
        }
    }

    if (showAppointmentDialog) {
        AppointmentFormDialog(
            patients = patients.filter { !it.archived }, preselectedPatient = preselectedPatientForApt,
            onDismiss = { showAppointmentDialog = false },
            onSave = { patient, date, time, proc, status, notes ->
                viewModel.saveAppointment(null, patient, date, time, proc, status, notes) { showAppointmentDialog = false }
            }
        )
    }

    showDiagnosisDialogFor?.let { (pat, existing) ->
        DiagnosisFormDialog(
            initial = existing,
            defaultTooth = prefilledTooth ?: "11",
            onDismiss = { showDiagnosisDialogFor = null; prefilledTooth = null },
            onSave = { tooth, findings, notes ->
                viewModel.saveDiagnosis(existing, pat.id, tooth, findings, notes) { showDiagnosisDialogFor = null; prefilledTooth = null }
            }
        )
    }

    showPlanDialogFor?.let { pat ->
        TreatmentPlanFormDialog(
            initial = null,
            defaultTooth = prefilledTooth ?: "14",
            onDismiss = { showPlanDialogFor = null; prefilledTooth = null },
            onSave = { title, items ->
                viewModel.saveTreatmentPlan(null, pat.id, title, items) { showPlanDialogFor = null; prefilledTooth = null }
            }
        )
    }

    showTreatmentDialogFor?.let { pat ->
        TreatmentFormDialog(
            patient = pat,
            inventory = inventory,
            defaultTooth = prefilledTooth ?: "11",
            onDismiss = { showTreatmentDialogFor = null; prefilledTooth = null },
            onSave = { tooth, diagnosis, proc, cost, notes, consumed ->
                viewModel.addTreatment(pat, tooth, diagnosis, proc, cost, notes, consumed) { showTreatmentDialogFor = null; prefilledTooth = null }
            }
        )
    }

    showAttachmentDialogFor?.let { pat ->
        AttachmentFormDialog(
            onDismiss = { showAttachmentDialogFor = null },
            onSave = { cat, title, fileName, mime, linked, uri ->
                viewModel.addAttachment(pat.id, cat, title, fileName, mime, linked, uri) { showAttachmentDialogFor = null }
            }
        )
    }

    showMergeDialogFor?.let { source ->
        MergePatientDialog(
            source = source,
            candidates = patients.filter { it.id != source.id && !it.archived },
            onConfirm = { target -> viewModel.mergePatients(source, target) { showMergeDialogFor = null } },
            onDismiss = { showMergeDialogFor = null }
        )
    }

    importPreview?.let { preview ->
        CsvImportPreviewDialog(
            preview = preview,
            onConfirm = { viewModel.confirmCsvImport() },
            onDismiss = { viewModel.dismissCsvImport() }
        )
    }

    if (showExpenseDialog) {
        ExpenseFormDialog(
            onDismiss = { showExpenseDialog = false },
            onSave = { title, cat, amount, status, method, date, notes ->
                viewModel.saveExpense(null, title, cat, amount, status, method, date, notes) { showExpenseDialog = false }
            }
        )
    }

    if (showPaymentDialog) {
        PaymentFormDialog(
            patients = patients.filter { !it.archived }, preselectedPatient = preselectedPatientForPay,
            onDismiss = { showPaymentDialog = false },
            onSave = { pat, amount, method, ref, notes ->
                viewModel.recordPayment(pat, amount, method, ref, notes) { showPaymentDialog = false }
            }
        )
    }

    if (showInventoryDialog) {
        InventoryFormDialog(
            initialItem = editingInventoryItem,
            onDismiss = { showInventoryDialog = false },
            onSave = { name, cat, qty, unit, minT, supplier ->
                viewModel.saveInventoryItem(editingInventoryItem?.id, name, cat, qty, unit, minT, supplier) { showInventoryDialog = false }
            }
        )
    }

    if (showInvoiceDialog) {
        InvoiceFormDialog(
            patients = patients.filter { !it.archived },
            onDismiss = { showInvoiceDialog = false },
            onSave = { pat, desc, total, paid, date, notes ->
                viewModel.saveInvoice(pat, desc, total, paid, date, notes) { showInvoiceDialog = false }
            }
        )
    }

    voidingInvoice?.let { inv ->
        VoidInvoiceDialog(
            invoice = inv,
            onDismiss = { voidingInvoice = null },
            onConfirm = { reason -> viewModel.voidInvoice(inv, reason); voidingInvoice = null }
        )
    }

    if (showPurchaseDialog) {
        PurchaseFormDialog(
            inventoryItems = inventory,
            onDismiss = { showPurchaseDialog = false },
            onSave = { item, qty, unitCost, supplier, method, date, notes, logAsExpense ->
                viewModel.savePurchase(item, qty, unitCost, supplier, method, date, notes, logAsExpense) { showPurchaseDialog = false }
            }
        )
    }

    if (showExportPassphraseDialog) {
        BackupPassphraseDialog(
            isExport = true,
            onDismiss = { showExportPassphraseDialog = false },
            onConfirm = { pass ->
                showExportPassphraseDialog = false
                pendingExportPassphrase = pass
                backupExportLauncher.launch("myclinic_backup_${com.example.util.ClinicDateUtils.todayIso()}.json")
            }
        )
    }

    pendingEncryptedRestoreRaw?.let { raw ->
        BackupPassphraseDialog(
            isExport = false,
            onDismiss = { pendingEncryptedRestoreRaw = null },
            onConfirm = { pass ->
                pendingEncryptedRestoreRaw = null
                viewModel.previewRestoreJson(raw, pass)
            }
        )
    }

    restorePreview?.let { preview ->
        RestorePreviewDialog(
            preview = preview,
            onConfirm = { viewModel.confirmRestoreBackup() },
            onDismiss = { viewModel.dismissRestorePreview() }
        )
    }
}
