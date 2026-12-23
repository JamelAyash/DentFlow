import '../../models/clinic_enums.dart';
import '../../models/clinic_models.dart';
import 'whatsapp_helper.dart';

class CsvImportRow {
  final int rowNumber;
  final String fileNumber;
  final String fullName;
  final String phone;
  final int age;
  final Gender gender;
  final String allergies;
  final String medicalNotes;
  final bool isDuplicate;
  final String? error;

  const CsvImportRow({
    required this.rowNumber,
    required this.fileNumber,
    required this.fullName,
    required this.phone,
    required this.age,
    required this.gender,
    required this.allergies,
    required this.medicalNotes,
    required this.isDuplicate,
    required this.error,
  });
}

class CsvImportPreview {
  final List<CsvImportRow> validRows;
  final List<CsvImportRow> duplicateRows;
  final List<CsvImportRow> errorRows;

  const CsvImportPreview({
    required this.validRows,
    required this.duplicateRows,
    required this.errorRows,
  });
}

class ClinicCsvHelper {
  ClinicCsvHelper._();

  static const String _utf8Bom = '\uFEFF';

  static String exportPatientsToExcelCsv(List<Patient> patients) {
    final sb = StringBuffer()
      ..write(_utf8Bom)
      ..writeln(
        'fileNumber,fullName,phone,age,gender,allergies,medicalNotes,archived,totalChargedSyp,totalPaidSyp',
      );
    for (final p in patients) {
      sb.writeln([
        _escape(p.fileNumber),
        _escape(p.fullName),
        _escape(p.phone),
        p.age.toString(),
        p.gender,
        _escape(p.allergies),
        _escape(p.medicalNotes),
        p.archived.toString(),
        p.totalChargedSyp.toString(),
        p.totalPaidSyp.toString(),
      ].join(','));
    }
    return sb.toString();
  }

  static CsvImportPreview parseAndValidatePatientsCsv(
    String rawContent,
    List<Patient> existingPatients,
  ) {
    final clean = rawContent.startsWith(_utf8Bom)
        ? rawContent.substring(1).trim()
        : rawContent.trim();
    if (clean.isEmpty) {
      return const CsvImportPreview(
        validRows: [],
        duplicateRows: [],
        errorRows: [],
      );
    }

    final lines = clean
        .split(RegExp(r'\r?\n'))
        .where((l) => l.trim().isNotEmpty)
        .toList();
    if (lines.isEmpty) {
      return const CsvImportPreview(
        validRows: [],
        duplicateRows: [],
        errorRows: [],
      );
    }

    final existingPhones = existingPatients
        .map((p) => _phoneKey(p.phone))
        .where((s) => s.isNotEmpty)
        .toSet();
    final existingFiles = existingPatients
        .map((p) => p.fileNumber.trim().toLowerCase())
        .where((s) => s.isNotEmpty)
        .toSet();
    final seenPhones = <String>{};

    final valid = <CsvImportRow>[];
    final duplicates = <CsvImportRow>[];
    final errors = <CsvImportRow>[];

    final firstLower = lines.first.toLowerCase();
    final startIdx =
        (firstLower.contains('fullname') || lines.first.contains('الاسم')) ? 1 : 0;

    for (var i = startIdx; i < lines.length; i++) {
      final cols = _parseCsvLine(lines[i]);
      final rowNum = i + 1;
      final fileNo = cols.isNotEmpty ? cols[0].trim() : '';
      final name = cols.length > 1 ? cols[1].trim() : '';
      final phoneRaw = cols.length > 2 ? cols[2].trim() : '';
      final phone = WhatsAppHelper.normalizePhoneInput(phoneRaw);
      final ageRaw = cols.length > 3 ? cols[3].trim() : '';
      final genderRaw = cols.length > 4 ? cols[4].trim().toLowerCase() : '';
      final allergies = cols.length > 5 ? cols[5].trim() : '';
      final notes = cols.length > 6 ? cols[6].trim() : '';

      final age = int.tryParse(ageRaw);
      Gender? gender;
      if (genderRaw == 'male' || genderRaw == 'm' || genderRaw == 'ذكر') {
        gender = Gender.male;
      } else if (genderRaw == 'female' ||
          genderRaw == 'f' ||
          genderRaw == 'أنثى' ||
          genderRaw == 'انثى' ||
          genderRaw.isEmpty) {
        gender = Gender.female;
      }

      String? err;
      if (name.length < 2) {
        err = 'الاسم مفقود أو قصير';
      } else if (!WhatsAppHelper.isValidSyrianMobile(phone)) {
        err = 'صيغة الرقم غير صحيحة — يجب أن تكون مثل: +963936375337';
      } else if (ageRaw.isNotEmpty && (age == null || age < 0 || age > 125)) {
        err = 'العمر غير صالح';
      } else if (gender == null) {
        err = 'الجنس غير معروف';
      }

      final key = _phoneKey(phone);
      final isDup = err == null &&
          (existingPhones.contains(key) ||
              seenPhones.contains(key) ||
              (fileNo.isNotEmpty &&
                  existingFiles.contains(fileNo.toLowerCase())));

      final row = CsvImportRow(
        rowNumber: rowNum,
        fileNumber: fileNo,
        fullName: name,
        phone: phone,
        age: age ?? 25,
        gender: gender ?? Gender.female,
        allergies: allergies,
        medicalNotes: notes,
        isDuplicate: isDup,
        error: err,
      );

      if (err != null) {
        errors.add(row);
      } else if (isDup) {
        duplicates.add(row);
      } else {
        seenPhones.add(key);
        valid.add(row);
      }
    }

    return CsvImportPreview(
      validRows: valid,
      duplicateRows: duplicates,
      errorRows: errors,
    );
  }

  static String _phoneKey(String raw) {
    final norm = WhatsAppHelper.normalizePhoneInput(raw);
    return norm.length > 9 ? norm.substring(norm.length - 9) : norm;
  }

  static String _escape(String value) {
    final escaped = value.replaceAll('"', '""');
    if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) {
      return '"$escaped"';
    }
    return escaped;
  }

  static List<String> _parseCsvLine(String line) {
    final result = <String>[];
    final cur = StringBuffer();
    var inQuotes = false;
    var i = 0;
    while (i < line.length) {
      final ch = line[i];
      if (ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"') {
        cur.write('"');
        i += 2;
        continue;
      } else if (ch == '"') {
        inQuotes = !inQuotes;
      } else if (ch == ',' && !inQuotes) {
        result.add(cur.toString());
        cur.clear();
      } else {
        cur.write(ch);
      }
      i++;
    }
    result.add(cur.toString());
    return result;
  }
}
