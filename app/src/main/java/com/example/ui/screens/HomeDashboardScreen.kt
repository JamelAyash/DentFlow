package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.Clinic
import com.example.data.model.ClinicExpense
import com.example.data.model.InventoryItem
import com.example.data.model.Patient
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppointmentStatusBadge
import com.example.ui.components.CompactMedicalAlertChips
import com.example.ui.components.DentFlowFinancialDonutCard
import com.example.ui.components.DentFlowKpiCard
import com.example.ui.components.GlobalPatientSearchBar
import com.example.ui.components.ProfileAvatarImage
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SyncStatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.KpiAquaTint
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.KpiLavenderTint
import com.example.ui.theme.KpiPeachTint
import com.example.ui.theme.ShamCashIndigo
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusScheduled
import com.example.util.ClinicDateUtils
import com.example.util.SypFormatter
import com.example.util.WhatsAppHelper
import com.example.viewmodel.ClinicTab
import com.example.viewmodel.SyncStatusState

@Composable
fun HomeDashboardScreen(
    clinic: Clinic,
    activeRole: UserRole,
    syncStatus: SyncStatusState,
    globalSearchQuery: String,
    onGlobalSearchChange: (String) -> Unit,
    patients: List<Patient>,
    appointments: List<Appointment>,
    payments: List<Payment>,
    expenses: List<ClinicExpense>,
    inventory: List<InventoryItem>,
    isPinEnabled: Boolean,
    avatarClinicId: String = "default",
    avatarVersion: Int = 0,
    onOpenPatient: (String) -> Unit,
    onSyncNow: () -> Unit,
    onLockWorkspace: () -> Unit,
    onOpenSyncSheet: () -> Unit,
    onNavigateTab: (ClinicTab) -> Unit,
    onAdvanceAppointment: (Appointment, AppointmentStatus) -> Unit,
    onQuickAddPatient: () -> Unit,
    onQuickAddAppointment: () -> Unit,
    onQuickAddPayment: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val context = LocalContext.current
    val patientById = remember(patients) { patients.associateBy { it.id } }
    val phoneByPatientId = remember(patients) { patients.associate { it.id to it.phone } }
    val today = ClinicDateUtils.todayIso()
    val todayAppointments = appointments.filter { it.appointmentDate == today && it.status != AppointmentStatus.CANCELLED.key }
    val waitingAppointments = appointments.filter {
        it.appointmentDate == today && it.status == AppointmentStatus.CHECKED_IN.key
    }
    val needConfirmAppointments = appointments.filter {
        it.appointmentDate >= today && it.status == AppointmentStatus.SCHEDULED.key
    }
    val overdueAppointments = appointments.filter {
        it.appointmentDate < today &&
            it.status in listOf(AppointmentStatus.SCHEDULED.key, AppointmentStatus.CHECKED_IN.key, AppointmentStatus.IN_PROGRESS.key)
    }
    val activePatientsCount = patients.count { !it.archived }
    val todayCash = payments.filter { it.recordedDate == today && it.method == PaymentMethod.CASH.key }.sumOf { it.amountSyp }
    val todayShamCash = payments.filter { it.recordedDate == today && it.method == PaymentMethod.SHAM_CASH.key }.sumOf { it.amountSyp }
    val monthPrefix = today.take(7)
    val monthCash = payments.filter { it.recordedDate.startsWith(monthPrefix) && it.method == PaymentMethod.CASH.key }.sumOf { it.amountSyp }
    val monthShamCash = payments.filter { it.recordedDate.startsWith(monthPrefix) && it.method == PaymentMethod.SHAM_CASH.key }.sumOf { it.amountSyp }
    val unpaidExpensesTotal = expenses.filter { it.paymentStatus == "unpaid" }.sumOf { it.amountSyp }
    val patientDebtsTotal = patients.filter { !it.archived }.sumOf { it.balanceSyp }
    val lowStockItems = inventory.filter { it.lowStock }

    val searchMatches = remember(globalSearchQuery, patients) {
        val q = globalSearchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else patients.filter {
            it.fullName.lowercase().contains(q) ||
                it.phone.contains(q) ||
                it.fileNumber.lowercase().contains(q)
        }.take(6)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpenSyncSheet).padding(vertical = 4.dp)
                ) {
                    ProfileAvatarImage(
                        role = activeRole,
                        clinicId = avatarClinicId,
                        avatarVersion = avatarVersion,
                        contentDescription = activeRole.label(isAr),
                        size = 46.dp
                    )
                    Column {
                        Text(
                            clinic.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = DentFlowNavy,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${activeRole.label(isAr)} • ${ClinicDateUtils.formatArabicDateLong(today, isAr)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                if (isPinEnabled) {
                    IconButton(onClick = onLockWorkspace, modifier = Modifier.testTag("home_lock_workspace_button")) {
                        Icon(Icons.Outlined.Lock, contentDescription = s.lockNow, tint = DentFlowBlue)
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                SyncStatusPill(syncStatus = syncStatus, onClick = onOpenSyncSheet)
            }
        }

        // 2. Global Patient Search Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GlobalPatientSearchBar(query = globalSearchQuery, onQueryChange = onGlobalSearchChange)
                if (globalSearchQuery.isNotBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (searchMatches.isEmpty()) {
                                Text(
                                    if (isAr) "لا توجد نتائج مطابقة" else "No matching patients",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(6.dp)
                                )
                            } else {
                                searchMatches.forEach { p ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                            .clickable { onGlobalSearchChange(""); onOpenPatient(p.id) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Outlined.Person, contentDescription = null, tint = DentFlowBlue, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.fullName, style = MaterialTheme.typography.bodyMedium, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                                            Text("${p.fileNumber} • ${p.phone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (p.archived) {
                                            Text(s.showArchived, style = MaterialTheme.typography.labelSmall, color = AlertRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Signature DentFlow 2x2 Pastel KPI Stat Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DentFlowKpiCard(
                        title = if (isAr) "مواعيد اليوم" else "Today's Visits",
                        value = todayAppointments.size.toString(),
                        badgeText = if (waitingAppointments.isNotEmpty()) {
                            if (isAr) "+${waitingAppointments.size} انتظار" else "+${waitingAppointments.size} wait"
                        } else null,
                        icon = Icons.Outlined.CalendarMonth,
                        tintBackground = KpiBlueTint,
                        iconTint = DentFlowBlue,
                        onClick = { onNavigateTab(ClinicTab.APPOINTMENTS) },
                        modifier = Modifier.weight(1f)
                    )
                    DentFlowKpiCard(
                        title = if (isAr) "إجمالي المرضى" else "Total Patients",
                        value = activePatientsCount.toString(),
                        icon = Icons.Outlined.People,
                        tintBackground = KpiAquaTint,
                        iconTint = DentFlowAqua,
                        onClick = { onNavigateTab(ClinicTab.PATIENTS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (activeRole == UserRole.DOCTOR) {
                        DentFlowKpiCard(
                            title = s.todayCollected,
                            value = SypFormatter.formatCompact(todayCash + todayShamCash, isAr),
                            icon = Icons.Outlined.Payments,
                            tintBackground = KpiLavenderTint,
                            iconTint = ShamCashIndigo,
                            onClick = { onNavigateTab(ClinicTab.FINANCE) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        DentFlowKpiCard(
                            title = if (isAr) "بحاجة لتأكيد" else "To Confirm",
                            value = needConfirmAppointments.size.toString(),
                            icon = Icons.Outlined.NotificationsActive,
                            tintBackground = KpiLavenderTint,
                            iconTint = ShamCashIndigo,
                            onClick = { onNavigateTab(ClinicTab.APPOINTMENTS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DentFlowKpiCard(
                        title = if (isAr) "نقص المخزون" else "Low Stock Items",
                        value = lowStockItems.size.toString(),
                        icon = Icons.Outlined.Inventory2,
                        tintBackground = KpiPeachTint,
                        iconTint = AmberTertiary,
                        showWarningIcon = lowStockItems.isNotEmpty(),
                        onClick = { onNavigateTab(ClinicTab.INVENTORY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Quick Actions Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard(s.quickNewPatient, Icons.Outlined.PersonAdd, DentFlowBlue, KpiBlueTint, onQuickAddPatient, Modifier.weight(1f).testTag("quick_add_patient"))
                QuickActionCard(s.quickBookApt, Icons.Outlined.CalendarMonth, AmberTertiary, KpiPeachTint, onQuickAddAppointment, Modifier.weight(1f).testTag("quick_add_appointment"))
                QuickActionCard(s.quickReceipt, Icons.Outlined.Payments, ShamCashIndigo, KpiLavenderTint, onQuickAddPayment, Modifier.weight(1f).testTag("quick_add_payment"))
            }
        }

        // --- FIXED ROLE-BASED DASHBOARD ORDER ---
        if (activeRole == UserRole.DOCTOR) {
            // DOCTOR 1: Waiting Patients
            item { SectionHeaderRow(title = "${s.waitingPatients} (${waitingAppointments.size})", actionLabel = s.details, onAction = { onNavigateTab(ClinicTab.APPOINTMENTS) }) }
            if (waitingAppointments.isEmpty()) {
                item { CompactStatusCard(Icons.Outlined.CheckCircle, s.noWaitingNow, CashEmerald) }
            } else {
                items(waitingAppointments.take(4), key = { "dw_${it.id}" }) { apt ->
                    val pt = patientById[apt.patientId]
                    DashboardAppointmentRow(apt, pt?.phone.orEmpty(), pt?.allergies.orEmpty(), pt?.medicalNotes.orEmpty(), isAr, onAdvanceAppointment) {
                        val err = WhatsAppHelper.openAppointmentReminder(context, pt?.phone.orEmpty(), apt, clinic.name, isAr)
                        if (err != null) onMessage(err)
                    }
                }
            }

            // DOCTOR 2: Overdue Tasks
            item { SectionHeaderRow(title = "${s.overdueTasks} (${overdueAppointments.size})") }
            if (overdueAppointments.isEmpty()) {
                item { CompactStatusCard(Icons.Outlined.CheckCircle, s.noOverdueTasks, CashEmerald) }
            } else {
                items(overdueAppointments.take(3), key = { "do_${it.id}" }) { apt ->
                    val pt = patientById[apt.patientId]
                    DashboardAppointmentRow(apt, pt?.phone.orEmpty(), pt?.allergies.orEmpty(), pt?.medicalNotes.orEmpty(), isAr, onAdvanceAppointment) {
                        val err = WhatsAppHelper.openAppointmentReminder(context, pt?.phone.orEmpty(), apt, clinic.name, isAr)
                        if (err != null) onMessage(err)
                    }
                }
            }

            // DOCTOR 3: Financial Overview with Real Canvas Donut Chart (matching preview)
            item {
                DentFlowFinancialDonutCard(
                    title = if (isAr) "الملخص المالي" else "Financial Overview",
                    subtitle = if (isAr) "إيرادات الشهر الحالي" else "This Month",
                    detailsLabel = s.details,
                    cashLabel = s.cash,
                    shamCashLabel = s.shamCash,
                    debtsLabel = s.patientDebts,
                    cashAmount = monthCash,
                    shamCashAmount = monthShamCash,
                    debtsAmount = patientDebtsTotal,
                    isAr = isAr,
                    onDetailsClick = { onNavigateTab(ClinicTab.FINANCE) }
                )
            }

            // DOCTOR 4: Inventory Alerts
            item { SectionHeaderRow(title = "${s.inventoryAlerts} (${lowStockItems.size})", actionLabel = s.details, onAction = { onNavigateTab(ClinicTab.INVENTORY) }) }
            item { InventoryAlertCard(lowStockItems, isAr) { onNavigateTab(ClinicTab.INVENTORY) } }

            // DOCTOR 5: Important Notifications
            item { SectionHeaderRow(title = s.importantNotifications) }
            if (syncStatus.isThirtyMinOutageAlert) {
                item {
                    Surface(
                        onClick = onOpenSyncSheet,
                        color = AlertRedContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("thirty_min_outage_alert")
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = AlertRed)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isAr) "تنبيه انقطاع اتصال أكثر من 30 دقيقة" else "Alert: Offline for > 30 Minutes",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AlertRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isAr) "المدة: ${ClinicDateUtils.formatDurationMinutes(syncStatus.offlineDurationMinutes, true)} • العمليات المعلّقة: ${syncStatus.pendingCount}"
                                    else "Duration: ${ClinicDateUtils.formatDurationMinutes(syncStatus.offlineDurationMinutes, false)} • Pending ops: ${syncStatus.pendingCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (unpaidExpensesTotal > 0L) {
                item {
                    CompactStatusCard(
                        Icons.Outlined.NotificationsActive,
                        "${s.unpaidExpenses}: ${SypFormatter.format(unpaidExpensesTotal, isAr)}",
                        AmberTertiary
                    )
                }
            }
            if (!syncStatus.isThirtyMinOutageAlert && unpaidExpensesTotal == 0L && syncStatus.pendingCount == 0) {
                item { CompactStatusCard(Icons.Outlined.CheckCircle, s.noPendingAlerts, CashEmerald) }
            }
        } else {
            // RECEPTIONIST 1: Waiting Patients
            item { SectionHeaderRow(title = "${s.waitingPatients} (${waitingAppointments.size})", actionLabel = s.details, onAction = { onNavigateTab(ClinicTab.APPOINTMENTS) }) }
            if (waitingAppointments.isEmpty()) {
                item { CompactStatusCard(Icons.Outlined.CheckCircle, s.noWaitingNow, CashEmerald) }
            } else {
                items(waitingAppointments.take(4), key = { "rw_${it.id}" }) { apt ->
                    val pt = patientById[apt.patientId]
                    DashboardAppointmentRow(apt, pt?.phone.orEmpty(), pt?.allergies.orEmpty(), pt?.medicalNotes.orEmpty(), isAr, onAdvanceAppointment) {
                        val err = WhatsAppHelper.openAppointmentReminder(context, pt?.phone.orEmpty(), apt, clinic.name, isAr)
                        if (err != null) onMessage(err)
                    }
                }
            }

            // RECEPTIONIST 2: Appointments Needing Confirmation
            item { SectionHeaderRow(title = "${s.appointmentsNeedConfirm} (${needConfirmAppointments.size})") }
            if (needConfirmAppointments.isEmpty()) {
                item { CompactStatusCard(Icons.Outlined.CheckCircle, s.noOverdueTasks, CashEmerald) }
            } else {
                items(needConfirmAppointments.take(4), key = { "rc_${it.id}" }) { apt ->
                    val pt = patientById[apt.patientId]
                    DashboardAppointmentRow(apt, pt?.phone.orEmpty(), pt?.allergies.orEmpty(), pt?.medicalNotes.orEmpty(), isAr, onAdvanceAppointment) {
                        val err = WhatsAppHelper.openAppointmentReminder(context, pt?.phone.orEmpty(), apt, clinic.name, isAr)
                        if (err != null) onMessage(err)
                    }
                }
            }

            // RECEPTIONIST 3: Assigned Tasks
            item { SectionHeaderRow(title = s.assignedTasks) }
            item {
                CompactStatusCard(
                    Icons.Outlined.NotificationsActive,
                    if (isAr) "متابعة ${overdueAppointments.size} مواعيد متأخرة و ${needConfirmAppointments.size} بحاجة لتأكيد"
                    else "Follow up ${overdueAppointments.size} overdue & ${needConfirmAppointments.size} to confirm",
                    DentFlowBlue
                )
            }

            // RECEPTIONIST 4: Inventory Alerts
            item { SectionHeaderRow(title = s.inventoryAlerts, actionLabel = s.details, onAction = { onNavigateTab(ClinicTab.INVENTORY) }) }
            item { InventoryAlertCard(lowStockItems, isAr) { onNavigateTab(ClinicTab.INVENTORY) } }

            // RECEPTIONIST 5: Device Sync Status
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (syncStatus.canSyncCloud) MaterialTheme.colorScheme.surface else AmberContainer.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.settingsAndSync, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                        Text(
                            "${s.lastSynced}: ${ClinicDateUtils.formatDateTimeMillis(syncStatus.lastSyncMillis, s.notRecordedYet)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${s.pendingOperations}: ${syncStatus.pendingCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (syncStatus.pendingCount > 0) AmberTertiary else CashEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = onSyncNow,
                            enabled = syncStatus.canSyncCloud && !syncStatus.isSyncing,
                            modifier = Modifier.fillMaxWidth().testTag("reception_sync_now_btn")
                        ) {
                            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (syncStatus.isSyncing) s.syncing else s.syncNow)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardAppointmentRow(
    apt: Appointment,
    patientPhone: String,
    patientAllergies: String,
    patientMedicalNotes: String,
    isAr: Boolean,
    onAdvanceAppointment: (Appointment, AppointmentStatus) -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val status = AppointmentStatus.fromKey(apt.status)
    val next = status.nextStatus()
    val dotColor = when (status) {
        AppointmentStatus.SCHEDULED -> StatusScheduled
        AppointmentStatus.CHECKED_IN -> AmberTertiary
        AppointmentStatus.IN_PROGRESS -> StatusInProgress
        AppointmentStatus.COMPLETED -> StatusCompleted
        AppointmentStatus.CANCELLED -> AlertRed
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(apt.patientName, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${ClinicDateUtils.formatTime12hAr(apt.timeSlot, isAr)} • ${apt.procedureType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AppointmentStatusBadge(status = status)
                if (patientAllergies.isNotBlank() || patientMedicalNotes.isNotBlank()) {
                    CompactMedicalAlertChips(
                        allergies = patientAllergies,
                        medicalNotes = patientMedicalNotes,
                        isAr = isAr,
                        maxVisible = 2
                    )
                }
            }
            if (status != AppointmentStatus.CANCELLED && status != AppointmentStatus.COMPLETED) {
                IconButton(
                    onClick = onWhatsAppClick,
                    modifier = Modifier.testTag("home_whatsapp_${apt.id}")
                ) {
                    Icon(
                        Icons.Outlined.Chat,
                        contentDescription = if (isAr) "تذكير واتساب" else "WhatsApp Reminder",
                        tint = if (patientPhone.isNotBlank()) CashEmerald else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (next != null) {
                Button(
                    onClick = { onAdvanceAppointment(apt, next) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KpiBlueTint, contentColor = DentFlowBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("advance_apt_${apt.id}")
                ) {
                    Text(next.label(isAr), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InventoryAlertCard(lowStockItems: List<InventoryItem>, isAr: Boolean, onClick: () -> Unit) {
    if (lowStockItems.isEmpty()) {
        CompactStatusCard(Icons.Outlined.Inventory2, if (isAr) "جميع المواد متوفرة ضمن الحد الآمن" else "All inventory items stocked", CashEmerald)
    } else {
        Surface(
            onClick = onClick,
            color = KpiPeachTint,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, AmberTertiary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth().testTag("low_stock_alert")
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(AmberTertiary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isAr) "تنبيه: ${lowStockItems.size} مواد قاربت على النفاد" else "Alert: ${lowStockItems.size} low-stock items",
                        style = MaterialTheme.typography.titleSmall,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Text(lowStockItems.take(3).joinToString(if (isAr) "، " else ", ") { "${it.name} (${it.quantity})" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun CompactStatusCard(icon: ImageVector, text: String, tint: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    icon: ImageVector,
    color: Color,
    tintBackground: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(tintBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(19.dp))
            }
            Text(title, style = MaterialTheme.typography.labelSmall, color = DentFlowNavy, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
