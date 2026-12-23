package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val label: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }

data class AppStrings(
    val lang: AppLanguage
) {
    private val ar: Boolean get() = lang == AppLanguage.AR

    // Navigation & Core
    val appName get() = "DentFlow"
    val tabHome get() = if (ar) "الرئيسية" else "Home"
    val tabPatients get() = if (ar) "المرضى" else "Patients"
    val tabAppointments get() = if (ar) "المواعيد" else "Appointments"
    val tabFinance get() = if (ar) "المالية" else "Finance"
    val tabInventory get() = if (ar) "المخزون" else "Inventory"

    // Roles
    val roleDoctor get() = if (ar) "الطبيبة" else "Doctor"
    val roleReceptionist get() = if (ar) "الاستقبال" else "Receptionist"

    // Sync & Offline
    val offlineBannerTitle get() = if (ar) "النظام يعمل في وضع عدم الاتصال (Offline Mode)" else "Working in Offline Mode"
    val offlineBannerSub get() = if (ar) "تُحفظ العمليات المسموح بها محلياً وتُزامَن عند عودة الاتصال" else "Allowed operations are saved locally and sync on reconnect"
    val synced get() = if (ar) "متزامن" else "Synced"
    val syncing get() = if (ar) "جاري المزامنة..." else "Syncing..."
    val localOnly get() = if (ar) "عمل محلي" else "Offline"
    val pendingForSync get() = if (ar) "للمزامنة" else "pending"
    val syncNow get() = if (ar) "مزامنة الآن" else "Sync Now"
    val pendingOperations get() = if (ar) "العمليات المنتظرة للمزامنة" else "Pending Sync Operations"
    val lastConnected get() = if (ar) "آخر اتصال ناجح" else "Last successful connection"
    val lastSynced get() = if (ar) "آخر مزامنة" else "Last sync"
    val notRecordedYet get() = if (ar) "لم يُسجّل بعد" else "Not recorded yet"
    val unconfirmedFinancialNote get() = if (ar) "معلّق للمزامنة (غير معتمد نهائياً على الخادم)" else "Pending sync (not finalized on server)"
    val manualOfflineLabel get() = if (ar) "العمل المحلي مؤقتاً" else "Manual offline mode"
    val manualOfflineSub get() = if (ar) "إيقاف الرفع السحابي مؤقتاً وحفظ العمليات محلياً" else "Pause cloud uploads and queue operations locally"

    // Search
    val globalSearchHint get() = if (ar) "بحث عن مريض (الاسم، رقم الملف، الهاتف)..." else "Search patient (name, file #, phone)..."

    // Dashboard Fixed Sections
    val waitingPatients get() = if (ar) "المرضى المنتظرون" else "Waiting Patients"
    val overdueTasks get() = if (ar) "المهام المتأخرة" else "Overdue Tasks"
    val appointmentsNeedConfirm get() = if (ar) "مواعيد تحتاج تأكيداً" else "Appointments Needing Confirmation"
    val assignedTasks get() = if (ar) "المهام الموكلة" else "Assigned Tasks"
    val briefFinance get() = if (ar) "ملخص مالي مختصر" else "Quick Financial Summary"
    val inventoryAlerts get() = if (ar) "تنبيهات المخزون" else "Inventory Alerts"
    val importantNotifications get() = if (ar) "الإشعارات المهمة" else "Important Notifications"
    val todayCollected get() = if (ar) "تحصيل اليوم" else "Today's Collection"
    val details get() = if (ar) "التفاصيل" else "Details"
    val quickNewPatient get() = if (ar) "مريض جديد" else "New Patient"
    val quickBookApt get() = if (ar) "حجز موعد" else "Book Visit"
    val quickReceipt get() = if (ar) "سند قبض" else "Payment"
    val noWaitingNow get() = if (ar) "لا يوجد مرضى في الانتظار حالياً" else "No waiting patients right now"
    val noOverdueTasks get() = if (ar) "لا توجد مهام متأخرة" else "No overdue tasks"
    val noPendingAlerts get() = if (ar) "لا توجد إشعارات عاجلة حالياً" else "No urgent notifications"

    // Payment Methods
    val cash get() = if (ar) "نقداً" else "Cash"
    val shamCash get() = if (ar) "شام كاش" else "Sham Cash"
    val approvedMethodsSubtitle get() = if (ar) "وسائل الدفع المعتمدة: النقد وشام كاش فقط" else "Approved methods: Cash and Sham Cash only"

    // Patients & Import/Export
    val patientsTitle get() = if (ar) "المرضى" else "Patients"
    val fileNumber get() = if (ar) "رقم الملف" else "File #"
    val showArchived get() = if (ar) "المؤرشفون" else "Archived"
    val activePatients get() = if (ar) "النشطون" else "Active"
    val importExcel get() = if (ar) "استيراد Excel" else "Import Excel"
    val exportExcel get() = if (ar) "تصدير Excel" else "Export Excel"
    val archive get() = if (ar) "أرشفة" else "Archive"
    val reactivate get() = if (ar) "إعادة تفعيل" else "Reactivate"
    val mergeFile get() = if (ar) "دمج الملف" else "Merge File"

    // Patient Detail Tabs
    val tabDiagnosis get() = if (ar) "التشخيص" else "Diagnosis"
    val tabPlan get() = if (ar) "الخطة العلاجية" else "Treatment Plan"
    val tabExecuted get() = if (ar) "العلاج المنفذ" else "Executed"
    val tabPayments get() = if (ar) "المدفوعات" else "Payments"
    val tabVisits get() = if (ar) "المواعيد" else "Visits"
    val tabAttachments get() = if (ar) "المرفقات" else "Files"
    val tabAudit get() = if (ar) "سجل العمليات" else "Audit Log"

    // Clinical Offline Rules
    val offlineNoEditNotice get() = if (ar) "أثناء انقطاع الاتصال يمكنك إضافة سجل جديد فقط، ولا يُسمح بتعديل السجلات السابقة." else "Offline: you can add new records only; editing previous diagnoses or plans is disabled."
    val activePlanLimitNote get() = if (ar) "تُحفظ الخطة النشطة الواحدة تاريخياً بعد اكتمالها ويمكن إنشاء خطة جديدة بعدها." else "Only one active plan is allowed per patient; complete it before starting a new one."

    // Plan Item Statuses
    val statusRequired get() = if (ar) "مطلوب" else "Required"
    val statusInProgress get() = if (ar) "قيد التنفيذ" else "In Progress"
    val statusCompleted get() = if (ar) "مكتمل" else "Completed"
    val statusCancelled get() = if (ar) "ملغي" else "Cancelled"

    // Finance & Expenses
    val financeTitle get() = if (ar) "المالية والمصاريف" else "Finance & Expenses"
    val totalRevenue get() = if (ar) "إجمالي الإيرادات" else "Total Revenue"
    val totalExpenses get() = if (ar) "إجمالي المصاريف" else "Total Expenses"
    val netIncome get() = if (ar) "صافي الدخل" else "Net Income"
    val patientDebts get() = if (ar) "ديون المرضى" else "Patient Debts"
    val unpaidExpenses get() = if (ar) "مصاريف غير مسددة" else "Unpaid Expenses"
    val periodDaily get() = if (ar) "يومية" else "Daily"
    val periodWeekly get() = if (ar) "أسبوعية" else "Weekly"
    val periodMonthly get() = if (ar) "شهرية" else "Monthly"
    val periodCustom get() = if (ar) "مخصصة" else "Custom"
    val comparePrevPeriod get() = if (ar) "مقارنة بالفترة السابقة" else "vs Previous Period"
    val dailySummary get() = if (ar) "الملخص المالي اليومي" else "Daily Financial Summary"
    val receipts get() = if (ar) "سندات القبض" else "Receipts"
    val expenses get() = if (ar) "المصاريف" else "Expenses"
    val addExpense get() = if (ar) "إضافة مصروف" else "Add Expense"
    val addPayment get() = if (ar) "تسجيل دفعة" else "Add Payment"

    // Auth
    val authHeroDesc get() = if (ar) "استقبال عيادة الأسنان الحديثة" else "Modern dental clinic reception"
    val authLogoDesc get() = if (ar) "شعار DentFlow" else "DentFlow logo"
    val authTagline get() = if (ar) "نظام ذكي لإدارة عيادة الأسنان" else "Smart Dental Clinic Management"
    val authHeadline get() = if (ar) "إدارة يومية هادئة وموثوقة لعيادتك" else "Calm, reliable daily clinic management"
    val authSubheadline get() = if (ar) "مصمّم ليتناسب مع واقع تشغيل عيادات الأسنان في سوريا بقاعدة بيانات سحابية مشتركة وعمل محلي عند انقطاع الإنترنت." else "Built for dental clinics in Syria with shared cloud sync and seamless offline local operation."
    val authFeatureHybridTitle get() = if (ar) "نموذج هجين (سحابي + محلي)" else "Hybrid Mode (Cloud + Offline)"
    val authFeatureHybridSub get() = if (ar) "استمر في التسجيل دون إنترنت وتُزامَن البيانات تلقائياً" else "Keep recording offline and sync automatically when online"
    val authFeaturePaymentTitle get() = if (ar) "دعم النقد وشام كاش فقط" else "Cash & Sham Cash Only"
    val authFeaturePaymentSub get() = if (ar) "سندات قبض دقيقة بالليرة السورية مع أرقام مرجعية" else "Accurate SYP receipts with reference codes"
    val authFeatureRoleTitle get() = if (ar) "صلاحيات الطبيبة والاستقبال" else "Doctor & Receptionist Roles"
    val authFeatureRoleSub get() = if (ar) "حماية السجلات الطبية مع جاهزية للتوسع لعدة عيادات" else "Protected medical records, ready for multi-clinic growth"
    val signInWithGoogle get() = if (ar) "تسجيل الدخول عبر Google" else "Sign in with Google"
    val staffOnlyNote get() = if (ar) "مخصّص لكادر العيادة فقط (لا يوجد حسابات للمرضى في الإصدار الأول)" else "For clinic staff only (no patient accounts in v1)"
    val confirmSignInTitle get() = if (ar) "تأكيد تسجيل الدخول" else "Confirm Sign In"
    val confirmSignInBody get() = if (ar) "هل تريد المتابعة وتسجيل الدخول باستخدام حساب Google المعتمد للعيادة؟ ستبقى الجلسة محفوظة على الجهاز ولن يخرج الحساب إلا عند الضغط على تسجيل الخروج." else "Continue signing in with the clinic's authorized Google account? Your session stays saved on this device until you explicitly sign out."
    val continueLabel get() = if (ar) "متابعة" else "Continue"

    // PIN Lock & Setup
    val clinicLockDesc get() = if (ar) "قفل العيادة" else "Clinic Lock"
    val pinSelectRolePrompt get() = if (ar) "اختر الموظف وأدخل رمز الدخول (PIN)" else "Select staff role and enter PIN"
    val pinTooManyAttempts get() = if (ar) "محاولات خاطئة متعددة، انتظر 15 ثانية" else "Too many failed attempts. Wait 15 seconds."
    val pinWrongCode get() = if (ar) "رمز الدخول غير صحيح، حاول مرة أخرى" else "Incorrect PIN, please try again"
    fun pinCooldownMessage(seconds: Int) = if (ar) "حاول مجدداً بعد $seconds ثانية" else "Try again in ${seconds}s"
    val clearLabel get() = if (ar) "مسح" else "Clear"
    val backspaceDigit get() = if (ar) "حذف رقم" else "Delete digit"
    val switchClinicGoogleAccount get() = if (ar) "تبديل حساب Google للعيادة" else "Switch Clinic Google Account"
    val confirmSignOutTitle get() = if (ar) "تأكيد تسجيل الخروج" else "Confirm Sign Out"
    val confirmSwitchAccountBody get() = if (ar) "هل تريد تسجيل الخروج من حساب Google الحالي وتبديل حساب العيادة؟" else "Sign out of the current Google account and switch clinic accounts?"
    val setPinTitle get() = if (ar) "إعداد رمز الدخول (PIN)" else "Set Staff PIN"
    val setPinSelectAccount get() = if (ar) "اختر الحساب المراد تعيين رمزه:" else "Choose the role to set a PIN for:"
    val newPinLabel get() = if (ar) "رمز جديد (4 أرقام)" else "New PIN (4 digits)"
    val confirmPinLabel get() = if (ar) "تأكيد الرمز (4 أرقام)" else "Confirm PIN (4 digits)"
    val pinLengthError get() = if (ar) "يجب أن يتكون الرمز من 4 أرقام" else "PIN must be 4 digits"
    val pinMismatchError get() = if (ar) "الرمزان غير متطابقين" else "PINs do not match"
    val savePin get() = if (ar) "حفظ الرمز" else "Save PIN"
    val disableLock get() = if (ar) "إلغاء القفل" else "Disable Lock"

    // Appointments
    val appointmentsTitle get() = if (ar) "المواعيد" else "Appointments"
    val appointmentsSubtitle get() = if (ar) "جدول الحجوزات اليومية وحالات الانتظار" else "Daily booking schedule and waiting statuses"
    val allLabel get() = if (ar) "الكل" else "All"
    val allStatuses get() = if (ar) "كل الحالات" else "All Statuses"
    val noMatchingAppointments get() = if (ar) "لا توجد مواعيد مطابقة" else "No matching appointments"
    val noMatchingAppointmentsSub get() = if (ar) "اختر يوماً آخر أو احجز موعداً جديداً الآن" else "Pick another day or book a new appointment"
    val bookNewAppointment get() = if (ar) "حجز موعد جديد" else "Book Appointment"
    val cancelAppointment get() = if (ar) "إلغاء الموعد" else "Cancel appointment"
    val deleteAppointment get() = if (ar) "حذف الموعد" else "Delete appointment"
    fun moveToStatus(statusLabel: String) = if (ar) "تحويل إلى: $statusLabel" else "Move to: $statusLabel"

    // Inventory
    val inventoryTitle get() = if (ar) "المخزون الطبي" else "Medical Inventory"
    val inventoryScopeNote get() = if (ar) "متابعة الكميات وتنبيهات النفاد (بدون رقم تشغيلة أو فواتير شراء)" else "Stock tracking & low-stock alerts"
    val noInventoryTitle get() = if (ar) "لا توجد مواد في المخزون" else "No inventory items yet"
    val noInventoryDoctorSub get() = if (ar) "أضف أول صنف لتتبع الكميات وتنبيهات النفاد" else "Add your first item to track quantities and low-stock alerts"
    val noInventoryReceptionSub get() = if (ar) "إضافة أصناف جديدة متاحة للطبيبة فقط" else "Adding new items is restricted to the Doctor"
    val addInventoryItem get() = if (ar) "إضافة مادة" else "Add Item"
    val editInventoryItem get() = if (ar) "تعديل المادة" else "Edit item"
    val deleteInventoryItem get() = if (ar) "حذف المادة" else "Delete item"
    val alertThresholdLabel get() = if (ar) "حد التنبيه" else "Alert at"
    val supplierLabel get() = if (ar) "المورّد" else "Supplier"
    val decreaseQty get() = if (ar) "إنقاص الكمية" else "Decrease quantity"
    val increaseQty get() = if (ar) "زيادة الكمية" else "Increase quantity"

    // Common
    val save get() = if (ar) "حفظ" else "Save"
    val cancel get() = if (ar) "إلغاء" else "Cancel"
    val close get() = if (ar) "إغلاق" else "Close"
    val delete get() = if (ar) "حذف" else "Delete"
    val edit get() = if (ar) "تعديل" else "Edit"
    val language get() = if (ar) "اللغة" else "Language"
    val settingsAndSync get() = if (ar) "الإعدادات والمزامنة" else "Settings & Sync"
    val signOut get() = if (ar) "تسجيل الخروج" else "Sign Out"
    val lockNow get() = if (ar) "قفل الشاشة / تبديل الموظف" else "Lock / Switch Staff"
    val remaining get() = if (ar) "متبقي" else "Due"
    val paid get() = if (ar) "مسدّد" else "Paid"
    val unpaid get() = if (ar) "غير مسدّد" else "Unpaid"

    // Profile Avatar
    val changeAvatar get() = if (ar) "تغيير الصورة" else "Change Photo"
    val chooseAvatarSource get() = if (ar) "تعديل صورة الملف الشخصي" else "Edit Profile Photo"
    val pickFromGallery get() = if (ar) "اختيار من المعرض" else "Choose from Gallery"
    val takeFromCamera get() = if (ar) "التقاط بالكاميرا" else "Take a Photo"
    val resetDefaultAvatar get() = if (ar) "استعادة الصورة الافتراضية" else "Reset to Default"
    val avatarUpdated get() = if (ar) "تم تحديث الصورة الشخصية بنجاح" else "Profile photo updated"
    val avatarResetDone get() = if (ar) "تمت استعادة الصورة الافتراضية" else "Default photo restored"
    val avatarSaveError get() = if (ar) "تعذر حفظ الصورة، حاول مرة أخرى" else "Could not save photo, please try again"
    val cameraPermissionDenied get() = if (ar) "يرجى السماح بصلاحية الكاميرا لالتقاط صورة" else "Camera permission is required to take a photo"
    val cameraUnavailable get() = if (ar) "الكاميرا غير متوفرة على هذا الجهاز" else "Camera is unavailable on this device"
}

val LocalStrings = staticCompositionLocalOf { AppStrings(AppLanguage.AR) }
