import 'package:flutter/material.dart';

/// Official DentFlow Visual Identity Tokens (exact parity with Color.kt & BRAND_IDENTITY.md).
class DentFlowColors {
  DentFlowColors._();

  // Brand Core
  static const Color navy = Color(0xFF082B63);
  static const Color blue = Color(0xFF087BC1);
  static const Color aqua = Color(0xFF12C6D0);
  static const Color softWhite = Color(0xFFF4F8FC);
  static const Color lightBlue = Color(0xFFE6F7FF);
  static const Color aquaContainer = Color(0xFFDCF7F9);
  static const Color textGray = Color(0xFF4B5563);

  // Surfaces & Borders
  static const Color pureSurface = Color(0xFFFFFFFF);
  static const Color softSurfaceVariant = Color(0xFFEBF2F9);
  static const Color softOutline = Color(0xFFC7DAEC);
  static const Color subtleOutline = Color(0xFFDDE8F3);

  // Ink
  static const Color inkPrimary = navy;
  static const Color inkSecondary = textGray;
  static const Color inkMuted = Color(0xFF6B7C93);

  // Semantic Domain Accents
  static const Color cashEmerald = Color(0xFF059669);
  static const Color cashEmeraldContainer = Color(0xFFD1FAE5);
  static const Color shamCashIndigo = Color(0xFF4F46E5);
  static const Color shamCashIndigoContainer = Color(0xFFE0E7FF);
  static const Color amberTertiary = Color(0xFFD97706);
  static const Color amberContainer = Color(0xFFFEF3C7);
  static const Color onAmberContainer = Color(0xFF78350F);
  static const Color alertRed = Color(0xFFDC2626);
  static const Color alertRedContainer = Color(0xFFFEE2E2);

  // Appointment Status Colors
  static const Color statusScheduled = blue;
  static const Color statusScheduledContainer = lightBlue;
  static const Color statusCheckedIn = amberTertiary;
  static const Color statusCheckedInContainer = amberContainer;
  static const Color statusInProgress = aqua;
  static const Color statusInProgressContainer = aquaContainer;
  static const Color statusCompleted = cashEmerald;
  static const Color statusCompletedContainer = cashEmeraldContainer;
  static const Color statusCancelled = alertRed;
  static const Color statusCancelledContainer = alertRedContainer;

  // Pastel KPI Card Tokens
  static const Color kpiBlueTint = Color(0xFFEBF4FF);
  static const Color kpiAquaTint = Color(0xFFE5FAF7);
  static const Color kpiLavenderTint = Color(0xFFF0EEFF);
  static const Color kpiPeachTint = Color(0xFFFFF4E6);

  // Wave Backdrop Tokens
  static const Color waveDeep = Color(0xFF082B63);
  static const Color waveMid = Color(0xFF087BC1);
  static const Color waveAqua = Color(0xFF12C6D0);
  static const Color waveMist = Color(0xFFDDF1FC);

  // Odontogram Anatomical Tokens
  static const Color toothGumSoft = Color(0xFFFBE9EC);
  static const Color toothGumBorder = Color(0xFFF0CBD2);
  static const Color toothEnamelOutline = Color(0xFFB5C7DA);
  static const Color toothEndoBlue = Color(0xFF087BC1);
  static const Color toothCrownGold = Color(0xFF0F766E);
  static const Color toothCariesAmber = Color(0xFFD97706);
  static const Color toothMissingFill = Color(0xFFF1F5F9);
}
