import 'dart:async';

import 'package:flutter/material.dart';

import '../core/i18n/app_strings.dart';
import '../core/theme/dentflow_colors.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import '../widgets/dentflow_brand.dart';

class PinLockScreen extends StatefulWidget {
  final AppStrings strings;
  final PinConfigState pinConfig;
  final bool Function(UserRole role, String pin) verifyPin;
  final ValueChanged<UserRole> onUnlocked;
  final VoidCallback onSignOut;

  const PinLockScreen({
    super.key,
    required this.strings,
    required this.pinConfig,
    required this.verifyPin,
    required this.onUnlocked,
    required this.onSignOut,
  });

  @override
  State<PinLockScreen> createState() => _PinLockScreenState();
}

class _PinLockScreenState extends State<PinLockScreen> {
  UserRole _selectedRole = UserRole.doctor;
  String _pin = '';
  int _failedAttempts = 0;
  int _cooldownSeconds = 0;
  String? _errorMessage;
  Timer? _cooldownTimer;

  @override
  void dispose() {
    _cooldownTimer?.cancel();
    super.dispose();
  }

  void _startCooldown() {
    _cooldownTimer?.cancel();
    setState(() {
      _cooldownSeconds = 15;
      _errorMessage = widget.strings.pinTooManyAttempts;
    });
    _cooldownTimer = Timer.periodic(const Duration(seconds: 1), (timer) {
      if (!mounted) {
        timer.cancel();
        return;
      }
      if (_cooldownSeconds <= 1) {
        timer.cancel();
        setState(() {
          _cooldownSeconds = 0;
          _failedAttempts = 0;
          _errorMessage = null;
        });
      } else {
        setState(() {
          _cooldownSeconds--;
          _errorMessage = widget.strings.pinCooldownMessage(_cooldownSeconds);
        });
      }
    });
  }

  void _onDigit(String digit) {
    if (_cooldownSeconds > 0 || _pin.length >= 4) return;
    final next = '$_pin$digit';
    setState(() {
      _pin = next;
      _errorMessage = null;
    });
    if (next.length == 4) {
      final ok = widget.verifyPin(_selectedRole, next);
      if (ok) {
        widget.onUnlocked(_selectedRole);
      } else {
        final attempts = _failedAttempts + 1;
        setState(() {
          _pin = '';
          _failedAttempts = attempts;
          _errorMessage = widget.strings.pinWrongCode;
        });
        if (attempts >= 5) _startCooldown();
      }
    }
  }

  void _onBackspace() {
    if (_pin.isNotEmpty) {
      setState(() => _pin = _pin.substring(0, _pin.length - 1));
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return Scaffold(
      backgroundColor: DentFlowColors.softWhite,
      body: Stack(
        children: [
          const Positioned.fill(
            child: DentFlowWaveBackdrop(waveHeightFraction: 0.16),
          ),
          SafeArea(
            child: Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 400),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 24),
                  child: Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const DentFlowLogoBadge(size: 62),
                      const SizedBox(height: 12),
                      const DentFlowWordmark(fontSize: 28),
                      const SizedBox(height: 6),
                      Text(
                        s.pinSelectRolePrompt,
                        textAlign: TextAlign.center,
                        style: const TextStyle(
                          color: DentFlowColors.textGray,
                          fontSize: 13,
                        ),
                      ),
                      const SizedBox(height: 18),
                      if (widget.pinConfig.isReceptionPinSet)
                        SegmentedButton<UserRole>(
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
                          selected: {_selectedRole},
                          onSelectionChanged: (sel) {
                            if (sel.isNotEmpty) {
                              setState(() {
                                _selectedRole = sel.first;
                                _pin = '';
                                _errorMessage = null;
                              });
                            }
                          },
                        ),
                      const SizedBox(height: 22),
                      // PIN Dots
                      Directionality(
                        textDirection: TextDirection.ltr,
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: List.generate(4, (i) {
                            final filled = i < _pin.length;
                            return AnimatedContainer(
                              duration: const Duration(milliseconds: 140),
                              margin: const EdgeInsets.symmetric(horizontal: 10),
                              width: 18,
                              height: 18,
                              decoration: BoxDecoration(
                                color: filled
                                    ? DentFlowColors.blue
                                    : DentFlowColors.pureSurface,
                                shape: BoxShape.circle,
                                border: Border.all(
                                  color: filled
                                      ? DentFlowColors.blue
                                      : DentFlowColors.softOutline,
                                  width: 2,
                                ),
                              ),
                            );
                          }),
                        ),
                      ),
                      const SizedBox(height: 12),
                      SizedBox(
                        height: 20,
                        child: _errorMessage != null
                            ? Text(
                                _errorMessage!,
                                textAlign: TextAlign.center,
                                style: const TextStyle(
                                  color: DentFlowColors.alertRed,
                                  fontSize: 12,
                                  fontWeight: FontWeight.w600,
                                ),
                              )
                            : null,
                      ),
                      const SizedBox(height: 14),
                      // Keypad
                      Directionality(
                        textDirection: TextDirection.ltr,
                        child: Column(
                          children: [
                            _keypadRow(['1', '2', '3']),
                            const SizedBox(height: 12),
                            _keypadRow(['4', '5', '6']),
                            const SizedBox(height: 12),
                            _keypadRow(['7', '8', '9']),
                            const SizedBox(height: 12),
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                              children: [
                                _actionKey(
                                  onTap: () => setState(() => _pin = ''),
                                  child: Text(
                                    s.clearLabel,
                                    style: const TextStyle(
                                      fontSize: 12,
                                      fontWeight: FontWeight.w600,
                                      color: DentFlowColors.textGray,
                                    ),
                                  ),
                                ),
                                _digitKey('0'),
                                _actionKey(
                                  onTap: _onBackspace,
                                  child: const Icon(
                                    Icons.backspace_outlined,
                                    color: DentFlowColors.navy,
                                    size: 22,
                                  ),
                                ),
                              ],
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(height: 20),
                      TextButton(
                        onPressed: () async {
                          final ok = await showDialog<bool>(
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
                          if (ok == true) widget.onSignOut();
                        },
                        child: Text(
                          s.switchClinicGoogleAccount,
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
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _keypadRow(List<String> digits) {
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceEvenly,
      children: digits.map(_digitKey).toList(),
    );
  }

  Widget _digitKey(String d) {
    return Material(
      color: DentFlowColors.pureSurface,
      shape: const CircleBorder(
        side: BorderSide(color: DentFlowColors.subtleOutline),
      ),
      child: InkWell(
        onTap: _cooldownSeconds > 0 ? null : () => _onDigit(d),
        customBorder: const CircleBorder(),
        child: SizedBox(
          width: 68,
          height: 68,
          child: Center(
            child: Text(
              d,
              style: const TextStyle(
                color: DentFlowColors.navy,
                fontSize: 24,
                fontWeight: FontWeight.bold,
              ),
            ),
          ),
        ),
      ),
    );
  }

  Widget _actionKey({required VoidCallback onTap, required Widget child}) {
    return InkWell(
      onTap: onTap,
      customBorder: const CircleBorder(),
      child: SizedBox(
        width: 68,
        height: 68,
        child: Center(child: child),
      ),
    );
  }
}
