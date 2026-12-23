import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import '../state/clinic_controller.dart';
import '../widgets/clinic_components.dart';
import '../widgets/clinic_dialogs.dart';
import '../widgets/dentflow_brand.dart';
import '../widgets/medical_alert_components.dart';

class HomeDashboardScreen extends StatelessWidget {
  final ClinicController controller;
  final VoidCallback onOpenSettings;

  const HomeDashboardScreen({
    super.key,
    required this.controller,
    required this.onOpenSettings,
  });

  @override
  Widget build(BuildContext context) {
    final s = controller.strings;
    final isAr = s.isAr;
    final today = ClinicDateUtils.todayIso();
    final isDoctor = controller.activeRole == UserRole.doctor;

    final todayAppointments = controller.appointments
        .where((a) => a.appointmentDate == today)
        .toList()
      ..sort((a, b) => a.timeSlot.compareTo(b.timeSlot));

    final waitingList = todayAppointments
        .where((a) =>
            a.status == AppointmentStatus.checkedIn.key ||
            a.status == AppointmentStatus.inProgress.key)
        .toList();

    final needConfirm = todayAppointments
        .where((a) => a.status == AppointmentStatus.scheduled.key)
        .toList();

    final lowStock = controller.inventory.where((i) => i.lowStock).toList();

    final todayPayments =
        controller.payments.where((p) => p.recordedDate == today).toList();
    final cashToday = todayPayments
        .where((p) => p.method == PaymentMethod.cash.key)
        .fold(0, (sum, p) => sum + p.amountSyp);
    final shamToday = todayPayments
        .where((p) => p.method == PaymentMethod.shamCash.key)
        .fold(0, (sum, p) => sum + p.amountSyp);
    final totalDebts = controller.patients
        .where((p) => !p.archived)
        .fold(0, (sum, p) => sum + p.balanceSyp);

    final patientMap = {for (final p in controller.patients) p.id: p};

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 96),
      children: [
        // Top Header
        Row(
          children: [
            RoleAvatarCircle(role: controller.activeRole, size: 46),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    controller.clinic.name,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(
                      color: DentFlowColors.navy,
                      fontWeight: FontWeight.bold,
                      fontSize: 16,
                    ),
                  ),
                  Text(
                    '${controller.displayName} • ${controller.activeRole.label(isAr)}',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: const TextStyle(
                      color: DentFlowColors.textGray,
                      fontSize: 12,
                    ),
                  ),
                ],
              ),
            ),
            SyncStatusPill(
              syncStatus: controller.syncStatus,
              strings: s,
              onTap: onOpenSettings,
            ),
            IconButton(
              onPressed: onOpenSettings,
              tooltip: s.settingsAndSync,
              icon: const Icon(
                Icons.settings_outlined,
                color: DentFlowColors.navy,
              ),
            ),
          ],
        ),
        const SizedBox(height: 16),

        // 2x2 KPI Grid
        Row(
          children: [
            Expanded(
              child: DentFlowKpiCard(
                title: s.waitingPatients,
                value: '${waitingList.length}',
                icon: Icons.chair_outlined,
                tintBackground: DentFlowColors.kpiBlueTint,
                iconTint: DentFlowColors.blue,
                onTap: () => controller.selectTab(ClinicTab.appointments),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: DentFlowKpiCard(
                title: s.todayCollected,
                value: SypFormatter.formatCompact(
                  cashToday + shamToday,
                  isAr: isAr,
                ),
                badgeText: isAr ? 'ل.س' : 'SYP',
                icon: Icons.payments_outlined,
                tintBackground: DentFlowColors.kpiAquaTint,
                iconTint: DentFlowColors.cashEmerald,
                onTap: () => controller.selectTab(ClinicTab.finance),
              ),
            ),
          ],
        ),
        const SizedBox(height: 10),
        Row(
          children: [
            Expanded(
              child: DentFlowKpiCard(
                title: s.appointmentsNeedConfirm,
                value: '${needConfirm.length}',
                icon: Icons.event_available_outlined,
                tintBackground: DentFlowColors.kpiLavenderTint,
                iconTint: DentFlowColors.shamCashIndigo,
                onTap: () => controller.selectTab(ClinicTab.appointments),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: DentFlowKpiCard(
                title: s.inventoryAlerts,
                value: '${lowStock.length}',
                icon: Icons.inventory_2_outlined,
                tintBackground: DentFlowColors.kpiPeachTint,
                iconTint: DentFlowColors.amberTertiary,
                showWarningIcon: lowStock.isNotEmpty,
                onTap: () => controller.selectTab(ClinicTab.inventory),
              ),
            ),
          ],
        ),
        const SizedBox(height: 16),

        // Quick Actions
        Row(
          children: [
            Expanded(
              child: _QuickActionChip(
                icon: Icons.person_add_outlined,
                label: s.quickNewPatient,
                color: DentFlowColors.blue,
                onTap: () => showDialog<void>(
                  context: context,
                  builder: (_) => PatientFormDialog(
                    strings: s,
                    onSubmit: controller.savePatient,
                  ),
                ),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: _QuickActionChip(
                icon: Icons.calendar_today_outlined,
                label: s.quickBookApt,
                color: DentFlowColors.shamCashIndigo,
                onTap: () {
                  final active =
                      controller.patients.where((p) => !p.archived).toList();
                  if (active.isEmpty) {
                    controller.selectTab(ClinicTab.patients);
                    return;
                  }
                  showDialog<void>(
                    context: context,
                    builder: (_) => AppointmentFormDialog(
                      patients: active,
                      strings: s,
                      onSubmit: controller.saveAppointment,
                    ),
                  );
                },
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: _QuickActionChip(
                icon: Icons.receipt_long_outlined,
                label: s.quickReceipt,
                color: DentFlowColors.cashEmerald,
                onTap: () {
                  final active =
                      controller.patients.where((p) => !p.archived).toList();
                  if (active.isEmpty) {
                    controller.selectTab(ClinicTab.patients);
                    return;
                  }
                  showDialog<void>(
                    context: context,
                    builder: (_) => PaymentFormDialog(
                      patients: active,
                      strings: s,
                      onSubmit: controller.recordPayment,
                    ),
                  );
                },
              ),
            ),
          ],
        ),
        const SizedBox(height: 16),

        // Financial Donut
        if (isDoctor) ...[
          DentFlowFinancialDonutCard(
            title: s.dailySummary,
            subtitle: s.approvedMethodsSubtitle,
            detailsLabel: s.details,
            cashLabel: s.cash,
            shamCashLabel: s.shamCash,
            debtsLabel: s.patientDebts,
            cashAmount: cashToday,
            shamCashAmount: shamToday,
            debtsAmount: totalDebts,
            isAr: isAr,
            onDetailsClick: () => controller.selectTab(ClinicTab.finance),
          ),
          const SizedBox(height: 16),
        ],

        // Waiting List
        SectionHeaderRow(
          title: s.waitingPatients,
          actionLabel: s.tabAppointments,
          onAction: () => controller.selectTab(ClinicTab.appointments),
        ),
        const SizedBox(height: 8),
        if (waitingList.isEmpty)
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: DentFlowColors.pureSurface,
              borderRadius: BorderRadius.circular(18),
              border: Border.all(color: DentFlowColors.subtleOutline),
            ),
            child: Text(
              s.noWaitingNow,
              textAlign: TextAlign.center,
              style: const TextStyle(color: DentFlowColors.textGray, fontSize: 13),
            ),
          )
        else
          for (final apt in waitingList)
            _WaitingCard(
              appointment: apt,
              patient: patientMap[apt.patientId],
              isAr: isAr,
              onTap: () => controller.openPatientDetail(apt.patientId),
            ),

        const SizedBox(height: 16),

        // Important Notifications (low stock + unconfirmed today)
        SectionHeaderRow(
          title: s.importantNotifications,
          actionLabel: isDoctor ? (isAr ? 'سجل النشاط' : 'Activity') : null,
          onAction: isDoctor ? controller.openActivityLogScreen : null,
        ),
        const SizedBox(height: 8),
        if (lowStock.isEmpty && needConfirm.isEmpty)
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: DentFlowColors.pureSurface,
              borderRadius: BorderRadius.circular(18),
              border: Border.all(color: DentFlowColors.subtleOutline),
            ),
            child: Text(
              s.noPendingAlerts,
              textAlign: TextAlign.center,
              style: const TextStyle(color: DentFlowColors.textGray, fontSize: 13),
            ),
          )
        else ...[
          for (final item in lowStock.take(3))
            Container(
              margin: const EdgeInsets.only(bottom: 8),
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: DentFlowColors.kpiPeachTint,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(
                  color: DentFlowColors.amberTertiary.withOpacity(0.25),
                ),
              ),
              child: Row(
                children: [
                  const Icon(
                    Icons.warning_amber_rounded,
                    color: DentFlowColors.amberTertiary,
                    size: 20,
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Text(
                      isAr
                          ? 'مخزون منخفض: ${item.name} (${item.quantity} ${item.unit})'
                          : 'Low stock: ${item.name} (${item.quantity} ${item.unit})',
                      style: const TextStyle(
                        color: DentFlowColors.navy,
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          if (needConfirm.isNotEmpty)
            Container(
              padding: const EdgeInsets.all(12),
              decoration: BoxDecoration(
                color: DentFlowColors.kpiBlueTint,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(
                  color: DentFlowColors.blue.withOpacity(0.22),
                ),
              ),
              child: Row(
                children: [
                  const Icon(
                    Icons.schedule_outlined,
                    color: DentFlowColors.blue,
                    size: 20,
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Text(
                      isAr
                          ? '${needConfirm.length} مواعيد اليوم بانتظار التأكيد أو الوصول'
                          : '${needConfirm.length} visits today waiting confirmation',
                      style: const TextStyle(
                        color: DentFlowColors.navy,
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                ],
              ),
            ),
        ],
      ],
    );
  }
}

class _QuickActionChip extends StatelessWidget {
  final IconData icon;
  final String label;
  final Color color;
  final VoidCallback onTap;

  const _QuickActionChip({
    required this.icon,
    required this.label,
    required this.color,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return Material(
      color: DentFlowColors.pureSurface,
      borderRadius: BorderRadius.circular(16),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(16),
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 12),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: DentFlowColors.subtleOutline),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(icon, color: color, size: 22),
              const SizedBox(height: 5),
              Text(
                label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: const TextStyle(
                  color: DentFlowColors.navy,
                  fontSize: 11,
                  fontWeight: FontWeight.bold,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _WaitingCard extends StatelessWidget {
  final Appointment appointment;
  final Patient? patient;
  final bool isAr;
  final VoidCallback onTap;

  const _WaitingCard({
    required this.appointment,
    this.patient,
    required this.isAr,
    required this.onTap,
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
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(16),
        child: Padding(
          padding: const EdgeInsets.all(12),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Text(
                      appointment.patientName,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(
                        color: DentFlowColors.navy,
                        fontWeight: FontWeight.bold,
                        fontSize: 14,
                      ),
                    ),
                  ),
                  AppointmentStatusBadge(
                    status: AppointmentStatus.fromKey(appointment.status),
                    isAr: isAr,
                  ),
                ],
              ),
              const SizedBox(height: 4),
              Text(
                '${ClinicDateUtils.formatTime12hAr(appointment.timeSlot, isAr: isAr)} • ${appointment.procedureType}',
                style: const TextStyle(
                  color: DentFlowColors.textGray,
                  fontSize: 12,
                ),
              ),
              if (patient != null) ...[
                const SizedBox(height: 6),
                CompactMedicalAlertChips(
                  allergies: patient!.allergies,
                  medicalNotes: patient!.medicalNotes,
                  isAr: isAr,
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
