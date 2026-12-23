import 'dart:convert';

import 'package:file_picker/file_picker.dart';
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
import '../widgets/medical_alert_components.dart';

class PatientsScreen extends StatefulWidget {
  final ClinicController controller;

  const PatientsScreen({super.key, required this.controller});

  @override
  State<PatientsScreen> createState() => _PatientsScreenState();
}

class _PatientsScreenState extends State<PatientsScreen> {
  final TextEditingController _searchCtrl = TextEditingController();
  bool _showArchived = false;

  @override
  void initState() {
    super.initState();
    _searchCtrl.text = widget.controller.globalSearchQuery;
  }

  @override
  void dispose() {
    _searchCtrl.dispose();
    super.dispose();
  }

  Future<void> _exportCsv() async {
    final csv = widget.controller.buildExportCsv();
    await Share.share(
      csv,
      subject: 'DentFlow_Patients_${ClinicDateUtils.todayIso()}.csv',
    );
  }

  Future<void> _importCsv() async {
    final res = await FilePicker.platform.pickFiles(
      type: FileType.custom,
      allowedExtensions: const ['csv', 'txt'],
      withData: true,
    );
    if (res == null || res.files.isEmpty) return;
    final bytes = res.files.first.bytes;
    if (bytes == null || bytes.isEmpty) return;
    final content = utf8.decode(bytes, allowMalformed: true);
    await widget.controller.importPatientsFromCsv(content);
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final s = c.strings;
    final isAr = s.isAr;
    final isDoctor = c.activeRole == UserRole.doctor;
    final q = _searchCtrl.text.trim().toLowerCase();

    final filtered = c.patients.where((p) {
      if (p.archived != _showArchived) return false;
      if (q.isEmpty) return true;
      return p.fullName.toLowerCase().contains(q) ||
          p.fileNumber.toLowerCase().contains(q) ||
          p.phone.toLowerCase().contains(q);
    }).toList();

    final activeCount = c.patients.where((p) => !p.archived).length;
    final archivedCount = c.patients.where((p) => p.archived).length;

    return Stack(
      children: [
        ListView(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 96),
          children: [
            DentFlowScreenHeader(
              title: s.patientsTitle,
              subtitle: isAr
                  ? '$activeCount ملف نشط • $archivedCount مؤرشف'
                  : '$activeCount active • $archivedCount archived',
              icon: Icons.people_outline,
              iconTint: DentFlowColors.blue,
              iconBackground: DentFlowColors.kpiBlueTint,
              trailing: isDoctor
                  ? PopupMenuButton<String>(
                      tooltip: isAr ? 'استيراد / تصدير' : 'Import / Export',
                      icon: const Icon(
                        Icons.more_vert,
                        color: DentFlowColors.navy,
                      ),
                      onSelected: (val) {
                        if (val == 'export') _exportCsv();
                        if (val == 'import') _importCsv();
                      },
                      itemBuilder: (_) => [
                        PopupMenuItem(
                          value: 'export',
                          child: Row(
                            children: [
                              const Icon(Icons.download_outlined, size: 18),
                              const SizedBox(width: 8),
                              Text(s.exportExcel),
                            ],
                          ),
                        ),
                        PopupMenuItem(
                          value: 'import',
                          child: Row(
                            children: [
                              const Icon(Icons.upload_outlined, size: 18),
                              const SizedBox(width: 8),
                              Text(s.importExcel),
                            ],
                          ),
                        ),
                      ],
                    )
                  : null,
            ),
            const SizedBox(height: 14),
            GlobalPatientSearchBar(
              controller: _searchCtrl,
              hint: s.globalSearchHint,
              onChanged: (v) {
                c.setGlobalSearchQuery(v);
                setState(() {});
              },
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                DentFlowFilterChip(
                  label: '${s.activePatients} ($activeCount)',
                  selected: !_showArchived,
                  onTap: () => setState(() => _showArchived = false),
                ),
                const SizedBox(width: 8),
                DentFlowFilterChip(
                  label: '${s.showArchived} ($archivedCount)',
                  selected: _showArchived,
                  onTap: () => setState(() => _showArchived = true),
                ),
              ],
            ),
            const SizedBox(height: 12),
            if (filtered.isEmpty)
              ClinicEmptyState(
                icon: Icons.people_outline,
                title: isAr ? 'لا توجد ملفات مرضى مطابقة' : 'No matching patients',
                subtitle: isAr
                    ? 'أضف أول مريض لبدء السجلات والمواعيد'
                    : 'Add your first patient to start records and visits',
                actionLabel: _showArchived
                    ? null
                    : (isAr ? 'إضافة مريض' : 'Add Patient'),
                onAction: _showArchived
                    ? null
                    : () => showDialog<void>(
                          context: context,
                          builder: (_) => PatientFormDialog(
                            strings: s,
                            onSubmit: c.savePatient,
                          ),
                        ),
              )
            else
              for (final p in filtered)
                _PatientCard(
                  patient: p,
                  isAr: isAr,
                  onTap: () => c.openPatientDetail(p.id),
                ),
          ],
        ),
        PositionedDirectional(
          end: 16,
          bottom: 16,
          child: FloatingActionButton.extended(
            onPressed: () => showDialog<void>(
              context: context,
              builder: (_) => PatientFormDialog(
                strings: s,
                onSubmit: c.savePatient,
              ),
            ),
            icon: const Icon(Icons.person_add_outlined),
            label: Text(s.quickNewPatient),
          ),
        ),
      ],
    );
  }
}

class _PatientCard extends StatelessWidget {
  final Patient patient;
  final bool isAr;
  final VoidCallback onTap;

  const _PatientCard({
    required this.patient,
    required this.isAr,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final hasBalance = patient.balanceSyp > 0;
    return Card(
      color: DentFlowColors.pureSurface,
      elevation: 0,
      margin: const EdgeInsets.only(bottom: 10),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(18),
        side: const BorderSide(color: DentFlowColors.subtleOutline),
      ),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(18),
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Container(
                    width: 44,
                    height: 44,
                    decoration: BoxDecoration(
                      color: DentFlowColors.kpiBlueTint,
                      borderRadius: BorderRadius.circular(14),
                    ),
                    child: Center(
                      child: Text(
                        patient.fullName.trim().isNotEmpty
                            ? patient.fullName.trim().characters.first
                            : '?',
                        style: const TextStyle(
                          color: DentFlowColors.blue,
                          fontSize: 18,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Expanded(
                              child: Text(
                                patient.fullName,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(
                                  color: DentFlowColors.navy,
                                  fontWeight: FontWeight.bold,
                                  fontSize: 15,
                                ),
                              ),
                            ),
                            if (patient.fileNumber.isNotEmpty)
                              Container(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 7,
                                  vertical: 2,
                                ),
                                decoration: BoxDecoration(
                                  color: DentFlowColors.softWhite,
                                  borderRadius: BorderRadius.circular(8),
                                ),
                                child: Text(
                                  patient.fileNumber,
                                  style: const TextStyle(
                                    color: DentFlowColors.textGray,
                                    fontSize: 10,
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                              ),
                          ],
                        ),
                        const SizedBox(height: 3),
                        Directionality(
                          textDirection: TextDirection.ltr,
                          child: Text(
                            patient.phone,
                            style: const TextStyle(
                              color: DentFlowColors.textGray,
                              fontSize: 12,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Row(
                children: [
                  Expanded(
                    child: CompactMedicalAlertChips(
                      allergies: patient.allergies,
                      medicalNotes: patient.medicalNotes,
                      isAr: isAr,
                    ),
                  ),
                  if (patient.pendingSync) ...[
                    const SizedBox(width: 6),
                    PendingSyncChip(isAr: isAr),
                  ],
                  if (hasBalance) ...[
                    const SizedBox(width: 6),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 8,
                        vertical: 3,
                      ),
                      decoration: BoxDecoration(
                        color: DentFlowColors.amberContainer,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: Text(
                        '${isAr ? 'متبقي' : 'Due'} ${SypFormatter.formatCompact(patient.balanceSyp, isAr: isAr)}',
                        style: const TextStyle(
                          color: DentFlowColors.onAmberContainer,
                          fontSize: 10,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ),
                  ],
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
