import 'package:flutter/material.dart';

import '../core/i18n/app_strings.dart';
import '../core/theme/dentflow_colors.dart';
import '../widgets/dentflow_brand.dart';

class AuthScreen extends StatelessWidget {
  final AppLanguage language;
  final ValueChanged<AppLanguage> onLanguageChange;
  final bool isBusy;
  final String? errorMessage;
  final VoidCallback onSignIn;

  const AuthScreen({
    super.key,
    required this.language,
    required this.onLanguageChange,
    required this.isBusy,
    this.errorMessage,
    required this.onSignIn,
  });

  @override
  Widget build(BuildContext context) {
    final s = AppStrings(language);
    return Scaffold(
      backgroundColor: DentFlowColors.softWhite,
      body: Stack(
        children: [
          const Positioned.fill(
            child: DentFlowWaveBackdrop(waveHeightFraction: 0.20),
          ),
          SafeArea(
            child: Center(
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 480),
                child: SingleChildScrollView(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 22,
                    vertical: 16,
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Align(
                        alignment: AlignmentDirectional.centerEnd,
                        child: TextButton.icon(
                          onPressed: () => onLanguageChange(
                            language == AppLanguage.ar
                                ? AppLanguage.en
                                : AppLanguage.ar,
                          ),
                          icon: const Icon(
                            Icons.language_outlined,
                            size: 18,
                            color: DentFlowColors.navy,
                          ),
                          label: Text(
                            language == AppLanguage.ar ? 'English' : 'العربية',
                            style: const TextStyle(
                              color: DentFlowColors.navy,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(height: 12),
                      const Center(child: DentFlowLogoBadge(size: 76)),
                      const SizedBox(height: 14),
                      const Center(child: DentFlowWordmark(fontSize: 34)),
                      const SizedBox(height: 6),
                      Text(
                        s.authTagline,
                        textAlign: TextAlign.center,
                        style: const TextStyle(
                          color: DentFlowColors.textGray,
                          fontSize: 14,
                        ),
                      ),
                      const SizedBox(height: 24),
                      Container(
                        padding: const EdgeInsets.all(16),
                        decoration: BoxDecoration(
                          color: DentFlowColors.pureSurface,
                          borderRadius: BorderRadius.circular(22),
                          border: Border.all(
                            color: DentFlowColors.subtleOutline,
                          ),
                        ),
                        child: Column(
                          children: [
                            _FeatureTile(
                              icon: Icons.cloud_sync_outlined,
                              bg: DentFlowColors.kpiBlueTint,
                              tint: DentFlowColors.blue,
                              title: s.authFeatureHybridTitle,
                              subtitle: s.authFeatureHybridSub,
                            ),
                            const Divider(height: 18),
                            _FeatureTile(
                              icon: Icons.payments_outlined,
                              bg: DentFlowColors.kpiAquaTint,
                              tint: DentFlowColors.cashEmerald,
                              title: s.authFeaturePaymentTitle,
                              subtitle: s.authFeaturePaymentSub,
                            ),
                            const Divider(height: 18),
                            _FeatureTile(
                              icon: Icons.verified_user_outlined,
                              bg: DentFlowColors.kpiLavenderTint,
                              tint: DentFlowColors.shamCashIndigo,
                              title: s.authFeatureRoleTitle,
                              subtitle: s.authFeatureRoleSub,
                            ),
                          ],
                        ),
                      ),
                      const SizedBox(height: 18),
                      if (errorMessage != null && errorMessage!.isNotEmpty)
                        Container(
                          margin: const EdgeInsets.only(bottom: 12),
                          padding: const EdgeInsets.all(12),
                          decoration: BoxDecoration(
                            color: DentFlowColors.alertRedContainer,
                            borderRadius: BorderRadius.circular(14),
                          ),
                          child: Text(
                            errorMessage!,
                            textAlign: TextAlign.center,
                            style: const TextStyle(
                              color: DentFlowColors.alertRed,
                              fontSize: 12,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ),
                      SizedBox(
                        height: 52,
                        child: FilledButton.icon(
                          onPressed: isBusy
                              ? null
                              : () async {
                                  final ok = await showDialog<bool>(
                                    context: context,
                                    builder: (ctx) => AlertDialog(
                                      backgroundColor: Colors.white,
                                      shape: RoundedRectangleBorder(
                                        borderRadius: BorderRadius.circular(20),
                                      ),
                                      title: Text(s.confirmSignInTitle),
                                      content: Text(s.confirmSignInBody),
                                      actions: [
                                        TextButton(
                                          onPressed: () =>
                                              Navigator.of(ctx).pop(false),
                                          child: Text(s.cancel),
                                        ),
                                        FilledButton(
                                          onPressed: () =>
                                              Navigator.of(ctx).pop(true),
                                          style: FilledButton.styleFrom(
                                            backgroundColor:
                                                DentFlowColors.blue,
                                          ),
                                          child: Text(s.continueLabel),
                                        ),
                                      ],
                                    ),
                                  );
                                  if (ok == true) onSignIn();
                                },
                          style: FilledButton.styleFrom(
                            backgroundColor: DentFlowColors.navy,
                            foregroundColor: Colors.white,
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(16),
                            ),
                          ),
                          icon: isBusy
                              ? const SizedBox(
                                  width: 20,
                                  height: 20,
                                  child: CircularProgressIndicator(
                                    strokeWidth: 2,
                                    color: Colors.white,
                                  ),
                                )
                              : const Icon(Icons.login_rounded, size: 20),
                          label: Text(
                            s.signInWithGoogle,
                            style: const TextStyle(
                              fontSize: 15,
                              fontWeight: FontWeight.bold,
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(height: 12),
                      Text(
                        s.staffOnlyNote,
                        textAlign: TextAlign.center,
                        style: const TextStyle(
                          color: DentFlowColors.inkMuted,
                          fontSize: 12,
                        ),
                      ),
                      const SizedBox(height: 48),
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
}

class _FeatureTile extends StatelessWidget {
  final IconData icon;
  final Color bg;
  final Color tint;
  final String title;
  final String subtitle;

  const _FeatureTile({
    required this.icon,
    required this.bg,
    required this.tint,
    required this.title,
    required this.subtitle,
  });

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Container(
          width: 42,
          height: 42,
          decoration: BoxDecoration(
            color: bg,
            borderRadius: BorderRadius.circular(12),
          ),
          child: Icon(icon, color: tint, size: 21),
        ),
        const SizedBox(width: 12),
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
                  fontSize: 11,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
