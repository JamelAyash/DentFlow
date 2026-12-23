package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ClinicExpense
import com.example.data.model.ClinicInvoice
import com.example.data.model.ExpenseCategory
import com.example.data.model.InvoiceStatus
import com.example.data.model.Patient
import com.example.data.model.Payment
import com.example.data.model.PaymentMethod
import com.example.data.model.UserRole
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ClinicEmptyState
import com.example.ui.components.DentFlowKpiCard
import com.example.ui.components.DentFlowScreenHeader
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PendingSyncChip
import com.example.ui.components.dentFlowFilterChipBorder
import com.example.ui.components.dentFlowFilterChipColors
import com.example.ui.components.dentFlowTextFieldColors
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.DentFlowSoftWhite
import com.example.ui.theme.DentFlowWaveMist
import com.example.ui.theme.KpiAquaTint
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.KpiLavenderTint
import com.example.ui.theme.KpiPeachTint
import com.example.ui.theme.ShamCashIndigo
import com.example.ui.theme.SubtleOutline
import com.example.util.ClinicDateUtils
import com.example.util.SypFormatter

private enum class FinancePeriod { DAILY, WEEKLY, MONTHLY, CUSTOM }

@Composable
fun FinanceScreen(
    payments: List<Payment>,
    expenses: List<ClinicExpense>,
    invoices: List<ClinicInvoice>,
    patients: List<Patient>,
    activeRole: UserRole,
    onDeletePayment: (Payment) -> Unit,
    onToggleExpensePaid: (ClinicExpense) -> Unit,
    onDeleteExpense: (ClinicExpense) -> Unit,
    onRecordPaymentClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onAddInvoiceClick: () -> Unit,
    onPayInvoiceRemaining: (ClinicInvoice) -> Unit,
    onVoidInvoice: (ClinicInvoice) -> Unit,
    onExportFinanceReport: (String, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var period by remember { mutableStateOf(FinancePeriod.DAILY) }
    var customStart by remember { mutableStateOf(ClinicDateUtils.offsetIso(-30)) }
    var customEnd by remember { mutableStateOf(ClinicDateUtils.todayIso()) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Receipts, 1 = Invoices, 2 = Expenses

    val today = ClinicDateUtils.todayIso()
    val (startIso, endIso, prevStart, prevEnd) = remember(period, customStart, customEnd, today) {
        when (period) {
            FinancePeriod.DAILY -> listOf(today, today, ClinicDateUtils.offsetIso(-1), ClinicDateUtils.offsetIso(-1))
            FinancePeriod.WEEKLY -> listOf(ClinicDateUtils.offsetIso(-6), today, ClinicDateUtils.offsetIso(-13), ClinicDateUtils.offsetIso(-7))
            FinancePeriod.MONTHLY -> listOf(ClinicDateUtils.offsetIso(-29), today, ClinicDateUtils.offsetIso(-59), ClinicDateUtils.offsetIso(-30))
            FinancePeriod.CUSTOM -> listOf(customStart, customEnd, ClinicDateUtils.offsetIso(-60), ClinicDateUtils.offsetIso(-31))
        }
    }

    val periodPayments = remember(payments, startIso, endIso) { payments.filter { ClinicDateUtils.isDateInRange(it.recordedDate, startIso, endIso) } }
    val periodExpenses = remember(expenses, startIso, endIso) { expenses.filter { ClinicDateUtils.isDateInRange(it.expenseDate, startIso, endIso) } }
    val periodInvoices = remember(invoices, startIso, endIso) { invoices.filter { ClinicDateUtils.isDateInRange(it.invoiceDate, startIso, endIso) } }
    val prevRevenue = remember(payments, prevStart, prevEnd) { payments.filter { ClinicDateUtils.isDateInRange(it.recordedDate, prevStart, prevEnd) }.sumOf { it.amountSyp } }
    val prevExpenses = remember(expenses, prevStart, prevEnd) { expenses.filter { ClinicDateUtils.isDateInRange(it.expenseDate, prevStart, prevEnd) }.sumOf { it.amountSyp } }

    val totalRevenue = periodPayments.sumOf { it.amountSyp }
    val cashCollected = periodPayments.filter { it.method == PaymentMethod.CASH.key }.sumOf { it.amountSyp }
    val shamCollected = periodPayments.filter { it.method == PaymentMethod.SHAM_CASH.key }.sumOf { it.amountSyp }
    val totalExpenses = periodExpenses.sumOf { it.amountSyp }
    val unpaidExpensesTotal = expenses.filter { it.paymentStatus == "unpaid" }.sumOf { it.amountSyp }
    val patientDebtsTotal = patients.filter { !it.archived }.sumOf { it.balanceSyp }
    val netIncome = totalRevenue - totalExpenses
    val prevNet = prevRevenue - prevExpenses

    val todayCash = payments.filter { it.recordedDate == today && it.method == PaymentMethod.CASH.key }.sumOf { it.amountSyp }
    val todaySham = payments.filter { it.recordedDate == today && it.method == PaymentMethod.SHAM_CASH.key }.sumOf { it.amountSyp }
    val todayPaidExp = expenses.filter { it.expenseDate == today && it.paymentStatus == "paid" }.sumOf { it.amountSyp }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        DentFlowScreenHeader(
            title = s.financeTitle,
            subtitle = s.approvedMethodsSubtitle,
            icon = Icons.Outlined.AccountBalanceWallet,
            iconTint = ShamCashIndigo,
            iconBackground = KpiLavenderTint,
            trailingContent = if (activeRole == UserRole.DOCTOR) {
                {
                    OutlinedButton(
                        onClick = { onExportFinanceReport(startIso, endIso) },
                        border = BorderStroke(1.dp, SubtleOutline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = DentFlowBlue
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("export_finance_report_button")
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "تصدير" else "Export", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            } else null
        )

        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Period Selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        FinancePeriod.DAILY to s.periodDaily,
                        FinancePeriod.WEEKLY to s.periodWeekly,
                        FinancePeriod.MONTHLY to s.periodMonthly,
                        FinancePeriod.CUSTOM to s.periodCustom
                    ).forEach { (p, label) ->
                        item {
                            val isSelected = period == p
                            FilterChip(
                                selected = isSelected,
                                onClick = { period = p },
                                colors = dentFlowFilterChipColors(),
                                border = dentFlowFilterChipBorder(selected = isSelected),
                                shape = RoundedCornerShape(12.dp),
                                label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                            )
                        }
                    }
                }
            }

            if (period == FinancePeriod.CUSTOM) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customStart,
                            onValueChange = { customStart = it },
                            label = { Text(if (isAr) "من YYYY-MM-DD" else "From") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = dentFlowTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customEnd,
                            onValueChange = { customEnd = it },
                            label = { Text(if (isAr) "إلى YYYY-MM-DD" else "To") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = dentFlowTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2x2 Signature DentFlow Pastel KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DentFlowKpiCard(
                            title = s.totalRevenue,
                            value = SypFormatter.formatCompact(totalRevenue, isAr),
                            icon = Icons.Outlined.Payments,
                            tintBackground = KpiAquaTint,
                            iconTint = CashEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        DentFlowKpiCard(
                            title = s.totalExpenses,
                            value = SypFormatter.formatCompact(totalExpenses, isAr),
                            icon = Icons.Outlined.ReceiptLong,
                            tintBackground = KpiPeachTint,
                            iconTint = AmberTertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DentFlowKpiCard(
                            title = s.netIncome,
                            value = SypFormatter.formatCompact(netIncome, isAr),
                            icon = Icons.Outlined.TrendingUp,
                            tintBackground = if (netIncome >= 0L) KpiBlueTint else AlertRedContainer,
                            iconTint = if (netIncome >= 0L) DentFlowBlue else AlertRed,
                            modifier = Modifier.weight(1f)
                        )
                        DentFlowKpiCard(
                            title = s.patientDebts,
                            value = SypFormatter.formatCompact(patientDebtsTotal, isAr),
                            icon = Icons.Outlined.WarningAmber,
                            tintBackground = KpiLavenderTint,
                            iconTint = if (patientDebtsTotal > 0L) AlertRed else ShamCashIndigo,
                            showWarningIcon = patientDebtsTotal > 0L,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Cash vs Sham Cash Distribution + Period Delta Card
            item {
                val delta = netIncome - prevNet
                val cashPct = if (totalRevenue > 0L) ((cashCollected * 100.0) / totalRevenue).toInt() else 0
                val shamPct = if (totalRevenue > 0L) (100 - cashPct) else 0
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SubtleOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (isAr) "توزيع طرق الدفع" else "Payment Breakdown",
                                style = MaterialTheme.typography.titleSmall,
                                color = DentFlowNavy,
                                fontWeight = FontWeight.Bold
                            )
                            if (unpaidExpensesTotal > 0L) {
                                Surface(
                                    color = KpiPeachTint,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "${s.unpaidExpenses}: ${SypFormatter.formatCompact(unpaidExpensesTotal, isAr)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberTertiary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(999.dp))
                        ) {
                            drawRoundRect(color = DentFlowWaveMist, size = size, cornerRadius = CornerRadius(18f, 18f))
                            if (totalRevenue > 0L) {
                                val cw = size.width * (cashCollected.toFloat() / totalRevenue.toFloat())
                                drawRect(color = DentFlowBlue, topLeft = Offset.Zero, size = Size(cw, size.height))
                                drawRect(color = DentFlowAqua, topLeft = Offset(cw, 0f), size = Size(size.width - cw, size.height))
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            FinanceLegendDot(DentFlowBlue, s.cash, "${SypFormatter.formatCompact(cashCollected, isAr)} ($cashPct%)")
                            FinanceLegendDot(DentFlowAqua, s.shamCash, "${SypFormatter.formatCompact(shamCollected, isAr)} ($shamPct%)")
                        }

                        Surface(
                            color = if (delta >= 0L) CashEmeraldContainer.copy(alpha = 0.55f) else AlertRedContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${s.comparePrevPeriod}: ${if (delta >= 0) "+" else ""}${SypFormatter.formatCompact(delta, isAr)} (${if (isAr) "السابق" else "prev"}: ${SypFormatter.formatCompact(prevNet, isAr)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (delta >= 0L) CashEmerald else AlertRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Daily Financial Summary
            item {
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
                                .background(KpiBlueTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Today, contentDescription = null, tint = DentFlowBlue, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(s.dailySummary, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold)
                            Text(
                                "${s.cash}: ${SypFormatter.format(todayCash, isAr)} • ${s.shamCash}: ${SypFormatter.format(todaySham, isAr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DentFlowNavy.copy(alpha = 0.85f)
                            )
                            Text(
                                "${if (isAr) "المصاريف المدفوعة اليوم" else "Paid expenses today"}: ${SypFormatter.format(todayPaidExp, isAr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Tabs: Receipts / Invoices / Expenses + Contextual Action
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0 to "${s.receipts} (${periodPayments.size})",
                            1 to "${if (isAr) "الفواتير" else "Invoices"} (${periodInvoices.size})",
                            2 to "${s.expenses} (${periodExpenses.size})"
                        ).forEach { (idx, label) ->
                            item {
                                val isSelected = selectedTab == idx
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedTab = idx },
                                    colors = dentFlowFilterChipColors(),
                                    border = dentFlowFilterChipBorder(selected = isSelected),
                                    shape = RoundedCornerShape(12.dp),
                                    label = { Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                                )
                            }
                        }
                    }
                    if (selectedTab == 1) {
                        Button(
                            onClick = onAddInvoiceClick,
                            colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("add_invoice_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "إصدار فاتورة" else "New Invoice", fontWeight = FontWeight.SemiBold)
                        }
                    } else if (selectedTab == 2 && activeRole == UserRole.DOCTOR) {
                        Button(
                            onClick = onAddExpenseClick,
                            colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "إضافة مصروف" else "Add Expense", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (periodPayments.isEmpty()) {
                    item {
                        ClinicEmptyState(
                            icon = Icons.Outlined.Payments,
                            title = if (isAr) "لا توجد سندات في هذه الفترة" else "No receipts in period",
                            subtitle = s.approvedMethodsSubtitle,
                            actionLabel = s.addPayment,
                            onAction = onRecordPaymentClick
                        )
                    }
                } else {
                    items(periodPayments, key = { it.id }) { pay ->
                        val method = PaymentMethod.fromKey(pay.method)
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
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(pay.patientName, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(SypFormatter.format(pay.amountSyp, isAr), style = MaterialTheme.typography.titleMedium, color = DentFlowBlue, fontWeight = FontWeight.Bold)
                                    Text(ClinicDateUtils.formatArabicDateLong(pay.recordedDate, isAr), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (pay.pendingSync) PendingSyncChip()
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    PaymentMethodBadge(method)
                                    if (activeRole == UserRole.DOCTOR) {
                                        IconButton(onClick = { onDeletePayment(pay) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                if (periodInvoices.isEmpty()) {
                    item {
                        ClinicEmptyState(
                            icon = Icons.Outlined.Description,
                            title = if (isAr) "لا توجد فواتير في هذه الفترة" else "No invoices in period",
                            subtitle = if (isAr) "تُحفظ الفواتير تاريخياً ولا تُحذف عشوائياً" else "Invoices keep historical audit trail",
                            actionLabel = if (isAr) "إصدار فاتورة" else "New Invoice",
                            onAction = onAddInvoiceClick
                        )
                    }
                } else {
                    items(periodInvoices, key = { it.id }) { inv ->
                        val invStatus = InvoiceStatus.fromKey(inv.status)
                        val badgeColor = when (invStatus) {
                            InvoiceStatus.PAID -> CashEmerald
                            InvoiceStatus.PARTIAL -> AmberTertiary
                            InvoiceStatus.UNPAID -> AlertRed
                            InvoiceStatus.VOIDED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, SubtleOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(KpiLavenderTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Description, contentDescription = null, tint = ShamCashIndigo, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${inv.invoiceNumber} • ${inv.patientName}", style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(inv.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Surface(color = badgeColor.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                        Text(invStatus.label(isAr), style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Surface(color = DentFlowSoftWhite, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        "${if (isAr) "الإجمالي" else "Total"}: ${SypFormatter.format(inv.totalSyp, isAr)} • ${if (isAr) "المدفوع" else "Paid"}: ${SypFormatter.format(inv.paidSyp, isAr)} • ${if (isAr) "المتبقي" else "Due"}: ${SypFormatter.format(inv.remainingSyp, isAr)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DentFlowNavy,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                                HorizontalDivider(color = SubtleOutline.copy(alpha = 0.8f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(inv.invoiceDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (invStatus != InvoiceStatus.PAID && invStatus != InvoiceStatus.VOIDED) {
                                            OutlinedButton(
                                                onClick = { onPayInvoiceRemaining(inv) },
                                                border = BorderStroke(1.dp, DentFlowBlue.copy(alpha = 0.4f)),
                                                colors = ButtonDefaults.outlinedButtonColors(containerColor = KpiBlueTint, contentColor = DentFlowBlue),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(if (isAr) "تسديد المتبقي" else "Mark Paid", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (activeRole == UserRole.DOCTOR && invStatus != InvoiceStatus.VOIDED) {
                                            IconButton(onClick = { onVoidInvoice(inv) }) {
                                                Icon(Icons.Outlined.Block, contentDescription = if (isAr) "إلغاء تاريخي" else "Void", tint = AlertRed, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                                if (inv.pendingSync) PendingSyncChip()
                            }
                        }
                    }
                }
            } else {
                if (periodExpenses.isEmpty()) {
                    item {
                        ClinicEmptyState(
                            icon = Icons.Outlined.ReceiptLong,
                            title = if (isAr) "لا توجد مصاريف في هذه الفترة" else "No expenses in period",
                            subtitle = if (isAr) "سجّل المصاريف المسددة وغير المسددة" else "Log paid and unpaid clinic expenses"
                        )
                    }
                } else {
                    items(periodExpenses, key = { it.id }) { exp ->
                        val isPaid = exp.paymentStatus == "paid"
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
                                        .background(KpiPeachTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(exp.title, style = MaterialTheme.typography.titleSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(SypFormatter.format(exp.amountSyp, isAr), style = MaterialTheme.typography.titleMedium, color = AmberTertiary, fontWeight = FontWeight.Bold)
                                    Text("${ExpenseCategory.fromKey(exp.category).label(isAr)} • ${exp.expenseDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (exp.pendingSync) PendingSyncChip()
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    FilterChip(
                                        selected = isPaid,
                                        onClick = { if (activeRole == UserRole.DOCTOR) onToggleExpensePaid(exp) },
                                        colors = dentFlowFilterChipColors(),
                                        border = dentFlowFilterChipBorder(selected = isPaid),
                                        shape = RoundedCornerShape(10.dp),
                                        label = { Text(if (isPaid) s.paid else s.unpaid, fontWeight = FontWeight.SemiBold) },
                                        leadingIcon = if (isPaid) {
                                            { Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null
                                    )
                                    if (activeRole == UserRole.DOCTOR) {
                                        IconButton(onClick = { onDeleteExpense(exp) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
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

@Composable
private fun FinanceLegendDot(color: Color, label: String, amount: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text("$label: $amount", style = MaterialTheme.typography.labelSmall, color = DentFlowNavy, fontWeight = FontWeight.SemiBold)
    }
}
