import 'dart:convert';

import '../../models/clinic_models.dart';
import 'clinic_formatters.dart';

class ClinicBackupHelper {
  ClinicBackupHelper._();

  static const String _utf8Bom = '\uFEFF';

  static String exportFinanceReportCsv({
    required List<Payment> payments,
    required List<ClinicExpense> expenses,
    required List<ClinicInvoice> invoices,
    required String startIso,
    required String endIso,
  }) {
    final sb = StringBuffer()
      ..write(_utf8Bom)
      ..writeln('type,date,titleOrPatient,methodOrStatus,amountSyp,notes');

    for (final p in payments) {
      if (ClinicDateUtils.isDateInRange(p.recordedDate, startIso, endIso)) {
        sb.writeln([
          'PAYMENT',
          p.recordedDate,
          _escape(p.patientName),
          p.method,
          p.amountSyp.toString(),
          _escape(p.notes),
        ].join(','));
      }
    }
    for (final e in expenses) {
      if (ClinicDateUtils.isDateInRange(e.expenseDate, startIso, endIso)) {
        sb.writeln([
          'EXPENSE',
          e.expenseDate,
          _escape(e.title),
          '${e.method}/${e.paymentStatus}',
          e.amountSyp.toString(),
          _escape(e.notes),
        ].join(','));
      }
    }
    for (final inv in invoices) {
      if (ClinicDateUtils.isDateInRange(inv.invoiceDate, startIso, endIso)) {
        sb.writeln([
          'INVOICE',
          inv.invoiceDate,
          _escape('${inv.invoiceNumber} - ${inv.patientName}'),
          inv.status,
          inv.totalSyp.toString(),
          _escape(inv.description),
        ].join(','));
      }
    }
    return sb.toString();
  }

  static String buildClinicBackupJson({
    required Clinic clinic,
    required List<Patient> patients,
    required List<Appointment> appointments,
    required List<DiagnosisRecord> diagnoses,
    required List<TreatmentPlan> treatmentPlans,
    required List<Treatment> treatments,
    required List<Payment> payments,
    required List<ClinicExpense> expenses,
    required List<ClinicInvoice> invoices,
    required List<InventoryItem> inventory,
    required List<PurchaseRecord> purchases,
  }) {
    final map = <String, dynamic>{
      'schemaVersion': 1,
      'exportedAt': DateTime.now().toIso8601String(),
      'clinic': clinic.toMap(),
      'patients': patients.map((e) => e.toMap()).toList(),
      'appointments': appointments.map((e) => e.toMap()).toList(),
      'diagnoses': diagnoses.map((e) => e.toMap()).toList(),
      'treatmentPlans': treatmentPlans.map((e) => e.toMap()).toList(),
      'treatments': treatments.map((e) => e.toMap()).toList(),
      'payments': payments.map((e) => e.toMap()).toList(),
      'expenses': expenses.map((e) => e.toMap()).toList(),
      'invoices': invoices.map((e) => e.toMap()).toList(),
      'inventory': inventory.map((e) => e.toMap()).toList(),
      'purchases': purchases.map((e) => e.toMap()).toList(),
    };
    return const JsonEncoder.withIndent('  ').convert(map);
  }

  static String _escape(String value) {
    final v = value.replaceAll('"', '""');
    if (v.contains(',') || v.contains('"') || v.contains('\n')) return '"$v"';
    return v;
  }
}
