import 'dart:async';

import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../widgets/dentflow_brand.dart';

class SplashScreen extends StatefulWidget {
  final VoidCallback onFinished;
  final bool isAr;

  const SplashScreen({
    super.key,
    required this.onFinished,
    required this.isAr,
  });

  @override
  State<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends State<SplashScreen>
    with SingleTickerProviderStateMixin {
  late final AnimationController _animCtrl;
  late final Animation<double> _fade;
  late final Animation<double> _scale;
  Timer? _navTimer;

  @override
  void initState() {
    super.initState();
    _animCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 700),
    );
    _fade = CurvedAnimation(parent: _animCtrl, curve: Curves.easeOut);
    _scale = Tween<double>(begin: 0.85, end: 1.0).animate(
      CurvedAnimation(parent: _animCtrl, curve: Curves.easeOutBack),
    );
    _animCtrl.forward();
    _navTimer = Timer(const Duration(milliseconds: 1350), () {
      if (mounted) widget.onFinished();
    });
  }

  @override
  void dispose() {
    _navTimer?.cancel();
    _animCtrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: DentFlowColors.softWhite,
      body: Stack(
        children: [
          const Positioned.fill(
            child: DentFlowWaveBackdrop(waveHeightFraction: 0.28),
          ),
          Center(
            child: FadeTransition(
              opacity: _fade,
              child: ScaleTransition(
                scale: _scale,
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const DentFlowLogoBadge(size: 88),
                    const SizedBox(height: 18),
                    const DentFlowWordmark(fontSize: 38),
                    const SizedBox(height: 8),
                    Text(
                      widget.isAr
                          ? 'إدارة ذكية لعيادة الأسنان'
                          : 'Smart Dental Clinic Management',
                      style: const TextStyle(
                        color: DentFlowColors.textGray,
                        fontSize: 14,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                    const SizedBox(height: 28),
                    const SizedBox(
                      width: 24,
                      height: 24,
                      child: CircularProgressIndicator(
                        strokeWidth: 2.5,
                        color: DentFlowColors.blue,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
