import 'package:url_launcher/url_launcher.dart';

import '../../models/clinic_models.dart';
import 'clinic_formatters.dart';

class WhatsAppHelper {
  WhatsAppHelper._();

  static final RegExp _syrianMobileRegex = RegExp(r'^\+9639\d{8}$');

  /// Converts Arabic-Indic & Eastern Arabic-Indic digits to ASCII and strips
  /// spaces/dashes/other characters, preserving a leading '+'.
  static String normalizePhoneInput(String rawPhone) {
    final trimmed = rawPhone.trim();
    final hasPlus = trimmed.startsWith('+');
    final buffer = StringBuffer();
    for (final rune in trimmed.runes) {
      if (rune >= 0x0660 && rune <= 0x0669) {
        buffer.writeCharCode(0x30 + (rune - 0x0660));
      } else if (rune >= 0x06F0 && rune <= 0x06F9) {
        buffer.writeCharCode(0x30 + (rune - 0x06F0));
      } else if (rune >= 0x30 && rune <= 0x39) {
        buffer.writeCharCode(rune);
      }
    }
    return hasPlus ? '+${buffer.toString()}' : buffer.toString();
  }

  /// Strict Syrian mobile validation: +9639XXXXXXXX ONLY.
  static bool isValidSyrianMobile(String rawPhone) =>
      _syrianMobileRegex.hasMatch(normalizePhoneInput(rawPhone));

  /// Keeps legacy numbers working for WhatsApp appointment reminders.
  static String? normalizePhoneForWhatsApp(String rawPhone) {
    if (rawPhone.trim().isEmpty) return null;
    final buffer = StringBuffer();
    for (final rune in rawPhone.runes) {
      if (rune >= 0x0660 && rune <= 0x0669) {
        buffer.writeCharCode(0x30 + (rune - 0x0660));
      } else if (rune >= 0x06F0 && rune <= 0x06F9) {
        buffer.writeCharCode(0x30 + (rune - 0x06F0));
      } else if (rune >= 0x30 && rune <= 0x39) {
        buffer.writeCharCode(rune);
      }
    }
    final asciiDigits = buffer.toString();
    if (asciiDigits.length < 8) return null;

    final withoutPrefix =
        asciiDigits.startsWith('00') ? asciiDigits.substring(2) : asciiDigits;

    if (withoutPrefix.startsWith('09') && withoutPrefix.length == 10) {
      return '963${withoutPrefix.substring(1)}';
    }
    if (withoutPrefix.startsWith('9') && withoutPrefix.length == 9) {
      return '963$withoutPrefix';
    }
    if (withoutPrefix.startsWith('9630') && withoutPrefix.length == 13) {
      return '963${withoutPrefix.substring(4)}';
    }
    if (withoutPrefix.startsWith('0') && withoutPrefix.length == 10) {
      return '963${withoutPrefix.substring(1)}';
    }
    return withoutPrefix;
  }

  static String buildAppointmentReminderMessage({
    required Appointment appointment,
    required String clinicName,
    required bool isAr,
  }) {
    final shortDate =
        ClinicDateUtils.formatArabicDateShort(appointment.appointmentDate, isAr: isAr);
    final longDate =
        ClinicDateUtils.formatArabicDateLong(appointment.appointmentDate, isAr: isAr);
    final isTodayOrTomorrow =
        appointment.appointmentDate == ClinicDateUtils.todayIso() ||
            appointment.appointmentDate == ClinicDateUtils.offsetIso(1);
    final dateText =
        (shortDate != longDate && isTodayOrTomorrow) ? '$shortDate ($longDate)' : longDate;
    final timeText =
        ClinicDateUtils.formatTime12hAr(appointment.timeSlot, isAr: isAr);
    final clinicLabel =
        clinicName.trim().isNotEmpty ? clinicName : (isAr ? 'عيادتنا' : 'our clinic');
    final patientLabel = appointment.patientName.trim().isNotEmpty
        ? appointment.patientName
        : (isAr ? 'المراجع الكريم' : 'valued patient');

    if (isAr) {
      final sb = StringBuffer()
        ..writeln('مرحباً $patientLabel،')
        ..writeln('نودّ تذكيركم بموعدكم في $clinicLabel:')
        ..writeln('📅 التاريخ: $dateText')
        ..writeln('⏰ الوقت: $timeText');
      if (appointment.procedureType.trim().isNotEmpty) {
        sb.writeln('🦷 الإجراء: ${appointment.procedureType}');
      }
      sb.write(
        'يرجى تأكيد حضوركم أو إبلاغنا في حال رغبتكم بتعديل الموعد. مع تمنياتنا لكم بالصحة والعافية.',
      );
      return sb.toString();
    } else {
      final sb = StringBuffer()
        ..writeln('Hello $patientLabel,')
        ..writeln('This is a friendly reminder for your appointment at $clinicLabel:')
        ..writeln('📅 Date: $dateText')
        ..writeln('⏰ Time: $timeText');
      if (appointment.procedureType.trim().isNotEmpty) {
        sb.writeln('🦷 Procedure: ${appointment.procedureType}');
      }
      sb.write(
        'Please confirm your attendance or let us know if you need to reschedule.',
      );
      return sb.toString();
    }
  }

  /// Launches WhatsApp with pre-filled reminder. Returns null on success, or localized error text.
  static Future<String?> openAppointmentReminder({
    required String rawPhone,
    required Appointment appointment,
    required String clinicName,
    required bool isAr,
  }) async {
    final normalized = normalizePhoneForWhatsApp(rawPhone);
    if (normalized == null) {
      return isAr
          ? 'لا يوجد رقم هاتف صالح مسجّل لهذا المريض'
          : 'No valid phone number saved for this patient';
    }
    final message = buildAppointmentReminderMessage(
      appointment: appointment,
      clinicName: clinicName,
      isAr: isAr,
    );
    final uri = Uri.parse(
      'https://wa.me/$normalized?text=${Uri.encodeComponent(message)}',
    );
    try {
      final launched = await launchUrl(uri, mode: LaunchMode.externalApplication);
      if (launched) return null;
    } catch (_) {
      // Handled below
    }
    return isAr
        ? 'تعذّر فتح واتساب على هذا الجهاز'
        : 'Could not open WhatsApp on this device';
  }
}
