package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.AttachmentCategory
import com.example.data.model.DiagnosisRecord
import com.example.data.model.MedicalAttachment
import com.example.data.model.PatientAuditLog
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.PlanItemStatus
import com.example.data.model.Treatment
import com.example.data.model.TreatmentPlan
import com.example.data.model.UserRole
import com.example.i18n.AppStrings
import com.example.ui.components.AppointmentStatusBadge
import com.example.ui.components.ClinicEmptyState
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PendingSyncChip
import com.example.ui.components.dentFlowFilterChipBorder
import com.example.ui.components.dentFlowFilterChipColors
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.DentFlowSoftWhite
import com.example.ui.theme.KpiAquaTint
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.KpiPeachTint
import com.example.ui.theme.SubtleOutline
import com.example.util.ClinicDateUtils
import com.example.util.SypFormatter
import com.example.util.WhatsAppHelper

fun LazyListScope.diagnosisSection(
    diagnoses: List<DiagnosisRecord>,
    activeRole: UserRole,
    canSyncCloud: Boolean,
    isAr: Boolean,
    s: AppStrings,
    onAddNew: () -> Unit,
    onEdit: (DiagnosisRecord) -> Unit
) {
    if (activeRole == UserRole.DOCTOR) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!canSyncCloud) {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberTertiary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.offlineNoEditNotice, style = MaterialTheme.typography.labelSmall, color = AmberTertiary, modifier = Modifier.padding(10.dp))
                    }
                }
                Button(
                    onClick = onAddNew,
                    colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "إضافة تشخيص جديد" else "Add New Diagnosis", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    if (diagnoses.isEmpty()) {
        item {
            ClinicEmptyState(
                Icons.Outlined.MedicalServices,
                if (isAr) "لا توجد تشخيصات مسجّلة" else "No diagnoses yet",
                if (isAr) "التشخيص منفصل عن الخطة العلاجية والعلاج المنفذ" else "Diagnosis is separate from treatment plans and executed work"
            )
        }
    } else {
        items(diagnoses, key = { it.id }) { d ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KpiPeachTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.MedicalServices, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text((if (isAr) "سن #${d.toothNumber}" else "Tooth #${d.toothNumber}") + " • ${d.recordedDate}", style = MaterialTheme.typography.labelMedium, color = AmberTertiary, fontWeight = FontWeight.Bold)
                        Text(d.findings, style = MaterialTheme.typography.bodyMedium, color = DentFlowNavy, fontWeight = FontWeight.SemiBold)
                        if (d.notes.isNotBlank()) Text(d.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (d.pendingSync) PendingSyncChip()
                    }
                    if (activeRole == UserRole.DOCTOR) {
                        IconButton(onClick = { onEdit(d) }, enabled = canSyncCloud) {
                            Icon(Icons.Outlined.Edit, contentDescription = s.edit, tint = DentFlowBlue, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.treatmentPlanSection(
    plans: List<TreatmentPlan>,
    activeRole: UserRole,
    canSyncCloud: Boolean,
    isAr: Boolean,
    s: AppStrings,
    onCreatePlan: () -> Unit,
    onUpdateItemStatus: (TreatmentPlan, String, PlanItemStatus) -> Unit
) {
    val activePlan = plans.firstOrNull { it.status == "active" }
    val historyPlans = plans.filter { it.status == "completed" }

    if (activeRole == UserRole.DOCTOR) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.activePlanLimitNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!canSyncCloud) {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberTertiary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.offlineNoEditNotice, style = MaterialTheme.typography.labelSmall, color = AmberTertiary, modifier = Modifier.padding(10.dp))
                    }
                }
                if (activePlan == null) {
                    Button(
                        onClick = onCreatePlan,
                        colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "إنشاء خطة علاجية نشطة" else "Create Active Treatment Plan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (activePlan != null) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, DentFlowBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(activePlan.title, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                        Surface(color = KpiBlueTint, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                SypFormatter.format(activePlan.estimatedTotalSyp, isAr),
                                style = MaterialTheme.typography.labelMedium,
                                color = DentFlowBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (activePlan.pendingSync) PendingSyncChip()
                    activePlan.items.forEach { item ->
                        Surface(
                            color = DentFlowSoftWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SubtleOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("#${item.toothNumber} • ${item.procedureName}", style = MaterialTheme.typography.bodyMedium, color = DentFlowNavy, fontWeight = FontWeight.SemiBold)
                                    Text(SypFormatter.formatCompact(item.estimatedCostSyp, isAr), style = MaterialTheme.typography.labelMedium, color = DentFlowBlue, fontWeight = FontWeight.Bold)
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(PlanItemStatus.entries) { st ->
                                        val isSelected = item.status == st.key
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onUpdateItemStatus(activePlan, item.id, st) },
                                            enabled = activeRole == UserRole.DOCTOR && canSyncCloud,
                                            colors = dentFlowFilterChipColors(),
                                            border = dentFlowFilterChipBorder(enabled = activeRole == UserRole.DOCTOR && canSyncCloud, selected = isSelected),
                                            shape = RoundedCornerShape(10.dp),
                                            label = { Text(st.label(isAr), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else if (historyPlans.isEmpty()) {
        item {
            ClinicEmptyState(
                Icons.AutoMirrored.Outlined.PlaylistAddCheck,
                if (isAr) "لا توجد خطة علاجية بعد" else "No treatment plans yet",
                if (isAr) "إضافة إجراء إلى الخطة لا يعني أنه نُفّذ" else "Adding to a plan does not mark it executed"
            )
        }
    }

    if (historyPlans.isNotEmpty()) {
        item {
            Text(
                if (isAr) "الخطط المكتملة تاريخياً (${historyPlans.size})" else "Historical Completed Plans (${historyPlans.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = CashEmerald
            )
        }
        items(historyPlans, key = { it.id }) { hp ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(KpiAquaTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = CashEmerald, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(hp.title, style = MaterialTheme.typography.bodyMedium, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                        Text("${hp.items.size} ${if (isAr) "إجراءات" else "procedures"} • ${SypFormatter.format(hp.estimatedTotalSyp, isAr)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

fun LazyListScope.executedTreatmentsSection(
    treatments: List<Treatment>,
    activeRole: UserRole,
    isAr: Boolean
) {
    if (treatments.isEmpty()) {
        item {
            ClinicEmptyState(
                Icons.Outlined.MedicalServices,
                if (isAr) "لا توجد علاجات منفذة مسجّلة" else "No executed treatments yet",
                if (activeRole == UserRole.DOCTOR) (if (isAr) "سجّل الإجراءات المنفذة فعلياً والمواد المستهلكة" else "Log completed work and consumed stock")
                else (if (isAr) "إضافة العلاجات متاحة للطبيبة فقط" else "Doctor only")
            )
        }
    } else {
        items(treatments, key = { it.id }) { t ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text((if (isAr) "سن #${t.toothNumber}" else "Tooth #${t.toothNumber}") + " • ${t.procedure}", style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                        Surface(color = KpiAquaTint, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                SypFormatter.format(t.costSyp, isAr),
                                style = MaterialTheme.typography.labelMedium,
                                color = CashEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text("${if (isAr) "التشخيص" else "Diagnosis"}: ${t.diagnosis}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (t.consumedSummary.isNotBlank()) {
                        Text("${if (isAr) "المواد المستهلكة" else "Consumed"}: ${t.consumedSummary}", style = MaterialTheme.typography.labelSmall, color = CashEmerald, fontWeight = FontWeight.SemiBold)
                    }
                    if (t.notes.isNotBlank()) Text(t.notes, style = MaterialTheme.typography.bodySmall, color = DentFlowNavy.copy(alpha = 0.85f))
                    if (t.pendingSync) PendingSyncChip()
                }
            }
        }
    }
}

fun LazyListScope.paymentsSection(payments: List<Payment>, isAr: Boolean) {
    if (payments.isEmpty()) {
        item {
            ClinicEmptyState(Icons.Outlined.Payments, if (isAr) "لا توجد دفعات بعد" else "No payments yet", if (isAr) "نقداً أو شام كاش فقط" else "Cash or Sham Cash only")
        }
    } else {
        items(payments, key = { it.id }) { p ->
            val method = PaymentMethod.fromKey(p.method)
            val iconTint = if (method == PaymentMethod.CASH) DentFlowBlue else DentFlowAqua
            val iconBg = if (method == PaymentMethod.CASH) KpiBlueTint else KpiAquaTint
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(SypFormatter.format(p.amountSyp, isAr), style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                        Text(ClinicDateUtils.formatArabicDateLong(p.recordedDate, isAr), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (p.referenceCode.isNotBlank()) Text("${if (isAr) "مرجع" else "Ref"}: ${p.referenceCode}", style = MaterialTheme.typography.labelSmall, color = DentFlowBlue)
                        if (p.pendingSync) PendingSyncChip()
                    }
                    PaymentMethodBadge(method = method)
                }
            }
        }
    }
}

fun LazyListScope.visitsSection(
    appointments: List<Appointment>,
    patientPhone: String,
    clinicName: String,
    isAr: Boolean,
    onMessage: (String) -> Unit = {}
) {
    if (appointments.isEmpty()) {
        item {
            ClinicEmptyState(Icons.Outlined.CalendarMonth, if (isAr) "لا توجد مواعيد لهذا المريض" else "No visits yet", if (isAr) "احجز موعد متابعة جديد" else "Book a follow-up visit")
        }
    } else {
        items(appointments, key = { it.id }) { apt ->
            val context = LocalContext.current
            val st = AppointmentStatus.fromKey(apt.status)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KpiBlueTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = DentFlowBlue, modifier = Modifier.size(19.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(apt.procedureType, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                        Text("${ClinicDateUtils.formatArabicDateShort(apt.appointmentDate, isAr)} • ${ClinicDateUtils.formatTime12hAr(apt.timeSlot, isAr)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (st != AppointmentStatus.CANCELLED && st != AppointmentStatus.COMPLETED) {
                        IconButton(onClick = {
                            val err = WhatsAppHelper.openAppointmentReminder(context, patientPhone, apt, clinicName, isAr)
                            if (err != null) onMessage(err)
                        }) {
                            Icon(
                                Icons.Outlined.Chat,
                                contentDescription = if (isAr) "تذكير واتساب" else "WhatsApp Reminder",
                                tint = CashEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    AppointmentStatusBadge(status = st)
                }
            }
        }
    }
}

fun LazyListScope.attachmentsSection(
    attachments: List<MedicalAttachment>,
    isAr: Boolean,
    onAddAttachment: () -> Unit
) {
    item {
        OutlinedButton(
            onClick = onAddAttachment,
            border = BorderStroke(1.dp, SubtleOutline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = DentFlowBlue
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "إضافة أشعة / صورة / تقرير / مستند" else "Add X-Ray / Photo / Report / Document", fontWeight = FontWeight.SemiBold)
        }
    }
    if (attachments.isEmpty()) {
        item {
            ClinicEmptyState(
                Icons.Outlined.AttachFile,
                if (isAr) "لا توجد مرفقات طبية" else "No attachments yet",
                if (isAr) "أضف صور الأشعة أو قبل/بعد العلاج أو التقارير" else "Attach X-rays, before/after photos, or reports"
            )
        }
    } else {
        items(attachments, key = { it.id }) { att ->
            AttachmentRowCard(att = att, isAr = isAr)
        }
    }
}

@Composable
private fun AttachmentRowCard(att: MedicalAttachment, isAr: Boolean) {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SubtleOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KpiBlueTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = DentFlowBlue, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(att.title, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                Text("${AttachmentCategory.fromKey(att.category).label(isAr)} • ${att.addedDate} • ${att.addedByName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (att.linkedTo.isNotBlank()) Text("${if (isAr) "مرتبط بـ" else "Linked"}: ${att.linkedTo}", style = MaterialTheme.typography.labelSmall, color = DentFlowBlue)
            }
            if (att.localUri.isNotBlank()) {
                IconButton(onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(att.localUri), att.mimeType.ifBlank { "*/*" })
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(intent)
                    }
                }) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = if (isAr) "معاينة" else "Open", tint = DentFlowBlue, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

fun LazyListScope.auditLogSection(logs: List<PatientAuditLog>, isAr: Boolean) {
    if (logs.isEmpty()) {
        item {
            ClinicEmptyState(Icons.Outlined.History, if (isAr) "لا يوجد سجل عمليات" else "No audit entries", if (isAr) "تُسجّل هنا جميع التعديلات والأرشفة والدمج والاستيراد" else "Create, edit, archive, merge & import logs appear here")
        }
    } else {
        items(logs, key = { it.id }) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action.uppercase(), style = MaterialTheme.typography.labelMedium, color = DentFlowBlue, fontWeight = FontWeight.Bold)
                        Text(ClinicDateUtils.formatDateTimeMillis(log.timestampMillis, ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = DentFlowNavy)
                    Text("${if (isAr) "بواسطة" else "By"}: ${log.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
