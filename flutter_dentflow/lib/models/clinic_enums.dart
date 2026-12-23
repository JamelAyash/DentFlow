enum UserRole {
  doctor('doctor', 'الطبيبة', 'Doctor'),
  receptionist('receptionist', 'الاستقبال', 'Receptionist');

  final String key;
  final String labelAr;
  final String labelEn;

  const UserRole(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static UserRole fromKey(String? raw) {
    for (final v in UserRole.values) {
      if (v.key == raw) return v;
    }
    return UserRole.doctor;
  }
}

enum Gender {
  female('female', 'أنثى', 'Female'),
  male('male', 'ذكر', 'Male');

  final String key;
  final String labelAr;
  final String labelEn;

  const Gender(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static Gender fromKey(String? raw) {
    for (final v in Gender.values) {
      if (v.key == raw) return v;
    }
    return Gender.female;
  }
}

enum AppointmentStatus {
  scheduled('scheduled', 'محجوز', 'Scheduled'),
  checkedIn('checked_in', 'وصل المريض', 'Waiting'),
  inProgress('in_progress', 'قيد الفحص', 'In Chair'),
  completed('completed', 'مكتمل', 'Completed'),
  cancelled('cancelled', 'ملغى', 'Cancelled');

  final String key;
  final String labelAr;
  final String labelEn;

  const AppointmentStatus(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  AppointmentStatus? get nextStatus {
    switch (this) {
      case AppointmentStatus.scheduled:
        return AppointmentStatus.checkedIn;
      case AppointmentStatus.checkedIn:
        return AppointmentStatus.inProgress;
      case AppointmentStatus.inProgress:
        return AppointmentStatus.completed;
      case AppointmentStatus.completed:
      case AppointmentStatus.cancelled:
        return null;
    }
  }

  static AppointmentStatus fromKey(String? raw) {
    for (final v in AppointmentStatus.values) {
      if (v.key == raw) return v;
    }
    return AppointmentStatus.scheduled;
  }
}

enum PaymentMethod {
  cash('cash', 'نقداً', 'Cash'),
  shamCash('sham_cash', 'شام كاش', 'Sham Cash');

  final String key;
  final String labelAr;
  final String labelEn;

  const PaymentMethod(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static PaymentMethod fromKey(String? raw) {
    for (final v in PaymentMethod.values) {
      if (v.key == raw) return v;
    }
    return PaymentMethod.cash;
  }
}

enum PlanItemStatus {
  required('required', 'مطلوب', 'Required'),
  inProgress('in_progress', 'قيد التنفيذ', 'In Progress'),
  completed('completed', 'مكتمل', 'Completed'),
  cancelled('cancelled', 'ملغي', 'Cancelled');

  final String key;
  final String labelAr;
  final String labelEn;

  const PlanItemStatus(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static PlanItemStatus fromKey(String? raw) {
    for (final v in PlanItemStatus.values) {
      if (v.key == raw) return v;
    }
    return PlanItemStatus.required;
  }
}

enum AttachmentCategory {
  xray('xray', 'صور أشعة', 'X-Ray'),
  beforeAfter('before_after', 'قبل وبعد', 'Before / After'),
  report('report', 'تقرير', 'Report'),
  document('document', 'مستند', 'Document'),
  other('other', 'ملف آخر', 'Other');

  final String key;
  final String labelAr;
  final String labelEn;

  const AttachmentCategory(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static AttachmentCategory fromKey(String? raw) {
    for (final v in AttachmentCategory.values) {
      if (v.key == raw) return v;
    }
    return AttachmentCategory.document;
  }
}

enum ExpenseCategory {
  supplies('supplies', 'مواد طبية', 'Supplies'),
  lab('lab', 'مخبر أسنان', 'Dental Lab'),
  utilities('utilities', 'كهرباء ومياه', 'Utilities'),
  rent('rent', 'إيجار', 'Rent'),
  salaries('salaries', 'رواتب', 'Salaries'),
  maintenance('maintenance', 'صيانة', 'Maintenance'),
  other('other', 'أخرى', 'Other');

  final String key;
  final String labelAr;
  final String labelEn;

  const ExpenseCategory(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static ExpenseCategory fromKey(String? raw) {
    for (final v in ExpenseCategory.values) {
      if (v.key == raw) return v;
    }
    return ExpenseCategory.other;
  }
}

enum InventoryCategory {
  fillings('fillings', 'حشوات ومواد', 'Fillings'),
  sterilization('sterilization', 'تعقيم', 'Sterilization'),
  anesthesia('anesthesia', 'تخدير', 'Anesthesia'),
  instruments('instruments', 'أدوات', 'Instruments'),
  consumables('consumables', 'مستهلكات', 'Consumables');

  final String key;
  final String labelAr;
  final String labelEn;

  const InventoryCategory(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static InventoryCategory fromKey(String? raw) {
    for (final v in InventoryCategory.values) {
      if (v.key == raw) return v;
    }
    return InventoryCategory.consumables;
  }
}

enum InvoiceStatus {
  unpaid('unpaid', 'غير مدفوعة', 'Unpaid'),
  partial('partial', 'مدفوعة جزئياً', 'Partial'),
  paid('paid', 'مدفوعة', 'Paid'),
  voided('voided', 'ملغاة تاريخياً', 'Voided');

  final String key;
  final String labelAr;
  final String labelEn;

  const InvoiceStatus(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static InvoiceStatus fromKey(String? raw) {
    for (final v in InvoiceStatus.values) {
      if (v.key == raw) return v;
    }
    return InvoiceStatus.unpaid;
  }
}

enum ActivitySection {
  appointments('appointments', 'المواعيد', 'Appointments'),
  invoices('invoices', 'الفواتير', 'Invoices'),
  payments('payments', 'الدفعات', 'Payments'),
  inventory('inventory', 'المخزون', 'Inventory'),
  purchases('purchases', 'المشتريات', 'Purchases'),
  settings('settings', 'الإعدادات', 'Settings'),
  permissions('permissions', 'الصلاحيات', 'Permissions'),
  backup('backup', 'النسخ الاحتياطي', 'Backup & Restore');

  final String key;
  final String labelAr;
  final String labelEn;

  const ActivitySection(this.key, this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;

  static ActivitySection fromKey(String? raw) {
    for (final v in ActivitySection.values) {
      if (v.key == raw) return v;
    }
    return ActivitySection.settings;
  }
}

enum ClinicTab {
  home('الرئيسية', 'Home'),
  patients('المرضى', 'Patients'),
  appointments('المواعيد', 'Appointments'),
  finance('المالية', 'Finance'),
  inventory('المخزون', 'Inventory');

  final String labelAr;
  final String labelEn;

  const ClinicTab(this.labelAr, this.labelEn);

  String label(bool isAr) => isAr ? labelAr : labelEn;
}
