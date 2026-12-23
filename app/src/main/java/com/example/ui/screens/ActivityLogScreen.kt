package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.ActivitySection
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.ui.components.ClinicEmptyState
import com.example.ui.components.DentFlowScreenHeader
import com.example.ui.components.PendingSyncChip
import com.example.ui.components.dentFlowFilterChipBorder
import com.example.ui.components.dentFlowFilterChipColors
import com.example.ui.components.dentFlowTextFieldColors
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
import com.example.ui.theme.SubtleOutline
import com.example.util.ClinicDateUtils

/**
 * Doctor-only immutable system activity log.
 * Supports search & filter by user, action, section, date range, and keywords.
 * Note: Export is intentionally excluded in v1 per spec.
 */
@Composable
fun ActivityLogScreen(
    logs: List<ActivityLog>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAr = LocalAppLanguage.current == AppLanguage.AR

    var keyword by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf<ActivitySection?>(null) }
    var selectedUser by remember { mutableStateOf<String?>(null) }
    var selectedAction by remember { mutableStateOf<String?>(null) }
    var dateFrom by remember { mutableStateOf("") }
    var dateTo by remember { mutableStateOf("") }

    val uniqueUsers = remember(logs) { logs.map { it.actorName }.filter { it.isNotBlank() }.distinct() }
    val uniqueActions = remember(logs) { logs.map { it.action }.filter { it.isNotBlank() }.distinct().take(12) }

    val filtered = remember(logs, keyword, selectedSection, selectedUser, selectedAction, dateFrom, dateTo) {
        val kw = keyword.trim().lowercase()
        logs.filter { log ->
            val matchSection = selectedSection == null || log.section == selectedSection?.key
            val matchUser = selectedUser == null || log.actorName == selectedUser
            val matchAction = selectedAction == null || log.action == selectedAction
            val matchFrom = dateFrom.length < 10 || log.recordedDate >= dateFrom
            val matchTo = dateTo.length < 10 || log.recordedDate <= dateTo
            val matchKw = kw.isEmpty() ||
                log.details.lowercase().contains(kw) ||
                log.action.lowercase().contains(kw) ||
                log.actorName.lowercase().contains(kw) ||
                ActivitySection.fromKey(log.section).labelAr.lowercase().contains(kw) ||
                ActivitySection.fromKey(log.section).labelEn.lowercase().contains(kw)
            matchSection && matchUser && matchAction && matchFrom && matchTo && matchKw
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        DentFlowScreenHeader(
            title = if (isAr) "سجل النشاط الكامل" else "System Activity Log",
            subtitle = if (isAr) "للطبيبة فقط • غير قابل للتعديل أو الحذف أو التصدير" else "Doctor only • Immutable • No export in v1",
            icon = Icons.Outlined.History,
            iconTint = DentFlowBlue,
            iconBackground = KpiBlueTint,
            leadingContent = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("activity_log_back")) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = if (isAr) "رجوع" else "Back",
                        tint = DentFlowNavy
                    )
                }
            },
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

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = keyword,
            onValueChange = { keyword = it },
            placeholder = { Text(if (isAr) "بحث بالكلمات المفتاحية أو التفاصيل..." else "Search keywords or details...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = DentFlowBlue) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = dentFlowTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("activity_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = dateFrom,
                onValueChange = { dateFrom = it },
                label = { Text(if (isAr) "من YYYY-MM-DD" else "From") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = dentFlowTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dateTo,
                onValueChange = { dateTo = it },
                label = { Text(if (isAr) "إلى YYYY-MM-DD" else "To") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = dentFlowTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        // Section filter
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                val isSelected = selectedSection == null
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedSection = null },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text(
                            if (isAr) "كل الأقسام" else "All sections",
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
            items(ActivitySection.entries) { sec ->
                val isSelected = selectedSection == sec
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedSection = if (selectedSection == sec) null else sec },
                    colors = dentFlowFilterChipColors(),
                    border = dentFlowFilterChipBorder(selected = isSelected),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text(sec.label(isAr), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }

        // User & Action filter rows
        if (uniqueUsers.isNotEmpty() || uniqueActions.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(uniqueUsers) { u ->
                    val isSelected = selectedUser == u
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedUser = if (selectedUser == u) null else u },
                        colors = dentFlowFilterChipColors(),
                        border = dentFlowFilterChipBorder(selected = isSelected),
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(u, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                    )
                }
                items(uniqueActions) { a ->
                    val isSelected = selectedAction == a
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedAction = if (selectedAction == a) null else a },
                        colors = dentFlowFilterChipColors(),
                        border = dentFlowFilterChipBorder(selected = isSelected),
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(a, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            if (isAr) "عدد السجلات المطابقة: ${filtered.size}" else "Matching entries: ${filtered.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            ClinicEmptyState(
                icon = Icons.Outlined.History,
                title = if (isAr) "لا توجد أنشطة مطابقة" else "No matching activities",
                subtitle = if (isAr) "جرّب تعديل معايير البحث أو التصفية" else "Try adjusting search or filters"
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(filtered, key = { it.id }) { log ->
                    val sec = ActivitySection.fromKey(log.section)
                    val (badgeBg, badgeFg) = when (sec) {
                        ActivitySection.APPOINTMENTS -> KpiBlueTint to DentFlowBlue
                        ActivitySection.INVOICES -> KpiLavenderTint to ShamCashIndigo
                        ActivitySection.PAYMENTS -> KpiAquaTint to CashEmerald
                        ActivitySection.INVENTORY, ActivitySection.PURCHASES -> KpiPeachTint to AmberTertiary
                        ActivitySection.SETTINGS, ActivitySection.PERMISSIONS, ActivitySection.BACKUP -> KpiBlueTint to DentFlowNavy
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, SubtleOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = badgeBg,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(badgeFg)
                                        )
                                        Text(
                                            text = sec.label(isAr),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeFg,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = ClinicDateUtils.formatDateTimeMillis(log.timestampMillis, log.recordedDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(log.action, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                            if (log.details.isNotBlank()) {
                                Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = SubtleOutline.copy(alpha = 0.7f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = DentFlowBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${if (isAr) "المستخدم" else "User"}: ${log.actorName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DentFlowBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (log.pendingSync) PendingSyncChip()
                            }
                        }
                    }
                }
            }
        }
    }
}
