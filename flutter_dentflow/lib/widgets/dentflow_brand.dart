import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';
import '../core/utils/clinic_formatters.dart';

/// Official two-tone DentFlow wordmark: "Dent" (Navy/White) + "Flow" (Aqua).
class DentFlowWordmark extends StatelessWidget {
  final double fontSize;
  final bool onDarkBackground;

  const DentFlowWordmark({
    super.key,
    this.fontSize = 30,
    this.onDarkBackground = false,
  });

  @override
  Widget build(BuildContext context) {
    return RichText(
      text: TextSpan(
        style: TextStyle(
          fontSize: fontSize,
          fontWeight: FontWeight.bold,
          height: 1.15,
        ),
        children: [
          TextSpan(
            text: 'Dent',
            style: TextStyle(
              color: onDarkBackground ? Colors.white : DentFlowColors.navy,
            ),
          ),
          const TextSpan(
            text: 'Flow',
            style: TextStyle(color: DentFlowColors.aqua),
          ),
        ],
      ),
    );
  }
}

/// Vector DentFlow logo mark (rounded badge with tooth silhouette + medical plus).
class DentFlowLogoBadge extends StatelessWidget {
  final double size;

  const DentFlowLogoBadge({super.key, this.size = 64});

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(size * 0.27),
        boxShadow: [
          BoxShadow(
            color: DentFlowColors.blue.withOpacity(0.22),
            blurRadius: size * 0.22,
            offset: Offset(0, size * 0.08),
          ),
        ],
      ),
      child: CustomPaint(painter: _DentFlowLogoPainter()),
    );
  }
}

class _DentFlowLogoPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;

    final toothPath = Path()
      ..moveTo(w * 0.26, h * 0.50)
      ..cubicTo(w * 0.16, h * 0.28, w * 0.28, h * 0.16, w * 0.44, h * 0.22)
      ..quadraticBezierTo(w * 0.50, h * 0.26, w * 0.56, h * 0.22)
      ..cubicTo(w * 0.72, h * 0.16, w * 0.84, h * 0.28, w * 0.74, h * 0.50)
      ..quadraticBezierTo(w * 0.70, h * 0.74, w * 0.60, h * 0.82)
      ..quadraticBezierTo(w * 0.54, h * 0.84, w * 0.50, h * 0.62)
      ..quadraticBezierTo(w * 0.46, h * 0.84, w * 0.40, h * 0.82)
      ..quadraticBezierTo(w * 0.30, h * 0.74, w * 0.26, h * 0.50)
      ..close();

    final toothPaint = Paint()
      ..shader = const LinearGradient(
        begin: Alignment.topLeft,
        end: Alignment.bottomRight,
        colors: [DentFlowColors.navy, DentFlowColors.blue, DentFlowColors.aqua],
      ).createShader(Rect.fromLTWH(0, 0, w, h))
      ..style = PaintingStyle.fill;
    canvas.drawPath(toothPath, toothPaint);

    // White medical plus inside crown
    final plusPaint = Paint()
      ..color = Colors.white
      ..strokeWidth = w * 0.085
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(
      Offset(w * 0.50, h * 0.31),
      Offset(w * 0.50, h * 0.51),
      plusPaint,
    );
    canvas.drawLine(
      Offset(w * 0.40, h * 0.41),
      Offset(w * 0.60, h * 0.41),
      plusPaint,
    );
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}

/// Sweeping DentFlow lower wave backdrop (Splash, Auth, PIN screens).
class DentFlowWaveBackdrop extends StatelessWidget {
  final double waveHeightFraction;

  const DentFlowWaveBackdrop({
    super.key,
    this.waveHeightFraction = 0.24,
  });

  @override
  Widget build(BuildContext context) {
    return CustomPaint(
      size: Size.infinite,
      painter: _WaveBackdropPainter(waveHeightFraction: waveHeightFraction),
    );
  }
}

class _WaveBackdropPainter extends CustomPainter {
  final double waveHeightFraction;

  _WaveBackdropPainter({required this.waveHeightFraction});

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final baseTop = h * (1.0 - waveHeightFraction);

    // Top-left mist glow
    final glowCenter = Offset(w * 0.12, h * 0.08);
    final glowRadius = w * 0.55;
    canvas.drawCircle(
      glowCenter,
      glowRadius,
      Paint()
        ..shader = RadialGradient(
          colors: [DentFlowColors.waveMist.withOpacity(0.75), Colors.transparent],
        ).createShader(Rect.fromCircle(center: glowCenter, radius: glowRadius)),
    );

    // Back aqua mist ribbon
    final backPath = Path()
      ..moveTo(0, baseTop + h * 0.055)
      ..cubicTo(
        w * 0.30, baseTop - h * 0.015,
        w * 0.62, baseTop + h * 0.09,
        w, baseTop - h * 0.045,
      )
      ..lineTo(w, h)
      ..lineTo(0, h)
      ..close();
    canvas.drawPath(
      backPath,
      Paint()
        ..shader = LinearGradient(
          colors: [
            DentFlowColors.waveMist,
            DentFlowColors.waveAqua.withOpacity(0.42),
            DentFlowColors.waveMid.withOpacity(0.55),
          ],
        ).createShader(Rect.fromLTWH(0, baseTop - h * 0.05, w, h - baseTop)),
    );

    // Middle blue wave
    final midPath = Path()
      ..moveTo(0, baseTop + h * 0.12)
      ..cubicTo(
        w * 0.28, baseTop + h * 0.025,
        w * 0.58, baseTop + h * 0.135,
        w, baseTop + h * 0.015,
      )
      ..lineTo(w, h)
      ..lineTo(0, h)
      ..close();
    canvas.drawPath(
      midPath,
      Paint()
        ..shader = LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [
            DentFlowColors.waveMid.withOpacity(0.85),
            DentFlowColors.waveDeep.withOpacity(0.92),
          ],
        ).createShader(Rect.fromLTWH(0, baseTop, w, h - baseTop)),
    );

    // Front deep navy anchor wave
    final frontPath = Path()
      ..moveTo(0, baseTop + h * 0.18)
      ..cubicTo(
        w * 0.38, baseTop + h * 0.105,
        w * 0.72, baseTop + h * 0.19,
        w, baseTop + h * 0.07,
      )
      ..lineTo(w, h)
      ..lineTo(0, h)
      ..close();
    canvas.drawPath(frontPath, Paint()..color = DentFlowColors.waveDeep);
  }

  @override
  bool shouldRepaint(covariant _WaveBackdropPainter oldDelegate) =>
      oldDelegate.waveHeightFraction != waveHeightFraction;
}

/// Unified DentFlow screen header with rounded pastel icon tile, Navy title, subtitle, and optional actions.
class DentFlowScreenHeader extends StatelessWidget {
  final String title;
  final String subtitle;
  final IconData icon;
  final Color iconTint;
  final Color iconBackground;
  final Widget? leading;
  final Widget? trailing;

  const DentFlowScreenHeader({
    super.key,
    required this.title,
    required this.subtitle,
    required this.icon,
    this.iconTint = DentFlowColors.blue,
    this.iconBackground = DentFlowColors.kpiBlueTint,
    this.leading,
    this.trailing,
  });

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Row(
      children: [
        if (leading != null) ...[leading!, const SizedBox(width: 6)],
        Container(
          width: 44,
          height: 44,
          decoration: BoxDecoration(
            color: iconBackground,
            borderRadius: BorderRadius.circular(14),
          ),
          child: Icon(icon, color: iconTint, size: 22),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: textTheme.titleLarge?.copyWith(
                  color: DentFlowColors.navy,
                  fontWeight: FontWeight.bold,
                ),
              ),
              const SizedBox(height: 1),
              Text(
                subtitle,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: textTheme.bodySmall?.copyWith(
                  color: DentFlowColors.textGray,
                ),
              ),
            ],
          ),
        ),
        if (trailing != null) ...[const SizedBox(width: 8), trailing!],
      ],
    );
  }
}

/// Pastel-tinted KPI stat card matching DentFlow identity preview.
class DentFlowKpiCard extends StatelessWidget {
  final String title;
  final String value;
  final IconData icon;
  final Color tintBackground;
  final Color iconTint;
  final String? badgeText;
  final bool showWarningIcon;
  final VoidCallback? onTap;

  const DentFlowKpiCard({
    super.key,
    required this.title,
    required this.value,
    required this.icon,
    required this.tintBackground,
    required this.iconTint,
    this.badgeText,
    this.showWarningIcon = false,
    this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Material(
      color: tintBackground,
      borderRadius: BorderRadius.circular(20),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(20),
        child: Container(
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(20),
            border: Border.all(color: iconTint.withOpacity(0.14)),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Container(
                    width: 40,
                    height: 40,
                    decoration: BoxDecoration(
                      color: iconTint.withOpacity(0.16),
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Icon(icon, color: iconTint, size: 21),
                  ),
                  if (showWarningIcon)
                    const Icon(
                      Icons.warning_amber_rounded,
                      color: DentFlowColors.amberTertiary,
                      size: 20,
                    ),
                ],
              ),
              const SizedBox(height: 10),
              Text(
                title,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: textTheme.bodySmall?.copyWith(
                  color: DentFlowColors.textGray,
                ),
              ),
              const SizedBox(height: 2),
              Row(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Flexible(
                    child: Text(
                      value,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: textTheme.titleLarge?.copyWith(
                        color: DentFlowColors.navy,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                  ),
                  if (badgeText != null && badgeText!.isNotEmpty) ...[
                    const SizedBox(width: 6),
                    Padding(
                      padding: const EdgeInsets.only(bottom: 2),
                      child: Text(
                        badgeText!,
                        maxLines: 1,
                        style: textTheme.labelSmall?.copyWith(
                          color: iconTint,
                          fontWeight: FontWeight.w600,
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

/// Real CustomPainter Donut Chart comparing Cash vs Sham Cash revenue.
class DentFlowFinancialDonutCard extends StatelessWidget {
  final String title;
  final String subtitle;
  final String detailsLabel;
  final String cashLabel;
  final String shamCashLabel;
  final String debtsLabel;
  final int cashAmount;
  final int shamCashAmount;
  final int debtsAmount;
  final bool isAr;
  final VoidCallback onDetailsClick;

  const DentFlowFinancialDonutCard({
    super.key,
    required this.title,
    required this.subtitle,
    required this.detailsLabel,
    required this.cashLabel,
    required this.shamCashLabel,
    required this.debtsLabel,
    required this.cashAmount,
    required this.shamCashAmount,
    required this.debtsAmount,
    required this.isAr,
    required this.onDetailsClick,
  });

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    final total = math.max(0, cashAmount + shamCashAmount);
    final cashPct = total > 0 ? ((cashAmount * 100.0) / total).round() : 0;
    final shamPct = total > 0 ? 100 - cashPct : 0;

    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: DentFlowColors.pureSurface,
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: DentFlowColors.subtleOutline),
      ),
      child: Column(
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: textTheme.titleMedium?.copyWith(
                      color: DentFlowColors.navy,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  Text(
                    subtitle,
                    style: textTheme.bodySmall?.copyWith(
                      color: DentFlowColors.textGray,
                    ),
                  ),
                ],
              ),
              TextButton(
                onPressed: onDetailsClick,
                child: Text(
                  detailsLabel,
                  style: const TextStyle(
                    color: DentFlowColors.blue,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              SizedBox(
                width: 104,
                height: 104,
                child: Stack(
                  alignment: Alignment.center,
                  children: [
                    CustomPaint(
                      size: const Size(104, 104),
                      painter: _DonutPainter(
                        cashAmount: cashAmount,
                        shamCashAmount: shamCashAmount,
                      ),
                    ),
                    Text(
                      total > 0 ? '$cashPct%' : '—',
                      style: textTheme.titleSmall?.copyWith(
                        color: DentFlowColors.navy,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      SypFormatter.format(total, isAr: isAr),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: textTheme.titleLarge?.copyWith(
                        color: DentFlowColors.navy,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                    const SizedBox(height: 8),
                    _LegendLine(
                      dotColor: DentFlowColors.blue,
                      label: cashLabel,
                      value:
                          '${SypFormatter.formatCompact(cashAmount, isAr: isAr)} ($cashPct%)',
                    ),
                    const SizedBox(height: 5),
                    _LegendLine(
                      dotColor: DentFlowColors.aqua,
                      label: shamCashLabel,
                      value:
                          '${SypFormatter.formatCompact(shamCashAmount, isAr: isAr)} ($shamPct%)',
                    ),
                    if (debtsAmount > 0) ...[
                      const SizedBox(height: 5),
                      _LegendLine(
                        dotColor: DentFlowColors.amberTertiary,
                        label: debtsLabel,
                        value: SypFormatter.formatCompact(debtsAmount, isAr: isAr),
                      ),
                    ],
                  ],
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _DonutPainter extends CustomPainter {
  final int cashAmount;
  final int shamCashAmount;

  _DonutPainter({required this.cashAmount, required this.shamCashAmount});

  @override
  void paint(Canvas canvas, Size size) {
    const strokeWidth = 17.0;
    const inset = strokeWidth / 2;
    final rect = Rect.fromLTWH(
      inset,
      inset,
      size.width - strokeWidth,
      size.height - strokeWidth,
    );
    final trackPaint = Paint()
      ..color = DentFlowColors.waveMist
      ..style = PaintingStyle.stroke
      ..strokeWidth = strokeWidth;
    canvas.drawArc(rect, 0, math.pi * 2, false, trackPaint);

    final total = cashAmount + shamCashAmount;
    if (total <= 0) return;

    final cashSweep = (cashAmount / total) * math.pi * 2;
    final shamSweep = math.pi * 2 - cashSweep;

    if (cashSweep > 0) {
      canvas.drawArc(
        rect,
        -math.pi / 2,
        cashSweep,
        false,
        Paint()
          ..color = DentFlowColors.blue
          ..style = PaintingStyle.stroke
          ..strokeWidth = strokeWidth,
      );
    }
    if (shamSweep > 0) {
      canvas.drawArc(
        rect,
        -math.pi / 2 + cashSweep,
        shamSweep,
        false,
        Paint()
          ..color = DentFlowColors.aqua
          ..style = PaintingStyle.stroke
          ..strokeWidth = strokeWidth,
      );
    }
  }

  @override
  bool shouldRepaint(covariant _DonutPainter oldDelegate) =>
      oldDelegate.cashAmount != cashAmount ||
      oldDelegate.shamCashAmount != shamCashAmount;
}

class _LegendLine extends StatelessWidget {
  final Color dotColor;
  final String label;
  final String value;

  const _LegendLine({
    required this.dotColor,
    required this.label,
    required this.value,
  });

  @override
  Widget build(BuildContext context) {
    final textTheme = Theme.of(context).textTheme;
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: [
        Row(
          children: [
            Container(
              width: 9,
              height: 9,
              decoration: BoxDecoration(color: dotColor, shape: BoxShape.circle),
            ),
            const SizedBox(width: 6),
            Text(
              label,
              style: textTheme.bodySmall?.copyWith(color: DentFlowColors.textGray),
            ),
          ],
        ),
        Text(
          value,
          style: textTheme.labelMedium?.copyWith(
            color: DentFlowColors.navy,
            fontWeight: FontWeight.w600,
          ),
        ),
      ],
    );
  }
}

/// Shared DentFlow styled filter chip.
class DentFlowFilterChip extends StatelessWidget {
  final String label;
  final bool selected;
  final VoidCallback onTap;
  final IconData? icon;

  const DentFlowFilterChip({
    super.key,
    required this.label,
    required this.selected,
    required this.onTap,
    this.icon,
  });

  @override
  Widget build(BuildContext context) {
    return FilterChip(
      selected: selected,
      onSelected: (_) => onTap(),
      avatar: icon != null
          ? Icon(
              icon,
              size: 16,
              color: selected ? DentFlowColors.blue : DentFlowColors.navy,
            )
          : null,
      label: Text(
        label,
        style: TextStyle(
          color: selected ? DentFlowColors.blue : DentFlowColors.navy,
          fontWeight: selected ? FontWeight.bold : FontWeight.w500,
          fontSize: 13,
        ),
      ),
      backgroundColor: DentFlowColors.pureSurface,
      selectedColor: DentFlowColors.kpiBlueTint,
      checkmarkColor: DentFlowColors.blue,
      showCheckmark: false,
      side: BorderSide(
        color: selected
            ? DentFlowColors.blue.withOpacity(0.45)
            : DentFlowColors.subtleOutline,
        width: selected ? 1.2 : 1.0,
      ),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
    );
  }
}
