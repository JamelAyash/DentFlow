import 'package:dentflow/core/utils/clinic_formatters.dart';
import 'package:dentflow/core/utils/csv_helper.dart';
import 'package:dentflow/core/utils/whatsapp_helper.dart';
import 'package:dentflow/models/clinic_enums.dart';
import 'package:dentflow/models/clinic_models.dart';
import 'package:dentflow/services/clinic_repository.dart';
import 'package:dentflow/widgets/medical_alert_components.dart';
import 'package:dentflow/widgets/tooth_vector_canvas.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('Strict Syrian Phone Validation (+9639XXXXXXXX)', () {
    test('accepts valid +9639XXXXXXXX numbers and normalizes Arabic digits/spaces', () {
      expect(WhatsAppHelper.isValidSyrianMobile('+963936375337'), isTrue);
      expect(WhatsAppHelper.isValidSyrianMobile('+963 936 375 337'), isTrue);
      expect(WhatsAppHelper.isValidSyrianMobile('+963-944-123-456'), isTrue);
      expect(WhatsAppHelper.isValidSyrianMobile('+٩٦٣٩٣٦٣٧٥٣٣٧'), isTrue);
      expect(
        WhatsAppHelper.normalizePhoneInput('+٩٦٣ ٩٣٦-٣٧٥-٣٣٧'),
        equals('+963936375337'),
      );
    });

    test('rejects local 09..., missing +, wrong prefix, and wrong length', () {
      expect(WhatsAppHelper.isValidSyrianMobile('0936375337'), isFalse);
      expect(WhatsAppHelper.isValidSyrianMobile('963936375337'), isFalse);
      expect(WhatsAppHelper.isValidSyrianMobile('996'), isFalse);
      expect(WhatsAppHelper.isValidSyrianMobile('+963836375337'), isFalse);
      expect(WhatsAppHelper.isValidSyrianMobile('+96393637533'), isFalse);
      expect(WhatsAppHelper.isValidSyrianMobile('+9639363753370'), isFalse);
      expect(WhatsAppHelper.isValidSyrianMobile(''), isFalse);
    });
  });

  group('Appointment Overlap Detection', () {
    const baseApt = Appointment(
      id: 'apt_1',
      clinicId: 'c1',
      ownerId: 'u1',
      patientId: 'p1',
      patientName: 'Test Patient',
      appointmentDate: '2026-12-25',
      timeSlot: '10:00',
      procedureType: 'Checkup',
      status: 'scheduled',
    );

    test('detects same-date same-slot overlap excluding cancelled and self', () {
      expect(
        ClinicRepository.hasAppointmentOverlap(
          appointments: [baseApt],
          dateIso: '2026-12-25',
          timeSlot: '10:00',
        ),
        isTrue,
      );
      expect(
        ClinicRepository.hasAppointmentOverlap(
          appointments: [baseApt],
          existingId: 'apt_1',
          dateIso: '2026-12-25',
          timeSlot: '10:00',
        ),
        isFalse,
      );
      expect(
        ClinicRepository.hasAppointmentOverlap(
          appointments: [baseApt.copyWith(status: AppointmentStatus.cancelled.key)],
          dateIso: '2026-12-25',
          timeSlot: '10:00',
        ),
        isFalse,
      );
      expect(
        ClinicRepository.hasAppointmentOverlap(
          appointments: [baseApt],
          dateIso: '2026-12-25',
          timeSlot: '10:30',
        ),
        isFalse,
      );
    });
  });

  group('Payment Idempotency Key', () {
    test('produces same key inside 15s window and different outside', () {
      final k1 = ClinicRepository.buildPaymentIdempotencyKey(
        patientId: 'p1',
        amountSyp: 250000,
        method: PaymentMethod.shamCash,
        referenceCode: 'REF-100',
        nowMillis: 30000,
      );
      final k2 = ClinicRepository.buildPaymentIdempotencyKey(
        patientId: 'p1',
        amountSyp: 250000,
        method: PaymentMethod.shamCash,
        referenceCode: ' REF-100 ',
        nowMillis: 44999,
      );
      final k3 = ClinicRepository.buildPaymentIdempotencyKey(
        patientId: 'p1',
        amountSyp: 250000,
        method: PaymentMethod.shamCash,
        referenceCode: 'REF-100',
        nowMillis: 45000,
      );
      expect(k1, equals(k2));
      expect(k1, isNot(equals(k3)));
    });
  });

  group('Odontogram Condition Detection', () {
    test('classifies Arabic and English clinical terms accurately', () {
      expect(
        detectToothConditions(['تلبيسة زيركون']),
        equals({ToothConditionMark.crown}),
      );
      expect(
        detectToothConditions(['سحب عصب و حشوة كومبوزيت']),
        containsAll([
          ToothConditionMark.rootCanal,
          ToothConditionMark.cariesOrFilling,
        ]),
      );
      expect(
        detectToothConditions(['Extracted missing tooth']),
        equals({ToothConditionMark.missing}),
      );
      expect(
        detectToothConditions(['Titanium implant']),
        equals({ToothConditionMark.implant}),
      );
    });
  });

  group('Medical Alerts Extraction', () {
    test('detects allergies, blood thinners, chronic conditions, and pregnancy', () {
      final summary = extractMedicalAlerts(
        'حساسية بنسلين، بنج',
        'ضغط دم، سكري، مميعات دم، حمل',
      );
      expect(summary.hasCritical, isTrue);
      expect(
        summary.detectedTags,
        containsAll([
          MedicalRiskTag.penicillinAllergy,
          MedicalRiskTag.anestheticAllergy,
          MedicalRiskTag.bloodThinners,
          MedicalRiskTag.hypertension,
          MedicalRiskTag.diabetes,
          MedicalRiskTag.pregnancy,
        ]),
      );
    });
  });

  group('CSV Export & Import Validation', () {
    test('exports UTF-8 BOM and rejects local 09... phones on import', () {
      const existing = Patient(
        id: 'p1',
        clinicId: 'c1',
        ownerId: 'u1',
        fileNumber: 'DF-001',
        fullName: 'سارة أحمد',
        phone: '+963936375337',
        age: 29,
        gender: 'female',
      );
      final csv = ClinicCsvHelper.exportPatientsToExcelCsv([existing]);
      expect(csv.startsWith('\uFEFF'), isTrue);

      const incoming = 'fileNumber,fullName,phone,age,gender,allergies,medicalNotes\n'
          'DF-002,أحمد علي,+963944112233,34,male,بنسلين,\n'
          'DF-003,منى خالد,0936375337,25,female,,\n'
          'DF-004,مكرر,+963936375337,29,female,,\n';
      final preview =
          ClinicCsvHelper.parseAndValidatePatientsCsv(incoming, [existing]);
      expect(preview.validRows.length, equals(1));
      expect(preview.errorRows.length, equals(1));
      expect(preview.duplicateRows.length, equals(1));
    });
  });

  group('Formatters', () {
    test('formats SYP compactly and checks date ranges', () {
      expect(SypFormatter.formatCompact(1500000, isAr: false), equals('1.5 M'));
      expect(SypFormatter.formatCompact(250000, isAr: false), equals('250K'));
      expect(
        ClinicDateUtils.isDateInRange('2026-12-10', '2026-12-01', '2026-12-31'),
        isTrue,
      );
      expect(
        ClinicDateUtils.isDateInRange('2026-11-30', '2026-12-01', '2026-12-31'),
        isFalse,
      );
      expect(
        ClinicDateUtils.formatTime12hAr('14:30', isAr: false),
        equals('2:30 PM'),
      );
    });
  });
}
