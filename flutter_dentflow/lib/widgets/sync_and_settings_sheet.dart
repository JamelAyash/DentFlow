import 'package:flutter/material.dart';
import 'package:share_plus/share_plus.dart';

import '../core/i18n/app_strings.dart';
import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';
import '../models/clinic_enums.dart';
import '../state/clinic_controller.dart';
import 'clinic_components.dart';
import 'clinic_dialogs.dart';

class SyncAndSettingsSheet extends StatelessWidget {
  final ClinicController controller;
  final VoidCallback onSignOut;

  const SyncAndSettingsSheet({
    super.key,
    required this.controller,
    required this.onSignOut,
  });

  static Future<void> show({
    required BuildContext context,
    required ClinicController controller,
    required VoidCallback onSignOut,
  }) {
    return showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (_) => SyncAndSettingsSheet(
        controller: controller,
        onSignOut: onSignOut,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final s = controller.strings;
    final isAr = s.isAr;
    final sync = controller.syncStatus;
    final isDoctor = controller.activeRole == UserRole.doctor;

    return DraggableScrollableSheet(
      expand: false,
      initialChildSize: 0.78,
      maxChildSize: 0.94,
      minChildSize: 0.45,
      builder: (context, scrollCtrl) {
        return ListView(
          controller: scrollCtrl,
          padding: const EdgeInsets.fromLTRB(18, 12, 18, 28),
          children: [
            Center(
              child: Container(
                width: 40,
                height: 4,
                margin: const EdgeInsets.only(bottom: 14),
                decoration: BoxDecoration(
                  color: DentFlowColors.softOutline,
                  borderRadius: BorderRadius.circular(999),
                ),
              ),
            ),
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
              ],
            ),
            const SizedBox(height: 16),

            // Sync Status Card
            Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(
                color: DentFlowColors.softWhite,
                borderRadius: BorderRadius.circular(18),
                border: Border.all(color: DentFlowColors.subtleOutline),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        s.settingsAndSync,
                        style: const TextStyle(
                          color: DentFlowColors.navy,
                          fontWeight: FontWeight.bold,
                          fontSize: 14,
                        ),
                      ),
                      FilledButton.tonalIcon(
                        onPressed: sync.isSyncing
                            ? null
                            : () => controller.triggerSyncIfPossible(),
                        style: FilledButton.styleFrom(
                          backgroundColor: DentFlowColors.kpiBlueTint,
                          foregroundColor: DentFlowColors.blue,
                        ),
                        icon: const Icon(Icons.sync_outlined, size: 17),
                        label: Text(
                          s.syncNow,
                          style: const TextStyle(fontSize: 12),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  _InfoRow(
                    label: s.pendingOperations,
                    value: '${sync.pendingCount}',
                  ),
                  _InfoRow(
                    label: s.lastConnected,
                    value: ClinicDateUtils.formatDateTimeMillis(
                      sync.lastOnlineMillis,
                      s.notRecordedYet,
                    ),
                  ),
                  _InfoRow(
                    label: s.lastSynced,
                    value: ClinicDateUtils.formatDateTimeMillis(
                      sync.lastSyncMillis,
                      s.notRecordedYet,
                    ),
                  ),
                  if (sync.offlineDurationMinutes > 0)
                    _InfoRow(
                      label: isAr ? 'مدة الانقطاع' : 'Offline duration',
                      value: ClinicDateUtils.formatDurationMinutes(
                        sync.offlineDurationMinutes,
                        isAr,
                      ),
                    ),
                  const Divider(height: 16),
                  SwitchListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text(
                      s.manualOfflineLabel,
                      style: const TextStyle(
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    subtitle: Text(
                      s.manualOfflineSub,
                      style: const TextStyle(fontSize: 11),
                    ),
                    value: sync.isManualOfflineMode,
                    onChanged: (v) => controller.toggleManualOfflineMode(v),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 12),

            // Language Switch
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
              decoration: BoxDecoration(
                color: DentFlowColors.pureSurface,
                borderRadius: BorderRadius.circular(16),
                border: Border.all(color: DentFlowColors.subtleOutline),
              ),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Row(
                    children: [
                      const Icon(Icons.language_outlined,
                          color: DentFlowColors.blue, size: 20),
                      const SizedBox(width: 10),
                      Text(
                        s.language,
                        style: const TextStyle(
                          color: DentFlowColors.navy,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ],
                  ),
                  SegmentedButton<AppLanguage>(
                    showSelectedIcon: false,
                    segments: const [
                      ButtonSegment(
                        value: AppLanguage.ar,
                        label: Text('العربية', style: TextStyle(fontSize: 12)),
                      ),
                      ButtonSegment(
                        value: AppLanguage.en,
                        label: Text('English', style: TextStyle(fontSize: 12)),
                      ),
                    ],
                    selected: {controller.language},
                    onSelectionChanged: (sel) {
                      if (sel.isNotEmpty) controller.setLanguage(sel.first);
                    },
                  ),
                ],
              ),
            ),

            // Owner Doctor Controls
            if (controller.isOwnerDoctor) ...[
              const SizedBox(height: 12),
              Container(
                padding: const EdgeInsets.all(14),
                decoration: BoxDecoration(
                  color: DentFlowColors.pureSurface,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: DentFlowColors.subtleOutline),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      isAr ? 'معاينة الصلاحيات' : 'Role Preview',
                      style: const TextStyle(
                        color: DentFlowColors.navy,
                        fontWeight: FontWeight.bold,
                        fontSize: 13,
                      ),
                    ),
                    const SizedBox(height: 8),
                    SizedBox(
                      width: double.infinity,
                      child: SegmentedButton<UserRole>(
                        showSelectedIcon: false,
                        segments: [
                          ButtonSegment(
                            value: UserRole.doctor,
                            label: Text(UserRole.doctor.label(isAr)),
                          ),
                          ButtonSegment(
                            value: UserRole.receptionist,
                            label: Text(UserRole.receptionist.label(isAr)),
                          ),
                        ],
                        selected: {controller.activeRole},
                        onSelectionChanged: (sel) {
                          if (sel.isNotEmpty) {
                            Navigator.of(context).pop();
                            controller.switchRolePreview(sel.first);
                          }
                        },
                      ),
                    ),
                  ],
                ),
              ),
            ],

            const SizedBox(height: 8),

            // Actions list
            if (isDoctor) ...[
              ListTile(
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
                leading: const Icon(Icons.pin_outlined,
                    color: DentFlowColors.blue),
                title: Text(s.setPinTitle),
                subtitle: Text(
                  controller.pinConfig.isDoctorPinSet
                      ? (isAr ? 'رمز الطبيبة مفعّل' : 'Doctor PIN active')
                      : (isAr ? 'غير معيّن بعد' : 'Not set yet'),
                  style: const TextStyle(fontSize: 12),
                ),
                onTap: () {
                  showDialog<void>(
                    context: context,
                    builder: (_) => SetPinDialog(
                      strings: s,
                      pinConfig: controller.pinConfig,
                      onSave: controller.saveStaffPin,
                      onClear: controller.clearStaffPin,
                    ),
                  );
                },
              ),
              if (controller.pinConfig.isDoctorPinSet)
                SwitchListTile(
                  title: Text(
                    isAr ? 'القفل التلقائي عند فتح التطبيق' : 'Lock on launch',
                    style: const TextStyle(fontSize: 14),
                  ),
                  value: controller.pinConfig.lockOnLaunch,
                  onChanged: (v) => controller.setLockOnLaunch(v),
                ),
              ListTile(
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
                leading: const Icon(Icons.history_outlined,
                    color: DentFlowColors.navy),
                title: Text(isAr ? 'سجل نشاط العيادة' : 'Clinic Activity Log'),
                onTap: () {
                  Navigator.of(context).pop();
                  controller.openActivityLogScreen();
                },
              ),
              ListTile(
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
                leading: const Icon(Icons.backup_outlined,
                    color: DentFlowColors.cashEmerald),
                title: Text(
                  isAr ? 'تصدير نسخة احتياطية (JSON)' : 'Export JSON Backup',
                ),
                onTap: () async {
                  final jsonStr = controller.buildBackupJson();
                  await Share.share(
                    jsonStr,
                    subject: 'DentFlow_Backup_${ClinicDateUtils.todayIso()}.json',
                  );
                },
              ),
            ],
            if (controller.pinConfig.isDoctorPinSet)
              ListTile(
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
                leading: const Icon(Icons.lock_outline,
                    color: DentFlowColors.amberTertiary),
                title: Text(s.lockNow),
                onTap: () {
                  Navigator.of(context).pop();
                  controller.lockWorkspace();
                },
              ),
            const Divider(height: 20),
            ListTile(
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(14),
              ),
              leading: const Icon(Icons.logout_outlined,
                  color: DentFlowColors.alertRed),
              title: Text(
                s.signOut,
                style: const TextStyle(
                  color: DentFlowColors.alertRed,
                  fontWeight: FontWeight.w600,
                ),
              ),
              onTap: () async {
                final confirmed = await showDialog<bool>(
                  context: context,
                  builder: (ctx) => AlertDialog(
                    backgroundColor: Colors.white,
                    title: Text(s.confirmSignOutTitle),
                    content: Text(s.confirmSwitchAccountBody),
                    actions: [
                      TextButton(
                        onPressed: () => Navigator.of(ctx).pop(false),
                        child: Text(s.cancel),
                      ),
                      FilledButton(
                        onPressed: () => Navigator.of(ctx).pop(true),
                        style: FilledButton.styleFrom(
                          backgroundColor: DentFlowColors.alertRed,
                        ),
                        child: Text(s.signOut),
                      ),
                    ],
                  ),
                );
                if (confirmed == true && context.mounted) {
                  Navigator.of(context).pop();
                  onSignOut();
                }
              },
            ),
          ],
        );
      },
    );
  }
}

class _InfoRow extends StatelessWidget {
  final String label;
  final String value;

  const _InfoRow({required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 3),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(
            label,
            style: const TextStyle(color: DentFlowColors.textGray, fontSize: 12),
          ),
          Text(
            value,
            style: const TextStyle(
              color: DentFlowColors.navy,
              fontSize: 12,
              fontWeight: FontWeight.w600,
            ),
          ),
        ],
      ),
    );
  }
}
