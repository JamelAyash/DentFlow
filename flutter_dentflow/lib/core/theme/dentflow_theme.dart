import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

import '../i18n/app_strings.dart';
import 'dentflow_colors.dart';

class DentFlowTheme {
  DentFlowTheme._();

  static ThemeData light(AppLanguage language) {
    final baseScheme = ColorScheme.fromSeed(
      seedColor: DentFlowColors.blue,
      brightness: Brightness.light,
      primary: DentFlowColors.blue,
      onPrimary: Colors.white,
      primaryContainer: DentFlowColors.lightBlue,
      onPrimaryContainer: DentFlowColors.navy,
      secondary: DentFlowColors.aqua,
      onSecondary: DentFlowColors.navy,
      secondaryContainer: DentFlowColors.aquaContainer,
      onSecondaryContainer: DentFlowColors.navy,
      tertiary: DentFlowColors.amberTertiary,
      onTertiary: Colors.white,
      tertiaryContainer: DentFlowColors.amberContainer,
      onTertiaryContainer: DentFlowColors.onAmberContainer,
      error: DentFlowColors.alertRed,
      onError: Colors.white,
      errorContainer: DentFlowColors.alertRedContainer,
      onErrorContainer: DentFlowColors.alertRed,
      surface: DentFlowColors.pureSurface,
      onSurface: DentFlowColors.navy,
      onSurfaceVariant: DentFlowColors.textGray,
      outline: DentFlowColors.softOutline,
      outlineVariant: DentFlowColors.subtleOutline,
    );

    final baseText = ThemeData(useMaterial3: true, brightness: Brightness.light).textTheme;
    final textTheme = (language == AppLanguage.ar
            ? GoogleFonts.tajawalTextTheme(baseText)
            : GoogleFonts.interTextTheme(baseText))
        .apply(
      bodyColor: DentFlowColors.navy,
      displayColor: DentFlowColors.navy,
    );

    return ThemeData(
      useMaterial3: true,
      brightness: Brightness.light,
      colorScheme: baseScheme,
      scaffoldBackgroundColor: DentFlowColors.softWhite,
      textTheme: textTheme,
      appBarTheme: const AppBarTheme(
        backgroundColor: DentFlowColors.softWhite,
        foregroundColor: DentFlowColors.navy,
        elevation: 0,
        scrolledUnderElevation: 0,
      ),
      dividerTheme: const DividerThemeData(
        color: DentFlowColors.subtleOutline,
        thickness: 1,
        space: 1,
      ),
      floatingActionButtonTheme: FloatingActionButtonThemeData(
        backgroundColor: DentFlowColors.blue,
        foregroundColor: Colors.white,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        backgroundColor: DentFlowColors.navy,
        contentTextStyle: textTheme.bodyMedium?.copyWith(color: Colors.white),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
      ),
      navigationBarTheme: NavigationBarThemeData(
        backgroundColor: DentFlowColors.pureSurface,
        indicatorColor: DentFlowColors.kpiBlueTint,
        elevation: 0,
        labelTextStyle: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return textTheme.labelSmall?.copyWith(
            color: selected ? DentFlowColors.blue : DentFlowColors.inkMuted,
            fontWeight: selected ? FontWeight.bold : FontWeight.w500,
          );
        }),
        iconTheme: WidgetStateProperty.resolveWith((states) {
          final selected = states.contains(WidgetState.selected);
          return IconThemeData(
            color: selected ? DentFlowColors.blue : DentFlowColors.inkMuted,
            size: 22,
          );
        }),
      ),
    );
  }
}

/// Shared DentFlow InputDecoration for consistent outlined text fields.
InputDecoration dentFlowInputDecoration({
  String? labelText,
  String? hintText,
  String? errorText,
  Widget? prefixIcon,
  Widget? suffixIcon,
  bool isDense = false,
}) {
  return InputDecoration(
    labelText: labelText,
    hintText: hintText,
    errorText: errorText,
    errorMaxLines: 2,
    prefixIcon: prefixIcon,
    suffixIcon: suffixIcon,
    isDense: isDense,
    filled: true,
    fillColor: DentFlowColors.pureSurface,
    contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 13),
    border: OutlineInputBorder(
      borderRadius: BorderRadius.circular(12),
      borderSide: const BorderSide(color: DentFlowColors.subtleOutline),
    ),
    enabledBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(12),
      borderSide: const BorderSide(color: DentFlowColors.subtleOutline),
    ),
    focusedBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(12),
      borderSide: const BorderSide(color: DentFlowColors.blue, width: 1.5),
    ),
    errorBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(12),
      borderSide: const BorderSide(color: DentFlowColors.alertRed, width: 1.2),
    ),
    focusedErrorBorder: OutlineInputBorder(
      borderRadius: BorderRadius.circular(12),
      borderSide: const BorderSide(color: DentFlowColors.alertRed, width: 1.5),
    ),
  );
}
