import 'package:flutter/material.dart';

import '../core/theme/dentflow_colors.dart';

enum ToothVisualStatus { healthy, diagnosed, planned, executed }

enum ToothConditionMark { missing, rootCanal, crown, implant, cariesOrFilling }

/// Classifies Arabic & English clinical notes into odontogram visual overlays.
Set<ToothConditionMark> detectToothConditions(List<String> texts) {
  if (texts.isEmpty) return {};
  final joined = texts.join(' ').toLowerCase();
  final result = <ToothConditionMark>{};

  bool hasWord(String word) =>
      RegExp('(^|[^a-zA-Z])$word([^a-zA-Z]|\$)').hasMatch(joined);

  if (['مفقود', 'مقلوع', 'قلع', 'خالع', 'خلع', 'missing', 'extract']
          .any(joined.contains) ||
      hasWord('exo')) {
    result.add(ToothConditionMark.missing);
  }
  if ([
        'عصب',
        'سحب عصب',
        'معالجة لبية',
        'التهاب لب',
        'التهاب اللب',
        'لب السن',
        'أقنية',
        'اقنية',
        'root canal',
        'pulpectomy',
      ].any(joined.contains) ||
      ['endo', 'rct'].any(hasWord)) {
    result.add(ToothConditionMark.rootCanal);
  }
  if (['زرع', 'زرعة', 'زراعة', 'implant', 'غرسة'].any(joined.contains)) {
    result.add(ToothConditionMark.implant);
  }
  if ([
        'تاج',
        'تلبيس',
        'تلبيسة',
        'زيركون',
        'بورسلان',
        'خزف',
        'فينير',
        'جسر',
        'crown',
        'zircon',
        'bridge',
        'veneer',
      ].any(joined.contains) ||
      hasWord('cap')) {
    result.add(ToothConditionMark.crown);
  }
  if ([
        'تسوس',
        'نخر',
        'حشو',
        'حشوة',
        'كومبوزيت',
        'املغم',
        'أملغم',
        'ترميم',
        'caries',
        'decay',
        'cavity',
        'composite',
        'restor',
      ].any(joined.contains) ||
      ['fill', 'filling', 'filled'].any(hasWord)) {
    result.add(ToothConditionMark.cariesOrFilling);
  }
  return result;
}

class AnatomicalToothWidget extends StatelessWidget {
  final String toothNumber;
  final bool isUpper;
  final ToothVisualStatus status;
  final Set<ToothConditionMark> conditions;
  final bool selected;
  final double width;
  final double height;

  const AnatomicalToothWidget({
    super.key,
    required this.toothNumber,
    required this.isUpper,
    required this.status,
    required this.conditions,
    required this.selected,
    required this.width,
    required this.height,
  });

  @override
  Widget build(BuildContext context) {
    return CustomPaint(
      size: Size(width, height),
      painter: _AnatomicalToothPainter(
        toothNumber: toothNumber,
        isUpper: isUpper,
        status: status,
        conditions: conditions,
        selected: selected,
      ),
    );
  }
}

class _AnatomicalToothPainter extends CustomPainter {
  final String toothNumber;
  final bool isUpper;
  final ToothVisualStatus status;
  final Set<ToothConditionMark> conditions;
  final bool selected;

  _AnatomicalToothPainter({
    required this.toothNumber,
    required this.isUpper,
    required this.status,
    required this.conditions,
    required this.selected,
  });

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width;
    final h = size.height;
    final isMissing = conditions.contains(ToothConditionMark.missing);
    final isImplant = conditions.contains(ToothConditionMark.implant);
    final isCrown = conditions.contains(ToothConditionMark.crown);
    final hasEndo = conditions.contains(ToothConditionMark.rootCanal);
    final hasCaries = conditions.contains(ToothConditionMark.cariesOrFilling);
    final toothPos = toothNumber.length > 1 ? toothNumber[1] : '1';

    final fillColor = isMissing
        ? DentFlowColors.toothMissingFill
        : switch (status) {
            ToothVisualStatus.executed => DentFlowColors.cashEmeraldContainer,
            ToothVisualStatus.planned => DentFlowColors.lightBlue,
            ToothVisualStatus.diagnosed => DentFlowColors.amberContainer,
            ToothVisualStatus.healthy => Colors.white,
          };

    final strokeColor = isMissing
        ? DentFlowColors.toothEnamelOutline.withOpacity(0.7)
        : switch (status) {
            ToothVisualStatus.executed => DentFlowColors.cashEmerald,
            ToothVisualStatus.planned => DentFlowColors.blue,
            ToothVisualStatus.diagnosed => DentFlowColors.amberTertiary,
            ToothVisualStatus.healthy => DentFlowColors.toothEnamelOutline,
          };

    final strokeWidth = selected ? 2.1 : 1.1;

    canvas.save();
    if (isUpper) {
      canvas.translate(0, h);
      canvas.scale(1, -1);
    }

    final toothPath = _buildCanonicalLowerToothPath(w, h, toothPos);

    // Enamel fill with gentle vertical sheen
    canvas.drawPath(
      toothPath,
      Paint()
        ..shader = LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: [fillColor, fillColor.withOpacity(0.88)],
        ).createShader(Rect.fromLTWH(0, h * 0.06, w, h * 0.88)),
    );

    // Implant screw rendered on top of root fill
    if (isImplant && !isMissing) {
      _drawImplantFixture(canvas, w, h);
    }

    // Outline (dashed if missing)
    final outlinePaint = Paint()
      ..color = selected ? DentFlowColors.blue : strokeColor
      ..style = PaintingStyle.stroke
      ..strokeWidth = strokeWidth
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;
    if (isMissing) {
      _drawDashedPath(canvas, toothPath, outlinePaint, 4.0, 3.0);
    } else {
      canvas.drawPath(toothPath, outlinePaint);
    }

    // Occlusal groove on premolars & molars
    if (!isMissing && ['4', '5', '6', '7', '8'].contains(toothPos)) {
      canvas.drawLine(
        Offset(w * 0.30, h * 0.25),
        Offset(w * 0.70, h * 0.25),
        Paint()
          ..color = strokeColor.withOpacity(0.45)
          ..strokeWidth = 1.0
          ..strokeCap = StrokeCap.round,
      );
    }

    // Crown metallic teal rim
    if (isCrown && !isMissing) {
      final band = Path()
        ..moveTo(w * 0.16, h * 0.44)
        ..quadraticBezierTo(w * 0.50, h * 0.50, w * 0.84, h * 0.44);
      canvas.drawPath(
        band,
        Paint()
          ..color = DentFlowColors.toothCrownGold
          ..style = PaintingStyle.stroke
          ..strokeWidth = 2.0
          ..strokeCap = StrokeCap.round,
      );
      canvas.drawPath(
        toothPath,
        Paint()
          ..color = DentFlowColors.aqua.withOpacity(0.55)
          ..style = PaintingStyle.stroke
          ..strokeWidth = 1.5,
      );
    }

    // Endo root canal lines
    if (hasEndo && !isMissing) {
      final isMolar = ['6', '7', '8'].contains(toothPos);
      final endoPaint = Paint()
        ..color = DentFlowColors.toothEndoBlue
        ..strokeWidth = 1.5
        ..strokeCap = StrokeCap.round;
      if (isMolar) {
        canvas.drawLine(Offset(w * 0.36, h * 0.34), Offset(w * 0.30, h * 0.86), endoPaint);
        canvas.drawLine(Offset(w * 0.64, h * 0.34), Offset(w * 0.70, h * 0.86), endoPaint);
      } else {
        canvas.drawLine(Offset(w * 0.50, h * 0.34), Offset(w * 0.50, h * 0.88), endoPaint);
      }
    }

    // Caries / Filling dot
    if (hasCaries && !isMissing) {
      final dotColor = status == ToothVisualStatus.executed
          ? DentFlowColors.cashEmerald
          : DentFlowColors.toothCariesAmber;
      final radius = (w * 0.13).clamp(2.2, 4.8);
      canvas.drawCircle(
        Offset(w * 0.50, h * 0.25),
        radius,
        Paint()..color = dotColor,
      );
    }

    canvas.restore();

    // Red X overlay for missing / extracted teeth (never flipped)
    if (isMissing) {
      final padX = w * 0.18;
      final padY = h * 0.16;
      final xPaint = Paint()
        ..color = DentFlowColors.alertRed
        ..strokeWidth = 2.0
        ..strokeCap = StrokeCap.round;
      canvas.drawLine(Offset(padX, padY), Offset(w - padX, h - padY), xPaint);
      canvas.drawLine(Offset(w - padX, padY), Offset(padX, h - padY), xPaint);
    }
  }

  void _drawImplantFixture(Canvas canvas, double w, double h) {
    final cx = w / 2;
    final top = h * 0.48;
    final bottom = h * 0.90;
    final halfW = w * 0.14;
    final p = Paint()
      ..color = DentFlowColors.toothCrownGold
      ..strokeWidth = 1.4
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(Offset(cx, top), Offset(cx, bottom), p..strokeWidth = 1.9);
    p.strokeWidth = 1.3;
    const steps = 4;
    for (var i = 0; i < steps; i++) {
      final y = top + (bottom - top) * (i + 0.5) / steps;
      canvas.drawLine(Offset(cx - halfW, y), Offset(cx + halfW, y), p);
    }
  }

  void _drawDashedPath(
    Canvas canvas,
    Path path,
    Paint paint,
    double dashLen,
    double gapLen,
  ) {
    for (final metric in path.computeMetrics()) {
      var dist = 0.0;
      while (dist < metric.length) {
        final next = (dist + dashLen).clamp(0.0, metric.length);
        canvas.drawPath(metric.extractPath(dist, next), paint);
        dist += dashLen + gapLen;
      }
    }
  }

  Path _buildCanonicalLowerToothPath(double w, double h, String toothPos) {
    final midX = w * 0.50;
    final isMolar = ['6', '7', '8'].contains(toothPos);
    final isPremolar = ['4', '5'].contains(toothPos);
    final isCanine = toothPos == '3';
    final crownHalf = isMolar
        ? w * 0.42
        : isPremolar
            ? w * 0.36
            : isCanine
                ? w * 0.32
                : w * 0.29;
    final left = midX - crownHalf;
    final right = midX + crownHalf;

    final path = Path();
    if (isMolar) {
      path
        ..moveTo(left + crownHalf * 0.14, h * 0.48)
        ..cubicTo(left - w * 0.03, h * 0.26, left + w * 0.04, h * 0.08, left + crownHalf * 0.52, h * 0.08)
        ..quadraticBezierTo(midX, h * 0.15, right - crownHalf * 0.52, h * 0.08)
        ..cubicTo(right - w * 0.04, h * 0.08, right + w * 0.03, h * 0.26, right - crownHalf * 0.14, h * 0.48)
        ..quadraticBezierTo(right - crownHalf * 0.05, h * 0.78, right - crownHalf * 0.34, h * 0.93)
        ..quadraticBezierTo(midX + crownHalf * 0.16, h * 0.94, midX + crownHalf * 0.06, h * 0.72)
        ..quadraticBezierTo(midX, h * 0.58, midX - crownHalf * 0.06, h * 0.72)
        ..quadraticBezierTo(midX - crownHalf * 0.16, h * 0.94, left + crownHalf * 0.34, h * 0.93)
        ..quadraticBezierTo(left + crownHalf * 0.05, h * 0.78, left + crownHalf * 0.14, h * 0.48)
        ..close();
    } else if (isCanine) {
      path
        ..moveTo(left + crownHalf * 0.22, h * 0.46)
        ..cubicTo(left, h * 0.28, left + crownHalf * 0.30, h * 0.12, midX, h * 0.07)
        ..cubicTo(right - crownHalf * 0.30, h * 0.12, right, h * 0.28, right - crownHalf * 0.22, h * 0.46)
        ..cubicTo(right - crownHalf * 0.26, h * 0.74, midX + crownHalf * 0.24, h * 0.94, midX, h * 0.94)
        ..cubicTo(midX - crownHalf * 0.24, h * 0.94, left + crownHalf * 0.26, h * 0.74, left + crownHalf * 0.22, h * 0.46)
        ..close();
    } else if (isPremolar) {
      path
        ..moveTo(left + crownHalf * 0.22, h * 0.47)
        ..cubicTo(left, h * 0.26, left + crownHalf * 0.14, h * 0.09, midX - crownHalf * 0.18, h * 0.09)
        ..quadraticBezierTo(midX, h * 0.15, midX + crownHalf * 0.18, h * 0.09)
        ..cubicTo(right - crownHalf * 0.14, h * 0.09, right, h * 0.26, right - crownHalf * 0.22, h * 0.47)
        ..cubicTo(right - crownHalf * 0.20, h * 0.74, midX + crownHalf * 0.26, h * 0.92, midX, h * 0.92)
        ..cubicTo(midX - crownHalf * 0.26, h * 0.92, left + crownHalf * 0.20, h * 0.74, left + crownHalf * 0.22, h * 0.47)
        ..close();
    } else {
      path
        ..moveTo(left + crownHalf * 0.20, h * 0.46)
        ..cubicTo(left, h * 0.28, left + crownHalf * 0.04, h * 0.09, left + crownHalf * 0.34, h * 0.09)
        ..lineTo(right - crownHalf * 0.34, h * 0.09)
        ..cubicTo(right - crownHalf * 0.04, h * 0.09, right, h * 0.28, right - crownHalf * 0.20, h * 0.46)
        ..cubicTo(right - crownHalf * 0.28, h * 0.74, midX + crownHalf * 0.22, h * 0.92, midX, h * 0.92)
        ..cubicTo(midX - crownHalf * 0.22, h * 0.92, left + crownHalf * 0.28, h * 0.74, left + crownHalf * 0.20, h * 0.46)
        ..close();
    }
    return path;
  }

  @override
  bool shouldRepaint(covariant _AnatomicalToothPainter old) =>
      old.toothNumber != toothNumber ||
      old.isUpper != isUpper ||
      old.status != status ||
      old.selected != selected ||
      old.conditions.length != conditions.length ||
      !old.conditions.containsAll(conditions);
}
