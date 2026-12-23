package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.Gender
import com.example.data.model.InventoryCategory
import com.example.data.model.InventoryItem
import com.example.data.model.Patient
import com.example.data.model.PaymentMethod
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.util.ClinicDateUtils
import com.example.util.WhatsAppHelper

@Composable
fun PatientFormDialog(
    initialPatient: Patient? = null,
    canEditMedicalNotes: Boolean,
    externalError: String? = null,
    onClearExternalError: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Gender, String, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var fullName by remember { mutableStateOf(initialPatient?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(initialPatient?.phone.orEmpty()) }
    var ageText by remember { mutableStateOf(initialPatient?.age?.takeIf { it > 0 }?.toString().orEmpty()) }
    var gender by remember { mutableStateOf(Gender.fromKey(initialPatient?.gender)) }
    var allergies by remember { mutableStateOf(initialPatient?.allergies.orEmpty()) }
    var medicalNotes by remember { mutableStateOf(initialPatient?.medicalNotes.orEmpty()) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var ageError by remember { mutableStateOf<String?>(null) }

    val validateAndSave = {
        val cleanName = fullName.trim()
        val cleanPhone = WhatsAppHelper.normalizePhoneInput(phone)
        val parsedAge = ageText.toLongOrNull()

        nameError = if (cleanName.length < 2) {
            if (isAr) "يرجى إدخال اسم المريض (حرفين على الأقل)" else "Enter patient name (at least 2 characters)"
        } else null

        phoneError = when {
            cleanPhone.isEmpty() -> if (isAr) "يرجى إدخال رقم الهاتف" else "Enter phone number"
            !WhatsAppHelper.isValidSyrianMobile(cleanPhone) -> if (isAr) {
                "صيغة الرقم غير صحيحة — يجب أن تكون مثل: +963936375337"
            } else {
                "Invalid format — must be like +963936375337"
            }
            else -> null
        }

        ageError = if (ageText.isNotBlank() && (parsedAge == null || parsedAge !in 1L..120L)) {
            if (isAr) "أدخل عمراً صحيحاً (1 - 120)" else "Enter a valid age (1–120)"
        } else null

        if (nameError == null && phoneError == null && ageError == null) {
            onClearExternalError()
            onSave(cleanName, cleanPhone, parsedAge ?: 25L, gender, allergies, medicalNotes)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                if (initialPatient == null) (if (isAr) "إضافة مريض جديد" else "Add New Patient")
                else (if (isAr) "تعديل بيانات المريض" else "Edit Patient"),
                color = DentFlowNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!externalError.isNullOrBlank()) {
                    Surface(
                        color = AlertRedContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("patient_dialog_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = AlertRed, modifier = Modifier.size(18.dp))
                            Text(
                                text = externalError,
                                style = MaterialTheme.typography.labelMedium,
                                color = AlertRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; nameError = null; onClearExternalError() },
                    label = { Text(if (isAr) "الاسم الكامل *" else "Full Name *") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg, color = AlertRed, modifier = Modifier.testTag("patient_name_error")) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = dentFlowTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("patient_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { raw ->
                        phone = raw.filter { ch ->
                            ch.isDigit() || ch == '+' || ch == ' ' || ch == '-' ||
                                ch in '\u0660'..'\u0669' || ch in '\u06F0'..'\u06F9'
                        }
                        phoneError = null
                        onClearExternalError()
                    },
                    label = { Text(if (isAr) "رقم الهاتف (مثال: +963936375337) *" else "Phone (e.g. +963936375337) *") },
                    isError = phoneError != null,
                    supportingText = phoneError?.let { msg -> { Text(msg, color = AlertRed, modifier = Modifier.testTag("patient_phone_error")) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    colors = dentFlowTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("patient_phone_input")
                )
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter(Char::isDigit); ageError = null; onClearExternalError() },
                    label = { Text(if (isAr) "العمر" else "Age") },
                    isError = ageError != null,
                    supportingText = ageError?.let { msg -> { Text(msg, color = AlertRed) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = dentFlowTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        val isSelected = gender == g
                        FilterChip(
                            selected = isSelected,
                            onClick = { gender = g },
                            colors = dentFlowFilterChipColors(),
                            border = dentFlowFilterChipBorder(selected = isSelected),
                            shape = RoundedCornerShape(10.dp),
                            label = { Text(g.label(isAr), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) }
                        )
                    }
                }
                if (canEditMedicalNotes || initialPatient == null) {
                    PatientMedicalPresetSelector(
                        allergies = allergies,
                        medicalNotes = medicalNotes,
                        isAr = isAr,
                        onAllergiesChange = { allergies = it },
                        onMedicalNotesChange = { medicalNotes = it }
                    )
                    OutlinedTextField(
                        value = allergies,
                        onValueChange = { allergies = it },
                        label = { Text(if (isAr) "الحساسية الدوائية (اختياري)" else "Drug Allergies (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = dentFlowTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = medicalNotes,
                        onValueChange = { medicalNotes = it },
                        label = { Text(if (isAr) "ملاحظات طبية (اختياري)" else "Medical Notes (optional)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        colors = dentFlowTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = validateAndSave,
                colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_patient_button")
            ) {
                Text(s.save, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel, color = DentFlowNavy) }
        },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun AppointmentFormDialog(
    patients: List<Patient>,
    preselectedPatient: Patient? = null,
    initialAppointment: Appointment? = null,
    onDismiss: () -> Unit,
    onSave: (Patient, String, String, String, AppointmentStatus, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var selectedPatient by remember {
        mutableStateOf(
            preselectedPatient
                ?: patients.firstOrNull { it.id == initialAppointment?.patientId }
                ?: patients.firstOrNull()
        )
    }
    var dateIso by remember { mutableStateOf(initialAppointment?.appointmentDate ?: ClinicDateUtils.todayIso()) }
    var timeSlot by remember { mutableStateOf(initialAppointment?.timeSlot ?: "10:00") }
    var procedureType by remember { mutableStateOf(initialAppointment?.procedureType ?: if (isAr) "كشف ومعاينة" else "Checkup") }
    var notes by remember { mutableStateOf(initialAppointment?.notes.orEmpty()) }
    val status = AppointmentStatus.fromKey(initialAppointment?.status)

    val quickDates = remember { (0..5).map { ClinicDateUtils.offsetIso(it) } }
    val quickTimes = remember { listOf("09:00", "10:00", "11:30", "13:00", "15:00", "16:30", "18:00") }
    val commonProcedures = remember(isAr) {
        if (isAr) listOf("كشف ومعاينة", "تنظيف لثة", "حشوة كومبوزيت", "علاج عصب", "قلع سن", "تبييض", "تقويم")
        else listOf("Checkup", "Scaling", "Composite Filling", "Root Canal", "Extraction", "Whitening", "Braces")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialAppointment == null) s.bookNewAppointment
                else (if (isAr) "تعديل الموعد" else "Edit Appointment"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (patients.isEmpty()) {
                    Text(
                        if (isAr) "يرجى إضافة مريض أولاً قبل حجز موعد." else "Please add a patient first before booking.",
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(if (isAr) "اختر المريض" else "Select Patient", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(patients, key = { it.id }) { p ->
                            FilterChip(
                                selected = selectedPatient?.id == p.id,
                                onClick = { selectedPatient = p },
                                label = { Text(p.fullName) }
                            )
                        }
                    }

                    Text(if (isAr) "التاريخ" else "Date", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickDates) { d ->
                            FilterChip(
                                selected = dateIso == d,
                                onClick = { dateIso = d },
                                label = { Text(ClinicDateUtils.formatArabicDateShort(d, isAr)) }
                            )
                        }
                    }

                    Text(if (isAr) "الوقت" else "Time", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickTimes) { t ->
                            FilterChip(
                                selected = timeSlot == t,
                                onClick = { timeSlot = t },
                                label = { Text(ClinicDateUtils.formatTime12hAr(t, isAr)) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = procedureType,
                        onValueChange = { procedureType = it },
                        label = { Text(if (isAr) "الإجراء المطلوب *" else "Procedure *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(commonProcedures) { proc ->
                            FilterChip(
                                selected = procedureType == proc,
                                onClick = { procedureType = proc },
                                label = { Text(proc) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(if (isAr) "ملاحظات (اختياري)" else "Notes (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pat = selectedPatient ?: return@Button
                    onSave(pat, dateIso, timeSlot, procedureType, status, notes)
                },
                enabled = selectedPatient != null,
                modifier = Modifier.testTag("save_appointment_button")
            ) {
                Text(if (isAr) "حفظ الموعد" else "Save Appointment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun TreatmentFormDialog(
    patient: Patient,
    inventory: List<InventoryItem> = emptyList(),
    defaultTooth: String = "11",
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, String, List<com.example.data.repository.ConsumedMaterialRequest>) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var toothNumber by remember { mutableStateOf(defaultTooth) }
    var diagnosis by remember { mutableStateOf("") }
    var procedure by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val selectedQty = remember { androidx.compose.runtime.mutableStateMapOf<String, Long>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isAr) "إضافة علاج منفّذ • ${patient.fullName}" else "Add Executed Treatment • ${patient.fullName}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = toothNumber,
                    onValueChange = { toothNumber = it },
                    label = { Text(if (isAr) "رقم السن (مثال: 14، 36، كامل) *" else "Tooth # (e.g. 14, 36, full) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("treatment_tooth_input")
                )
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text(if (isAr) "التشخيص *" else "Diagnosis *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("treatment_diagnosis_input")
                )
                OutlinedTextField(
                    value = procedure,
                    onValueChange = { procedure = it },
                    label = { Text(if (isAr) "الإجراء المنفّذ فعلياً *" else "Executed Procedure *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("treatment_procedure_input")
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter(Char::isDigit) },
                    label = { Text(if (isAr) "التكلفة (ل.س)" else "Cost (SYP)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("treatment_cost_input")
                )
                if (inventory.isNotEmpty()) {
                    Text(if (isAr) "خصم مواد مستهلكة (اختياري)" else "Deduct Consumed Stock (optional)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(inventory.filter { it.quantity > 0L }, key = { it.id }) { item ->
                            val q = selectedQty[item.id] ?: 0L
                            FilterChip(
                                selected = q > 0L,
                                onClick = {
                                    val next = if (q == 0L) 1L else if (q < item.quantity) q + 1L else 0L
                                    if (next == 0L) selectedQty.remove(item.id) else selectedQty[item.id] = next
                                },
                                label = { Text("${item.name} ($q/${item.quantity})") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isAr) "ملاحظات الطبيبة (اختياري)" else "Doctor Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val consumed = selectedQty.entries.mapNotNull { (id, qty) ->
                        inventory.firstOrNull { it.id == id }?.let {
                            com.example.data.repository.ConsumedMaterialRequest(it, qty)
                        }
                    }
                    onSave(toothNumber, diagnosis, procedure, costText.toLongOrNull() ?: 0L, notes, consumed)
                },
                modifier = Modifier.testTag("save_treatment_button")
            ) {
                Text(if (isAr) "حفظ العلاج المنفّذ" else "Save Treatment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun PaymentFormDialog(
    patients: List<Patient>,
    preselectedPatient: Patient? = null,
    onDismiss: () -> Unit,
    onSave: (Patient, Long, PaymentMethod, String, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var selectedPatient by remember { mutableStateOf(preselectedPatient ?: patients.firstOrNull()) }
    var amountText by remember { mutableStateOf(preselectedPatient?.balanceSyp?.takeIf { it > 0 }?.toString().orEmpty()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var referenceCode by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "تسجيل سند قبض" else "Record Payment Receipt", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (patients.isEmpty()) {
                    Text(
                        if (isAr) "يرجى إضافة مريض أولاً لتسجيل دفعة." else "Please add a patient first to record a payment.",
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(if (isAr) "المريض" else "Patient", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(patients, key = { it.id }) { p ->
                            FilterChip(
                                selected = selectedPatient?.id == p.id,
                                onClick = { selectedPatient = p },
                                label = { Text(p.fullName) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text(if (isAr) "المبلغ (ل.س) *" else "Amount (SYP) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                    )

                    Text(if (isAr) "طريقة الدفع المعتمدة" else "Approved Payment Method", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            FilterChip(
                                selected = method == m,
                                onClick = { method = m },
                                label = { Text(m.label(isAr)) },
                                modifier = Modifier.testTag("payment_method_${m.key}")
                            )
                        }
                    }

                    if (method == PaymentMethod.SHAM_CASH) {
                        OutlinedTextField(
                            value = referenceCode,
                            onValueChange = { referenceCode = it },
                            label = { Text(if (isAr) "رقم عملية شام كاش (اختياري)" else "Sham Cash Reference # (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sham_cash_ref_input")
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(if (isAr) "بيان / ملاحظات (اختياري)" else "Notes (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pat = selectedPatient ?: return@Button
                    onSave(pat, amountText.toLongOrNull() ?: 0L, method, referenceCode, notes)
                },
                enabled = selectedPatient != null,
                modifier = Modifier.testTag("save_payment_button")
            ) {
                Text(if (isAr) "تسجيل الدفعة" else "Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun InventoryFormDialog(
    initialItem: InventoryItem? = null,
    onDismiss: () -> Unit,
    onSave: (String, InventoryCategory, Long, String, Long, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var name by remember { mutableStateOf(initialItem?.name.orEmpty()) }
    var category by remember { mutableStateOf(InventoryCategory.fromKey(initialItem?.category)) }
    var quantityText by remember { mutableStateOf(initialItem?.quantity?.toString() ?: "10") }
    var unit by remember { mutableStateOf(initialItem?.unit ?: if (isAr) "علبة" else "box") }
    var minThresholdText by remember { mutableStateOf(initialItem?.minThreshold?.toString() ?: "5") }
    var supplier by remember { mutableStateOf(initialItem?.supplier.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialItem == null) (if (isAr) "إضافة مادة للمخزون" else "Add Inventory Item")
                else s.editInventoryItem,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isAr) "اسم المادة *" else "Item Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("inventory_name_input")
                )
                Text(if (isAr) "التصنيف" else "Category", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(InventoryCategory.entries) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.label(isAr)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it.filter(Char::isDigit) },
                        label = { Text(if (isAr) "الكمية" else "Quantity") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minThresholdText,
                        onValueChange = { minThresholdText = it.filter(Char::isDigit) },
                        label = { Text(s.alertThresholdLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(if (isAr) "الوحدة (علبة، حقنة، قطعة)" else "Unit (box, syringe, pcs)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text(if (isAr) "المورّد / المستودع (اختياري)" else "Supplier (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        category,
                        quantityText.toLongOrNull() ?: 0L,
                        unit,
                        minThresholdText.toLongOrNull() ?: 5L,
                        supplier
                    )
                },
                modifier = Modifier.testTag("save_inventory_button")
            ) {
                Text(s.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        },
        shape = RoundedCornerShape(22.dp)
    )
}
