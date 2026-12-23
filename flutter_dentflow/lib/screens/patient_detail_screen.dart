import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';
import '../core/utils/whatsapp_helper.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import '../state/clinic_controller.dart';
import '../widgets/clinic_components.dart';
import '../widgets/clinic_dialogs.dart';
import '../widgets/dental_chart.dart';
import '../widgets/dentflow_brand.dart';
import '../widgets/medical_alert_components.dart';

class PatientDetailScreen extends StatefulWidget {
  final ClinicController controller;
  final Patient patient;

  const PatientDetailScreen({
    super.key,
    required this.controller,
    required this.patient,
  });

  @override
  State<PatientDetailScreen> createState() => _PatientDetailScreenState();
}

class _PatientDetailScreenState extends State<PatientDetailScreen> {
  int _sectionIndex = 0;

  void _openMedicalAlertsDialog(Patient p) {
    final c = widget.controller;
    showDialog<void>(
      context: context,
      builder: (_) => MedicalAlertsDialog(
        patientName: p.fullName,
        initialAllergies: p.allergies,
        initialMedicalNotes: p.medicalNotes,
        isAr: c.isAr,
        onSave: (allergies, notes) => c.updatePatientMedicalAlerts(
          patient: p,
          allergies: allergies,
          medicalNotes: notes,
        ),
      ),
    );
  }

  void _openDiagnosisDialog({DiagnosisRecord? existing, String? tooth}) {
    final c = widget.controller;
    showDialog<void>(
      context: context,
      builder: (_) => DiagnosisFormDialog(
        existing: existing,
        prefilledTooth: tooth,
        strings: c.strings,
        onSubmit: ({existing, required toothNumber, required findings, required notes}) =>
            c.saveDiagnosis(
          existing: existing,
          patientId: widget.patient.id,
          toothNumber: toothNumber,
          findings: findings,
          notes: notes,
        ),
      ),
    );
  }

  void _openPlanDialog({String? tooth}) {
    final c = widget.controller;
    showDialog<void>(
      context: context,
      builder: (_) => TreatmentPlanFormDialog(
        prefilledTooth: tooth,
        strings: c.strings,
        onSubmit: ({required title, required items}) => c.saveTreatmentPlan(
          patientId: widget.patient.id,
          title: title,
          items: items,
        ),
      ),
    );
  }

  void _openTreatmentDialog({String? tooth}) {
    final c = widget.controller;
    showDialog<void>(
      context: context,
      builder: (_) => TreatmentFormDialog(
        prefilledTooth: tooth,
        inventory: c.inventory,
        strings: c.strings,
        onSubmit: ({
          required toothNumber,
          required diagnosis,
          required procedure,
          required costSyp,
          required notes,
          required consumed,
        }) =>
            c.addTreatment(
          patient: widget.patient,
          toothNumber: toothNumber,
          diagnosis: diagnosis,
          procedure: procedure,
          costSyp: costSyp,
          notes: notes,
          consumed: consumed,
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final p = widget.patient;
    final s = c.strings;
    final isAr = s.isAr;
    final isDoctor = c.activeRole == UserRole.doctor;
    final alertSummary = extractMedicalAlerts(p.allergies, p.medicalNotes);

    final pDiagnoses = c.diagnoses.where((d) => d.patientId == p.id).toList();
    final pPlans = c.treatmentPlans.where((pl) => pl.patientId == p.id).toList();
    final pTreatments = c.treatments.where((t) => t.patientId == p.id).toList();
    final pPayments = c.payments.where((pay) => pay.patientId == p.id).toList();
    final pVisits = c.appointments.where((a) => a.patientId == p.id).toList()
      ..sort((a, b) => b.appointmentDate.compareTo(a.appointmentDate));
    final pAudits = c.auditLogs.where((l) => l.patientId == p.id).toList();

    final sections = [
      (s.tabDiagnosis, Icons.medical_services_outlined),
      (s.tabPlan, Icons.playlist_add_check_outlined),
      (s.tabExecuted, Icons.check_circle_outline),
      (s.tabPayments, Icons.payments_outlined),
      (s.tabVisits, Icons.calendar_today_outlined),
    ];

    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) c.closePatientDetail();
      },
      child: Scaffold(
        backgroundColor: DentFlowColors.softWhite,
        body: SafeArea(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(16, 10, 16, 36),
            children: [
              DentFlowScreenHeader(
                title: p.fullName,
                subtitle:
                    '${p.fileNumber.isNotEmpty ? '${p.fileNumber} • ' : ''}${p.phone}',
                icon: Icons.person_outline,
                iconTint: DentFlowColors.blue,
                iconBackground: DentFlowColors.kpiBlueTint,
                leading: IconButton(
                  onPressed: c.closePatientDetail,
                  tooltip: isAr ? 'رجوع' : 'Back',
                  icon: const Icon(
                    Icons.arrow_back_outlined,
                    color: DentFlowColors.navy,
                  ),
                ),
                trailing: PopupMenuButton<String>(
                  icon: const Icon(Icons.more_vert, color: DentFlowColors.navy),
                  onSelected: (val) {
                    if (val == 'edit') {
                      showDialog<void>(
                        context: context,
                        builder: (_) => PatientFormDialog(
                          existing: p,
                          strings: s,
                          onSubmit: c.savePatient,
                        ),
                      );
                    } else if (val == 'alerts') {
                      _openMedicalAlertsDialog(p);
                    } else if (val == 'archive') {
                      c.setPatientArchived(p, !p.archived);
                    }
                  },
                  itemBuilder: (_) => [
                    PopupMenuItem(
                      value: 'edit',
                      child: Text(isAr ? 'تعديل البيانات' : 'Edit Profile'),
                    ),
                    if (isDoctor) ...[
                      PopupMenuItem(
                        value: 'alerts',
                        child: Text(
                          isAr ? 'التنبيهات الطبية' : 'Medical Alerts',
                        ),
                      ),
                      PopupMenuItem(
                        value: 'archive',
                        child: Text(p.archived ? s.reactivate : s.archive),
                      ),
                    ],
                  ],
                ),
              ),
              const SizedBox(height: 12),

              // Prominent Medical Alerts Banner or Doctor Add Button
              if (alertSummary.hasAnyAlert)
                MedicalAlertBanner(
                  allergies: p.allergies,
                  medicalNotes: p.medicalNotes,
                  isAr: isAr,
                  onEditAlerts:
                      isDoctor ? () => _openMedicalAlertsDialog(p) : null,
                )
              else if (isDoctor)
                Align(
                  alignment: AlignmentDirectional.centerStart,
                  child: OutlinedButton.icon(
                    onPressed: () => _openMedicalAlertsDialog(p),
                    style: OutlinedButton.styleFrom(
                      foregroundColor: DentFlowColors.alertRed,
                      side: BorderSide(
                        color: DentFlowColors.alertRed.withOpacity(0.35),
                      ),
                    ),
                    icon: const Icon(Icons.health_and_safety_outlined, size: 18),
                    label: Text(
                      isAr
                          ? 'إضافة تنبيه طبي (حساسية / مرض مزمن)'
                          : 'Add Medical Alert (allergy / condition)',
                      style: const TextStyle(fontSize: 12),
                    ),
                  ),
                ),
              const SizedBox(height: 12),

              // Financial Summary Row
              Row(
                children: [
                  Expanded(
                    child: _StatMiniCard(
                      label: isAr ? 'الإجمالي' : 'Charged',
                      value: SypFormatter.formatCompact(
                        p.totalChargedSyp,
                        isAr: isAr,
                      ),
                      color: DentFlowColors.navy,
                      bg: DentFlowColors.pureSurface,
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: _StatMiniCard(
                      label: isAr ? 'المدفوع' : 'Paid',
                      value: SypFormatter.formatCompact(
                        p.totalPaidSyp,
                        isAr: isAr,
                      ),
                      color: DentFlowColors.cashEmerald,
                      bg: DentFlowColors.kpiAquaTint,
                    ),
                  ),
                  const SizedBox(width: 8),
                  Expanded(
                    child: _StatMiniCard(
                      label: s.remaining,
                      value: SypFormatter.formatCompact(
                        p.balanceSyp,
                        isAr: isAr,
                      ),
                      color: p.balanceSyp > 0
                          ? DentFlowColors.amberTertiary
                          : DentFlowColors.cashEmerald,
                      bg: p.balanceSyp > 0
                          ? DentFlowColors.kpiPeachTint
                          : DentFlowColors.kpiAquaTint,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 12),

              // Quick Section Switcher
              SingleChildScrollView(
                scrollDirection: Axis.horizontal,
                child: Row(
                  children: [
                    for (var i = 0; i < sections.length; i++) ...[
                      if (i > 0) const SizedBox(width: 6),
                      DentFlowFilterChip(
                        label: sections[i].$1,
                        icon: sections[i].$2,
                        selected: _sectionIndex == i,
                        onTap: () => setState(() => _sectionIndex = i),
                      ),
                    ],
                  ],
                ),
              ),
              const SizedBox(height: 14),

              // Section Content
              if (_sectionIndex == 0) ...[
                DentalChartSection(
                  diagnoses: pDiagnoses,
                  treatmentPlans: pPlans,
                  treatments: pTreatments,
                  activeRole: c.activeRole,
                  isAr: isAr,
                  onAddDiagnosis: (tooth) => _openDiagnosisDialog(tooth: tooth),
                  onCreatePlan: (tooth) => _openPlanDialog(tooth: tooth),
                  onAddTreatment: (tooth) => _openTreatmentDialog(tooth: tooth),
                ),
                const SizedBox(height: 14),
                SectionHeaderRow(
                  title: s.tabDiagnosis,
                  actionLabel: isDoctor ? (isAr ? '+ إضافة' : '+ Add') : null,
                  onAction: isDoctor ? () => _openDiagnosisDialog() : null,
                ),
                const SizedBox(height: 6),
                if (pDiagnoses.isEmpty)
                  _emptyInline(isAr ? 'لا توجد تشخيصات مسجّلة' : 'No diagnoses yet')
                else
                  for (final d in pDiagnoses)
                    _RecordCard(
                      title: '#${d.toothNumber} • ${d.findings}',
                      subtitle: '${d.recordedDate}${d.notes.isNotEmpty ? ' • ${d.notes}' : ''}',
                      accent: DentFlowColors.amberTertiary,
                      onEdit: (isDoctor && c.canSyncNow)
                          ? () => _openDiagnosisDialog(existing: d)
                          : null,
                    ),
              ] else if (_sectionIndex == 1) ...[
                SectionHeaderRow(
                  title: s.tabPlan,
                  actionLabel: isDoctor ? (isAr ? '+ خطة جديدة' : '+ New Plan') : null,
                  onAction: isDoctor ? () => _openPlanDialog() : null,
                ),
                const SizedBox(height: 6),
                if (pPlans.isEmpty)
                  _emptyInline(isAr ? 'لا توجد خطط علاجية' : 'No treatment plans')
                else
                  for (final pl in pPlans)
                    _TreatmentPlanCard(
                      plan: pl,
                      isAr: isAr,
                      isDoctor: isDoctor,
                      onUpdateStatus: (itemId, st) =>
                          c.updatePlanItemStatus(pl, itemId, st),
                    ),
              ] else if (_sectionIndex == 2) ...[
                SectionHeaderRow(
                  title: s.tabExecuted,
                  actionLabel: isDoctor ? (isAr ? '+ علاج منفّذ' : '+ Add') : null,
                  onAction: isDoctor ? () => _openTreatmentDialog() : null,
                ),
                const SizedBox(height: 6),
                if (pTreatments.isEmpty)
                  _emptyInline(isAr ? 'لا توجد علاجات منفّذة' : 'No executed treatments')
                else
                  for (final tr in pTreatments)
                    _RecordCard(
                      title: '#${tr.toothNumber} • ${tr.procedure}',
                      subtitle:
                          '${tr.diagnosis} • ${SypFormatter.format(tr.costSyp, isAr: isAr)}${tr.consumedSummary.isNotEmpty ? '\n${tr.consumedSummary}' : ''}',
                      accent: DentFlowColors.cashEmerald,
                    ),
              ] else if (_sectionIndex == 3) ...[
                SectionHeaderRow(
                  title: s.tabPayments,
                  actionLabel: isAr ? '+ تسجيل دفعة' : '+ Payment',
                  onAction: () => showDialog<void>(
                    context: context,
                    builder: (_) => PaymentFormDialog(
                      patients: [p],
                      preselectedPatientId: p.id,
                      strings: s,
                      onSubmit: c.recordPayment,
                    ),
                  ),
                ),
                const SizedBox(height: 6),
                if (pPayments.isEmpty)
                  _emptyInline(isAr ? 'لا توجد دفعات مسجّلة' : 'No payments yet')
                else
                  for (final pay in pPayments)
                    Card(
                      color: DentFlowColors.pureSurface,
                      elevation: 0,
                      margin: const EdgeInsets.only(bottom: 8),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(14),
                        side: const BorderSide(color: DentFlowColors.subtleOutline),
                      ),
                      child: ListTile(
                        title: Text(
                          SypFormatter.format(pay.amountSyp, isAr: isAr),
                          style: const TextStyle(
                            color: DentFlowColors.navy,
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                        subtitle: Text(
                          '${pay.recordedDate}${pay.referenceCode.isNotEmpty ? ' • Ref: ${pay.referenceCode}' : ''}',
                          style: const TextStyle(fontSize: 12),
                        ),
                        trailing: PaymentMethodBadge(
                          method: PaymentMethod.fromKey(pay.method),
                          isAr: isAr,
                        ),
                      ),
                    ),
              ] else ...[
                SectionHeaderRow(
                  title: s.tabVisits,
                  actionLabel: isAr ? '+ حجز موعد' : '+ Book',
                  onAction: () => showDialog<void>(
                    context: context,
                    builder: (_) => AppointmentFormDialog(
                      patients: [p],
                      preselectedPatientId: p.id,
                      strings: s,
                      onSubmit: c.saveAppointment,
                    ),
                  ),
                ),
                const SizedBox(height: 6),
                if (pVisits.isEmpty)
                  _emptyInline(isAr ? 'لا توجد مواعيد' : 'No visits yet')
                else
                  for (final v in pVisits)
                    Card(
                      color: DentFlowColors.pureSurface,
                      elevation: 0,
                      margin: const EdgeInsets.only(bottom: 8),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(14),
                        side: const BorderSide(color: DentFlowColors.subtleOutline),
                      ),
                      child: ListTile(
                        title: Text(
                          '${ClinicDateUtils.formatArabicDateShort(v.appointmentDate, isAr: isAr)} • ${ClinicDateUtils.formatTime12hAr(v.timeSlot, isAr: isAr)}',
                          style: const TextStyle(
                            fontWeight: FontWeight.bold,
                            fontSize: 13,
                          ),
                        ),
                        subtitle: Text(v.procedureType, style: const TextStyle(fontSize: 12)),
                        trailing: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            AppointmentStatusBadge(
                              status: AppointmentStatus.fromKey(v.status),
                              isAr: isAr,
                            ),
                            IconButton(
                              tooltip: 'WhatsApp',
                              onPressed: () =>
                                  WhatsAppHelper.openAppointmentReminder(
                                rawPhone: p.phone,
                                appointment: v,
                                clinicName: c.clinic.name,
                                isAr: isAr,
                              ),
                              icon: const Icon(
                                Icons.chat_outlined,
                                color: DentFlowColors.cashEmerald,
                                size: 20,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                if (pAudits.isNotEmpty) ...[
                  const SizedBox(height: 14),
                  SectionHeaderRow(title: s.tabAudit),
                  const SizedBox(height: 6),
                  for (final log in pAudits.take(15))
                    _RecordCard(
                      title: '${log.action} • ${log.actorName}',
                      subtitle:
                          '${log.details}\n${ClinicDateUtils.formatDateTimeMillis(log.timestampMillis, '')}',
                      accent: DentFlowColors.blue,
                    ),
                ],
              ],
            ],
          ),
        ),
      ),
    );
  }

  Widget _emptyInline(String text) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: DentFlowColors.pureSurface,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: DentFlowColors.subtleOutline),
      ),
      child: Text(
        text,
        textAlign: TextAlign.center,
        style: const TextStyle(color: DentFlowColors.textGray, fontSize: 13),
      ),
    );
  }
}

class _StatMiniCard extends StatelessWidget {
  final String label;
  final String value;
  final Color color;
  final Color bg;

  const _StatMiniCard({
    required this.label,
    required this.value,
    required this.color,
    required this.bg,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 10),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: DentFlowColors.subtleOutline),
      ),
      child: Column(
        children: [
          Text(
            label,
            style: const TextStyle(color: DentFlowColors.textGray, fontSize: 11),
          ),
          const SizedBox(height: 2),
          Text(
            value,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(
              color: color,
              fontWeight: FontWeight.bold,
              fontSize: 14,
            ),
          ),
        ],
      ),
    );
  }
}

class _RecordCard extends StatelessWidget {
  final String title;
  final String subtitle;
  final Color accent;
  final VoidCallback? onEdit;

  const _RecordCard({
    required this.title,
    required this.subtitle,
    required this.accent,
    this.onEdit,
  });

  @override
  Widget build(BuildContext context) {
    return Card(
      color: DentFlowColors.pureSurface,
      elevation: 0,
      margin: const EdgeInsets.only(bottom: 8),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(14),
        side: const BorderSide(color: DentFlowColors.subtleOutline),
      ),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Row(
          children: [
            Container(
              width: 4,
              height: 36,
              decoration: BoxDecoration(
                color: accent,
                borderRadius: BorderRadius.circular(999),
              ),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: const TextStyle(
                      color: DentFlowColors.navy,
                      fontWeight: FontWeight.bold,
                      fontSize: 13,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    subtitle,
                    style: const TextStyle(
                      color: DentFlowColors.textGray,
                      fontSize: 12,
                    ),
                  ),
                ],
              ),
            ),
            if (onEdit != null)
              IconButton(
                onPressed: onEdit,
                icon: const Icon(Icons.edit_outlined, size: 18),
              ),
          ],
        ),
      ),
    );
  }
}

class _TreatmentPlanCard extends StatelessWidget {
  final TreatmentPlan plan;
  final bool isAr;
  final bool isDoctor;
  final void Function(String itemId, PlanItemStatus status) onUpdateStatus;

  const _TreatmentPlanCard({
    required this.plan,
    required this.isAr,
    required this.isDoctor,
    required this.onUpdateStatus,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.only(bottom: 10),
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: DentFlowColors.pureSurface,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: DentFlowColors.subtleOutline),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  plan.title,
                  style: const TextStyle(
                    color: DentFlowColors.navy,
                    fontWeight: FontWeight.bold,
                    fontSize: 14,
                  ),
                ),
              ),
              Text(
                SypFormatter.formatCompact(plan.estimatedTotalSyp, isAr: isAr),
                style: const TextStyle(
                  color: DentFlowColors.blue,
                  fontWeight: FontWeight.bold,
                  fontSize: 13,
                ),
              ),
            ],
          ),
          const Divider(height: 16),
          for (final item in plan.items)
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 4),
              child: Row(
                children: [
                  Expanded(
                    child: Text(
                      '#${item.toothNumber} • ${item.procedureName}',
                      style: const TextStyle(
                        color: DentFlowColors.navy,
                        fontSize: 13,
                      ),
                    ),
                  ),
                  if (isDoctor)
                    DropdownButton<PlanItemStatus>(
                      value: PlanItemStatus.fromKey(item.status),
                      underline: const SizedBox.shrink(),
                      isDense: true,
                      items: PlanItemStatus.values
                          .map(
                            (st) => DropdownMenuItem<PlanItemStatus>(
                              value: st,
                              child: Text(
                                st.label(isAr),
                                style: const TextStyle(fontSize: 11),
                              ),
                            ),
                          )
                          .toList(),
                      onChanged: (v) {
                        if (v != null) onUpdateStatus(item.id, v);
                      },
                    )
                  else
                    Text(
                      PlanItemStatus.fromKey(item.status).label(isAr),
                      style: const TextStyle(
                        color: DentFlowColors.textGray,
                        fontSize: 11,
                      ),
                    ),
                ],
              ),
            ),
        ],
      ),
    );
  }
}
