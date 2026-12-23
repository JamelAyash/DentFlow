import 'dart:async';

import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../models/clinic_enums.dart';
import '../state/clinic_controller.dart';
import '../widgets/clinic_components.dart';
import '../widgets/sync_and_settings_sheet.dart';
import 'activity_log_screen.dart';
import 'appointments_screen.dart';
import 'finance_screen.dart';
import 'home_dashboard_screen.dart';
import 'inventory_screen.dart';
import 'patient_detail_screen.dart';
import 'patients_screen.dart';
import 'pin_lock_screen.dart';

class ClinicShell extends StatefulWidget {
  final ClinicController controller;
  final VoidCallback onSignOut;

  const ClinicShell({
    super.key,
    required this.controller,
    required this.onSignOut,
  });

  @override
  State<ClinicShell> createState() => _ClinicShellState();
}

class _ClinicShellState extends State<ClinicShell> {
  StreamSubscription<String>? _msgSub;

  @override
  void initState() {
    super.initState();
    _msgSub = widget.controller.messages.listen((msg) {
      if (!mounted) return;
      ScaffoldMessenger.of(context)
        ..hideCurrentSnackBar()
        ..showSnackBar(SnackBar(content: Text(msg)));
    });
  }

  @override
  void dispose() {
    _msgSub?.cancel();
    super.dispose();
  }

  void _openSettings() {
    SyncAndSettingsSheet.show(
      context: context,
      controller: widget.controller,
      onSignOut: widget.onSignOut,
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;

    return ListenableBuilder(
      listenable: c,
      builder: (context, _) {
        final s = c.strings;

        if (c.isPinLocked) {
          return PinLockScreen(
            strings: s,
            pinConfig: c.pinConfig,
            verifyPin: c.verifyPin,
            onUnlocked: c.onPinUnlocked,
            onSignOut: widget.onSignOut,
          );
        }

        if (c.showActivityLogScreen && c.isOwnerDoctor) {
          return ActivityLogScreen(controller: c);
        }

        final selectedPatient = c.selectedPatient;
        if (selectedPatient != null) {
          return PatientDetailScreen(
            controller: c,
            patient: selectedPatient,
          );
        }

        final tabIndex = ClinicTab.values.indexOf(c.selectedTab);
        final destinations = <({IconData icon, IconData active, String label})>[
          (
            icon: Icons.home_outlined,
            active: Icons.home_rounded,
            label: s.tabHome,
          ),
          (
            icon: Icons.people_outline,
            active: Icons.people_rounded,
            label: s.tabPatients,
          ),
          (
            icon: Icons.calendar_today_outlined,
            active: Icons.calendar_month_rounded,
            label: s.tabAppointments,
          ),
          (
            icon: Icons.account_balance_wallet_outlined,
            active: Icons.account_balance_wallet_rounded,
            label: s.tabFinance,
          ),
          (
            icon: Icons.inventory_2_outlined,
            active: Icons.inventory_2_rounded,
            label: s.tabInventory,
          ),
        ];

        final bodyWidget = switch (c.selectedTab) {
          ClinicTab.home => HomeDashboardScreen(
              controller: c,
              onOpenSettings: _openSettings,
            ),
          ClinicTab.patients => PatientsScreen(controller: c),
          ClinicTab.appointments => AppointmentsScreen(controller: c),
          ClinicTab.finance => FinanceScreen(controller: c),
          ClinicTab.inventory => InventoryScreen(controller: c),
        };

        return LayoutBuilder(
          builder: (context, constraints) {
            final useRail = constraints.maxWidth >= 720;
            return Scaffold(
              backgroundColor: DentFlowColors.softWhite,
              body: SafeArea(
                child: Column(
                  children: [
                    OfflineModeBanner(
                      syncStatus: c.syncStatus,
                      strings: s,
                      onTap: _openSettings,
                    ),
                    Expanded(
                      child: Row(
                        children: [
                          if (useRail) ...[
                            NavigationRail(
                              backgroundColor: DentFlowColors.pureSurface,
                              selectedIndex: tabIndex,
                              labelType: NavigationRailLabelType.all,
                              indicatorColor: DentFlowColors.kpiBlueTint,
                              onDestinationSelected: (idx) =>
                                  c.selectTab(ClinicTab.values[idx]),
                              destinations: [
                                for (final d in destinations)
                                  NavigationRailDestination(
                                    icon: Icon(d.icon),
                                    selectedIcon: Icon(
                                      d.active,
                                      color: DentFlowColors.blue,
                                    ),
                                    label: Text(d.label),
                                  ),
                              ],
                            ),
                            const VerticalDivider(
                              width: 1,
                              color: DentFlowColors.subtleOutline,
                            ),
                          ],
                          Expanded(child: bodyWidget),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              bottomNavigationBar: useRail
                  ? null
                  : NavigationBar(
                      selectedIndex: tabIndex,
                      onDestinationSelected: (idx) =>
                          c.selectTab(ClinicTab.values[idx]),
                      destinations: [
                        for (final d in destinations)
                          NavigationDestination(
                            icon: Icon(d.icon),
                            selectedIcon: Icon(d.active),
                            label: d.label,
                          ),
                      ],
                    ),
            );
          },
        );
      },
    );
  }
}
