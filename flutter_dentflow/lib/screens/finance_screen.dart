import 'package:flutter/material.dart';
import 'package:share_plus/share_plus.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import '../state/clinic_controller.dart';
import '../widgets/clinic_components.dart';
import '../widgets/clinic_dialogs.dart';
import '../widgets/dentflow_brand.dart';

class FinanceScreen extends StatefulWidget {
  final ClinicController controller;

  const FinanceScreen({super.key, required this.controller});

  @override
  State<FinanceScreen> createState() => _FinanceScreenState();
}

class _FinanceScreenState extends State<FinanceScreen> {
  String _period = 'monthly'; // daily | weekly | monthly | all
  int _tabIndex = 0; // 0: receipts, 1: invoices, 2: expenses

  (String start, String end) _dateRange() {
    final today = ClinicDateUtils.todayIso();
    switch (_period) {
      case 'daily':
        return (today, today);
      case 'weekly':
        return (ClinicDateUtils.offsetIso(-6), today);
      case 'monthly':
        return (ClinicDateUtils.offsetIso(-29), today);
      default:
        return ('2000-01-01', '2099-12-31');
    }
  }

  Future<void> _exportFinanceCsv() async {
    final (start, end) = _dateRange();
    final csv = widget.controller.buildFinanceReportCsv(start, end);
    await Share.share(
      csv,
      subject: 'DentFlow_Finance_${ClinicDateUtils.todayIso()}.csv',
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final s = c.strings;
    final isAr = s.isAr;
    final isDoctor = c.activeRole == UserRole.doctor;
    final (startIso, endIso) = _dateRange();

    final periodPayments = c.payments
        .where((p) => ClinicDateUtils.isDateInRange(p.recordedDate, startIso, endIso))
        .toList();
    final periodExpenses = c.expenses
        .where((e) => ClinicDateUtils.isDateInRange(e.expenseDate, startIso, endIso))
        .toList();
    final periodInvoices = c.invoices
        .where((i) => ClinicDateUtils.isDateInRange(i.invoiceDate, startIso, endIso))
        .toList();

    final cashTotal = periodPayments
        .where((p) => p.method == PaymentMethod.cash.key)
        .fold(0, (sum, p) => sum + p.amountSyp);
    final shamTotal = periodPayments
        .where((p) => p.method == PaymentMethod.shamCash.key)
        .fold(0, (sum, p) => sum + p.amountSyp);
    final totalRevenue = cashTotal + shamTotal;
    final totalExpenses = periodExpenses
        .where((e) => e.paymentStatus == 'paid')
        .fold(0, (sum, e) => sum + e.amountSyp);
    final netIncome = totalRevenue - totalExpenses;
    final totalDebts = c.patients
        .where((p) => !p.archived)
        .fold(0, (sum, p) => sum + p.balanceSyp);

    return Stack(
      children: [
        ListView(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 96),
          children: [
            DentFlowScreenHeader(
              title: s.financeTitle,
              subtitle: s.approvedMethodsSubtitle,
              icon: Icons.account_balance_wallet_outlined,
              iconTint: DentFlowColors.cashEmerald,
              iconBackground: DentFlowColors.kpiAquaTint,
              trailing: isDoctor
                  ? IconButton(
                      onPressed: _exportFinanceCsv,
                      tooltip: isAr ? 'تصدير تقرير مالي CSV' : 'Export CSV',
                      icon: const Icon(
                        Icons.download_outlined,
                        color: DentFlowColors.navy,
                      ),
                    )
                  : null,
            ),
            const SizedBox(height: 12),

            // Period Chips
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: [
                  DentFlowFilterChip(
                    label: s.periodDaily,
                    selected: _period == 'daily',
                    onTap: () => setState(() => _period = 'daily'),
                  ),
                  const SizedBox(width: 6),
                  DentFlowFilterChip(
                    label: s.periodWeekly,
                    selected: _period == 'weekly',
                    onTap: () => setState(() => _period = 'weekly'),
                  ),
                  const SizedBox(width: 6),
                  DentFlowFilterChip(
                    label: s.periodMonthly,
                    selected: _period == 'monthly',
                    onTap: () => setState(() => _period = 'monthly'),
                  ),
                  const SizedBox(width: 6),
                  DentFlowFilterChip(
                    label: s.allLabel,
                    selected: _period == 'all',
                    onTap: () => setState(() => _period = 'all'),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 12),

            if (isDoctor) ...[
              Row(
                children: [
                  Expanded(
                    child: DentFlowKpiCard(
                      title: s.totalRevenue,
                      value: SypFormatter.formatCompact(totalRevenue, isAr: isAr),
                      badgeText: isAr ? 'ل.س' : 'SYP',
                      icon: Icons.trending_up_outlined,
                      tintBackground: DentFlowColors.kpiAquaTint,
                      iconTint: DentFlowColors.cashEmerald,
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: DentFlowKpiCard(
                      title: s.totalExpenses,
                      value: SypFormatter.formatCompact(totalExpenses, isAr: isAr),
                      badgeText: isAr ? 'ل.س' : 'SYP',
                      icon: Icons.trending_down_outlined,
                      tintBackground: DentFlowColors.kpiPeachTint,
                      iconTint: DentFlowColors.amberTertiary,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              Row(
                children: [
                  Expanded(
                    child: DentFlowKpiCard(
                      title: s.netIncome,
                      value: SypFormatter.formatCompact(netIncome, isAr: isAr),
                      badgeText: isAr ? 'ل.س' : 'SYP',
                      icon: Icons.account_balance_outlined,
                      tintBackground: DentFlowColors.kpiBlueTint,
                      iconTint: DentFlowColors.blue,
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: DentFlowKpiCard(
                      title: s.patientDebts,
                      value: SypFormatter.formatCompact(totalDebts, isAr: isAr),
                      badgeText: isAr ? 'ل.س' : 'SYP',
                      icon: Icons.pending_actions_outlined,
                      tintBackground: DentFlowColors.kpiLavenderTint,
                      iconTint: DentFlowColors.shamCashIndigo,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              DentFlowFinancialDonutCard(
                title: isAr ? 'توزيع التحصيل' : 'Collection Breakdown',
                subtitle: s.approvedMethodsSubtitle,
                detailsLabel: isAr ? 'سندات' : 'Receipts',
                cashLabel: s.cash,
                shamCashLabel: s.shamCash,
                debtsLabel: s.patientDebts,
                cashAmount: cashTotal,
                shamCashAmount: shamTotal,
                debtsAmount: totalDebts,
                isAr: isAr,
                onDetailsClick: () => setState(() => _tabIndex = 0),
              ),
              const SizedBox(height: 14),
            ],

            // Sub-tabs
            Row(
              children: [
                DentFlowFilterChip(
                  label: '${s.receipts} (${periodPayments.length})',
                  selected: _tabIndex == 0,
                  onTap: () => setState(() => _tabIndex = 0),
                ),
                const SizedBox(width: 6),
                DentFlowFilterChip(
                  label: '${isAr ? 'الفواتير' : 'Invoices'} (${periodInvoices.length})',
                  selected: _tabIndex == 1,
                  onTap: () => setState(() => _tabIndex = 1),
                ),
                if (isDoctor) ...[
                  const SizedBox(width: 6),
                  DentFlowFilterChip(
                    label: '${s.expenses} (${periodExpenses.length})',
                    selected: _tabIndex == 2,
                    onTap: () => setState(() => _tabIndex = 2),
                  ),
                ],
              ],
            ),
            const SizedBox(height: 12),

            if (_tabIndex == 0) ...[
              if (periodPayments.isEmpty)
                ClinicEmptyState(
                  icon: Icons.receipt_long_outlined,
                  title: isAr ? 'لا توجد سندات قبض' : 'No receipts yet',
                  subtitle: isAr
                      ? 'سجّل أول دفعة نقداً أو عبر شام كاش'
                      : 'Record your first Cash or Sham Cash payment',
                )
              else
                for (final pay in periodPayments)
                  _PaymentRowCard(
                    payment: pay,
                    isAr: isAr,
                    canDelete: isDoctor,
                    onDelete: () => c.deletePayment(pay),
                  ),
            ] else if (_tabIndex == 1) ...[
              if (periodInvoices.isEmpty)
                ClinicEmptyState(
                  icon: Icons.description_outlined,
                  title: isAr ? 'لا توجد فواتير' : 'No invoices yet',
                  subtitle: isAr
                      ? 'أصدر فاتورة جديدة لأي مريض'
                      : 'Create an invoice for a patient',
                )
              else
                for (final inv in periodInvoices)
                  _InvoiceRowCard(
                    invoice: inv,
                    isAr: isAr,
                    isDoctor: isDoctor,
                    onSettle: () => c.payInvoiceRemaining(inv),
                    onVoid: () => c.voidInvoice(inv),
                  ),
            ] else ...[
              if (periodExpenses.isEmpty)
                ClinicEmptyState(
                  icon: Icons.money_off_outlined,
                  title: isAr ? 'لا توجد مصاريف' : 'No expenses yet',
                  subtitle: isAr
                      ? 'أضف مصاريف المواد والمخبر والعيادة'
                      : 'Track clinic supplies, lab, and utility costs',
                )
              else
                for (final exp in periodExpenses)
                  _ExpenseRowCard(
                    expense: exp,
                    isAr: isAr,
                    onTogglePaid: () => c.toggleExpensePaid(exp),
                    onEdit: () => showDialog<void>(
                      context: context,
                      builder: (_) => ExpenseFormDialog(
                        existing: exp,
                        strings: s,
                        onSubmit: c.saveExpense,
                      ),
                    ),
                    onDelete: () => c.deleteExpense(exp),
                  ),
            ],
          ],
        ),
        PositionedDirectional(
          end: 16,
          bottom: 16,
          child: FloatingActionButton.extended(
            onPressed: () {
              final active = c.patients.where((p) => !p.archived).toList();
              if (_tabIndex == 2 && isDoctor) {
                showDialog<void>(
                  context: context,
                  builder: (_) => ExpenseFormDialog(
                    strings: s,
                    onSubmit: c.saveExpense,
                  ),
                );
              } else if (_tabIndex == 1) {
                if (active.isEmpty) return;
                showDialog<void>(
                  context: context,
                  builder: (_) => InvoiceFormDialog(
                    patients: active,
                    strings: s,
                    onSubmit: c.saveInvoice,
                  ),
                );
              } else {
                if (active.isEmpty) return;
                showDialog<void>(
                  context: context,
                  builder: (_) => PaymentFormDialog(
                    patients: active,
                    strings: s,
                    onSubmit: c.recordPayment,
                  ),
                );
              }
            },
            icon: const Icon(Icons.add),
            label: Text(
              _tabIndex == 2 && isDoctor
                  ? s.addExpense
                  : _tabIndex == 1
                      ? (isAr ? 'فاتورة' : 'Invoice')
                      : s.addPayment,
            ),
          ),
        ),
      ],
    );
  }
}

class _PaymentRowCard extends StatelessWidget {
  final Payment payment;
  final bool isAr;
  final bool canDelete;
  final VoidCallback onDelete;

  const _PaymentRowCard({
    required this.payment,
    required this.isAr,
    required this.canDelete,
    required this.onDelete,
  });

  @override
  Widget build(BuildContext context) {
    return Card(
      color: DentFlowColors.pureSurface,
      elevation: 0,
      margin: const EdgeInsets.only(bottom: 8),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: const BorderSide(color: DentFlowColors.subtleOutline),
      ),
      child: ListTile(
        title: Text(
          payment.patientName,
          style: const TextStyle(
            color: DentFlowColors.navy,
            fontWeight: FontWeight.bold,
            fontSize: 14,
          ),
        ),
        subtitle: Text(
          '${payment.recordedDate}${payment.referenceCode.isNotEmpty ? ' • Ref: ${payment.referenceCode}' : ''}',
          style: const TextStyle(fontSize: 12),
        ),
        trailing: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Column(
              mainAxisAlignment: MainAxisAlignment.center,
              crossAxisAlignment: CrossAxisAlignment.end,
              children: [
                Text(
                  SypFormatter.formatCompact(payment.amountSyp, isAr: isAr),
                  style: const TextStyle(
                    color: DentFlowColors.cashEmerald,
                    fontWeight: FontWeight.bold,
                    fontSize: 13,
                  ),
                ),
                const SizedBox(height: 2),
                PaymentMethodBadge(
                  method: PaymentMethod.fromKey(payment.method),
                  isAr: isAr,
                ),
              ],
            ),
            if (canDelete)
              IconButton(
                onPressed: onDelete,
                icon: const Icon(
                  Icons.delete_outline,
                  size: 18,
                  color: DentFlowColors.alertRed,
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class _InvoiceRowCard extends StatelessWidget {
  final ClinicInvoice invoice;
  final bool isAr;
  final bool isDoctor;
  final VoidCallback onSettle;
  final VoidCallback onVoid;

  const _InvoiceRowCard({
    required this.invoice,
    required this.isAr,
    required this.isDoctor,
    required this.onSettle,
    required this.onVoid,
  });

  @override
  Widget build(BuildContext context) {
    final status = InvoiceStatus.fromKey(invoice.status);
    return Card(
      color: DentFlowColors.pureSurface,
      elevation: 0,
      margin: const EdgeInsets.only(bottom: 8),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: const BorderSide(color: DentFlowColors.subtleOutline),
      ),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    '${invoice.invoiceNumber} • ${invoice.patientName}',
                    style: const TextStyle(
                      color: DentFlowColors.navy,
                      fontWeight: FontWeight.bold,
                      fontSize: 14,
                    ),
                  ),
                ),
                Text(
                  status.label(isAr),
                  style: TextStyle(
                    color: status == InvoiceStatus.paid
                        ? DentFlowColors.cashEmerald
                        : status == InvoiceStatus.voided
                            ? DentFlowColors.alertRed
                            : DentFlowColors.amberTertiary,
                    fontSize: 11,
                    fontWeight: FontWeight.bold,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 3),
            Text(
              '${invoice.description} • ${invoice.invoiceDate}',
              style: const TextStyle(
                color: DentFlowColors.textGray,
                fontSize: 12,
              ),
            ),
            const SizedBox(height: 6),
            Row(
              children: [
                Text(
                  '${SypFormatter.format(invoice.paidSyp, isAr: isAr)} / ${SypFormatter.format(invoice.totalSyp, isAr: isAr)}',
                  style: const TextStyle(
                    color: DentFlowColors.navy,
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                const Spacer(),
                if (invoice.remainingSyp > 0 && status != InvoiceStatus.voided)
                  TextButton(
                    onPressed: onSettle,
                    child: Text(
                      isAr ? 'تسديد كامل' : 'Settle',
                      style: const TextStyle(fontSize: 12),
                    ),
                  ),
                if (isDoctor && status != InvoiceStatus.voided)
                  TextButton(
                    onPressed: onVoid,
                    child: Text(
                      isAr ? 'إلغاء' : 'Void',
                      style: const TextStyle(
                        color: DentFlowColors.alertRed,
                        fontSize: 12,
                      ),
                    ),
                  ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class _ExpenseRowCard extends StatelessWidget {
  final ClinicExpense expense;
  final bool isAr;
  final VoidCallback onTogglePaid;
  final VoidCallback onEdit;
  final VoidCallback onDelete;

  const _ExpenseRowCard({
    required this.expense,
    required this.isAr,
    required this.onTogglePaid,
    required this.onEdit,
    required this.onDelete,
  });

  @override
  Widget build(BuildContext context) {
    final isPaid = expense.paymentStatus == 'paid';
    return Card(
      color: DentFlowColors.pureSurface,
      elevation: 0,
      margin: const EdgeInsets.only(bottom: 8),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: const BorderSide(color: DentFlowColors.subtleOutline),
      ),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    expense.title,
                    style: const TextStyle(
                      color: DentFlowColors.navy,
                      fontWeight: FontWeight.bold,
                      fontSize: 14,
                    ),
                  ),
                  Text(
                    '${ExpenseCategory.fromKey(expense.category).label(isAr)} • ${expense.expenseDate}',
                    style: const TextStyle(
                      color: DentFlowColors.textGray,
                      fontSize: 12,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Row(
                    children: [
                      Text(
                        SypFormatter.format(expense.amountSyp, isAr: isAr),
                        style: const TextStyle(
                          color: DentFlowColors.amberTertiary,
                          fontWeight: FontWeight.bold,
                          fontSize: 13,
                        ),
                      ),
                      const SizedBox(width: 8),
                      InkWell(
                        onTap: onTogglePaid,
                        borderRadius: BorderRadius.circular(8),
                        child: Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 8,
                            vertical: 2,
                          ),
                          decoration: BoxDecoration(
                            color: isPaid
                                ? DentFlowColors.cashEmeraldContainer
                                : DentFlowColors.alertRedContainer,
                            borderRadius: BorderRadius.circular(8),
                          ),
                          child: Text(
                            isPaid
                                ? (isAr ? 'مدفوع' : 'Paid')
                                : (isAr ? 'غير مدفوع' : 'Unpaid'),
                            style: TextStyle(
                              color: isPaid
                                  ? DentFlowColors.cashEmerald
                                  : DentFlowColors.alertRed,
                              fontSize: 10,
                              fontWeight: FontWeight.bold,
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
            IconButton(
              onPressed: onEdit,
              icon: const Icon(Icons.edit_outlined, size: 19),
            ),
            IconButton(
              onPressed: onDelete,
              icon: const Icon(
                Icons.delete_outline,
                size: 19,
                color: DentFlowColors.alertRed,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
