package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.Patient
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppointmentStatusBadge
import com.example.ui.components.ClinicEmptyState
import com.example.ui.components.CompactMedicalAlertChips
import com.example.ui.components.DentFlowScreenHeader
import com.example.ui.components.dentFlowFilterChipBorder
import com.example.ui.components.dentFlowFilterChipColors
import com.example.ui.components.extractMedicalAlerts
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusScheduled
import com.example.ui.theme.SubtleOutline
import com.example.util.ClinicDateUtils
import com.example.util.WhatsAppHelper

@Composable
fun AppointmentsScreen(
    appointments: List<Appointment>,
    patients: List<Patient>,
    clinicName: String,
    activeRole: UserRole,
    onAdvanceStatus: (Appointment, AppointmentStatus) -> Unit,
    onCancelAppointment: (Appointment) -> Unit,
    onDeleteAppointment: (Appointment) -> Unit,
    onBookNewClick: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val patientById = remember(patients) { patients.associateBy { it.id } }
    val phoneByPatientId = remember(patients) { patients.associate { it.id to it.phone } }
    var selectedDate by remember { mutableStateOf<String?>(ClinicDateUtils.todayIso()) }
    var selectedStatus by remember { mutableStateOf<AppointmentStatus?>(null) }

    val dateOptions = remember { listOf<String?>(null) + (0..5).map { ClinicDateUtils.offsetIso(it) } }
    val filtered = remember(appointments, selectedDate, selectedStatus) {
        appointments.filter { apt ->
            val dateOk = selectedDate == null || apt.appointmentDate == selectedDate
            val statusOk = selectedStatus == null || apt.status == selectedStatus?.key
            dateOk && statusOk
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
            title = s.appointmentsTitle,
            subtitle = s.appointmentsSubtitle,
            icon = Icons.Outlined.CalendarMonth,
            iconTint = DentFlowBlue,
            iconBackground = KpiBlueTint,
            trailingContent = {
                Surface(
                    color = KpiBlueTint,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, DentFlowBlue.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = filtered.size.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = DentFlowBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(dateOptions) { d ->
                val isSelected = selectedDate == d
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedDate = d },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            if (d == null) s.allLabel else ClinicDateUtils.formatArabicDateShort(d, isAr),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val isSelected = selectedStatus == null
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedStatus = null },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            s.allStatuses,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
            items(AppointmentStatus.entries) { st ->
                val isSelected = selectedStatus == st
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedStatus = st },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            st.label(isAr),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            ClinicEmptyState(
                icon = Icons.Outlined.CalendarMonth,
                title = s.noMatchingAppointments,
                subtitle = s.noMatchingAppointmentsSub,
                actionLabel = s.bookNewAppointment,
                onAction = onBookNewClick
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(filtered, key = { it.id }) { apt ->
                    val st = AppointmentStatus.fromKey(apt.status)
                    val next = st.nextStatus()
                    val aptPatient = patientById[apt.patientId]
                    val alertSummary = remember(aptPatient?.allergies, aptPatient?.medicalNotes) {
                        extractMedicalAlerts(aptPatient?.allergies.orEmpty(), aptPatient?.medicalNotes.orEmpty())
                    }
                    val dotColor = when (st) {
                        AppointmentStatus.SCHEDULED -> StatusScheduled
                        AppointmentStatus.CHECKED_IN -> AmberTertiary
                        AppointmentStatus.IN_PROGRESS -> StatusInProgress
                        AppointmentStatus.COMPLETED -> StatusCompleted
                        AppointmentStatus.CANCELLED -> AlertRed
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            if (alertSummary.hasCritical) AlertRed.copy(alpha = 0.3f) else SubtleOutline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(KpiBlueTint)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            ClinicDateUtils.formatTime12hAr(apt.timeSlot, isAr),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = DentFlowBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            ClinicDateUtils.formatArabicDateShort(apt.appointmentDate, isAr),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DentFlowNavy.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Text(
                                            apt.patientName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = DentFlowNavy,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        apt.procedureType,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (apt.notes.isNotBlank()) {
                                        Text(
                                            apt.notes,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (alertSummary.hasAnyAlert) {
                                        CompactMedicalAlertChips(
                                            allergies = aptPatient?.allergies.orEmpty(),
                                            medicalNotes = aptPatient?.medicalNotes.orEmpty(),
                                            isAr = isAr,
                                            maxVisible = 3
                                        )
                                    }
                                }
                                AppointmentStatusBadge(status = st)
                            }

                            val hasActions = (st != AppointmentStatus.CANCELLED && st != AppointmentStatus.COMPLETED) ||
                                activeRole == UserRole.DOCTOR || next != null
                            if (hasActions) {
                                HorizontalDivider(color = SubtleOutline.copy(alpha = 0.8f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                                ) {
                                    if (st != AppointmentStatus.CANCELLED && st != AppointmentStatus.COMPLETED) {
                                        OutlinedButton(
                                            onClick = {
                                                val phone = phoneByPatientId[apt.patientId].orEmpty()
                                                val err = WhatsAppHelper.openAppointmentReminder(
                                                    context = context,
                                                    rawPhone = phone,
                                                    appointment = apt,
                                                    clinicName = clinicName,
                                                    isAr = isAr
                                                )
                                                if (err != null) onMessage(err)
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = CashEmeraldContainer.copy(alpha = 0.45f),
                                                contentColor = CashEmerald
                                            ),
                                            border = BorderStroke(1.dp, CashEmerald.copy(alpha = 0.35f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("apt_whatsapp_${apt.id}")
                                        ) {
                                            Icon(
                                                Icons.Outlined.Chat,
                                                contentDescription = if (isAr) "تذكير واتساب" else "WhatsApp Reminder",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                if (isAr) "واتساب" else "WhatsApp",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(onClick = { onCancelAppointment(apt) }) {
                                            Icon(
                                                Icons.Outlined.Cancel,
                                                contentDescription = s.cancelAppointment,
                                                tint = AlertRed,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (activeRole == UserRole.DOCTOR) {
                                        IconButton(onClick = { onDeleteAppointment(apt) }) {
                                            Icon(
                                                Icons.Outlined.Delete,
                                                contentDescription = s.deleteAppointment,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (next != null) {
                                        Button(
                                            onClick = { onAdvanceStatus(apt, next) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = KpiBlueTint,
                                                contentColor = DentFlowBlue
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("apt_next_${apt.id}")
                                        ) {
                                            Text(
                                                s.moveToStatus(next.label(isAr)),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
