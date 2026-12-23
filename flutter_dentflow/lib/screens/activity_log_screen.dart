import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';
import '../models/clinic_enums.dart';
import '../state/clinic_controller.dart';
import '../widgets/clinic_components.dart';
import '../widgets/dentflow_brand.dart';

class ActivityLogScreen extends StatefulWidget {
  final ClinicController controller;

  const ActivityLogScreen({super.key, required this.controller});

  @override
  State<ActivityLogScreen> createState() => _ActivityLogScreenState();
}

class _ActivityLogScreenState extends State<ActivityLogScreen> {
  ActivitySection? _sectionFilter;

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    final isAr = c.isAr;

    final filtered = c.activityLogs.where((log) {
      if (_sectionFilter == null) return true;
      return log.section == _sectionFilter!.key;
    }).toList();

    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) c.closeActivityLogScreen();
      },
      child: Scaffold(
        backgroundColor: DentFlowColors.softWhite,
        body: SafeArea(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 28),
            children: [
              DentFlowScreenHeader(
                title: isAr ? 'سجل نشاط العيادة' : 'Clinic Activity Log',
                subtitle: isAr
                    ? 'متاح للطبيبة فقط • جميع العمليات المهمة'
                    : 'Doctor only • Important clinic events',
                icon: Icons.history_outlined,
                iconTint: DentFlowColors.navy,
                iconBackground: DentFlowColors.kpiBlueTint,
                leading: IconButton(
                  onPressed: c.closeActivityLogScreen,
                  icon: const Icon(
                    Icons.arrow_back_outlined,
                    color: DentFlowColors.navy,
                  ),
                ),
              ),
              const SizedBox(height: 12),
              SingleChildScrollView(
                scrollDirection: Axis.horizontal,
                child: Row(
                  children: [
                    DentFlowFilterChip(
                      label: c.strings.allLabel,
                      selected: _sectionFilter == null,
                      onTap: () => setState(() => _sectionFilter = null),
                    ),
                    for (final sec in ActivitySection.values) ...[
                      const SizedBox(width: 6),
                      DentFlowFilterChip(
                        label: sec.label(isAr),
                        selected: _sectionFilter == sec,
                        onTap: () => setState(() => _sectionFilter = sec),
                      ),
                    ],
                  ],
                ),
              ),
              const SizedBox(height: 12),
              if (filtered.isEmpty)
                ClinicEmptyState(
                  icon: Icons.history_toggle_off_outlined,
                  title: isAr ? 'لا توجد سجلات نشاط' : 'No activity logs yet',
                  subtitle: isAr
                      ? 'ستظهر هنا كل التغييرات على المواعيد والمالية والمخزون'
                      : 'Changes to visits, payments, and stock appear here',
                )
              else
                for (final log in filtered)
                  Card(
                    color: DentFlowColors.pureSurface,
                    elevation: 0,
                    margin: const EdgeInsets.only(bottom: 8),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(16),
                      side: const BorderSide(color: DentFlowColors.subtleOutline),
                    ),
                    child: ListTile(
                      leading: Container(
                        width: 40,
                        height: 40,
                        decoration: BoxDecoration(
                          color: DentFlowColors.kpiBlueTint,
                          borderRadius: BorderRadius.circular(12),
                        ),
                        child: const Icon(
                          Icons.event_note_outlined,
                          color: DentFlowColors.blue,
                          size: 20,
                        ),
                      ),
                      title: Text(
                        '${log.action} • ${ActivitySection.fromKey(log.section).label(isAr)}',
                        style: const TextStyle(
                          color: DentFlowColors.navy,
                          fontWeight: FontWeight.bold,
                          fontSize: 13,
                        ),
                      ),
                      subtitle: Text(
                        '${log.details}\n${log.actorName} • ${ClinicDateUtils.formatDateTimeMillis(log.timestampMillis, log.recordedDate)}',
                        style: const TextStyle(fontSize: 11),
                      ),
                    ),
                  ),
            ],
          ),
        ),
      ),
    );
  }
}
