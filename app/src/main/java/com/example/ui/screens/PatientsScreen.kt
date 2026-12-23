package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.DiagnosisRecord
import com.example.data.model.Gender
import com.example.data.model.MedicalAttachment
import com.example.data.model.Patient
import com.example.data.model.PatientAuditLog
import com.example.data.model.Payment
import com.example.data.model.PlanItemStatus
import com.example.data.model.Treatment
import com.example.data.model.TreatmentPlan
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ClinicEmptyState
import com.example.ui.components.CompactMedicalAlertChips
import com.example.ui.components.DentFlowScreenHeader
import com.example.ui.components.DentalChartSection
import com.example.ui.components.MedicalAlertBanner
import com.example.ui.components.dentFlowFilterChipBorder
import com.example.ui.components.dentFlowFilterChipColors
import com.example.ui.components.dentFlowTextFieldColors
import com.example.ui.components.extractMedicalAlerts
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.KpiAquaTint
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.KpiPeachTint
import com.example.ui.theme.SubtleOutline
import com.example.util.SypFormatter

@Composable
fun PatientsScreen(
    patients: List<Patient>,
    activeRole: UserRole,
    onSelectPatient: (Patient) -> Unit,
    onAddPatientClick: () -> Unit,
    onImportExcelClick: () -> Unit,
    onExportExcelClick: () -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var query by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }

    val filtered = remember(patients, query, showArchived) {
        val q = query.trim().lowercase()
        patients.filter { it.archived == showArchived }.filter {
            q.isEmpty() ||
                it.fullName.lowercase().contains(q) ||
                it.phone.contains(q) ||
                it.fileNumber.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        DentFlowScreenHeader(
            title = s.patientsTitle,
            subtitle = if (isAr) "سجل ملفات المرضى والتنبيهات الطبية" else "Patient files & medical alerts",
            icon = Icons.Outlined.People,
            iconTint = DentFlowAqua,
            iconBackground = KpiAquaTint,
            trailingContent = {
                Surface(
                    color = KpiAquaTint,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, DentFlowAqua.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "${filtered.size}/${patients.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                false to "${s.activePatients} (${patients.count { !it.archived }})",
                true to "${s.showArchived} (${patients.count { it.archived }})"
            ).forEach { (archivedFlag, label) ->
                val isSelected = showArchived == archivedFlag
                FilterChip(
                    selected = isSelected,
                    onClick = { showArchived = archivedFlag },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }

        // Doctor-only Excel/CSV Import & Export
        if (activeRole == UserRole.DOCTOR) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onImportExcelClick,
                    border = BorderStroke(1.dp, SubtleOutline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = DentFlowBlue
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("import_excel_btn")
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(s.importExcel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onExportExcelClick,
                    border = BorderStroke(1.dp, SubtleOutline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = DentFlowBlue
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("export_excel_btn")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(s.exportExcel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.globalSearchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = DentFlowBlue) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = dentFlowTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("patient_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            ClinicEmptyState(
                icon = Icons.Outlined.People,
                title = if (isAr) "لا يوجد مرضى في هذه القائمة" else "No patients found",
                subtitle = if (query.isBlank() && !showArchived) (if (isAr) "أضف أول مريض لبدء العمل" else "Add your first patient") else (if (isAr) "جرّب تعديل البحث أو الفلتر" else "Try another search"),
                actionLabel = if (!showArchived && query.isBlank()) (if (isAr) "إضافة مريض" else "Add Patient") else null,
                onAction = if (!showArchived && query.isBlank()) onAddPatientClick else null
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(filtered, key = { it.id }) { patient ->
                    PatientRowCard(patient = patient, isAr = isAr, onClick = { onSelectPatient(patient) })
                }
            }
        }
    }
}

@Composable
private fun PatientRowCard(patient: Patient, isAr: Boolean, onClick: () -> Unit) {
    val alertSummary = remember(patient.allergies, patient.medicalNotes) {
        extractMedicalAlerts(patient.allergies, patient.medicalNotes)
    }
    val avatarBg = if (alertSummary.hasCritical) AlertRedContainer else KpiBlueTint
    val avatarFg = if (alertSummary.hasCritical) AlertRed else DentFlowBlue
    val cardBorder = if (alertSummary.hasCritical) AlertRed.copy(alpha = 0.28f) else SubtleOutline

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("patient_card_${patient.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(avatarBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = patient.fullName.trim().take(1).ifBlank { if (isAr) "م" else "P" },
                    style = MaterialTheme.typography.titleLarge,
                    color = avatarFg,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = patient.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    color = DentFlowNavy,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        "${patient.fileNumber.ifBlank { "—" }} • ${patient.phone} • ${Gender.fromKey(patient.gender).label(isAr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (alertSummary.hasAnyAlert) {
                    CompactMedicalAlertChips(
                        allergies = patient.allergies,
                        medicalNotes = patient.medicalNotes,
                        isAr = isAr,
                        maxVisible = 2
                    )
                }
            }
            val balance = patient.balanceSyp
            Surface(
                color = if (balance > 0L) AlertRedContainer.copy(alpha = 0.7f) else KpiAquaTint,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (balance > 0L) SypFormatter.formatCompact(balance, isAr) else (if (isAr) "مسدّد" else "Paid"),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (balance > 0L) AlertRed else CashEmerald,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun PatientDetailScreen(
    patient: Patient,
    diagnoses: List<DiagnosisRecord>,
    treatmentPlans: List<TreatmentPlan>,
    treatments: List<Treatment>,
    payments: List<Payment>,
    appointments: List<Appointment>,
    attachments: List<MedicalAttachment>,
    auditLogs: List<PatientAuditLog>,
    activeRole: UserRole,
    canSyncCloud: Boolean,
    onBack: () -> Unit,
    onEditPatient: () -> Unit,
    onToggleArchive: () -> Unit,
    onOpenMerge: () -> Unit,
    onDeletePatient: () -> Unit,
    onAddDiagnosis: (String?) -> Unit,
    onEditDiagnosis: (DiagnosisRecord) -> Unit,
    onCreatePlan: (String?) -> Unit,
    onUpdatePlanItemStatus: (TreatmentPlan, String, PlanItemStatus) -> Unit,
    onAddTreatment: (String?) -> Unit,
    onAddPayment: () -> Unit,
    onBookAppointment: () -> Unit,
    onAddAttachment: () -> Unit,
    onManageMedicalAlerts: (() -> Unit)? = null,
    clinicName: String = "",
    onMessage: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf(
        if (isAr) "مخطط الأسنان" else "Chart",
        "${s.tabDiagnosis} (${diagnoses.size})",
        "${s.tabPlan} (${treatmentPlans.size})",
        "${s.tabExecuted} (${treatments.size})",
        "${s.tabPayments} (${payments.size})",
        "${s.tabVisits} (${appointments.size})",
        "${s.tabAttachments} (${attachments.size})",
        "${s.tabAudit} (${auditLogs.size})"
    )

    val alertSummary = remember(patient.allergies, patient.medicalNotes) {
        extractMedicalAlerts(patient.allergies, patient.medicalNotes)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SubtleOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("back_from_patient_detail")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, tint = DentFlowNavy)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        patient.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${s.fileNumber}: ${patient.fileNumber.ifBlank { "—" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEditPatient) {
                    Icon(Icons.Outlined.Edit, contentDescription = s.edit, tint = DentFlowBlue, modifier = Modifier.size(20.dp))
                }
                if (activeRole == UserRole.DOCTOR) {
                    IconButton(onClick = onOpenMerge) {
                        Icon(Icons.Outlined.CallMerge, contentDescription = s.mergeFile, tint = DentFlowNavy, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onToggleArchive) {
                        Icon(
                            if (patient.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = if (patient.archived) s.reactivate else s.archive,
                            tint = DentFlowNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDeletePatient) {
                        Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = AlertRed, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prominent Medical Alert Banner at the very top of patient profile (or doctor-only quick add button)
            if (alertSummary.hasAnyAlert) {
                item {
                    MedicalAlertBanner(
                        allergies = patient.allergies,
                        medicalNotes = patient.medicalNotes,
                        isAr = isAr,
                        onEditAlerts = if (activeRole == UserRole.DOCTOR) onManageMedicalAlerts else null
                    )
                }
            } else if (activeRole == UserRole.DOCTOR && onManageMedicalAlerts != null) {
                item {
                    Surface(
                        onClick = onManageMedicalAlerts,
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SubtleOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_medical_alert_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KpiPeachTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MedicalInformation,
                                    contentDescription = null,
                                    tint = DentFlowBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "إضافة تنبيه طبي" else "Add Medical Alert",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DentFlowNavy,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isAr) "حساسية دوائية، ضغط، سكري، مميّعات دم، أو حمل" else "Allergies, hypertension, diabetes, thinners, or pregnancy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = DentFlowBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Patient Summary Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SubtleOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KpiBlueTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = patient.fullName.trim().take(1).ifBlank { if (isAr) "م" else "P" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DentFlowBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    patient.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DentFlowNavy,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${patient.phone} • ${patient.age} • ${Gender.fromKey(patient.gender).label(isAr)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 3-Tile Pastel Financial Summary
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PatientMiniStatTile(
                                label = if (isAr) "الإجمالي" else "Charged",
                                value = SypFormatter.formatCompact(patient.totalChargedSyp, isAr),
                                background = KpiBlueTint,
                                valueColor = DentFlowNavy,
                                modifier = Modifier.weight(1f)
                            )
                            PatientMiniStatTile(
                                label = s.paid,
                                value = SypFormatter.formatCompact(patient.totalPaidSyp, isAr),
                                background = KpiAquaTint,
                                valueColor = CashEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            PatientMiniStatTile(
                                label = s.remaining,
                                value = SypFormatter.formatCompact(patient.balanceSyp, isAr),
                                background = if (patient.balanceSyp > 0L) AlertRedContainer.copy(alpha = 0.7f) else KpiPeachTint,
                                valueColor = if (patient.balanceSyp > 0L) AlertRed else DentFlowNavy,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(color = SubtleOutline.copy(alpha = 0.75f))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeRole == UserRole.DOCTOR) {
                                Button(
                                    onClick = { onAddTreatment(null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f).testTag("add_treatment_btn")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "تنفيذ" else "Log", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                }
                            }
                            OutlinedButton(
                                onClick = onAddPayment,
                                border = BorderStroke(1.dp, SubtleOutline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = DentFlowBlue
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).testTag("add_payment_for_patient_btn")
                            ) {
                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.quickReceipt, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onBookAppointment,
                                border = BorderStroke(1.dp, SubtleOutline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = DentFlowBlue
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "موعد" else "Visit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(sections) { idx, label ->
                        val isSelected = selectedSection == idx
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSection = idx },
                            colors = dentFlowFilterChipColors(),
                            border = dentFlowFilterChipBorder(selected = isSelected),
                            shape = RoundedCornerShape(12.dp),
                            label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                        )
                    }
                }
            }

            when (selectedSection) {
                0 -> item {
                    DentalChartSection(
                        diagnoses = diagnoses,
                        treatmentPlans = treatmentPlans,
                        treatments = treatments,
                        activeRole = activeRole,
                        isAr = isAr,
                        onAddDiagnosis = { tooth -> onAddDiagnosis(tooth) },
                        onCreatePlan = { tooth -> onCreatePlan(tooth) },
                        onAddTreatment = { tooth -> onAddTreatment(tooth) }
                    )
                }
                1 -> diagnosisSection(diagnoses, activeRole, canSyncCloud, isAr, s, { onAddDiagnosis(null) }, onEditDiagnosis)
                2 -> treatmentPlanSection(treatmentPlans, activeRole, canSyncCloud, isAr, s, { onCreatePlan(null) }, onUpdatePlanItemStatus)
                3 -> executedTreatmentsSection(treatments, activeRole, isAr)
                4 -> paymentsSection(payments, isAr)
                5 -> visitsSection(appointments, patient.phone, clinicName, isAr, onMessage)
                6 -> attachmentsSection(attachments, isAr, onAddAttachment)
                7 -> auditLogSection(auditLogs, isAr)
            }
        }
    }
}

@Composable
private fun PatientMiniStatTile(
    label: String,
    value: String,
    background: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
