import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../core/i18n/app_strings.dart';
import '../core/theme/dentflow_colors.dart';
import '../core/theme/dentflow_theme.dart';
import '../core/utils/clinic_formatters.dart';
import '../core/utils/whatsapp_helper.dart';
import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';
import 'medical_alert_components.dart';

// ---------------------------------------------------------------------------
// Shared Dialog Helpers
// ---------------------------------------------------------------------------

Widget _dialogTitle(String title, {String? subtitle}) {
  return Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    mainAxisSize: MainAxisSize.min,
    children: [
      Text(
        title,
        style: const TextStyle(
          color: DentFlowColors.navy,
          fontSize: 18,
          fontWeight: FontWeight.bold,
        ),
      ),
      if (subtitle != null && subtitle.isNotEmpty) ...[
        const SizedBox(height: 2),
        Text(
          subtitle,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: const TextStyle(
            color: DentFlowColors.textGray,
            fontSize: 12,
            fontWeight: FontWeight.normal,
          ),
        ),
      ],
    ],
  );
}

Widget _inlineErrorBanner(String message) {
  return Container(
    width: double.infinity,
    margin: const EdgeInsets.only(bottom: 12),
    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 9),
    decoration: BoxDecoration(
      color: DentFlowColors.alertRedContainer,
      borderRadius: BorderRadius.circular(12),
      border: Border.all(color: DentFlowColors.alertRed.withOpacity(0.35)),
    ),
    child: Row(
      children: [
        const Icon(
          Icons.error_outline,
          color: DentFlowColors.alertRed,
          size: 18,
        ),
        const SizedBox(width: 8),
        Expanded(
          child: Text(
            message,
            style: const TextStyle(
              color: DentFlowColors.alertRed,
              fontSize: 12,
              fontWeight: FontWeight.w600,
            ),
          ),
        ),
      ],
    ),
  );
}

List<Widget> _dialogActions({
  required BuildContext context,
  required String cancelLabel,
  required String saveLabel,
  required bool busy,
  required VoidCallback onSave,
}) {
  return [
    TextButton(
      onPressed: busy ? null : () => Navigator.of(context).pop(),
      child: Text(
        cancelLabel,
        style: const TextStyle(color: DentFlowColors.navy),
      ),
    ),
    FilledButton(
      onPressed: busy ? null : onSave,
      style: FilledButton.styleFrom(
        backgroundColor: DentFlowColors.blue,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
      ),
      child: busy
          ? const SizedBox(
              width: 18,
              height: 18,
              child: CircularProgressIndicator(
                strokeWidth: 2,
                color: Colors.white,
              ),
            )
          : Text(saveLabel),
    ),
  ];
}

// ---------------------------------------------------------------------------
// 1. Patient Form Dialog (strict +9639XXXXXXXX inline validation + presets)
// ---------------------------------------------------------------------------

class PatientFormDialog extends StatefulWidget {
  final Patient? existing;
  final AppStrings strings;
  final Future<String?> Function({
    Patient? existing,
    required String fullName,
    required String phone,
    required int age,
    required Gender gender,
    required String allergies,
    required String medicalNotes,
  }) onSubmit;

  const PatientFormDialog({
    super.key,
    this.existing,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<PatientFormDialog> createState() => _PatientFormDialogState();
}

class _PatientFormDialogState extends State<PatientFormDialog> {
  late final TextEditingController _nameCtrl;
  late final TextEditingController _phoneCtrl;
  late final TextEditingController _ageCtrl;
  late final TextEditingController _allergiesCtrl;
  late final TextEditingController _notesCtrl;
  late Gender _gender;
  String? _nameError;
  String? _phoneError;
  String? _bannerError;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    final p = widget.existing;
    _nameCtrl = TextEditingController(text: p?.fullName ?? '');
    _phoneCtrl = TextEditingController(text: p?.phone ?? '');
    _ageCtrl = TextEditingController(
      text: p != null && p.age > 0 ? p.age.toString() : '',
    );
    _allergiesCtrl = TextEditingController(text: p?.allergies ?? '');
    _notesCtrl = TextEditingController(text: p?.medicalNotes ?? '');
    _gender = Gender.fromKey(p?.gender);
  }

  @override
  void dispose() {
    _nameCtrl.dispose();
    _phoneCtrl.dispose();
    _ageCtrl.dispose();
    _allergiesCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    final name = _nameCtrl.text.trim();
    final normalizedPhone = WhatsAppHelper.normalizePhoneInput(_phoneCtrl.text);

    String? nameErr;
    String? phoneErr;
    if (name.length < 2) {
      nameErr = isAr
          ? 'يرجى إدخال اسم المريض (حرفين على الأقل)'
          : 'Enter patient name (at least 2 characters)';
    }
    if (!WhatsAppHelper.isValidSyrianMobile(normalizedPhone)) {
      phoneErr = isAr
          ? 'صيغة الرقم غير صحيحة — يجب أن تكون مثل: +963936375337'
          : 'Invalid format — must be like +963936375337';
    }

    if (nameErr != null || phoneErr != null) {
      setState(() {
        _nameError = nameErr;
        _phoneError = phoneErr;
        _bannerError = phoneErr ?? nameErr;
      });
      return;
    }

    final parsedAge = (int.tryParse(_ageCtrl.text.trim()) ?? 0).clamp(0, 125);
    setState(() {
      _saving = true;
      _nameError = null;
      _phoneError = null;
      _bannerError = null;
    });

    final err = await widget.onSubmit(
      existing: widget.existing,
      fullName: name,
      phone: normalizedPhone,
      age: parsedAge,
      gender: _gender,
      allergies: _allergiesCtrl.text.trim(),
      medicalNotes: _notesCtrl.text.trim(),
    );

    if (!mounted) return;
    if (err != null) {
      setState(() {
        _saving = false;
        _bannerError = err;
        if (err.contains('+963') || err.contains('الرقم')) {
          _phoneError = err;
        }
      });
    } else {
      Navigator.of(context).pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(
        widget.existing == null
            ? (isAr ? 'إضافة مريض جديد' : 'Add New Patient')
            : (isAr ? 'تعديل بيانات المريض' : 'Edit Patient'),
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (_bannerError != null) _inlineErrorBanner(_bannerError!),
            TextField(
              controller: _nameCtrl,
              textInputAction: TextInputAction.next,
              onChanged: (_) {
                if (_nameError != null) {
                  setState(() {
                    _nameError = null;
                    _bannerError = _phoneError;
                  });
                }
              },
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'الاسم الكامل *' : 'Full Name *',
                errorText: _nameError,
                prefixIcon: const Icon(Icons.person_outline, size: 20),
              ),
            ),
            const SizedBox(height: 10),
            Directionality(
              textDirection: TextDirection.ltr,
              child: TextField(
                controller: _phoneCtrl,
                keyboardType: TextInputType.phone,
                textInputAction: TextInputAction.next,
                onChanged: (_) {
                  if (_phoneError != null || _bannerError != null) {
                    setState(() {
                      _phoneError = null;
                      _bannerError = _nameError;
                    });
                  }
                },
                decoration: dentFlowInputDecoration(
                  labelText: isAr
                      ? 'رقم الهاتف (+963936375337) *'
                      : 'Phone (+963936375337) *',
                  hintText: '+963936375337',
                  errorText: _phoneError,
                  prefixIcon: const Icon(Icons.phone_outlined, size: 20),
                ),
              ),
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _ageCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'العمر' : 'Age',
                    ),
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: SegmentedButton<Gender>(
                    showSelectedIcon: false,
                    segments: [
                      ButtonSegment(
                        value: Gender.female,
                        label: Text(
                          Gender.female.label(isAr),
                          style: const TextStyle(fontSize: 12),
                        ),
                      ),
                      ButtonSegment(
                        value: Gender.male,
                        label: Text(
                          Gender.male.label(isAr),
                          style: const TextStyle(fontSize: 12),
                        ),
                      ),
                    ],
                    selected: {_gender},
                    onSelectionChanged: (sel) {
                      if (sel.isNotEmpty) {
                        setState(() => _gender = sel.first);
                      }
                    },
                  ),
                ),
              ],
            ),
            const SizedBox(height: 12),
            PatientMedicalPresetSelector(
              allergies: _allergiesCtrl.text,
              medicalNotes: _notesCtrl.text,
              isAr: isAr,
              onAllergiesChange: (v) => setState(() => _allergiesCtrl.text = v),
              onMedicalNotesChange: (v) => setState(() => _notesCtrl.text = v),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _allergiesCtrl,
              maxLines: 2,
              onChanged: (_) => setState(() {}),
              decoration: dentFlowInputDecoration(
                labelText: isAr
                    ? 'الحساسية الدوائية (اختياري)'
                    : 'Drug Allergies (optional)',
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _notesCtrl,
              maxLines: 2,
              onChanged: (_) => setState(() {}),
              decoration: dentFlowInputDecoration(
                labelText: isAr
                    ? 'ملاحظات طبية (اختياري)'
                    : 'Medical Notes (optional)',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 2. Appointment Form Dialog
// ---------------------------------------------------------------------------

class AppointmentFormDialog extends StatefulWidget {
  final Appointment? existing;
  final List<Patient> patients;
  final String? preselectedPatientId;
  final String? defaultDateIso;
  final AppStrings strings;
  final Future<String?> Function({
    Appointment? existing,
    required Patient patient,
    required String dateIso,
    required String timeSlot,
    required String procedureType,
    required AppointmentStatus status,
    required String notes,
  }) onSubmit;

  const AppointmentFormDialog({
    super.key,
    this.existing,
    required this.patients,
    this.preselectedPatientId,
    this.defaultDateIso,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<AppointmentFormDialog> createState() => _AppointmentFormDialogState();
}

class _AppointmentFormDialogState extends State<AppointmentFormDialog> {
  static const List<String> _timeSlots = [
    '09:00',
    '09:30',
    '10:00',
    '10:30',
    '11:00',
    '11:30',
    '12:00',
    '12:30',
    '13:00',
    '14:00',
    '14:30',
    '15:00',
    '15:30',
    '16:00',
    '16:30',
    '17:00',
    '17:30',
    '18:00',
    '19:00',
  ];

  late String? _selectedPatientId;
  late String _dateIso;
  late String _timeSlot;
  late AppointmentStatus _status;
  late final TextEditingController _procedureCtrl;
  late final TextEditingController _notesCtrl;
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    final apt = widget.existing;
    _selectedPatientId = apt?.patientId ??
        widget.preselectedPatientId ??
        (widget.patients.isNotEmpty ? widget.patients.first.id : null);
    _dateIso = apt?.appointmentDate ??
        widget.defaultDateIso ??
        ClinicDateUtils.todayIso();
    _timeSlot = (apt != null && _timeSlots.contains(apt.timeSlot))
        ? apt.timeSlot
        : '10:00';
    _status = AppointmentStatus.fromKey(apt?.status);
    _procedureCtrl = TextEditingController(text: apt?.procedureType ?? '');
    _notesCtrl = TextEditingController(text: apt?.notes ?? '');
  }

  @override
  void dispose() {
    _procedureCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _pickDate() async {
    DateTime initial = DateTime.now();
    try {
      initial = DateTime.parse(_dateIso);
    } catch (_) {}
    final picked = await showDatePicker(
      context: context,
      initialDate: initial,
      firstDate: DateTime.now().subtract(const Duration(days: 30)),
      lastDate: DateTime.now().add(const Duration(days: 365)),
    );
    if (picked != null && mounted) {
      final y = picked.year.toString().padLeft(4, '0');
      final m = picked.month.toString().padLeft(2, '0');
      final d = picked.day.toString().padLeft(2, '0');
      setState(() => _dateIso = '$y-$m-$d');
    }
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    Patient? patient;
    for (final p in widget.patients) {
      if (p.id == _selectedPatientId) {
        patient = p;
        break;
      }
    }
    if (patient == null) {
      setState(
        () => _error = isAr ? 'يرجى اختيار مريض أولاً' : 'Select a patient first',
      );
      return;
    }
    if (_procedureCtrl.text.trim().length < 2) {
      setState(
        () => _error = isAr ? 'يرجى تحديد نوع الإجراء' : 'Enter procedure type',
      );
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    final err = await widget.onSubmit(
      existing: widget.existing,
      patient: patient,
      dateIso: _dateIso,
      timeSlot: _timeSlot,
      procedureType: _procedureCtrl.text.trim(),
      status: _status,
      notes: _notesCtrl.text.trim(),
    );
    if (!mounted) return;
    if (err != null) {
      setState(() {
        _saving = false;
        _error = err;
      });
    } else {
      Navigator.of(context).pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(
        widget.existing == null
            ? s.bookNewAppointment
            : (isAr ? 'تعديل الموعد' : 'Edit Appointment'),
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            DropdownButtonFormField<String>(
              value: widget.patients.any((p) => p.id == _selectedPatientId)
                  ? _selectedPatientId
                  : null,
              isExpanded: true,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'المريض *' : 'Patient *',
              ),
              items: widget.patients
                  .map(
                    (p) => DropdownMenuItem<String>(
                      value: p.id,
                      child: Text(
                        p.fullName,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                  )
                  .toList(),
              onChanged: (v) => setState(() => _selectedPatientId = v),
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(
                  child: InkWell(
                    onTap: _pickDate,
                    borderRadius: BorderRadius.circular(12),
                    child: InputDecorator(
                      decoration: dentFlowInputDecoration(
                        labelText: isAr ? 'التاريخ' : 'Date',
                        prefixIcon: const Icon(
                          Icons.calendar_today_outlined,
                          size: 18,
                        ),
                      ),
                      child: Text(
                        ClinicDateUtils.formatArabicDateShort(
                          _dateIso,
                          isAr: isAr,
                        ),
                        style: const TextStyle(fontSize: 13),
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: DropdownButtonFormField<String>(
                    value: _timeSlot,
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'الوقت' : 'Time',
                    ),
                    items: _timeSlots
                        .map(
                          (slot) => DropdownMenuItem<String>(
                            value: slot,
                            child: Text(
                              ClinicDateUtils.formatTime12hAr(slot, isAr: isAr),
                              style: const TextStyle(fontSize: 13),
                            ),
                          ),
                        )
                        .toList(),
                    onChanged: (v) {
                      if (v != null) setState(() => _timeSlot = v);
                    },
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _procedureCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'نوع الإجراء *' : 'Procedure *',
                hintText: isAr ? 'فحص / حشوة / علاج عصب' : 'Exam / Filling',
              ),
            ),
            const SizedBox(height: 10),
            DropdownButtonFormField<AppointmentStatus>(
              value: _status,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'الحالة' : 'Status',
              ),
              items: AppointmentStatus.values
                  .map(
                    (st) => DropdownMenuItem<AppointmentStatus>(
                      value: st,
                      child: Text(st.label(isAr)),
                    ),
                  )
                  .toList(),
              onChanged: (v) {
                if (v != null) setState(() => _status = v);
              },
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _notesCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'ملاحظات (اختياري)' : 'Notes (optional)',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 3. Payment Form Dialog (Cash & Sham Cash only)
// ---------------------------------------------------------------------------

class PaymentFormDialog extends StatefulWidget {
  final List<Patient> patients;
  final String? preselectedPatientId;
  final AppStrings strings;
  final Future<void> Function({
    required Patient patient,
    required int amountSyp,
    required PaymentMethod method,
    required String referenceCode,
    required String notes,
  }) onSubmit;

  const PaymentFormDialog({
    super.key,
    required this.patients,
    this.preselectedPatientId,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<PaymentFormDialog> createState() => _PaymentFormDialogState();
}

class _PaymentFormDialogState extends State<PaymentFormDialog> {
  late String? _selectedPatientId;
  PaymentMethod _method = PaymentMethod.cash;
  final TextEditingController _amountCtrl = TextEditingController();
  final TextEditingController _refCtrl = TextEditingController();
  final TextEditingController _notesCtrl = TextEditingController();
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _selectedPatientId = widget.preselectedPatientId ??
        (widget.patients.isNotEmpty ? widget.patients.first.id : null);
  }

  @override
  void dispose() {
    _amountCtrl.dispose();
    _refCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    Patient? patient;
    for (final p in widget.patients) {
      if (p.id == _selectedPatientId) {
        patient = p;
        break;
      }
    }
    final amount = int.tryParse(_amountCtrl.text.trim()) ?? 0;
    if (patient == null) {
      setState(() => _error = isAr ? 'اختر المريض أولاً' : 'Select a patient');
      return;
    }
    if (amount <= 0) {
      setState(
        () => _error = isAr ? 'أدخل مبلغاً صحيحاً بالليرة' : 'Enter valid amount',
      );
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSubmit(
      patient: patient,
      amountSyp: amount,
      method: _method,
      referenceCode: _method == PaymentMethod.shamCash ? _refCtrl.text.trim() : '',
      notes: _notesCtrl.text.trim(),
    );
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(s.addPayment, subtitle: s.approvedMethodsSubtitle),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            DropdownButtonFormField<String>(
              value: widget.patients.any((p) => p.id == _selectedPatientId)
                  ? _selectedPatientId
                  : null,
              isExpanded: true,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'المريض *' : 'Patient *',
              ),
              items: widget.patients
                  .map(
                    (p) => DropdownMenuItem<String>(
                      value: p.id,
                      child: Text(
                        p.fullName,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                  )
                  .toList(),
              onChanged: (v) => setState(() => _selectedPatientId = v),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _amountCtrl,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'المبلغ (ل.س) *' : 'Amount (SYP) *',
                prefixIcon: const Icon(Icons.payments_outlined, size: 20),
              ),
            ),
            const SizedBox(height: 10),
            SegmentedButton<PaymentMethod>(
              showSelectedIcon: false,
              segments: [
                ButtonSegment(
                  value: PaymentMethod.cash,
                  icon: const Icon(Icons.attach_money, size: 16),
                  label: Text(s.cash),
                ),
                ButtonSegment(
                  value: PaymentMethod.shamCash,
                  icon: const Icon(Icons.account_balance_wallet_outlined, size: 16),
                  label: Text(s.shamCash),
                ),
              ],
              selected: {_method},
              onSelectionChanged: (sel) {
                if (sel.isNotEmpty) setState(() => _method = sel.first);
              },
            ),
            if (_method == PaymentMethod.shamCash) ...[
              const SizedBox(height: 10),
              TextField(
                controller: _refCtrl,
                decoration: dentFlowInputDecoration(
                  labelText: isAr
                      ? 'الرقم المرجعي لشام كاش (اختياري)'
                      : 'Sham Cash Ref # (optional)',
                ),
              ),
            ],
            const SizedBox(height: 10),
            TextField(
              controller: _notesCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'ملاحظات (اختياري)' : 'Notes (optional)',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 4. Diagnosis Form Dialog
// ---------------------------------------------------------------------------

class DiagnosisFormDialog extends StatefulWidget {
  final DiagnosisRecord? existing;
  final String? prefilledTooth;
  final AppStrings strings;
  final Future<void> Function({
    DiagnosisRecord? existing,
    required String toothNumber,
    required String findings,
    required String notes,
  }) onSubmit;

  const DiagnosisFormDialog({
    super.key,
    this.existing,
    this.prefilledTooth,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<DiagnosisFormDialog> createState() => _DiagnosisFormDialogState();
}

class _DiagnosisFormDialogState extends State<DiagnosisFormDialog> {
  late final TextEditingController _toothCtrl;
  late final TextEditingController _findingsCtrl;
  late final TextEditingController _notesCtrl;
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _toothCtrl = TextEditingController(
      text: widget.existing?.toothNumber ?? widget.prefilledTooth ?? '',
    );
    _findingsCtrl = TextEditingController(text: widget.existing?.findings ?? '');
    _notesCtrl = TextEditingController(text: widget.existing?.notes ?? '');
  }

  @override
  void dispose() {
    _toothCtrl.dispose();
    _findingsCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    if (_toothCtrl.text.trim().isEmpty ||
        _findingsCtrl.text.trim().length < 2) {
      setState(
        () => _error = isAr
            ? 'يرجى تعبئة رقم السن ونتائج التشخيص'
            : 'Enter tooth # and findings',
      );
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSubmit(
      existing: widget.existing,
      toothNumber: _toothCtrl.text.trim(),
      findings: _findingsCtrl.text.trim(),
      notes: _notesCtrl.text.trim(),
    );
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(
        widget.existing == null
            ? (isAr ? 'إضافة تشخيص' : 'Add Diagnosis')
            : (isAr ? 'تعديل التشخيص' : 'Edit Diagnosis'),
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            TextField(
              controller: _toothCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'رقم السن (FDI) *' : 'Tooth # (FDI) *',
                hintText: '11–48',
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _findingsCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'نتائج التشخيص *' : 'Findings *',
                hintText: isAr ? 'تسوس عميق / التهاب عصب' : 'Deep caries / Pulpitis',
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _notesCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'ملاحظات (اختياري)' : 'Notes (optional)',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 5. Treatment Plan Form Dialog
// ---------------------------------------------------------------------------

class TreatmentPlanFormDialog extends StatefulWidget {
  final String? prefilledTooth;
  final AppStrings strings;
  final Future<void> Function({
    required String title,
    required List<TreatmentPlanItem> items,
  }) onSubmit;

  const TreatmentPlanFormDialog({
    super.key,
    this.prefilledTooth,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<TreatmentPlanFormDialog> createState() => _TreatmentPlanFormDialogState();
}

class _TreatmentPlanFormDialogState extends State<TreatmentPlanFormDialog> {
  final TextEditingController _titleCtrl = TextEditingController();
  late final TextEditingController _toothCtrl;
  final TextEditingController _procCtrl = TextEditingController();
  final TextEditingController _costCtrl = TextEditingController();
  final List<TreatmentPlanItem> _items = [];
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _toothCtrl = TextEditingController(text: widget.prefilledTooth ?? '');
  }

  @override
  void dispose() {
    _titleCtrl.dispose();
    _toothCtrl.dispose();
    _procCtrl.dispose();
    _costCtrl.dispose();
    super.dispose();
  }

  void _addItem() {
    final tooth = _toothCtrl.text.trim();
    final proc = _procCtrl.text.trim();
    if (tooth.isEmpty || proc.isEmpty) return;
    final cost = int.tryParse(_costCtrl.text.trim()) ?? 0;
    setState(() {
      _items.add(
        TreatmentPlanItem(
          id: 'item_${DateTime.now().microsecondsSinceEpoch}',
          toothNumber: tooth,
          procedureName: proc,
          estimatedCostSyp: cost,
          status: PlanItemStatus.required.key,
        ),
      );
      _toothCtrl.clear();
      _procCtrl.clear();
      _costCtrl.clear();
      _error = null;
    });
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    if (_procCtrl.text.trim().isNotEmpty && _toothCtrl.text.trim().isNotEmpty) {
      _addItem();
    }
    if (_titleCtrl.text.trim().length < 2) {
      setState(() => _error = isAr ? 'أدخل عنوان الخطة' : 'Enter plan title');
      return;
    }
    if (_items.isEmpty) {
      setState(
        () => _error = isAr
            ? 'أضف بنداً علاجياً واحداً على الأقل'
            : 'Add at least one procedure item',
      );
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSubmit(title: _titleCtrl.text.trim(), items: _items);
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(
        isAr ? 'إنشاء خطة علاجية' : 'Create Treatment Plan',
        subtitle: s.activePlanLimitNote,
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            TextField(
              controller: _titleCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'عنوان الخطة *' : 'Plan Title *',
                hintText: isAr ? 'خطة ترميم شاملة' : 'Full restorative plan',
              ),
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                SizedBox(
                  width: 72,
                  child: TextField(
                    controller: _toothCtrl,
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'السن' : 'Tooth',
                      isDense: true,
                    ),
                  ),
                ),
                const SizedBox(width: 6),
                Expanded(
                  child: TextField(
                    controller: _procCtrl,
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'الإجراء' : 'Procedure',
                      isDense: true,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 8),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _costCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'التكلفة التقديرية (ل.س)' : 'Est. SYP',
                      isDense: true,
                    ),
                  ),
                ),
                const SizedBox(width: 6),
                IconButton.filled(
                  onPressed: _addItem,
                  style: IconButton.styleFrom(
                    backgroundColor: DentFlowColors.blue,
                  ),
                  tooltip: isAr ? 'إضافة بند' : 'Add item',
                  icon: const Icon(Icons.add, color: Colors.white),
                ),
              ],
            ),
            if (_items.isNotEmpty) ...[
              const SizedBox(height: 10),
              for (final item in _items)
                Container(
                  margin: const EdgeInsets.only(bottom: 5),
                  padding: const EdgeInsets.symmetric(
                    horizontal: 10,
                    vertical: 6,
                  ),
                  decoration: BoxDecoration(
                    color: DentFlowColors.softWhite,
                    borderRadius: BorderRadius.circular(10),
                  ),
                  child: Row(
                    children: [
                      Expanded(
                        child: Text(
                          '#${item.toothNumber} • ${item.procedureName} (${SypFormatter.formatCompact(item.estimatedCostSyp, isAr: isAr)})',
                          style: const TextStyle(fontSize: 12),
                        ),
                      ),
                      IconButton(
                        onPressed: () => setState(() => _items.remove(item)),
                        icon: const Icon(Icons.close, size: 16),
                      ),
                    ],
                  ),
                ),
            ],
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 6. Executed Treatment Form Dialog (with optional inventory deduction)
// ---------------------------------------------------------------------------

class TreatmentFormDialog extends StatefulWidget {
  final String? prefilledTooth;
  final List<InventoryItem> inventory;
  final AppStrings strings;
  final Future<void> Function({
    required String toothNumber,
    required String diagnosis,
    required String procedure,
    required int costSyp,
    required String notes,
    required List<ConsumedMaterialRequest> consumed,
  }) onSubmit;

  const TreatmentFormDialog({
    super.key,
    this.prefilledTooth,
    required this.inventory,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<TreatmentFormDialog> createState() => _TreatmentFormDialogState();
}

class _TreatmentFormDialogState extends State<TreatmentFormDialog> {
  late final TextEditingController _toothCtrl;
  final TextEditingController _diagCtrl = TextEditingController();
  final TextEditingController _procCtrl = TextEditingController();
  final TextEditingController _costCtrl = TextEditingController();
  final TextEditingController _notesCtrl = TextEditingController();
  String? _selectedInvId;
  int _consumeQty = 1;
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _toothCtrl = TextEditingController(text: widget.prefilledTooth ?? '');
  }

  @override
  void dispose() {
    _toothCtrl.dispose();
    _diagCtrl.dispose();
    _procCtrl.dispose();
    _costCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    if (_toothCtrl.text.trim().isEmpty ||
        _diagCtrl.text.trim().length < 2 ||
        _procCtrl.text.trim().length < 2) {
      setState(
        () => _error = isAr
            ? 'يرجى تعبئة رقم السن والتشخيص والإجراء'
            : 'Fill tooth #, diagnosis & procedure',
      );
      return;
    }
    final consumed = <ConsumedMaterialRequest>[];
    if (_selectedInvId != null && _consumeQty > 0) {
      for (final item in widget.inventory) {
        if (item.id == _selectedInvId) {
          consumed.add(
            ConsumedMaterialRequest(item: item, quantity: _consumeQty),
          );
          break;
        }
      }
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSubmit(
      toothNumber: _toothCtrl.text.trim(),
      diagnosis: _diagCtrl.text.trim(),
      procedure: _procCtrl.text.trim(),
      costSyp: int.tryParse(_costCtrl.text.trim()) ?? 0,
      notes: _notesCtrl.text.trim(),
      consumed: consumed,
    );
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    final availableInv = widget.inventory.where((i) => i.quantity > 0).toList();
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(isAr ? 'تسجيل علاج منفّذ' : 'Log Executed Treatment'),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            TextField(
              controller: _toothCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'رقم السن *' : 'Tooth # *',
                hintText: '11–48',
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _diagCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'التشخيص *' : 'Diagnosis *',
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _procCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'الإجراء المنفّذ *' : 'Procedure *',
                hintText: isAr ? 'حشوة تجميلية / سحب عصب' : 'Composite / RCT',
              ),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _costCtrl,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'التكلفة (ل.س)' : 'Cost (SYP)',
              ),
            ),
            if (availableInv.isNotEmpty) ...[
              const SizedBox(height: 12),
              Text(
                isAr ? 'خصم مادة مستهلكة (اختياري)' : 'Deduct material (optional)',
                style: const TextStyle(
                  color: DentFlowColors.navy,
                  fontSize: 12,
                  fontWeight: FontWeight.bold,
                ),
              ),
              const SizedBox(height: 6),
              DropdownButtonFormField<String?>(
                value: _selectedInvId,
                isExpanded: true,
                decoration: dentFlowInputDecoration(
                  labelText: isAr ? 'اختر المادة' : 'Select item',
                  isDense: true,
                ),
                items: [
                  DropdownMenuItem<String?>(
                    value: null,
                    child: Text(isAr ? 'بدون خصم' : 'None'),
                  ),
                  ...availableInv.map(
                    (i) => DropdownMenuItem<String?>(
                      value: i.id,
                      child: Text(
                        '${i.name} (${i.quantity} ${i.unit})',
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                  ),
                ],
                onChanged: (v) => setState(() => _selectedInvId = v),
              ),
              if (_selectedInvId != null) ...[
                const SizedBox(height: 6),
                Row(
                  children: [
                    Text(isAr ? 'الكمية:' : 'Qty:'),
                    IconButton(
                      onPressed: () {
                        if (_consumeQty > 1) {
                          setState(() => _consumeQty--);
                        }
                      },
                      icon: const Icon(Icons.remove_circle_outline),
                    ),
                    Text(
                      '$_consumeQty',
                      style: const TextStyle(fontWeight: FontWeight.bold),
                    ),
                    IconButton(
                      onPressed: () => setState(() => _consumeQty++),
                      icon: const Icon(Icons.add_circle_outline),
                    ),
                  ],
                ),
              ],
            ],
            const SizedBox(height: 10),
            TextField(
              controller: _notesCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'ملاحظات (اختياري)' : 'Notes (optional)',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 7. Expense Form Dialog
// ---------------------------------------------------------------------------

class ExpenseFormDialog extends StatefulWidget {
  final ClinicExpense? existing;
  final AppStrings strings;
  final Future<void> Function({
    ClinicExpense? existing,
    required String title,
    required ExpenseCategory category,
    required int amountSyp,
    required String paymentStatus,
    required PaymentMethod method,
    required String expenseDate,
    required String notes,
  }) onSubmit;

  const ExpenseFormDialog({
    super.key,
    this.existing,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<ExpenseFormDialog> createState() => _ExpenseFormDialogState();
}

class _ExpenseFormDialogState extends State<ExpenseFormDialog> {
  late final TextEditingController _titleCtrl;
  late final TextEditingController _amountCtrl;
  late final TextEditingController _notesCtrl;
  late ExpenseCategory _category;
  late PaymentMethod _method;
  late bool _isPaid;
  late String _dateIso;
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    final e = widget.existing;
    _titleCtrl = TextEditingController(text: e?.title ?? '');
    _amountCtrl = TextEditingController(
      text: e != null ? e.amountSyp.toString() : '',
    );
    _notesCtrl = TextEditingController(text: e?.notes ?? '');
    _category = ExpenseCategory.fromKey(e?.category);
    _method = PaymentMethod.fromKey(e?.method);
    _isPaid = e == null || e.paymentStatus == 'paid';
    _dateIso = e?.expenseDate ?? ClinicDateUtils.todayIso();
  }

  @override
  void dispose() {
    _titleCtrl.dispose();
    _amountCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    final amount = int.tryParse(_amountCtrl.text.trim()) ?? 0;
    if (_titleCtrl.text.trim().length < 2 || amount <= 0) {
      setState(
        () => _error =
            isAr ? 'أدخل بيان المصروف والمبلغ' : 'Enter title and amount',
      );
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSubmit(
      existing: widget.existing,
      title: _titleCtrl.text.trim(),
      category: _category,
      amountSyp: amount,
      paymentStatus: _isPaid ? 'paid' : 'unpaid',
      method: _method,
      expenseDate: _dateIso,
      notes: _notesCtrl.text.trim(),
    );
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(
        widget.existing == null
            ? s.addExpense
            : (isAr ? 'تعديل مصروف' : 'Edit Expense'),
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            TextField(
              controller: _titleCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'البيان *' : 'Title *',
              ),
            ),
            const SizedBox(height: 10),
            DropdownButtonFormField<ExpenseCategory>(
              value: _category,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'التصنيف' : 'Category',
              ),
              items: ExpenseCategory.values
                  .map(
                    (c) => DropdownMenuItem<ExpenseCategory>(
                      value: c,
                      child: Text(c.label(isAr)),
                    ),
                  )
                  .toList(),
              onChanged: (v) {
                if (v != null) setState(() => _category = v);
              },
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _amountCtrl,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'المبلغ (ل.س) *' : 'Amount (SYP) *',
              ),
            ),
            const SizedBox(height: 10),
            SegmentedButton<PaymentMethod>(
              showSelectedIcon: false,
              segments: [
                ButtonSegment(value: PaymentMethod.cash, label: Text(s.cash)),
                ButtonSegment(
                  value: PaymentMethod.shamCash,
                  label: Text(s.shamCash),
                ),
              ],
              selected: {_method},
              onSelectionChanged: (sel) {
                if (sel.isNotEmpty) setState(() => _method = sel.first);
              },
            ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: Text(
                _isPaid ? s.paid : s.unpaid,
                style: const TextStyle(fontSize: 13),
              ),
              value: _isPaid,
              onChanged: (v) => setState(() => _isPaid = v),
            ),
            TextField(
              controller: _notesCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'ملاحظات (اختياري)' : 'Notes (optional)',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 8. Invoice Form Dialog
// ---------------------------------------------------------------------------

class InvoiceFormDialog extends StatefulWidget {
  final List<Patient> patients;
  final AppStrings strings;
  final Future<void> Function({
    required Patient patient,
    required String description,
    required int totalSyp,
    required int paidSyp,
    required String invoiceDate,
    required String notes,
  }) onSubmit;

  const InvoiceFormDialog({
    super.key,
    required this.patients,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<InvoiceFormDialog> createState() => _InvoiceFormDialogState();
}

class _InvoiceFormDialogState extends State<InvoiceFormDialog> {
  String? _selectedPatientId;
  final TextEditingController _descCtrl = TextEditingController();
  final TextEditingController _totalCtrl = TextEditingController();
  final TextEditingController _paidCtrl = TextEditingController(text: '0');
  final TextEditingController _notesCtrl = TextEditingController();
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _selectedPatientId =
        widget.patients.isNotEmpty ? widget.patients.first.id : null;
  }

  @override
  void dispose() {
    _descCtrl.dispose();
    _totalCtrl.dispose();
    _paidCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    Patient? patient;
    for (final p in widget.patients) {
      if (p.id == _selectedPatientId) {
        patient = p;
        break;
      }
    }
    final total = int.tryParse(_totalCtrl.text.trim()) ?? 0;
    final paid = (int.tryParse(_paidCtrl.text.trim()) ?? 0).clamp(0, total);
    if (patient == null || _descCtrl.text.trim().length < 2 || total <= 0) {
      setState(
        () => _error = isAr
            ? 'اختر المريض وأدخل البيان والمبلغ الإجمالي'
            : 'Select patient, enter description & total',
      );
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSubmit(
      patient: patient,
      description: _descCtrl.text.trim(),
      totalSyp: total,
      paidSyp: paid,
      invoiceDate: ClinicDateUtils.todayIso(),
      notes: _notesCtrl.text.trim(),
    );
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(isAr ? 'إصدار فاتورة' : 'Create Invoice'),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            DropdownButtonFormField<String>(
              value: widget.patients.any((p) => p.id == _selectedPatientId)
                  ? _selectedPatientId
                  : null,
              isExpanded: true,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'المريض *' : 'Patient *',
              ),
              items: widget.patients
                  .map(
                    (p) => DropdownMenuItem<String>(
                      value: p.id,
                      child: Text(p.fullName, overflow: TextOverflow.ellipsis),
                    ),
                  )
                  .toList(),
              onChanged: (v) => setState(() => _selectedPatientId = v),
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _descCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'بيان الفاتورة *' : 'Description *',
              ),
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _totalCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'الإجمالي (ل.س)' : 'Total (SYP)',
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: TextField(
                    controller: _paidCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'المدفوع' : 'Paid',
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _notesCtrl,
              maxLines: 2,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'ملاحظات (اختياري)' : 'Notes (optional)',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 9. Inventory Item Form Dialog
// ---------------------------------------------------------------------------

class InventoryFormDialog extends StatefulWidget {
  final InventoryItem? existing;
  final AppStrings strings;
  final Future<void> Function({
    InventoryItem? existing,
    required String name,
    required InventoryCategory category,
    required int quantity,
    required String unit,
    required int minThreshold,
    required String supplier,
  }) onSubmit;

  const InventoryFormDialog({
    super.key,
    this.existing,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<InventoryFormDialog> createState() => _InventoryFormDialogState();
}

class _InventoryFormDialogState extends State<InventoryFormDialog> {
  late final TextEditingController _nameCtrl;
  late final TextEditingController _qtyCtrl;
  late final TextEditingController _unitCtrl;
  late final TextEditingController _minCtrl;
  late final TextEditingController _supplierCtrl;
  late InventoryCategory _category;
  String? _error;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    final item = widget.existing;
    _nameCtrl = TextEditingController(text: item?.name ?? '');
    _qtyCtrl = TextEditingController(text: (item?.quantity ?? 0).toString());
    _unitCtrl = TextEditingController(
      text: item?.unit ?? (widget.strings.isAr ? 'قطعة' : 'pcs'),
    );
    _minCtrl = TextEditingController(text: (item?.minThreshold ?? 5).toString());
    _supplierCtrl = TextEditingController(text: item?.supplier ?? '');
    _category = InventoryCategory.fromKey(item?.category);
  }

  @override
  void dispose() {
    _nameCtrl.dispose();
    _qtyCtrl.dispose();
    _unitCtrl.dispose();
    _minCtrl.dispose();
    _supplierCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final isAr = widget.strings.isAr;
    if (_nameCtrl.text.trim().length < 2) {
      setState(
        () => _error = isAr ? 'يرجى إدخال اسم المادة' : 'Enter item name',
      );
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSubmit(
      existing: widget.existing,
      name: _nameCtrl.text.trim(),
      category: _category,
      quantity: int.tryParse(_qtyCtrl.text.trim()) ?? 0,
      unit: _unitCtrl.text.trim().isEmpty
          ? (isAr ? 'قطعة' : 'pcs')
          : _unitCtrl.text.trim(),
      minThreshold: int.tryParse(_minCtrl.text.trim()) ?? 5,
      supplier: _supplierCtrl.text.trim(),
    );
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(
        widget.existing == null ? s.addInventoryItem : s.editInventoryItem,
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            TextField(
              controller: _nameCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'اسم المادة *' : 'Item Name *',
              ),
            ),
            const SizedBox(height: 10),
            DropdownButtonFormField<InventoryCategory>(
              value: _category,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'التصنيف' : 'Category',
              ),
              items: InventoryCategory.values
                  .map(
                    (c) => DropdownMenuItem<InventoryCategory>(
                      value: c,
                      child: Text(c.label(isAr)),
                    ),
                  )
                  .toList(),
              onChanged: (v) {
                if (v != null) setState(() => _category = v);
              },
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _qtyCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'الكمية' : 'Qty',
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: TextField(
                    controller: _unitCtrl,
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'الوحدة' : 'Unit',
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _minCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: s.alertThresholdLabel,
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: TextField(
                    controller: _supplierCtrl,
                    decoration: dentFlowInputDecoration(
                      labelText: s.supplierLabel,
                    ),
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 10. Purchase Form Dialog
// ---------------------------------------------------------------------------

class PurchaseFormDialog extends StatefulWidget {
  final InventoryItem item;
  final AppStrings strings;
  final Future<void> Function({
    required InventoryItem item,
    required int quantity,
    required int unitCostSyp,
    required String supplier,
    required PaymentMethod method,
    required bool logAsExpense,
    required String notes,
  }) onSubmit;

  const PurchaseFormDialog({
    super.key,
    required this.item,
    required this.strings,
    required this.onSubmit,
  });

  @override
  State<PurchaseFormDialog> createState() => _PurchaseFormDialogState();
}

class _PurchaseFormDialogState extends State<PurchaseFormDialog> {
  final TextEditingController _qtyCtrl = TextEditingController(text: '1');
  final TextEditingController _unitCostCtrl = TextEditingController();
  late final TextEditingController _supplierCtrl;
  final TextEditingController _notesCtrl = TextEditingController();
  PaymentMethod _method = PaymentMethod.cash;
  bool _logAsExpense = true;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _supplierCtrl = TextEditingController(text: widget.item.supplier);
  }

  @override
  void dispose() {
    _qtyCtrl.dispose();
    _unitCostCtrl.dispose();
    _supplierCtrl.dispose();
    _notesCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final qty = int.tryParse(_qtyCtrl.text.trim()) ?? 0;
    if (qty <= 0) return;
    setState(() => _saving = true);
    await widget.onSubmit(
      item: widget.item,
      quantity: qty,
      unitCostSyp: int.tryParse(_unitCostCtrl.text.trim()) ?? 0,
      supplier: _supplierCtrl.text.trim(),
      method: _method,
      logAsExpense: _logAsExpense,
      notes: _notesCtrl.text.trim(),
    );
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(
        isAr ? 'تسجيل شراء مخزون' : 'Log Purchase',
        subtitle: widget.item.name,
      ),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _qtyCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'الكمية المشتراة' : 'Qty',
                    ),
                  ),
                ),
                const SizedBox(width: 8),
                Expanded(
                  child: TextField(
                    controller: _unitCostCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: dentFlowInputDecoration(
                      labelText: isAr ? 'سعر الوحدة (ل.س)' : 'Unit SYP',
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 10),
            TextField(
              controller: _supplierCtrl,
              decoration: dentFlowInputDecoration(labelText: s.supplierLabel),
            ),
            const SizedBox(height: 10),
            SegmentedButton<PaymentMethod>(
              showSelectedIcon: false,
              segments: [
                ButtonSegment(value: PaymentMethod.cash, label: Text(s.cash)),
                ButtonSegment(
                  value: PaymentMethod.shamCash,
                  label: Text(s.shamCash),
                ),
              ],
              selected: {_method},
              onSelectionChanged: (sel) {
                if (sel.isNotEmpty) setState(() => _method = sel.first);
              },
            ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: Text(
                isAr ? 'إدراج كمصروف تلقائياً' : 'Also record as expense',
                style: const TextStyle(fontSize: 13),
              ),
              value: _logAsExpense,
              onChanged: (v) => setState(() => _logAsExpense = v),
            ),
            TextField(
              controller: _notesCtrl,
              decoration: dentFlowInputDecoration(
                labelText: isAr ? 'ملاحظات (اختياري)' : 'Notes',
              ),
            ),
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.save,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// 11. Set Staff PIN Dialog
// ---------------------------------------------------------------------------

class SetPinDialog extends StatefulWidget {
  final AppStrings strings;
  final PinConfigState pinConfig;
  final Future<void> Function(UserRole role, String pin) onSave;
  final Future<void> Function(UserRole role) onClear;

  const SetPinDialog({
    super.key,
    required this.strings,
    required this.pinConfig,
    required this.onSave,
    required this.onClear,
  });

  @override
  State<SetPinDialog> createState() => _SetPinDialogState();
}

class _SetPinDialogState extends State<SetPinDialog> {
  UserRole _targetRole = UserRole.doctor;
  final TextEditingController _pinCtrl = TextEditingController();
  final TextEditingController _confirmCtrl = TextEditingController();
  String? _error;
  bool _saving = false;

  @override
  void dispose() {
    _pinCtrl.dispose();
    _confirmCtrl.dispose();
    super.dispose();
  }

  bool get _hasExistingForRole => _targetRole == UserRole.doctor
      ? widget.pinConfig.isDoctorPinSet
      : widget.pinConfig.isReceptionPinSet;

  Future<void> _submit() async {
    final s = widget.strings;
    final p1 = _pinCtrl.text.trim();
    final p2 = _confirmCtrl.text.trim();
    if (p1.length != 4) {
      setState(() => _error = s.pinLengthError);
      return;
    }
    if (p1 != p2) {
      setState(() => _error = s.pinMismatchError);
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    await widget.onSave(_targetRole, p1);
    if (mounted) Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.strings;
    final isAr = s.isAr;
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      title: _dialogTitle(s.setPinTitle),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            if (_error != null) _inlineErrorBanner(_error!),
            Text(
              s.setPinSelectAccount,
              style: const TextStyle(fontSize: 12, color: DentFlowColors.textGray),
            ),
            const SizedBox(height: 8),
            SegmentedButton<UserRole>(
              showSelectedIcon: false,
              segments: [
                ButtonSegment(
                  value: UserRole.doctor,
                  label: Text(UserRole.doctor.label(isAr)),
                ),
                ButtonSegment(
                  value: UserRole.receptionist,
                  label: Text(UserRole.receptionist.label(isAr)),
                ),
              ],
              selected: {_targetRole},
              onSelectionChanged: (sel) {
                if (sel.isNotEmpty) {
                  setState(() {
                    _targetRole = sel.first;
                    _error = null;
                  });
                }
              },
            ),
            const SizedBox(height: 12),
            TextField(
              controller: _pinCtrl,
              maxLength: 4,
              obscureText: true,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              decoration: dentFlowInputDecoration(labelText: s.newPinLabel),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: _confirmCtrl,
              maxLength: 4,
              obscureText: true,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              decoration: dentFlowInputDecoration(labelText: s.confirmPinLabel),
            ),
            if (_hasExistingForRole) ...[
              const SizedBox(height: 4),
              TextButton.icon(
                onPressed: _saving
                    ? null
                    : () async {
                        await widget.onClear(_targetRole);
                        if (context.mounted) Navigator.of(context).pop();
                      },
                icon: const Icon(
                  Icons.lock_open_outlined,
                  color: DentFlowColors.alertRed,
                  size: 18,
                ),
                label: Text(
                  s.disableLock,
                  style: const TextStyle(color: DentFlowColors.alertRed),
                ),
              ),
            ],
          ],
        ),
      ),
      actions: _dialogActions(
        context: context,
        cancelLabel: s.cancel,
        saveLabel: s.savePin,
        busy: _saving,
        onSave: _submit,
      ),
    );
  }
}
