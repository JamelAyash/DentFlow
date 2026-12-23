enum AppLanguage {
  ar('ar', 'العربية', true),
  en('en', 'English', false);

  final String code;
  final String label;
  final bool isRtl;

  const AppLanguage(this.code, this.label, this.isRtl);

  static AppLanguage fromCode(String? code) {
    for (final lang in AppLanguage.values) {
      if (lang.code == code) return lang;
    }
    return AppLanguage.ar;
  }
}

class AppStrings {
  final AppLanguage lang;

  const AppStrings(this.lang);

  bool get isAr => lang == AppLanguage.ar;

  // Navigation & Core
  String get appName => 'DentFlow';
  String get tabHome => isAr ? 'الرئيسية' : 'Home';
  String get tabPatients => isAr ? 'المرضى' : 'Patients';
  String get tabAppointments => isAr ? 'المواعيد' : 'Appointments';
  String get tabFinance => isAr ? 'المالية' : 'Finance';
  String get tabInventory => isAr ? 'المخزون' : 'Inventory';

  // Roles
  String get roleDoctor => isAr ? 'الطبيبة' : 'Doctor';
  String get roleReceptionist => isAr ? 'الاستقبال' : 'Receptionist';

  // Sync & Offline
  String get offlineBannerTitle => isAr
      ? 'النظام يعمل في وضع عدم الاتصال (Offline Mode)'
      : 'Working in Offline Mode';
  String get offlineBannerSub => isAr
      ? 'تُحفظ العمليات المسموح بها محلياً وتُزامَن عند عودة الاتصال'
      : 'Allowed operations are saved locally and sync on reconnect';
  String get synced => isAr ? 'متزامن' : 'Synced';
  String get syncing => isAr ? 'جاري المزامنة...' : 'Syncing...';
  String get localOnly => isAr ? 'عمل محلي' : 'Offline';
  String get pendingForSync => isAr ? 'للمزامنة' : 'pending';
  String get syncNow => isAr ? 'مزامنة الآن' : 'Sync Now';
  String get pendingOperations =>
      isAr ? 'العمليات المنتظرة للمزامنة' : 'Pending Sync Operations';
  String get lastConnected =>
      isAr ? 'آخر اتصال ناجح' : 'Last successful connection';
  String get lastSynced => isAr ? 'آخر مزامنة' : 'Last sync';
  String get notRecordedYet => isAr ? 'لم يُسجّل بعد' : 'Not recorded yet';
  String get manualOfflineLabel =>
      isAr ? 'العمل المحلي مؤقتاً' : 'Manual offline mode';
  String get manualOfflineSub => isAr
      ? 'إيقاف الرفع السحابي مؤقتاً وحفظ العمليات محلياً'
      : 'Pause cloud uploads and queue operations locally';

  // Search
  String get globalSearchHint => isAr
      ? 'بحث عن مريض (الاسم، رقم الملف، الهاتف)...'
      : 'Search patient (name, file #, phone)...';

  // Dashboard
  String get waitingPatients => isAr ? 'المرضى المنتظرون' : 'Waiting Patients';
  String get overdueTasks => isAr ? 'المهام المتأخرة' : 'Overdue Tasks';
  String get appointmentsNeedConfirm =>
      isAr ? 'مواعيد تحتاج تأكيداً' : 'Appointments Needing Confirmation';
  String get assignedTasks => isAr ? 'المهام الموكلة' : 'Assigned Tasks';
  String get inventoryAlerts => isAr ? 'تنبيهات المخزون' : 'Inventory Alerts';
  String get importantNotifications =>
      isAr ? 'الإشعارات المهمة' : 'Important Notifications';
  String get todayCollected => isAr ? 'تحصيل اليوم' : "Today's Collection";
  String get details => isAr ? 'التفاصيل' : 'Details';
  String get quickNewPatient => isAr ? 'مريض جديد' : 'New Patient';
  String get quickBookApt => isAr ? 'حجز موعد' : 'Book Visit';
  String get quickReceipt => isAr ? 'سند قبض' : 'Payment';
  String get noWaitingNow =>
      isAr ? 'لا يوجد مرضى في الانتظار حالياً' : 'No waiting patients right now';
  String get noOverdueTasks =>
      isAr ? 'لا توجد مهام متأخرة' : 'No overdue tasks';
  String get noPendingAlerts =>
      isAr ? 'لا توجد إشعارات عاجلة حالياً' : 'No urgent notifications';

  // Payment Methods
  String get cash => isAr ? 'نقداً' : 'Cash';
  String get shamCash => isAr ? 'شام كاش' : 'Sham Cash';
  String get approvedMethodsSubtitle => isAr
      ? 'وسائل الدفع المعتمدة: النقد وشام كاش فقط'
      : 'Approved methods: Cash and Sham Cash only';

  // Patients
  String get patientsTitle => isAr ? 'المرضى' : 'Patients';
  String get showArchived => isAr ? 'المؤرشفون' : 'Archived';
  String get activePatients => isAr ? 'النشطون' : 'Active';
  String get importExcel => isAr ? 'استيراد Excel' : 'Import Excel';
  String get exportExcel => isAr ? 'تصدير Excel' : 'Export Excel';
  String get archive => isAr ? 'أرشفة' : 'Archive';
  String get reactivate => isAr ? 'إعادة تفعيل' : 'Reactivate';
  String get mergeFile => isAr ? 'دمج الملف' : 'Merge File';

  // Patient Detail Tabs
  String get tabDiagnosis => isAr ? 'التشخيص' : 'Diagnosis';
  String get tabPlan => isAr ? 'الخطة العلاجية' : 'Treatment Plan';
  String get tabExecuted => isAr ? 'العلاج المنفذ' : 'Executed';
  String get tabPayments => isAr ? 'المدفوعات' : 'Payments';
  String get tabVisits => isAr ? 'المواعيد' : 'Visits';
  String get tabAttachments => isAr ? 'المرفقات' : 'Files';
  String get tabAudit => isAr ? 'سجل العمليات' : 'Audit Log';

  // Clinical Rules
  String get offlineNoEditNotice => isAr
      ? 'أثناء انقطاع الاتصال يمكنك إضافة سجل جديد فقط، ولا يُسمح بتعديل السجلات السابقة.'
      : 'Offline: you can add new records only; editing previous diagnoses or plans is disabled.';
  String get activePlanLimitNote => isAr
      ? 'تُحفظ الخطة النشطة الواحدة تاريخياً بعد اكتمالها ويمكن إنشاء خطة جديدة بعدها.'
      : 'Only one active plan is allowed per patient; complete it before starting a new one.';

  // Finance
  String get financeTitle => isAr ? 'المالية والمصاريف' : 'Finance & Expenses';
  String get totalRevenue => isAr ? 'إجمالي الإيرادات' : 'Total Revenue';
  String get totalExpenses => isAr ? 'إجمالي المصاريف' : 'Total Expenses';
  String get netIncome => isAr ? 'صافي الدخل' : 'Net Income';
  String get patientDebts => isAr ? 'ديون المرضى' : 'Patient Debts';
  String get unpaidExpenses => isAr ? 'مصاريف غير مسددة' : 'Unpaid Expenses';
  String get periodDaily => isAr ? 'يومية' : 'Daily';
  String get periodWeekly => isAr ? 'أسبوعية' : 'Weekly';
  String get periodMonthly => isAr ? 'شهرية' : 'Monthly';
  String get periodCustom => isAr ? 'مخصصة' : 'Custom';
  String get dailySummary =>
      isAr ? 'الملخص المالي اليومي' : 'Daily Financial Summary';
  String get receipts => isAr ? 'سندات القبض' : 'Receipts';
  String get expenses => isAr ? 'المصاريف' : 'Expenses';
  String get addExpense => isAr ? 'إضافة مصروف' : 'Add Expense';
  String get addPayment => isAr ? 'تسجيل دفعة' : 'Add Payment';

  // Auth
  String get authTagline =>
      isAr ? 'نظام ذكي لإدارة عيادة الأسنان' : 'Smart Dental Clinic Management';
  String get authFeatureHybridTitle =>
      isAr ? 'نموذج هجين (سحابي + محلي)' : 'Hybrid Mode (Cloud + Offline)';
  String get authFeatureHybridSub => isAr
      ? 'استمر في التسجيل دون إنترنت وتُزامَن البيانات تلقائياً'
      : 'Keep recording offline and sync automatically when online';
  String get authFeaturePaymentTitle =>
      isAr ? 'دعم النقد وشام كاش فقط' : 'Cash & Sham Cash Only';
  String get authFeaturePaymentSub => isAr
      ? 'سندات قبض دقيقة بالليرة السورية مع أرقام مرجعية'
      : 'Accurate SYP receipts with reference codes';
  String get authFeatureRoleTitle =>
      isAr ? 'صلاحيات الطبيبة والاستقبال' : 'Doctor & Receptionist Roles';
  String get authFeatureRoleSub => isAr
      ? 'حماية السجلات الطبية مع جاهزية للتوسع لعدة عيادات'
      : 'Protected medical records, ready for multi-clinic growth';
  String get signInWithGoogle =>
      isAr ? 'تسجيل الدخول عبر Google' : 'Sign in with Google';
  String get staffOnlyNote => isAr
      ? 'مخصّص لكادر العيادة فقط (لا يوجد حسابات للمرضى في الإصدار الأول)'
      : 'For clinic staff only (no patient accounts in v1)';
  String get confirmSignInTitle =>
      isAr ? 'تأكيد تسجيل الدخول' : 'Confirm Sign In';
  String get confirmSignInBody => isAr
      ? 'هل تريد المتابعة وتسجيل الدخول باستخدام حساب Google المعتمد للعيادة؟ ستبقى الجلسة محفوظة على الجهاز ولن يخرج الحساب إلا عند الضغط على تسجيل الخروج.'
      : "Continue signing in with the clinic's authorized Google account? Your session stays saved until you sign out.";
  String get continueLabel => isAr ? 'متابعة' : 'Continue';

  // PIN
  String get pinSelectRolePrompt =>
      isAr ? 'اختر الموظف وأدخل رمز الدخول (PIN)' : 'Select staff role and enter PIN';
  String get pinTooManyAttempts => isAr
      ? 'محاولات خاطئة متعددة، انتظر 15 ثانية'
      : 'Too many failed attempts. Wait 15 seconds.';
  String get pinWrongCode => isAr
      ? 'رمز الدخول غير صحيح، حاول مرة أخرى'
      : 'Incorrect PIN, please try again';
  String pinCooldownMessage(int seconds) =>
      isAr ? 'حاول مجدداً بعد $seconds ثانية' : 'Try again in ${seconds}s';
  String get clearLabel => isAr ? 'مسح' : 'Clear';
  String get switchClinicGoogleAccount =>
      isAr ? 'تبديل حساب Google للعيادة' : 'Switch Clinic Google Account';
  String get confirmSignOutTitle =>
      isAr ? 'تأكيد تسجيل الخروج' : 'Confirm Sign Out';
  String get confirmSwitchAccountBody => isAr
      ? 'هل تريد تسجيل الخروج من حساب Google الحالي وتبديل حساب العيادة؟'
      : 'Sign out of the current Google account and switch clinic accounts?';
  String get setPinTitle => isAr ? 'إعداد رمز الدخول (PIN)' : 'Set Staff PIN';
  String get setPinSelectAccount =>
      isAr ? 'اختر الحساب المراد تعيين رمزه:' : 'Choose the role to set a PIN for:';
  String get newPinLabel => isAr ? 'رمز جديد (4 أرقام)' : 'New PIN (4 digits)';
  String get confirmPinLabel =>
      isAr ? 'تأكيد الرمز (4 أرقام)' : 'Confirm PIN (4 digits)';
  String get pinLengthError =>
      isAr ? 'يجب أن يتكون الرمز من 4 أرقام' : 'PIN must be 4 digits';
  String get pinMismatchError =>
      isAr ? 'الرمزان غير متطابقين' : 'PINs do not match';
  String get savePin => isAr ? 'حفظ الرمز' : 'Save PIN';
  String get disableLock => isAr ? 'إلغاء القفل' : 'Disable Lock';

  // Appointments
  String get appointmentsTitle => isAr ? 'المواعيد' : 'Appointments';
  String get appointmentsSubtitle => isAr
      ? 'جدول الحجوزات اليومية وحالات الانتظار'
      : 'Daily booking schedule and waiting statuses';
  String get allLabel => isAr ? 'الكل' : 'All';
  String get allStatuses => isAr ? 'كل الحالات' : 'All Statuses';
  String get noMatchingAppointments =>
      isAr ? 'لا توجد مواعيد مطابقة' : 'No matching appointments';
  String get noMatchingAppointmentsSub => isAr
      ? 'اختر يوماً آخر أو احجز موعداً جديداً الآن'
      : 'Pick another day or book a new appointment';
  String get bookNewAppointment => isAr ? 'حجز موعد جديد' : 'Book Appointment';

  // Inventory
  String get inventoryTitle => isAr ? 'المخزون الطبي' : 'Medical Inventory';
  String get inventoryScopeNote => isAr
      ? 'متابعة الكميات وتنبيهات النفاد'
      : 'Stock tracking & low-stock alerts';
  String get noInventoryTitle =>
      isAr ? 'لا توجد مواد في المخزون' : 'No inventory items yet';
  String get noInventoryDoctorSub => isAr
      ? 'أضف أول صنف لتتبع الكميات وتنبيهات النفاد'
      : 'Add your first item to track quantities and low-stock alerts';
  String get noInventoryReceptionSub => isAr
      ? 'إضافة أصناف جديدة متاحة للطبيبة فقط'
      : 'Adding new items is restricted to the Doctor';
  String get addInventoryItem => isAr ? 'إضافة مادة' : 'Add Item';
  String get editInventoryItem => isAr ? 'تعديل المادة' : 'Edit item';
  String get alertThresholdLabel => isAr ? 'حد التنبيه' : 'Alert at';
  String get supplierLabel => isAr ? 'المورّد' : 'Supplier';

  // Common
  String get save => isAr ? 'حفظ' : 'Save';
  String get cancel => isAr ? 'إلغاء' : 'Cancel';
  String get close => isAr ? 'إغلاق' : 'Close';
  String get delete => isAr ? 'حذف' : 'Delete';
  String get edit => isAr ? 'تعديل' : 'Edit';
  String get language => isAr ? 'اللغة' : 'Language';
  String get settingsAndSync => isAr ? 'الإعدادات والمزامنة' : 'Settings & Sync';
  String get signOut => isAr ? 'تسجيل الخروج' : 'Sign Out';
  String get lockNow =>
      isAr ? 'قفل الشاشة / تبديل الموظف' : 'Lock / Switch Staff';
  String get remaining => isAr ? 'متبقي' : 'Due';
  String get paid => isAr ? 'مسدّد' : 'Paid';
  String get unpaid => isAr ? 'غير مسدّد' : 'Unpaid';
}
