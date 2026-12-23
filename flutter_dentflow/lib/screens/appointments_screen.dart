import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';
import '../core/utils/whatsapp_helper.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import '../state/clinic_controller.dart';
import '../widgets/clinic_components.dart';
import '../widgets/clinic_dialogs.dart';
import '../widgets/dentflow_brand.dart';
import '../widgets/medical_alert_components.dart';

class AppointmentsScreen extends StatefulWidget {
  final ClinicController controller;

  const AppointmentsScreen({super.key, required this.controller});

  @override
  State<AppointmentsScreen> createState() => _AppointmentsScreenState();
}

class _AppointmentsScreenState extends State<AppointmentsScreen> {
  String _selectedDateIso = ClinicDateUtils.todayIso();
  AppointmentStatus? _statusFilter;

  void _openBookingDialog({Appointment? existing}) {
    final c = widget.controller;
    final active = c.patients.where((p) => !p.archived).toList();
    if (active.isEmpty && existing == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            c.isAr ? 'أضف مريضاً أولاً لحجز موعد' : 'Add a patient first',
          ),
        ),
      );
      return;
    }
    showDialog<void>(
      context: context,
      builder: (_) => AppointmentFormDialog(
        existing: existing,
        patients: active.isEmpty ? c.patients : active,
        defaultDateIso: _selectedDateIso == 'ALL'
            ? ClinicDateUtils.todayIso()
            : _selectedDateIso,
        strings: c.strings,
        onSubmit: c.saveAppointment,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final s = c.strings;
    final isAr = s.isAr;

    final dateOptions = <String>['ALL', for (var d = -1; d <= 5; d++) ClinicDateUtils.offsetIso(d)];
    final patientMap = {for (final p in c.patients) p.id: p};

    final filtered = c.appointments.where((a) {
      if (_selectedDateIso != 'ALL' && a.appointmentDate != _selectedDateIso) {
        return false;
      }
      if (_statusFilter != null && a.status != _statusFilter!.key) {
        return false;
      }
      return true;
    }).toList()
      ..sort((a, b) {
        final cmp = a.appointmentDate.compareTo(b.appointmentDate);
        return cmp != 0 ? cmp : a.timeSlot.compareTo(b.timeSlot);
      });

    return Stack(
      children: [
        ListView(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 96),
          children: [
            DentFlowScreenHeader(
              title: s.appointmentsTitle,
              subtitle: s.appointmentsSubtitle,
              icon: Icons.calendar_month_outlined,
              iconTint: DentFlowColors.shamCashIndigo,
              iconBackground: DentFlowColors.kpiLavenderTint,
            ),
            const SizedBox(height: 14),
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: [
                  for (final iso in dateOptions) ...[
                    Padding(
                      padding: const EdgeInsetsDirectional.only(end: 6),
                      child: DentFlowFilterChip(
                        label: iso == 'ALL'
                            ? s.allLabel
                            : ClinicDateUtils.formatArabicDateShort(
                                iso,
                                isAr: isAr,
                              ),
                        selected: _selectedDateIso == iso,
                        onTap: () => setState(() => _selectedDateIso = iso),
                      ),
                    ),
                  ],
                ],
              ),
            ),
            const SizedBox(height: 8),
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: [
                  Padding(
                    padding: const EdgeInsetsDirectional.only(end: 6),
                    child: DentFlowFilterChip(
                      label: s.allStatuses,
                      selected: _statusFilter == null,
                      onTap: () => setState(() => _statusFilter = null),
                    ),
                  ),
                  for (final st in AppointmentStatus.values)
                    Padding(
                      padding: const EdgeInsetsDirectional.only(end: 6),
                      child: DentFlowFilterChip(
                        label: st.label(isAr),
                        selected: _statusFilter == st,
                        onTap: () => setState(() => _statusFilter = st),
                      ),
                    ),
                ],
              ),
            ),
            const SizedBox(height: 12),
            if (filtered.isEmpty)
              ClinicEmptyState(
                icon: Icons.event_busy_outlined,
                title: s.noMatchingAppointments,
                subtitle: s.noMatchingAppointmentsSub,
                actionLabel: s.bookNewAppointment,
                onAction: () => _openBookingDialog(),
              )
            else
              for (final apt in filtered)
                _AppointmentCard(
                  appointment: apt,
                  patient: patientMap[apt.patientId],
                  isAr: isAr,
                  clinicName: c.clinic.name,
                  onOpenPatient: () => c.openPatientDetail(apt.patientId),
                  onAdvance: (next) => c.advanceAppointmentStatus(apt, next),
                  onEdit: () => _openBookingDialog(existing: apt),
                  onDelete: () => c.deleteAppointment(apt),
                ),
          ],
        ),
        PositionedDirectional(
          end: 16,
          bottom: 16,
          child: FloatingActionButton.extended(
            onPressed: () => _openBookingDialog(),
            icon: const Icon(Icons.add),
            label: Text(s.quickBookApt),
          ),
        ),
      ],
    );
  }
}

class _AppointmentCard extends StatelessWidget {
  final Appointment appointment;
  final Patient? patient;
  final bool isAr;
  final String clinicName;
  final VoidCallback onOpenPatient;
  final ValueChanged<AppointmentStatus> onAdvance;
  final VoidCallback onEdit;
  final VoidCallback onDelete;

  const _AppointmentCard({
    required this.appointment,
    this.patient,
    required this.isAr,
    required this.clinicName,
    required this.onOpenPatient,
    required this.onAdvance,
    required this.onEdit,
    required this.onDelete,
  });

  @override
  Widget build(BuildContext context) {
    final status = AppointmentStatus.fromKey(appointment.status);
    final next = status.nextStatus;

    return Card(
      color: DentFlowColors.pureSurface,
      elevation: 0,
      margin: const EdgeInsets.only(bottom: 10),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(18),
        side: const BorderSide(color: DentFlowColors.subtleOutline),
      ),
      child: InkWell(
        onTap: onOpenPatient,
        borderRadius: BorderRadius.circular(18),
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 10,
                      vertical: 6,
                    ),
                    decoration: BoxDecoration(
                      color: DentFlowColors.kpiBlueTint,
                      borderRadius: BorderRadius.circular(10),
                    ),
                    child: Text(
                      ClinicDateUtils.formatTime12hAr(
                        appointment.timeSlot,
                        isAr: isAr,
                      ),
                      style: const TextStyle(
                        color: DentFlowColors.blue,
                        fontSize: 12,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          appointment.patientName,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(
                            color: DentFlowColors.navy,
                            fontWeight: FontWeight.bold,
                            fontSize: 14,
                          ),
                        ),
                        Text(
                          '${ClinicDateUtils.formatArabicDateShort(appointment.appointmentDate, isAr: isAr)} • ${appointment.procedureType}',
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
                  AppointmentStatusBadge(status: status, isAr: isAr),
                ],
              ),
              if (patient != null) ...[
                const SizedBox(height: 6),
                CompactMedicalAlertChips(
                  allergies: patient!.allergies,
                  medicalNotes: patient!.medicalNotes,
                  isAr: isAr,
                ),
              ],
              if (appointment.pendingSync) ...[
                const SizedBox(height: 6),
                PendingSyncChip(isAr: isAr),
              ],
              const SizedBox(height: 8),
              Row(
                children: [
                  if (next != null)
                    FilledButton.tonal(
                      onPressed: () => onAdvance(next),
                      style: FilledButton.styleFrom(
                        backgroundColor: DentFlowColors.kpiAquaTint,
                        foregroundColor: DentFlowColors.cashEmerald,
                        padding: const EdgeInsets.symmetric(horizontal: 12),
                      ),
                      child: Text(
                        next.label(isAr),
                        style: const TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ),
                  const Spacer(),
                  if (patient != null)
                    IconButton(
                      tooltip: isAr ? 'تذكير واتساب' : 'WhatsApp Reminder',
                      onPressed: () async {
                        final err = await WhatsAppHelper.openAppointmentReminder(
                          rawPhone: patient!.phone,
                          appointment: appointment,
                          clinicName: clinicName,
                          isAr: isAr,
                        );
                        if (err != null && context.mounted) {
                          ScaffoldMessenger.of(context).showSnackBar(
                            SnackBar(content: Text(err)),
                          );
                        }
                      },
                      icon: const Icon(
                        Icons.chat_outlined,
                        color: DentFlowColors.cashEmerald,
                        size: 20,
                      ),
                    ),
                  IconButton(
                    tooltip: isAr ? 'تعديل' : 'Edit',
                    onPressed: onEdit,
                    icon: const Icon(
                      Icons.edit_outlined,
                      color: DentFlowColors.navy,
                      size: 20,
                    ),
                  ),
                  IconButton(
                    tooltip: isAr ? 'حذف' : 'Delete',
                    onPressed: onDelete,
                    icon: const Icon(
                      Icons.delete_outline,
                      color: DentFlowColors.alertRed,
                      size: 20,
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
