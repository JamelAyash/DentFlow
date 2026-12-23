import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import 'tooth_vector_canvas.dart';

const List<String> _upperRightFdi = ['18', '17', '16', '15', '14', '13', '12', '11'];
const List<String> _upperLeftFdi = ['21', '22', '23', '24', '25', '26', '27', '28'];
const List<String> _lowerRightFdi = ['48', '47', '46', '45', '44', '43', '42', '41'];
const List<String> _lowerLeftFdi = ['31', '32', '33', '34', '35', '36', '37', '38'];
final Set<String> _allFdiTeeth = {
  ..._upperRightFdi,
  ..._upperLeftFdi,
  ..._lowerRightFdi,
  ..._lowerLeftFdi,
};
final RegExp _fdiRegex = RegExp(r'\b([1-4][1-8])\b');

String _normalizeDigits(String input) {
  final sb = StringBuffer();
  for (final r in input.runes) {
    if (r >= 0x0660 && r <= 0x0669) {
      sb.writeCharCode(0x30 + (r - 0x0660));
    } else if (r >= 0x06F0 && r <= 0x06F9) {
      sb.writeCharCode(0x30 + (r - 0x06F0));
    } else {
      sb.writeCharCode(r);
    }
  }
  return sb.toString();
}

Set<String> _extractToothNumbers(String raw) {
  if (raw.trim().isEmpty) return {};
  return _fdiRegex
      .allMatches(_normalizeDigits(raw))
      .map((m) => m.group(1) ?? '')
      .where(_allFdiTeeth.contains)
      .toSet();
}

String _toothName(String tooth, bool isAr) {
  if (tooth.length != 2) return isAr ? 'سن #$tooth' : 'Tooth #$tooth';
  final quad = isAr
      ? switch (tooth[0]) {
          '1' => 'علوي أيمن',
          '2' => 'علوي أيسر',
          '3' => 'سفلي أيسر',
          '4' => 'سفلي أيمن',
          _ => '',
        }
      : switch (tooth[0]) {
          '1' => 'Upper Right',
          '2' => 'Upper Left',
          '3' => 'Lower Left',
          '4' => 'Lower Right',
          _ => '',
        };
  final pos = isAr
      ? switch (tooth[1]) {
          '1' => 'قاطع مركزي',
          '2' => 'قاطع جانبي',
          '3' => 'ناب',
          '4' => 'ضاحك أول',
          '5' => 'ضاحك ثاني',
          '6' => 'رحى أولى',
          '7' => 'رحى ثانية',
          '8' => 'ضرس عقل',
          _ => 'سن',
        }
      : switch (tooth[1]) {
          '1' => 'Central Incisor',
          '2' => 'Lateral Incisor',
          '3' => 'Canine',
          '4' => 'First Premolar',
          '5' => 'Second Premolar',
          '6' => 'First Molar',
          '7' => 'Second Molar',
          '8' => 'Third Molar',
          _ => 'Tooth',
        };
  return isAr ? '$pos $quad' : '$quad $pos';
}

class _ToothSummary {
  final String toothNumber;
  final List<DiagnosisRecord> diagnoses;
  final List<(TreatmentPlan, TreatmentPlanItem)> planItems;
  final List<Treatment> treatments;

  _ToothSummary({
    required this.toothNumber,
    required this.diagnoses,
    required this.planItems,
    required this.treatments,
  });

  bool get hasDiagnosis => diagnoses.isNotEmpty;
  bool get hasPlanned =>
      planItems.any((e) => e.$2.status != PlanItemStatus.cancelled.key);
  bool get hasExecuted => treatments.isNotEmpty;

  ToothVisualStatus get status {
    if (hasExecuted) return ToothVisualStatus.executed;
    if (hasPlanned) return ToothVisualStatus.planned;
    if (hasDiagnosis) return ToothVisualStatus.diagnosed;
    return ToothVisualStatus.healthy;
  }

  Set<ToothConditionMark> get conditions {
    final texts = <String>[
      for (final d in diagnoses) ...[d.findings, d.notes],
      for (final p in planItems)
        if (p.$2.status != PlanItemStatus.cancelled.key) p.$2.procedureName,
      for (final t in treatments) ...[t.procedure, t.diagnosis, t.notes],
    ];
    return detectToothConditions(texts);
  }
}

class DentalChartSection extends StatefulWidget {
  final List<DiagnosisRecord> diagnoses;
  final List<TreatmentPlan> treatmentPlans;
  final List<Treatment> treatments;
  final UserRole activeRole;
  final bool isAr;
  final ValueChanged<String> onAddDiagnosis;
  final ValueChanged<String> onCreatePlan;
  final ValueChanged<String> onAddTreatment;

  const DentalChartSection({
    super.key,
    required this.diagnoses,
    required this.treatmentPlans,
    required this.treatments,
    required this.activeRole,
    required this.isAr,
    required this.onAddDiagnosis,
    required this.onCreatePlan,
    required this.onAddTreatment,
  });

  @override
  State<DentalChartSection> createState() => _DentalChartSectionState();
}

class _DentalChartSectionState extends State<DentalChartSection> {
  String? _selectedTooth;
  bool _isZoomMode = false;

  @override
  Widget build(BuildContext context) {
    final isAr = widget.isAr;
    final diagMap = <String, List<DiagnosisRecord>>{};
    for (final d in widget.diagnoses) {
      for (final t in _extractToothNumbers(d.toothNumber)) {
        diagMap.putIfAbsent(t, () => []).add(d);
      }
    }
    final planMap = <String, List<(TreatmentPlan, TreatmentPlanItem)>>{};
    for (final plan in widget.treatmentPlans) {
      for (final item in plan.items) {
        for (final t in _extractToothNumbers(item.toothNumber)) {
          planMap.putIfAbsent(t, () => []).add((plan, item));
        }
      }
    }
    final treatMap = <String, List<Treatment>>{};
    for (final tr in widget.treatments) {
      for (final t in _extractToothNumbers(tr.toothNumber)) {
        treatMap.putIfAbsent(t, () => []).add(tr);
      }
    }

    final summaries = {
      for (final num in _allFdiTeeth)
        num: _ToothSummary(
          toothNumber: num,
          diagnoses: diagMap[num] ?? const [],
          planItems: planMap[num] ?? const [],
          treatments: treatMap[num] ?? const [],
        ),
    };

    final healthyCount =
        summaries.values.where((s) => s.status == ToothVisualStatus.healthy).length;
    final diagnosedCount = summaries.values.where((s) => s.hasDiagnosis).length;
    final plannedCount = summaries.values.where((s) => s.hasPlanned).length;
    final executedCount = summaries.values.where((s) => s.hasExecuted).length;
    final hasActivePlan = widget.treatmentPlans.any((p) => p.status == 'active');

    return Column(
      children: [
        Container(
          width: double.infinity,
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
            color: DentFlowColors.pureSurface,
            borderRadius: BorderRadius.circular(22),
            border: Border.all(color: DentFlowColors.subtleOutline),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          isAr
                              ? 'مخطط الأسنان التفاعلي'
                              : 'Interactive Dental Chart',
                          style: const TextStyle(
                            color: DentFlowColors.navy,
                            fontWeight: FontWeight.bold,
                            fontSize: 16,
                          ),
                        ),
                        Text(
                          isAr
                              ? 'FDI (11–48) • اضغط على أي سن للتفاصيل'
                              : 'FDI (11–48) • Tap any tooth to inspect',
                          style: const TextStyle(
                            color: DentFlowColors.textGray,
                            fontSize: 11,
                          ),
                        ),
                      ],
                    ),
                  ),
                  InkWell(
                    onTap: () => setState(() => _isZoomMode = !_isZoomMode),
                    borderRadius: BorderRadius.circular(12),
                    child: Container(
                      constraints: const BoxConstraints(minHeight: 44),
                      padding: const EdgeInsets.symmetric(
                        horizontal: 10,
                        vertical: 8,
                      ),
                      decoration: BoxDecoration(
                        color: _isZoomMode
                            ? DentFlowColors.blue
                            : DentFlowColors.kpiBlueTint,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Icon(
                            _isZoomMode
                                ? Icons.zoom_out_map_outlined
                                : Icons.zoom_in_outlined,
                            size: 16,
                            color:
                                _isZoomMode ? Colors.white : DentFlowColors.blue,
                          ),
                          const SizedBox(width: 4),
                          Text(
                            _isZoomMode
                                ? (isAr ? 'عرض كامل' : 'Fit All')
                                : (isAr ? 'تكبير' : 'Zoom'),
                            style: TextStyle(
                              color: _isZoomMode
                                  ? Colors.white
                                  : DentFlowColors.blue,
                              fontSize: 11,
                              fontWeight: FontWeight.bold,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              SingleChildScrollView(
                scrollDirection: Axis.horizontal,
                child: Row(
                  children: [
                    _LegendPill(Colors.white, DentFlowColors.toothEnamelOutline,
                        isAr ? 'سليم ($healthyCount)' : 'Healthy ($healthyCount)'),
                    const SizedBox(width: 6),
                    _LegendPill(DentFlowColors.amberContainer, DentFlowColors.amberTertiary,
                        isAr ? 'تشخيص ($diagnosedCount)' : 'Diagnosed ($diagnosedCount)'),
                    const SizedBox(width: 6),
                    _LegendPill(DentFlowColors.lightBlue, DentFlowColors.blue,
                        isAr ? 'مخطط ($plannedCount)' : 'Planned ($plannedCount)'),
                    const SizedBox(width: 6),
                    _LegendPill(DentFlowColors.cashEmeraldContainer, DentFlowColors.cashEmerald,
                        isAr ? 'منفّذ ($executedCount)' : 'Treated ($executedCount)'),
                  ],
                ),
              ),
              const SizedBox(height: 6),
              SingleChildScrollView(
                scrollDirection: Axis.horizontal,
                child: Row(
                  children: [
                    _KeyMark('X', DentFlowColors.alertRed, isAr ? 'مفقود/قلع' : 'Missing'),
                    const SizedBox(width: 10),
                    _KeyMark('│', DentFlowColors.toothEndoBlue, isAr ? 'عصب' : 'Endo'),
                    const SizedBox(width: 10),
                    _KeyMark('∩', DentFlowColors.toothCrownGold, isAr ? 'تاج/زرعة' : 'Crown/Implant'),
                    const SizedBox(width: 10),
                    _KeyMark('●', DentFlowColors.amberTertiary, isAr ? 'تسوس/حشوة' : 'Caries/Fill'),
                  ],
                ),
              ),
              const SizedBox(height: 10),
              Directionality(
                textDirection: TextDirection.ltr,
                child: LayoutBuilder(
                  builder: (context, constraints) {
                    final midlineGap = _isZoomMode ? 12.0 : 6.0;
                    final toothW = _isZoomMode
                        ? 40.0
                        : ((constraints.maxWidth - midlineGap - 10) / 16)
                            .clamp(15.0, 38.0);
                    final toothH = (toothW * 1.62).clamp(28.0, 56.0);
                    final rowW = toothW * 16 + midlineGap;

                    final content = Column(
                      children: [
                        SizedBox(
                          width: rowW,
                          child: Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(isAr ? 'يمين R' : 'Right R', style: const TextStyle(fontSize: 10, color: DentFlowColors.textGray)),
                              Text(isAr ? 'الفك العلوي • Upper' : 'Upper Arch', style: const TextStyle(fontSize: 10, color: DentFlowColors.navy, fontWeight: FontWeight.bold)),
                              Text(isAr ? 'يسار L' : 'Left L', style: const TextStyle(fontSize: 10, color: DentFlowColors.textGray)),
                            ],
                          ),
                        ),
                        const SizedBox(height: 6),
                        _buildArchRow(
                          right: _upperRightFdi,
                          left: _upperLeftFdi,
                          isUpper: true,
                          toothW: toothW,
                          toothH: toothH,
                          midlineGap: midlineGap,
                          summaries: summaries,
                        ),
                        const SizedBox(height: 8),
                        SizedBox(
                          width: rowW,
                          child: Row(
                            children: [
                              const Expanded(child: Divider(color: DentFlowColors.subtleOutline)),
                              Container(
                                width: 6,
                                height: 6,
                                margin: const EdgeInsets.symmetric(horizontal: 6),
                                decoration: BoxDecoration(
                                  color: DentFlowColors.aqua.withOpacity(0.75),
                                  shape: BoxShape.circle,
                                ),
                              ),
                              const Expanded(child: Divider(color: DentFlowColors.subtleOutline)),
                            ],
                          ),
                        ),
                        const SizedBox(height: 8),
                        _buildArchRow(
                          right: _lowerRightFdi,
                          left: _lowerLeftFdi,
                          isUpper: false,
                          toothW: toothW,
                          toothH: toothH,
                          midlineGap: midlineGap,
                          summaries: summaries,
                        ),
                        const SizedBox(height: 6),
                        SizedBox(
                          width: rowW,
                          child: Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(isAr ? 'يمين R' : 'Right R', style: const TextStyle(fontSize: 10, color: DentFlowColors.textGray)),
                              Text(isAr ? 'الفك السفلي • Lower' : 'Lower Arch', style: const TextStyle(fontSize: 10, color: DentFlowColors.navy, fontWeight: FontWeight.bold)),
                              Text(isAr ? 'يسار L' : 'Left L', style: const TextStyle(fontSize: 10, color: DentFlowColors.textGray)),
                            ],
                          ),
                        ),
                      ],
                    );

                    return Container(
                      width: double.infinity,
                      padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 4),
                      decoration: BoxDecoration(
                        color: DentFlowColors.softWhite,
                        borderRadius: BorderRadius.circular(18),
                        border: Border.all(color: DentFlowColors.subtleOutline),
                      ),
                      child: _isZoomMode
                          ? SingleChildScrollView(
                              scrollDirection: Axis.horizontal,
                              child: Padding(
                                padding: const EdgeInsets.symmetric(horizontal: 8),
                                child: content,
                              ),
                            )
                          : Center(child: content),
                    );
                  },
                ),
              ),
            ],
          ),
        ),
        if (_selectedTooth != null) ...[
          const SizedBox(height: 12),
          _buildDetailCard(
            summaries[_selectedTooth!]!,
            hasActivePlan,
            isAr,
          ),
        ],
      ],
    );
  }

  Widget _buildArchRow({
    required List<String> right,
    required List<String> left,
    required bool isUpper,
    required double toothW,
    required double toothH,
    required double midlineGap,
    required Map<String, _ToothSummary> summaries,
  }) {
    final isCompact = !_isZoomMode && toothW < 26;
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        for (final num in right)
          _buildToothSlot(summaries[num]!, isUpper, toothW, toothH, isCompact),
        SizedBox(
          width: midlineGap,
          height: toothH * 0.72,
          child: Center(
            child: Container(
              width: 1.5,
              color: DentFlowColors.blue.withOpacity(0.35),
            ),
          ),
        ),
        for (final num in left)
          _buildToothSlot(summaries[num]!, isUpper, toothW, toothH, isCompact),
      ],
    );
  }

  Widget _buildToothSlot(
    _ToothSummary summary,
    bool isUpper,
    double toothW,
    double toothH,
    bool isCompact,
  ) {
    final selected = _selectedTooth == summary.toothNumber;
    final labelColor = switch (summary.status) {
      ToothVisualStatus.executed => DentFlowColors.cashEmerald,
      ToothVisualStatus.planned => DentFlowColors.blue,
      ToothVisualStatus.diagnosed => DentFlowColors.onAmberContainer,
      ToothVisualStatus.healthy => DentFlowColors.navy.withOpacity(0.75),
    };

    final labelWidget = Text(
      summary.toothNumber,
      softWrap: false,
      maxLines: 1,
      style: TextStyle(
        fontSize: isCompact ? 7.5 : 10,
        height: 1.1,
        color: labelColor,
        fontWeight: (selected || summary.status != ToothVisualStatus.healthy)
            ? FontWeight.bold
            : FontWeight.w500,
      ),
    );

    return GestureDetector(
      onTap: () => setState(() => _selectedTooth = summary.toothNumber),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 160),
        width: toothW,
        padding: const EdgeInsets.symmetric(vertical: 3),
        decoration: BoxDecoration(
          color: selected ? DentFlowColors.kpiBlueTint : Colors.transparent,
          borderRadius: BorderRadius.circular(8),
          border: selected
              ? Border.all(color: DentFlowColors.blue, width: 1.4)
              : null,
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (!isUpper) ...[labelWidget, const SizedBox(height: 2)],
            AnatomicalToothWidget(
              toothNumber: summary.toothNumber,
              isUpper: isUpper,
              status: summary.status,
              conditions: summary.conditions,
              selected: selected,
              width: (toothW - 2).clamp(13.0, 38.0),
              height: toothH,
            ),
            if (isUpper) ...[const SizedBox(height: 2), labelWidget],
          ],
        ),
      ),
    );
  }

  Widget _buildDetailCard(_ToothSummary s, bool hasActivePlan, bool isAr) {
    final isUpper = s.toothNumber.startsWith('1') || s.toothNumber.startsWith('2');
    final accent = switch (s.status) {
      ToothVisualStatus.executed => DentFlowColors.cashEmerald,
      ToothVisualStatus.planned => DentFlowColors.blue,
      ToothVisualStatus.diagnosed => DentFlowColors.amberTertiary,
      ToothVisualStatus.healthy => DentFlowColors.navy,
    };
    final statusText = switch (s.status) {
      ToothVisualStatus.healthy => isAr ? 'سليم' : 'Healthy',
      ToothVisualStatus.diagnosed => isAr ? 'تشخيص' : 'Diagnosed',
      ToothVisualStatus.planned => isAr ? 'ضمن الخطة' : 'Planned',
      ToothVisualStatus.executed => isAr ? 'علاج منفّذ' : 'Treated',
    };

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: DentFlowColors.pureSurface,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: accent.withOpacity(0.35), width: 1.2),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 50,
                height: 58,
                decoration: BoxDecoration(
                  color: DentFlowColors.softWhite,
                  borderRadius: BorderRadius.circular(14),
                  border: Border.all(color: DentFlowColors.subtleOutline),
                ),
                alignment: Alignment.center,
                child: AnatomicalToothWidget(
                  toothNumber: s.toothNumber,
                  isUpper: isUpper,
                  status: s.status,
                  conditions: s.conditions,
                  selected: false,
                  width: 34,
                  height: 44,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      '#${s.toothNumber} • ${_toothName(s.toothNumber, isAr)}',
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(
                        color: DentFlowColors.navy,
                        fontWeight: FontWeight.bold,
                        fontSize: 14,
                      ),
                    ),
                    Text(
                      statusText,
                      style: TextStyle(
                        color: accent,
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ],
                ),
              ),
              IconButton(
                onPressed: () => setState(() => _selectedTooth = null),
                icon: const Icon(Icons.close, size: 20),
              ),
            ],
          ),
          if (widget.activeRole == UserRole.doctor) ...[
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(
                  child: OutlinedButton.icon(
                    onPressed: () => widget.onAddDiagnosis(s.toothNumber),
                    style: OutlinedButton.styleFrom(
                      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
                    ),
                    icon: const Icon(Icons.medical_services_outlined, size: 15),
                    label: Text(
                      isAr ? 'تشخيص' : 'Diagnose',
                      maxLines: 1,
                      style: const TextStyle(fontSize: 12),
                    ),
                  ),
                ),
                if (!hasActivePlan) ...[
                  const SizedBox(width: 6),
                  Expanded(
                    child: OutlinedButton.icon(
                      onPressed: () => widget.onCreatePlan(s.toothNumber),
                      style: OutlinedButton.styleFrom(
                        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
                      ),
                      icon: const Icon(Icons.playlist_add_check_outlined, size: 15),
                      label: Text(
                        isAr ? 'خطة' : 'Plan',
                        maxLines: 1,
                        style: const TextStyle(fontSize: 12),
                      ),
                    ),
                  ),
                ],
                const SizedBox(width: 6),
                Expanded(
                  child: FilledButton.icon(
                    onPressed: () => widget.onAddTreatment(s.toothNumber),
                    style: FilledButton.styleFrom(
                      backgroundColor: DentFlowColors.blue,
                      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
                    ),
                    icon: const Icon(Icons.add, size: 15),
                    label: Text(
                      isAr ? 'منفّذ' : 'Treat',
                      maxLines: 1,
                      style: const TextStyle(fontSize: 12),
                    ),
                  ),
                ),
              ],
            ),
          ],
          if (s.diagnoses.isNotEmpty ||
              s.planItems.isNotEmpty ||
              s.treatments.isNotEmpty) ...[
            const SizedBox(height: 10),
            const Divider(),
            const SizedBox(height: 6),
            for (final d in s.diagnoses)
              _MiniToothRecord(
                dotColor: DentFlowColors.amberTertiary,
                title: d.findings,
                subtitle: d.recordedDate,
              ),
            for (final p in s.planItems)
              _MiniToothRecord(
                dotColor: DentFlowColors.blue,
                title: p.$2.procedureName,
                subtitle:
                    '${p.$1.title} • ${SypFormatter.formatCompact(p.$2.estimatedCostSyp, isAr: isAr)}',
              ),
            for (final t in s.treatments)
              _MiniToothRecord(
                dotColor: DentFlowColors.cashEmerald,
                title: t.procedure,
                subtitle:
                    '${t.diagnosis} • ${SypFormatter.formatCompact(t.costSyp, isAr: isAr)}',
              ),
          ],
        ],
      ),
    );
  }
}

class _LegendPill extends StatelessWidget {
  final Color fill;
  final Color border;
  final String label;

  const _LegendPill(this.fill, this.border, this.label);

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: DentFlowColors.subtleOutline),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 9,
            height: 9,
            decoration: BoxDecoration(
              color: fill,
              shape: BoxShape.circle,
              border: Border.all(color: border, width: 1.2),
            ),
          ),
          const SizedBox(width: 5),
          Text(
            label,
            style: const TextStyle(
              color: DentFlowColors.navy,
              fontSize: 11,
              fontWeight: FontWeight.w500,
            ),
          ),
        ],
      ),
    );
  }
}

class _KeyMark extends StatelessWidget {
  final String symbol;
  final Color color;
  final String label;

  const _KeyMark(this.symbol, this.color, this.label);

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          symbol,
          style: TextStyle(color: color, fontWeight: FontWeight.bold, fontSize: 11),
        ),
        const SizedBox(width: 3),
        Text(
          label,
          style: const TextStyle(color: DentFlowColors.textGray, fontSize: 10),
        ),
      ],
    );
  }
}

class _MiniToothRecord extends StatelessWidget {
  final Color dotColor;
  final String title;
  final String subtitle;

  const _MiniToothRecord({
    required this.dotColor,
    required this.title,
    required this.subtitle,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.only(bottom: 6),
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
      decoration: BoxDecoration(
        color: DentFlowColors.softWhite,
        borderRadius: BorderRadius.circular(10),
      ),
      child: Row(
        children: [
          Container(
            width: 8,
            height: 8,
            decoration: BoxDecoration(color: dotColor, shape: BoxShape.circle),
          ),
          const SizedBox(width: 8),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: const TextStyle(
                    color: DentFlowColors.navy,
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                if (subtitle.isNotEmpty)
                  Text(
                    subtitle,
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
