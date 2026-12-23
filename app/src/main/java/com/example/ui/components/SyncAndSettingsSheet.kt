package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PendingSyncEntity
import com.example.data.local.PinConfigState
import com.example.data.model.Clinic
import com.example.data.model.StaffMember
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.DentFlowBlue
import com.example.util.ClinicDateUtils
import com.example.viewmodel.SyncStatusState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncAndSettingsSheet(
    clinic: Clinic,
    staff: List<StaffMember>,
    activeRole: UserRole,
    isOwnerDoctor: Boolean,
    pinConfig: PinConfigState,
    syncStatus: SyncStatusState,
    pendingQueue: List<PendingSyncEntity>,
    currentUserUid: String,
    language: AppLanguage,
    onSetLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onSwitchRole: (UserRole) -> Unit,
    onOpenPinSetup: (UserRole) -> Unit,
    onToggleLockOnLaunch: (Boolean) -> Unit,
    onLockWorkspace: () -> Unit,
    onUpdateClinicInfo: (String, String, String) -> Unit,
    onAddStaff: (String, String, String, UserRole) -> Unit,
    onOpenActivityLog: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onEditAvatarClick: () -> Unit = {},
    avatarVersion: Int = 0,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var clinicName by remember(clinic.name) { mutableStateOf(clinic.name) }
    var clinicCity by remember(clinic.city) { mutableStateOf(clinic.city) }
    var clinicPhone by remember(clinic.phone) { mutableStateOf(clinic.phone) }
    var showAddStaff by remember { mutableStateOf(false) }
    var staffUid by remember { mutableStateOf("") }
    var staffName by remember { mutableStateOf("") }
    var staffEmail by remember { mutableStateOf("") }
    var staffRole by remember { mutableStateOf(UserRole.RECEPTIONIST) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with editable profile avatar
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEditAvatarClick)
                        .testTag("edit_profile_avatar_button"),
                    contentAlignment = Alignment.Center
                ) {
                    ProfileAvatarImage(
                        role = activeRole,
                        clinicId = clinic.id.ifBlank { currentUserUid },
                        avatarVersion = avatarVersion,
                        contentDescription = activeRole.label(isAr),
                        size = 58.dp
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(DentFlowBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = s.changeAvatar,
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(clinic.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${clinic.city} • ${activeRole.label(isAr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onEditAvatarClick,
                    modifier = Modifier.testTag("change_avatar_text_button")
                ) {
                    Text(s.changeAvatar, style = MaterialTheme.typography.labelLarge, color = DentFlowBlue)
                }
            }

            // Language Switcher (AR RTL / EN LTR) - Light mode only in v1
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = s.language, tint = MaterialTheme.colorScheme.primary)
                        Text(s.language, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Hybrid Sync Card (Both Doctor & Receptionist can view status & tap Sync Now)
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (syncStatus.canSyncCloud) CashEmeraldContainer.copy(alpha = 0.55f)
                    else AmberContainer.copy(alpha = 0.65f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (syncStatus.canSyncCloud) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = s.settingsAndSync,
                                tint = if (syncStatus.canSyncCloud) CashEmerald else AmberTertiary
                            )
                            Text(
                                text = when {
                                    syncStatus.isManualOfflineMode -> s.manualOfflineLabel
                                    syncStatus.isOnline -> if (isAr) "متصل بالسحابة" else "Connected to Cloud"
                                    else -> s.offlineBannerTitle
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${syncStatus.pendingCount} ${s.pendingForSync}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberTertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        "${s.lastConnected}: ${ClinicDateUtils.formatDateTimeMillis(syncStatus.lastOnlineMillis, s.notRecordedYet)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${s.lastSynced}: ${ClinicDateUtils.formatDateTimeMillis(syncStatus.lastSyncMillis, s.notRecordedYet)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!syncStatus.canSyncCloud && syncStatus.offlineDurationMinutes > 0L) {
                        Text(
                            text = (if (isAr) "مدة الانقطاع: " else "Outage duration: ") +
                                ClinicDateUtils.formatDurationMinutes(syncStatus.offlineDurationMinutes, isAr),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (syncStatus.isThirtyMinOutageAlert) AlertRed else AmberTertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    syncStatus.lastSyncMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.manualOfflineLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(s.manualOfflineSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = syncStatus.isManualOfflineMode,
                            onCheckedChange = onToggleOfflineMode,
                            modifier = Modifier.testTag("manual_offline_switch")
                        )
                    }

                    Button(
                        onClick = onSyncNow,
                        enabled = syncStatus.canSyncCloud && !syncStatus.isSyncing,
                        modifier = Modifier.fillMaxWidth().testTag("sync_now_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (syncStatus.isSyncing) s.syncing else s.syncNow)
                    }

                    if (pendingQueue.isNotEmpty()) {
                        HorizontalDivider()
                        Text(s.pendingOperations, style = MaterialTheme.typography.labelLarge)
                        pendingQueue.take(8).forEach { q ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• ${q.labelAr}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text(
                                    if (q.status == "FAILED") (if (isAr) "تحتاج مراجعة" else "Review") else s.pendingForSync,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (q.status == "FAILED") AlertRed else AmberTertiary
                                )
                            }
                        }
                    }
                }
            }

            // Staff PIN Lock & Quick Switch
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            if (isAr) "قفل الموظفين برمز PIN (يعمل بدون إنترنت)" else "Staff PIN Lock (Offline Ready)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (pinConfig.isDoctorPinSet) {
                        Button(
                            onClick = onLockWorkspace,
                            modifier = Modifier.fillMaxWidth().testTag("settings_lock_now_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.lockNow)
                        }
                    }

                    if (activeRole == UserRole.DOCTOR && isOwnerDoctor) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenPinSetup(UserRole.DOCTOR) },
                                modifier = Modifier.weight(1f).testTag("setup_doctor_pin_button")
                            ) {
                                Text(if (isAr) "رمز الطبيبة" else "Doctor PIN", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenPinSetup(UserRole.RECEPTIONIST) },
                                modifier = Modifier.weight(1f).testTag("setup_reception_pin_button")
                            ) {
                                Text(if (isAr) "رمز الاستقبال" else "Reception PIN", maxLines = 1)
                            }
                        }

                        if (pinConfig.isDoctorPinSet) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (isAr) "قفل تلقائي عند الفتح" else "Lock on launch", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = pinConfig.lockOnLaunch, onCheckedChange = onToggleLockOnLaunch)
                            }
                        }
                    }
                }
            }

            if (isOwnerDoctor && !pinConfig.isDoctorPinSet) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(if (isAr) "معاينة الدور النشط" else "Active Role Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = activeRole == role,
                                onClick = { onSwitchRole(role) },
                                label = { Text(role.label(isAr)) },
                                modifier = Modifier.testTag("role_chip_${role.key}")
                            )
                        }
                    }
                }
            }

            if (activeRole == UserRole.DOCTOR && isOwnerDoctor) {
                HorizontalDivider()
                Text(if (isAr) "الرقابة والنسخ الاحتياطي (للطبيبة فقط)" else "Audit & Backup (Doctor Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Button(
                    onClick = onOpenActivityLog,
                    modifier = Modifier.fillMaxWidth().testTag("open_activity_log_button")
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isAr) "سجل النشاط الكامل (بدون تصدير)" else "Full Activity Log (No Export)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isAr) "نسخ احتياطي" else "Backup", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier.weight(1f).testTag("import_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isAr) "استعادة" else "Restore", maxLines = 1)
                    }
                }
                HorizontalDivider()
                Text(if (isAr) "بيانات العيادة" else "Clinic Profile", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = clinicName, onValueChange = { clinicName = it }, label = { Text(if (isAr) "اسم العيادة" else "Clinic Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = clinicCity, onValueChange = { clinicCity = it }, label = { Text(if (isAr) "المدينة" else "City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = clinicPhone, onValueChange = { clinicPhone = it }, label = { Text(if (isAr) "الهاتف" else "Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(onClick = { onUpdateClinicInfo(clinicName, clinicCity, clinicPhone) }, modifier = Modifier.fillMaxWidth().testTag("save_clinic_info_button")) {
                    Text(s.save)
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isAr) "فريق العيادة (${staff.size + 1})" else "Clinic Team (${staff.size + 1})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { showAddStaff = !showAddStaff }) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAr) "إضافة" else "Add")
                    }
                }
                if (showAddStaff) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = staffName, onValueChange = { staffName = it }, label = { Text(if (isAr) "الاسم الكامل" else "Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = staffUid, onValueChange = { staffUid = it }, label = { Text("UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = staffEmail, onValueChange = { staffEmail = it }, label = { Text(if (isAr) "البريد (اختياري)" else "Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UserRole.entries.forEach { r ->
                                    FilterChip(selected = staffRole == r, onClick = { staffRole = r }, label = { Text(r.label(isAr)) })
                                }
                            }
                            Button(onClick = { onAddStaff(staffUid, staffName, staffEmail, staffRole); staffUid = ""; staffName = ""; staffEmail = ""; showAddStaff = false }, modifier = Modifier.fillMaxWidth()) {
                                Text(s.save)
                            }
                        }
                    }
                }
                staff.forEach { member ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(member.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (member.email.isNotBlank()) Text(member.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(UserRole.fromKey(member.role).label(isAr), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            Text(
                text = (if (isAr) "معرّف الحساب: " else "Account UID: ") + currentUserUid,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                onClick = { showSignOutConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.signOut)
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = {
                Text(
                    if (isAr) "تأكيد تسجيل الخروج" else "Confirm Sign Out",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val pendingMsg = if (syncStatus.pendingCount > 0) {
                    if (isAr) "\n\nتنبيه: لديك ${syncStatus.pendingCount} عمليات محلية لم تتم مزامنتها بعد."
                    else "\n\nWarning: You have ${syncStatus.pendingCount} unsynced local operations."
                } else ""
                Text(
                    (if (isAr) "هل أنت متأكد من تسجيل الخروج من حساب Google الخاص بالعيادة؟ لتبديل الموظف يمكنك استخدام قفل رمز PIN بدلاً من ذلك."
                    else "Are you sure you want to sign out of the clinic Google account? Use Staff PIN Lock to switch staff instead.") + pendingMsg,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text(s.signOut)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutConfirm = false },
                    modifier = Modifier.testTag("cancel_sign_out_button")
                ) {
                    Text(s.cancel)
                }
            }
        )
    }
}
