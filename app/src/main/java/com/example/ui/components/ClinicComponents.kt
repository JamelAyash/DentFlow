package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppointmentStatus
import com.example.data.model.PaymentMethod
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.ShamCashIndigo
import com.example.ui.theme.ShamCashIndigoContainer
import com.example.ui.theme.StatusCancelled
import com.example.ui.theme.StatusCancelledContainer
import com.example.ui.theme.StatusCheckedIn
import com.example.ui.theme.StatusCheckedInContainer
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusCompletedContainer
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusInProgressContainer
import com.example.ui.theme.StatusScheduled
import com.example.ui.theme.StatusScheduledContainer
import com.example.ui.theme.SubtleOutline
import com.example.util.ClinicDateUtils
import com.example.viewmodel.SyncStatusState

@Composable
fun OfflineModeBanner(
    syncStatus: SyncStatusState,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (syncStatus.canSyncCloud) return
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val dur = if (syncStatus.offlineDurationMinutes > 0L) {
        " • ${ClinicDateUtils.formatDurationMinutes(syncStatus.offlineDurationMinutes, isAr)}"
    } else ""

    Surface(
        onClick = onOpenDetails,
        color = AmberContainer,
        border = BorderStroke(1.dp, AmberTertiary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_mode_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Outlined.CloudOff, contentDescription = s.offlineBannerTitle, tint = AmberTertiary, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.offlineBannerTitle + dur,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberTertiary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${syncStatus.pendingCount} ${s.pendingForSync} • ${s.offlineBannerSub}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = s.details,
                style = MaterialTheme.typography.labelSmall,
                color = AmberTertiary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GlobalPatientSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(s.globalSearchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = s.globalSearchHint, tint = DentFlowBlue) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = s.cancel, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = dentFlowTextFieldColors(),
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_patient_search")
    )
}

@Composable
fun PendingSyncChip(modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AmberContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(12.dp))
        Text(
            text = s.unconfirmedFinancialNote,
            style = MaterialTheme.typography.labelSmall,
            color = AmberTertiary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SyncStatusPill(
    syncStatus: SyncStatusState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val (bg, fg, icon, label) = when {
        syncStatus.isSyncing -> Quad(
            KpiBlueTint,
            DentFlowBlue,
            Icons.Outlined.CloudSync,
            s.syncing
        )
        !syncStatus.canSyncCloud -> Quad(
            AmberContainer,
            AmberTertiary,
            Icons.Outlined.CloudOff,
            if (syncStatus.pendingCount > 0) "${s.localOnly} • ${syncStatus.pendingCount}" else s.localOnly
        )
        syncStatus.pendingCount > 0 -> Quad(
            AmberContainer,
            AmberTertiary,
            Icons.Outlined.Sync,
            "${syncStatus.pendingCount} ${s.pendingForSync}"
        )
        else -> Quad(
            CashEmeraldContainer,
            CashEmerald,
            Icons.Outlined.CloudDone,
            s.synced
        )
    }

    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier.testTag("sync_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun AppointmentStatusBadge(
    status: AppointmentStatus,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val (bg, fg) = when (status) {
        AppointmentStatus.SCHEDULED -> StatusScheduledContainer to StatusScheduled
        AppointmentStatus.CHECKED_IN -> StatusCheckedInContainer to StatusCheckedIn
        AppointmentStatus.IN_PROGRESS -> StatusInProgressContainer to StatusInProgress
        AppointmentStatus.COMPLETED -> StatusCompletedContainer to StatusCompleted
        AppointmentStatus.CANCELLED -> StatusCancelledContainer to StatusCancelled
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = status.label(isAr),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PaymentMethodBadge(
    method: PaymentMethod,
    modifier: Modifier = Modifier
) {
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val (bg, fg) = when (method) {
        PaymentMethod.CASH -> CashEmeraldContainer to CashEmerald
        PaymentMethod.SHAM_CASH -> ShamCashIndigoContainer to ShamCashIndigo
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = method.label(isAr),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ClinicEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(KpiBlueTint)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = DentFlowBlue, modifier = Modifier.size(30.dp))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = DentFlowNavy, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                color = DentFlowBlue,
                modifier = Modifier.testTag("empty_state_action")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = DentFlowNavy,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = DentFlowBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
