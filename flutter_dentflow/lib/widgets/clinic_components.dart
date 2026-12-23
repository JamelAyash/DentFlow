import 'package:flutter/material.dart';

import '../core/i18n/app_strings.dart';
import '../core/theme/dentflow_colors.dart';
import '../core/theme/dentflow_theme.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';

class AppointmentStatusBadge extends StatelessWidget {
  final AppointmentStatus status;
  final bool isAr;

  const AppointmentStatusBadge({
    super.key,
    required this.status,
    required this.isAr,
  });

  @override
  Widget build(BuildContext context) {
    final (Color bg, Color fg) = switch (status) {
      AppointmentStatus.scheduled => (
          DentFlowColors.statusScheduledContainer,
          DentFlowColors.statusScheduled
        ),
      AppointmentStatus.checkedIn => (
          DentFlowColors.statusCheckedInContainer,
          DentFlowColors.statusCheckedIn
        ),
      AppointmentStatus.inProgress => (
          DentFlowColors.statusInProgressContainer,
          DentFlowColors.navy
        ),
      AppointmentStatus.completed => (
          DentFlowColors.statusCompletedContainer,
          DentFlowColors.statusCompleted
        ),
      AppointmentStatus.cancelled => (
          DentFlowColors.statusCancelledContainer,
          DentFlowColors.statusCancelled
        ),
    };

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(8),
      ),
      child: Text(
        status.label(isAr),
        style: TextStyle(
          color: fg,
          fontSize: 11,
          fontWeight: FontWeight.bold,
        ),
      ),
    );
  }
}

class PaymentMethodBadge extends StatelessWidget {
  final PaymentMethod method;
  final bool isAr;

  const PaymentMethodBadge({
    super.key,
    required this.method,
    required this.isAr,
  });

  @override
  Widget build(BuildContext context) {
    final isCash = method == PaymentMethod.cash;
    final bg = isCash
        ? DentFlowColors.cashEmeraldContainer
        : DentFlowColors.shamCashIndigoContainer;
    final fg = isCash ? DentFlowColors.cashEmerald : DentFlowColors.shamCashIndigo;

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(8),
      ),
      child: Text(
        method.label(isAr),
        style: TextStyle(color: fg, fontSize: 11, fontWeight: FontWeight.bold),
      ),
    );
  }
}

class PendingSyncChip extends StatelessWidget {
  final bool isAr;

  const PendingSyncChip({super.key, required this.isAr});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 2),
      decoration: BoxDecoration(
        color: DentFlowColors.amberContainer,
        borderRadius: BorderRadius.circular(999),
        border: Border.all(
          color: DentFlowColors.amberTertiary.withOpacity(0.35),
        ),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          const Icon(
            Icons.cloud_upload_outlined,
            size: 11,
            color: DentFlowColors.amberTertiary,
          ),
          const SizedBox(width: 4),
          Text(
            isAr ? 'معلّق للمزامنة' : 'Pending sync',
            style: const TextStyle(
              color: DentFlowColors.onAmberContainer,
              fontSize: 10,
              fontWeight: FontWeight.bold,
            ),
          ),
        ],
      ),
    );
  }
}

class SyncStatusPill extends StatelessWidget {
  final SyncStatusState syncStatus;
  final AppStrings strings;
  final VoidCallback onTap;

  const SyncStatusPill({
    super.key,
    required this.syncStatus,
    required this.strings,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final (Color bg, Color fg, IconData icon, String label) = syncStatus.isSyncing
        ? (
            DentFlowColors.kpiBlueTint,
            DentFlowColors.blue,
            Icons.sync_outlined,
            strings.syncing
          )
        : !syncStatus.canSyncCloud
            ? (
                DentFlowColors.amberContainer,
                DentFlowColors.onAmberContainer,
                Icons.cloud_off_outlined,
                strings.localOnly
              )
            : syncStatus.pendingCount > 0
                ? (
                    DentFlowColors.amberContainer,
                    DentFlowColors.onAmberContainer,
                    Icons.cloud_upload_outlined,
                    '${syncStatus.pendingCount} ${strings.pendingForSync}'
                  )
                : (
                    DentFlowColors.kpiAquaTint,
                    DentFlowColors.cashEmerald,
                    Icons.cloud_done_outlined,
                    strings.synced
                  );

    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(999),
      child: Container(
        constraints: const BoxConstraints(minHeight: 36),
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
        decoration: BoxDecoration(
          color: bg,
          borderRadius: BorderRadius.circular(999),
          border: Border.all(color: fg.withOpacity(0.25)),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 15, color: fg),
            const SizedBox(width: 5),
            Text(
              label,
              style: TextStyle(
                color: fg,
                fontSize: 11,
                fontWeight: FontWeight.bold,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class OfflineModeBanner extends StatelessWidget {
  final SyncStatusState syncStatus;
  final AppStrings strings;
  final VoidCallback onTap;

  const OfflineModeBanner({
    super.key,
    required this.syncStatus,
    required this.strings,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    if (syncStatus.canSyncCloud) return const SizedBox.shrink();
    return InkWell(
      onTap: onTap,
      child: Container(
        width: double.infinity,
        color: DentFlowColors.amberContainer,
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
        child: Row(
          children: [
            const Icon(
              Icons.cloud_off_outlined,
              size: 18,
              color: DentFlowColors.amberTertiary,
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    strings.offlineBannerTitle,
                    style: const TextStyle(
                      color: DentFlowColors.onAmberContainer,
                      fontSize: 12,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  Text(
                    strings.offlineBannerSub,
                    style: TextStyle(
                      color: DentFlowColors.onAmberContainer.withOpacity(0.85),
                      fontSize: 11,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class SectionHeaderRow extends StatelessWidget {
  final String title;
  final String? actionLabel;
  final VoidCallback? onAction;

  const SectionHeaderRow({
    super.key,
    required this.title,
    this.actionLabel,
    this.onAction,
  });

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Expanded(
          child: Text(
            title,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: Theme.of(context).textTheme.titleSmall?.copyWith(
                  color: DentFlowColors.navy,
                  fontWeight: FontWeight.bold,
                ),
          ),
        ),
        if (actionLabel != null && onAction != null)
          TextButton(
            onPressed: onAction,
            child: Text(
              actionLabel!,
              style: const TextStyle(
                color: DentFlowColors.blue,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
      ],
    );
  }
}

class ClinicEmptyState extends StatelessWidget {
  final IconData icon;
  final String title;
  final String subtitle;
  final String? actionLabel;
  final VoidCallback? onAction;

  const ClinicEmptyState({
    super.key,
    required this.icon,
    required this.title,
    required this.subtitle,
    this.actionLabel,
    this.onAction,
  });

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(28),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: 64,
              height: 64,
              decoration: BoxDecoration(
                color: DentFlowColors.kpiBlueTint,
                borderRadius: BorderRadius.circular(20),
              ),
              child: Icon(icon, color: DentFlowColors.blue, size: 30),
            ),
            const SizedBox(height: 14),
            Text(
              title,
              textAlign: TextAlign.center,
              style: textTheme.titleMedium?.copyWith(
                color: DentFlowColors.navy,
                fontWeight: FontWeight.bold,
              ),
            ),
            const SizedBox(height: 6),
            Text(
              subtitle,
              textAlign: TextAlign.center,
              style: textTheme.bodySmall?.copyWith(
                color: DentFlowColors.textGray,
              ),
            ),
            if (actionLabel != null && onAction != null) ...[
              const SizedBox(height: 16),
              FilledButton(
                onPressed: onAction,
                style: FilledButton.styleFrom(
                  backgroundColor: DentFlowColors.blue,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(12),
                  ),
                ),
                child: Text(actionLabel!),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class GlobalPatientSearchBar extends StatelessWidget {
  final TextEditingController controller;
  final String hint;
  final ValueChanged<String> onChanged;

  const GlobalPatientSearchBar({
    super.key,
    required this.controller,
    required this.hint,
    required this.onChanged,
  });

  @override
  Widget build(BuildContext context) {
    return TextField(
      controller: controller,
      onChanged: onChanged,
      decoration: dentFlowInputDecoration(
        hintText: hint,
        prefixIcon: const Icon(Icons.search_outlined, color: DentFlowColors.blue),
        suffixIcon: controller.text.isNotEmpty
            ? IconButton(
                onPressed: () {
                  controller.clear();
                  onChanged('');
                },
                icon: const Icon(Icons.close, size: 18),
              )
            : null,
      ),
    );
  }
}

class RoleAvatarCircle extends StatelessWidget {
  final UserRole role;
  final double size;

  const RoleAvatarCircle({
    super.key,
    required this.role,
    this.size = 44,
  });

  @override
  Widget build(BuildContext context) {
    final isDoctor = role == UserRole.doctor;
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        color: isDoctor ? DentFlowColors.kpiBlueTint : DentFlowColors.kpiAquaTint,
        shape: BoxShape.circle,
        border: Border.all(
          color: (isDoctor ? DentFlowColors.blue : DentFlowColors.aqua)
              .withOpacity(0.35),
          width: 1.5,
        ),
      ),
      child: Icon(
        isDoctor ? Icons.medical_services_outlined : Icons.support_agent_outlined,
        color: isDoctor ? DentFlowColors.blue : DentFlowColors.navy,
        size: size * 0.48,
      ),
    );
  }
}
