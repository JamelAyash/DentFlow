import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/theme/dentflow_theme.dart';

enum MedicalRiskTag {
  penicillinAllergy(
    labelAr: 'حساسية بنسلين',
    labelEn: 'Penicillin Allergy',
    isCritical: true,
    isAllergyField: true,
    icon: Icons.medication_outlined,
    keywords: [
      'بنسلين',
      'بنسيلي',
      'أموكسيسيلين',
      'اموكسيسيلين',
      'أوغمنتين',
      'اوغمنتين',
      'penicillin',
      'amox',
      'augmentin',
      'beta-lactam',
    ],
  ),
  anestheticAllergy(
    labelAr: 'حساسية بنج',
    labelEn: 'Anesthetic Allergy',
    isCritical: true,
    isAllergyField: true,
    icon: Icons.warning_amber_outlined,
    keywords: [
      'بنج',
      'تخدير',
      'مخدر',
      'ليدوكائين',
      'أرتيكائين',
      'anesthe',
      'anaesthe',
      'lidocaine',
      'articaine',
      'novocaine',
      'mepivacaine',
    ],
  ),
  bloodThinners(
    labelAr: 'مميّعات دم',
    labelEn: 'Blood Thinners',
    isCritical: true,
    isAllergyField: false,
    icon: Icons.bloodtype_outlined,
    keywords: [
      'مميع',
      'مميّع',
      'مسيل',
      'وارفارين',
      'أسبرين',
      'اسبرين',
      'بلافيكس',
      'هيبارين',
      'thinner',
      'warfarin',
      'aspirin',
      'anticoag',
      'plavix',
      'clopidogrel',
      'heparin',
    ],
  ),
  hypertension(
    labelAr: 'ضغط دم',
    labelEn: 'Hypertension',
    isCritical: false,
    isAllergyField: false,
    icon: Icons.favorite_border_outlined,
    keywords: [
      'ضغط',
      'ارتفاع الضغط',
      'hypertension',
      'high blood pressure',
      'htn',
    ],
  ),
  diabetes(
    labelAr: 'سكري',
    labelEn: 'Diabetes',
    isCritical: false,
    isAllergyField: false,
    icon: Icons.medical_information_outlined,
    keywords: [
      'سكري',
      'السكري',
      'سكر الدم',
      'أنسولين',
      'انسولين',
      'diabet',
      'insulin',
    ],
  ),
  pregnancy(
    labelAr: 'حمل',
    labelEn: 'Pregnancy',
    isCritical: false,
    isAllergyField: false,
    icon: Icons.pregnant_woman_outlined,
    keywords: ['حامل', 'حمل', 'pregnan', 'gestation'],
  );

  final String labelAr;
  final String labelEn;
  final bool isCritical;
  final bool isAllergyField;
  final IconData icon;
  final List<String> keywords;

  const MedicalRiskTag({
    required this.labelAr,
    required this.labelEn,
    required this.isCritical,
    required this.isAllergyField,
    required this.icon,
    required this.keywords,
  });

  String label(bool isAr) => isAr ? labelAr : labelEn;

  (Color bg, Color fg) colors() {
    switch (this) {
      case MedicalRiskTag.penicillinAllergy:
      case MedicalRiskTag.anestheticAllergy:
      case MedicalRiskTag.bloodThinners:
        return (DentFlowColors.alertRedContainer, DentFlowColors.alertRed);
      case MedicalRiskTag.hypertension:
      case MedicalRiskTag.diabetes:
        return (DentFlowColors.amberContainer, DentFlowColors.amberTertiary);
      case MedicalRiskTag.pregnancy:
        return (DentFlowColors.kpiLavenderTint, DentFlowColors.shamCashIndigo);
    }
  }
}

class MedicalAlertSummary {
  final List<MedicalRiskTag> detectedTags;
  final String allergiesText;
  final String medicalNotesText;

  const MedicalAlertSummary({
    required this.detectedTags,
    required this.allergiesText,
    required this.medicalNotesText,
  });

  bool get hasAllergyText => allergiesText.isNotEmpty;
  bool get hasCritical =>
      hasAllergyText || detectedTags.any((t) => t.isCritical);
  bool get hasAnyAlert => hasAllergyText || detectedTags.isNotEmpty;
  bool get hasPregnancyOnly =>
      !hasAllergyText &&
      detectedTags.length == 1 &&
      detectedTags.first == MedicalRiskTag.pregnancy;
}

MedicalAlertSummary extractMedicalAlerts(
  String allergies,
  String medicalNotes,
) {
  final cleanAllergies = allergies.trim();
  final cleanNotes = medicalNotes.trim();
  final combined = '$cleanAllergies $cleanNotes'.toLowerCase();

  final detected = combined.trim().isEmpty
      ? <MedicalRiskTag>[]
      : MedicalRiskTag.values
          .where((tag) => tag.keywords.any((kw) => combined.contains(kw)))
          .toList();

  return MedicalAlertSummary(
    detectedTags: detected,
    allergiesText: cleanAllergies,
    medicalNotesText: cleanNotes,
  );
}

String _togglePresetText({
  required String current,
  required String label,
  required List<String> keywords,
  required bool currentlySelected,
}) {
  final parts = current
      .split(RegExp(r'[,،]'))
      .map((s) => s.trim())
      .where((s) => s.isNotEmpty)
      .toList();
  if (currentlySelected) {
    parts.removeWhere(
      (part) => keywords.any((kw) => part.toLowerCase().contains(kw)),
    );
  } else if (!parts.any(
    (part) => keywords.any((kw) => part.toLowerCase().contains(kw)),
  )) {
    parts.add(label);
  }
  return parts.join('، ');
}

String _appendUniqueAlertItem(String current, String item) {
  final cleanItem = item.trim();
  final parts = current
      .split(RegExp(r'[,،]'))
      .map((s) => s.trim())
      .where((s) => s.isNotEmpty)
      .toList();
  if (cleanItem.isNotEmpty &&
      !parts.any((p) => p.toLowerCase() == cleanItem.toLowerCase())) {
    parts.add(cleanItem);
  }
  return parts.join('، ');
}

/// Prominent safety banner for PatientDetailScreen.
class MedicalAlertBanner extends StatelessWidget {
  final String allergies;
  final String medicalNotes;
  final bool isAr;
  final VoidCallback? onEditAlerts;

  const MedicalAlertBanner({
    super.key,
    required this.allergies,
    required this.medicalNotes,
    required this.isAr,
    this.onEditAlerts,
  });

  @override
  Widget build(BuildContext context) {
    final summary = extractMedicalAlerts(allergies, medicalNotes);
    if (!summary.hasAnyAlert) return const SizedBox.shrink();

    final (Color bg, Color accent, IconData icon) = summary.hasCritical
        ? (
            DentFlowColors.alertRedContainer.withOpacity(0.88),
            DentFlowColors.alertRed,
            Icons.warning_amber_outlined
          )
        : summary.hasPregnancyOnly
            ? (
                DentFlowColors.kpiLavenderTint,
                DentFlowColors.shamCashIndigo,
                Icons.pregnant_woman_outlined
              )
            : (
                DentFlowColors.kpiPeachTint,
                DentFlowColors.amberTertiary,
                Icons.medical_information_outlined
              );

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(18),
        border: Border.all(color: accent.withOpacity(0.35), width: 1.2),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 34,
                height: 34,
                decoration: BoxDecoration(
                  color: accent.withOpacity(0.16),
                  borderRadius: BorderRadius.circular(10),
                ),
                child: Icon(icon, color: accent, size: 19),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      summary.hasCritical
                          ? (isAr ? 'تنبيه طبي هام' : 'Critical Medical Alert')
                          : (isAr
                              ? 'ملاحظة طبية / حالة مزمنة'
                              : 'Medical Precaution'),
                      style: TextStyle(
                        color: accent,
                        fontWeight: FontWeight.bold,
                        fontSize: 14,
                      ),
                    ),
                    Text(
                      isAr
                          ? 'يُرجى المراجعة قبل التخدير أو وصف الدواء'
                          : 'Review before anesthesia or prescribing',
                      style: TextStyle(
                        color: DentFlowColors.navy.withOpacity(0.75),
                        fontSize: 11,
                      ),
                    ),
                  ],
                ),
              ),
              if (onEditAlerts != null)
                IconButton(
                  onPressed: onEditAlerts,
                  tooltip: isAr
                      ? 'إضافة أو تعديل التنبيهات الطبية'
                      : 'Add or edit medical alerts',
                  icon: Icon(Icons.edit_outlined, color: accent, size: 19),
                ),
            ],
          ),
          if (summary.detectedTags.isNotEmpty) ...[
            const SizedBox(height: 8),
            Wrap(
              spacing: 6,
              runSpacing: 6,
              children: summary.detectedTags.map((tag) {
                final (_, fg) = tag.colors();
                return Container(
                  padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
                  decoration: BoxDecoration(
                    color: Colors.white.withOpacity(0.88),
                    borderRadius: BorderRadius.circular(999),
                    border: Border.all(color: fg.withOpacity(0.35)),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Icon(tag.icon, size: 13, color: fg),
                      const SizedBox(width: 4),
                      Text(
                        tag.label(isAr),
                        style: TextStyle(
                          color: fg,
                          fontSize: 11,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ],
                  ),
                );
              }).toList(),
            ),
          ],
          if (summary.allergiesText.isNotEmpty) ...[
            const SizedBox(height: 8),
            Text(
              '${isAr ? 'الحساسية' : 'Allergies'}: ${summary.allergiesText}',
              style: const TextStyle(
                color: DentFlowColors.navy,
                fontSize: 12,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
          if (summary.medicalNotesText.isNotEmpty) ...[
            const SizedBox(height: 4),
            Text(
              '${isAr ? 'ملاحظات طبية' : 'Medical Notes'}: ${summary.medicalNotesText}',
              style: TextStyle(
                color: DentFlowColors.navy.withOpacity(0.85),
                fontSize: 12,
              ),
            ),
          ],
        ],
      ),
    );
  }
}

/// Compact scrollable alert pills for patient list rows and appointment cards.
class CompactMedicalAlertChips extends StatelessWidget {
  final String allergies;
  final String medicalNotes;
  final bool isAr;
  final int maxVisible;

  const CompactMedicalAlertChips({
    super.key,
    required this.allergies,
    required this.medicalNotes,
    required this.isAr,
    this.maxVisible = 3,
  });

  @override
  Widget build(BuildContext context) {
    final summary = extractMedicalAlerts(allergies, medicalNotes);
    if (!summary.hasAnyAlert) return const SizedBox.shrink();

    final chips = <Widget>[];
    if (summary.detectedTags.isEmpty && summary.hasAllergyText) {
      chips.add(
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 2),
          decoration: BoxDecoration(
            color: DentFlowColors.alertRedContainer,
            borderRadius: BorderRadius.circular(999),
            border: Border.all(
              color: DentFlowColors.alertRed.withOpacity(0.3),
              width: 0.8,
            ),
          ),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(
                Icons.warning_amber_outlined,
                size: 11,
                color: DentFlowColors.alertRed,
              ),
              const SizedBox(width: 3),
              Text(
                '${isAr ? 'حساسية' : 'Allergy'}: ${summary.allergiesText}',
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: const TextStyle(
                  color: DentFlowColors.alertRed,
                  fontSize: 10,
                  fontWeight: FontWeight.bold,
                ),
              ),
            ],
          ),
        ),
      );
    } else {
      for (final tag in summary.detectedTags.take(maxVisible)) {
        final (bg, fg) = tag.colors();
        chips.add(
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 2),
            decoration: BoxDecoration(
              color: bg,
              borderRadius: BorderRadius.circular(999),
              border: Border.all(color: fg.withOpacity(0.3), width: 0.8),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Icon(tag.icon, size: 11, color: fg),
                const SizedBox(width: 3),
                Text(
                  tag.label(isAr),
                  style: TextStyle(
                    color: fg,
                    fontSize: 10,
                    fontWeight: FontWeight.bold,
                  ),
                ),
              ],
            ),
          ),
        );
      }
      final extra = summary.detectedTags.length - maxVisible;
      if (extra > 0) {
        chips.add(
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
            decoration: BoxDecoration(
              color: DentFlowColors.alertRedContainer,
              borderRadius: BorderRadius.circular(999),
            ),
            child: Text(
              '+$extra',
              style: const TextStyle(
                color: DentFlowColors.alertRed,
                fontSize: 10,
                fontWeight: FontWeight.bold,
              ),
            ),
          ),
        );
      }
    }

    return SingleChildScrollView(
      scrollDirection: Axis.horizontal,
      child: Row(
        children: [
          for (var i = 0; i < chips.length; i++) ...[
            if (i > 0) const SizedBox(width: 5),
            chips[i],
          ],
        ],
      ),
    );
  }
}

/// Quick-toggle medical risk presets inside patient/alerts dialogs.
class PatientMedicalPresetSelector extends StatelessWidget {
  final String allergies;
  final String medicalNotes;
  final bool isAr;
  final ValueChanged<String> onAllergiesChange;
  final ValueChanged<String> onMedicalNotesChange;

  const PatientMedicalPresetSelector({
    super.key,
    required this.allergies,
    required this.medicalNotes,
    required this.isAr,
    required this.onAllergiesChange,
    required this.onMedicalNotesChange,
  });

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          isAr
              ? 'تنبيهات طبية سريعة (اضغط للإضافة/الإزالة)'
              : 'Quick Medical Alerts (tap to toggle)',
          style: const TextStyle(
            color: DentFlowColors.navy,
            fontSize: 12,
            fontWeight: FontWeight.bold,
          ),
        ),
        const SizedBox(height: 6),
        Wrap(
          spacing: 6,
          runSpacing: 4,
          children: MedicalRiskTag.values.map((tag) {
            final target = tag.isAllergyField ? allergies : medicalNotes;
            final selected =
                tag.keywords.any((kw) => target.toLowerCase().contains(kw));
            final (bg, fg) = tag.colors();
            return FilterChip(
              selected: selected,
              showCheckmark: false,
              avatar: Icon(tag.icon, size: 15, color: fg),
              label: Text(
                tag.label(isAr),
                style: TextStyle(
                  color: selected ? fg : DentFlowColors.navy,
                  fontSize: 11,
                  fontWeight: selected ? FontWeight.bold : FontWeight.w500,
                ),
              ),
              backgroundColor: Colors.white,
              selectedColor: bg,
              side: BorderSide(
                color: selected ? fg.withOpacity(0.55) : fg.withOpacity(0.25),
              ),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(10),
              ),
              onSelected: (_) {
                final updated = _togglePresetText(
                  current: target,
                  label: tag.label(isAr),
                  keywords: tag.keywords,
                  currentlySelected: selected,
                );
                if (tag.isAllergyField) {
                  onAllergiesChange(updated);
                } else {
                  onMedicalNotesChange(updated);
                }
              },
            );
          }).toList(),
        ),
      ],
    );
  }
}

/// Doctor-only quick dialog to add/update allergies & chronic medical alerts.
class MedicalAlertsDialog extends StatefulWidget {
  final String patientName;
  final String initialAllergies;
  final String initialMedicalNotes;
  final bool isAr;
  final void Function(String allergies, String medicalNotes) onSave;

  const MedicalAlertsDialog({
    super.key,
    required this.patientName,
    required this.initialAllergies,
    required this.initialMedicalNotes,
    required this.isAr,
    required this.onSave,
  });

  @override
  State<MedicalAlertsDialog> createState() => _MedicalAlertsDialogState();
}

class _MedicalAlertsDialogState extends State<MedicalAlertsDialog> {
  late final TextEditingController _allergiesCtrl;
  late final TextEditingController _notesCtrl;
  final TextEditingController _customAllergyCtrl = TextEditingController();
  final TextEditingController _customNoteCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _allergiesCtrl = TextEditingController(text: widget.initialAllergies);
    _notesCtrl = TextEditingController(text: widget.initialMedicalNotes);
  }

  @override
  void dispose() {
    _allergiesCtrl.dispose();
    _notesCtrl.dispose();
    _customAllergyCtrl.dispose();
    _customNoteCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final isAr = widget.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            isAr ? 'التنبيهات الطبية' : 'Medical Alerts',
            style: const TextStyle(
              color: DentFlowColors.navy,
              fontWeight: FontWeight.bold,
              fontSize: 18,
            ),
          ),
          Text(
            widget.patientName,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: const TextStyle(color: DentFlowColors.textGray, fontSize: 12),
          ),
        ],
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            PatientMedicalPresetSelector(
              allergies: _allergiesCtrl.text,
              medicalNotes: _notesCtrl.text,
              isAr: isAr,
              onAllergiesChange: (v) => setState(() => _allergiesCtrl.text = v),
              onMedicalNotesChange: (v) => setState(() => _notesCtrl.text = v),
            ),
            const SizedBox(height: 12),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _customAllergyCtrl,
                    decoration: dentFlowInputDecoration(
                      labelText:
                          isAr ? 'إضافة حساسية مخصّصة' : 'Add custom allergy',
                      isDense: true,
                    ),
                  ),
                ),
                const SizedBox(width: 6),
                InkWell(
                  onTap: () {
                    final v = _customAllergyCtrl.text.trim();
                    if (v.isEmpty) return;
                    setState(() {
                      _allergiesCtrl.text =
                          _appendUniqueAlertItem(_allergiesCtrl.text, v);
                      _customAllergyCtrl.clear();
                    });
                  },
                  borderRadius: BorderRadius.circular(11),
                  child: Container(
                    width: 44,
                    height: 44,
                    decoration: BoxDecoration(
                      color: DentFlowColors.alertRedContainer,
                      borderRadius: BorderRadius.circular(11),
                    ),
                    child: const Icon(
                      Icons.add,
                      color: DentFlowColors.alertRed,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _customNoteCtrl,
                    decoration: dentFlowInputDecoration(
                      labelText: isAr
                          ? 'إضافة حالة مزمنة / ملاحظة'
                          : 'Add condition / note',
                      isDense: true,
                    ),
                  ),
                ),
                const SizedBox(width: 6),
                InkWell(
                  onTap: () {
                    final v = _customNoteCtrl.text.trim();
                    if (v.isEmpty) return;
                    setState(() {
                      _notesCtrl.text =
                          _appendUniqueAlertItem(_notesCtrl.text, v);
                      _customNoteCtrl.clear();
                    });
                  },
                  borderRadius: BorderRadius.circular(11),
                  child: Container(
                    width: 44,
                    height: 44,
                    decoration: BoxDecoration(
                      color: DentFlowColors.kpiPeachTint,
                      borderRadius: BorderRadius.circular(11),
                    ),
                    child: const Icon(
                      Icons.add,
                      color: DentFlowColors.amberTertiary,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _allergiesCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText:
                    isAr ? 'قائمة الحساسية المسجّلة' : 'Recorded Allergies',
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _notesCtrl,
              maxLines: 3,
              decoration: dentFlowInputDecoration(
                labelText:
                    isAr ? 'قائمة الملاحظات الطبية' : 'Recorded Medical Notes',
              ),
            ),
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: Text(
            isAr ? 'إلغاء' : 'Cancel',
            style: const TextStyle(color: DentFlowColors.navy),
          ),
        ),
        FilledButton(
          onPressed: () {
            final finalAllergies = _appendUniqueAlertItem(
              _allergiesCtrl.text,
              _customAllergyCtrl.text,
            );
            final finalNotes = _appendUniqueAlertItem(
              _notesCtrl.text,
              _customNoteCtrl.text,
            );
            widget.onSave(finalAllergies, finalNotes);
            Navigator.of(context).pop();
          },
          style: FilledButton.styleFrom(
            backgroundColor: DentFlowColors.blue,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(12),
            ),
          ),
          child: Text(isAr ? 'حفظ التنبيهات' : 'Save Alerts'),
        ),
      ],
    );
  }
}
