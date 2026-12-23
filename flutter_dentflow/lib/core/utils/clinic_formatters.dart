import 'package:intl/intl.dart';

class ClinicDateUtils {
  ClinicDateUtils._();

  static final DateFormat _isoDate = DateFormat('yyyy-MM-dd', 'en_US');
  static final DateFormat _dateTime = DateFormat('yyyy-MM-dd HH:mm', 'en_US');

  static String todayIso() => _isoDate.format(DateTime.now());

  static String offsetIso(int daysOffset) =>
      _isoDate.format(DateTime.now().add(Duration(days: daysOffset)));

  static String formatDateTimeMillis(int millis, String notRecordedLabel) {
    if (millis <= 0) return notRecordedLabel;
    return _dateTime.format(DateTime.fromMillisecondsSinceEpoch(millis));
  }

  static String formatArabicDateShort(String isoDate, {bool isAr = true}) {
    if (isoDate == todayIso()) return isAr ? 'اليوم' : 'Today';
    if (isoDate == offsetIso(1)) return isAr ? 'غداً' : 'Tomorrow';
    if (isoDate == offsetIso(-1)) return isAr ? 'أمس' : 'Yesterday';
    try {
      final parsed = _isoDate.parseStrict(isoDate);
      return DateFormat('EEE d MMM', isAr ? 'ar' : 'en_US').format(parsed);
    } catch (_) {
      return isoDate;
    }
  }

  static String formatArabicDateLong(String isoDate, {bool isAr = true}) {
    try {
      final parsed = _isoDate.parseStrict(isoDate);
      return DateFormat('d MMMM yyyy', isAr ? 'ar' : 'en_US').format(parsed);
    } catch (_) {
      return isoDate;
    }
  }

  static String formatTime12hAr(String time24, {bool isAr = true}) {
    final parts = time24.split(':');
    if (parts.length != 2) return time24;
    final hour = int.tryParse(parts[0]);
    if (hour == null) return time24;
    final minute = parts[1].padLeft(2, '0');
    final isPm = hour >= 12;
    final hour12 = hour == 0 ? 12 : (hour > 12 ? hour - 12 : hour);
    final suffix = isAr ? (isPm ? 'م' : 'ص') : (isPm ? 'PM' : 'AM');
    return '$hour12:$minute $suffix';
  }

  static bool isDateInRange(String isoDate, String startIso, String endIso) {
    if (isoDate.length < 10) return false;
    return isoDate.compareTo(startIso) >= 0 && isoDate.compareTo(endIso) <= 0;
  }

  static String formatDurationMinutes(int minutes, bool isAr) {
    if (minutes < 60) return isAr ? '$minutes دقيقة' : '$minutes min';
    final h = minutes ~/ 60;
    final m = minutes % 60;
    return isAr ? '$h س و $m د' : '${h}h ${m}m';
  }
}

class SypFormatter {
  SypFormatter._();

  static final NumberFormat _nf = NumberFormat.decimalPattern('en_US');

  static String format(int amountSyp, {bool isAr = true}) =>
      '${_nf.format(amountSyp)} ${isAr ? 'ل.س' : 'SYP'}';

  static String formatCompact(int amountSyp, {bool isAr = true}) {
    final absVal = amountSyp.abs();
    final sign = amountSyp < 0 ? '-' : '';
    if (absVal >= 1000000) {
      final m = absVal / 1000000.0;
      final rounded = (m % 1.0 == 0.0) ? m.toInt().toString() : m.toStringAsFixed(1);
      return '$sign$rounded ${isAr ? 'مليون' : 'M'}';
    }
    if (absVal >= 1000) {
      return '$sign${_nf.format(absVal ~/ 1000)}${isAr ? ' ألف' : 'K'}';
    }
    return '$sign$absVal';
  }
}
