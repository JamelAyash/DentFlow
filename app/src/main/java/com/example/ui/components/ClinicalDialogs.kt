package com.example.ui.components

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AttachmentCategory
import com.example.data.model.ClinicExpense
import com.example.data.model.DiagnosisRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.Patient
import com.example.data.model.PaymentMethod
import com.example.data.model.PlanItemStatus
import com.example.data.model.TreatmentPlan
import com.example.data.model.TreatmentPlanItem
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.util.ClinicDateUtils
import com.example.util.CsvImportPreview
import java.util.UUID

@Composable
fun DiagnosisFormDialog(
    initial: DiagnosisRecord?,
    defaultTooth: String = "11",
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var tooth by remember { mutableStateOf(initial?.toothNumber ?: defaultTooth) }
    var findings by remember { mutableStateOf(initial?.findings.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) (if (isAr) "تشخيص جديد" else "New Diagnosis")
                else (if (isAr) "تعديل التشخيص" else "Edit Diagnosis"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = tooth, onValueChange = { tooth = it }, label = { Text(if (isAr) "رقم السن *" else "Tooth # *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("diagnosis_tooth_input"))
                OutlinedTextField(value = findings, onValueChange = { findings = it }, label = { Text(if (isAr) "نتائج التشخيص *" else "Findings *") }, maxLines = 3, modifier = Modifier.fillMaxWidth().testTag("diagnosis_findings_input"))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isAr) "ملاحظات (اختياري)" else "Notes (optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(tooth, findings, notes) }, modifier = Modifier.testTag("save_diagnosis_btn")) { Text(s.save) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun TreatmentPlanFormDialog(
    initial: TreatmentPlan?,
    defaultTooth: String = "14",
    onDismiss: () -> Unit,
    onSave: (String, List<TreatmentPlanItem>) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    val items = remember {
        mutableStateListOf<TreatmentPlanItem>().apply {
            if (initial != null) addAll(initial.items)
        }
    }
    var newTooth by remember { mutableStateOf(defaultTooth) }
    var newProc by remember { mutableStateOf("") }
    var newCost by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) (if (isAr) "خطة علاجية مقترحة جديدة" else "New Proposed Treatment Plan")
                else (if (isAr) "تعديل الخطة العلاجية" else "Edit Treatment Plan"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.activePlanLimitNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isAr) "عنوان الخطة *" else "Plan Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("plan_title_input"))
                HorizontalDivider()
                Text(if (isAr) "إضافة إجراء إلى الخطة" else "Add Procedure to Plan", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = newTooth, onValueChange = { newTooth = it }, label = { Text(if (isAr) "السن" else "Tooth") }, singleLine = true, modifier = Modifier.weight(0.35f))
                    OutlinedTextField(value = newCost, onValueChange = { newCost = it.filter(Char::isDigit) }, label = { Text(if (isAr) "التكلفة" else "Cost") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.65f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = newProc, onValueChange = { newProc = it }, label = { Text(if (isAr) "الإجراء المقترح" else "Procedure") }, singleLine = true, modifier = Modifier.weight(1f).testTag("plan_item_proc_input"))
                    IconButton(
                        onClick = {
                            if (newProc.isNotBlank()) {
                                items.add(
                                    TreatmentPlanItem(
                                        id = "pi_${UUID.randomUUID().toString().take(8)}",
                                        toothNumber = newTooth.ifBlank { "—" },
                                        procedureName = newProc.trim(),
                                        estimatedCostSyp = newCost.toLongOrNull() ?: 0L,
                                        status = PlanItemStatus.REQUIRED.key
                                    )
                                )
                                newProc = ""; newCost = ""
                            }
                        },
                        modifier = Modifier.testTag("add_plan_item_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                items.forEachIndexed { idx, item ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("• #${item.toothNumber} ${item.procedureName} (${item.estimatedCostSyp})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { items.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = s.delete, tint = AlertRed)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, items.toList()) },
                enabled = title.trim().length >= 2 && items.isNotEmpty(),
                modifier = Modifier.testTag("save_plan_btn")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun ExpenseFormDialog(
    initial: ClinicExpense? = null,
    onDismiss: () -> Unit,
    onSave: (String, ExpenseCategory, Long, String, PaymentMethod, String, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(ExpenseCategory.fromKey(initial?.category)) }
    var amountText by remember { mutableStateOf(initial?.amountSyp?.toString().orEmpty()) }
    var paymentStatus by remember { mutableStateOf(initial?.paymentStatus ?: "paid") }
    var method by remember { mutableStateOf(PaymentMethod.fromKey(initial?.method)) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    val date = initial?.expenseDate?.ifBlank { ClinicDateUtils.todayIso() } ?: ClinicDateUtils.todayIso()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addExpense, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isAr) "بيان المصروف *" else "Expense Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("expense_title_input"))
                OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter(Char::isDigit) }, label = { Text(if (isAr) "المبلغ (ل.س) *" else "Amount (SYP) *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExpenseCategory.entries) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label(isAr)) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paymentStatus == "paid", onClick = { paymentStatus = "paid" }, label = { Text(s.paid) })
                    FilterChip(selected = paymentStatus == "unpaid", onClick = { paymentStatus = "unpaid" }, label = { Text(s.unpaid) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label(isAr)) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isAr) "ملاحظات (اختياري)" else "Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, category, amountText.toLongOrNull() ?: 0L, paymentStatus, method, date, notes) }, modifier = Modifier.testTag("save_expense_btn")) {
                Text(s.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun AttachmentFormDialog(
    onDismiss: () -> Unit,
    onSave: (AttachmentCategory, String, String, String, String, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    val context = LocalContext.current
    var category by remember { mutableStateOf(AttachmentCategory.XRAY) }
    var title by remember { mutableStateOf("") }
    var linkedTo by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var mimeType by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            pickedUri = uri
            mimeType = context.contentResolver.getType(uri).orEmpty()
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) fileName = c.getString(0).orEmpty()
            }
            if (title.isBlank()) title = fileName.substringBeforeLast(".")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إضافة مرفق طبي" else "Add Medical Attachment", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AttachmentCategory.entries) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label(isAr)) })
                    }
                }
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("image/*", "application/pdf", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null)
                    Text(fileName.ifBlank { if (isAr) "اختيار ملف / صورة أشعة" else "Choose file / X-Ray" })
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isAr) "عنوان المرفق *" else "Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = linkedTo, onValueChange = { linkedTo = it }, label = { Text(if (isAr) "ربط بـ (سن # / زيارة / خطة)" else "Link to (Tooth # / Visit / Plan)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    if (isAr) "ملاحظة: تُزامَن بيانات المرفق سحابياً، بينما يبقى الملف الأصلي محفوظاً على هذا الجهاز ما لم يُفعّل Firebase Storage."
                    else "Note: Attachment metadata syncs to the cloud; file binaries stay on this device unless Firebase Storage is enabled.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, title, fileName.ifBlank { "attachment" }, mimeType, linkedTo, pickedUri?.toString().orEmpty()) },
                enabled = title.trim().length >= 2
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun CsvImportPreviewDialog(
    preview: CsvImportPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "معاينة استيراد Excel قبل التأكيد" else "Excel Import Validation Preview", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isAr) "سجلات صالحة للاستيراد: ${preview.validRows.size}" else "Valid rows: ${preview.validRows.size}", color = CashEmerald, fontWeight = FontWeight.Bold)
                Text(if (isAr) "ملفات مكررة (سيتم تخطيها): ${preview.duplicateRows.size}" else "Duplicates (skipped): ${preview.duplicateRows.size}", color = AmberTertiary, fontWeight = FontWeight.Bold)
                Text(if (isAr) "صفوف بها أخطاء: ${preview.errorRows.size}" else "Error rows: ${preview.errorRows.size}", color = AlertRed, fontWeight = FontWeight.Bold)
                if (preview.errorRows.isNotEmpty()) {
                    HorizontalDivider()
                    preview.errorRows.take(6).forEach { r ->
                        Text("• #${r.rowNumber}: ${r.error}", style = MaterialTheme.typography.bodySmall, color = AlertRed)
                    }
                }
                if (preview.duplicateRows.isNotEmpty()) {
                    HorizontalDivider()
                    preview.duplicateRows.take(6).forEach { r ->
                        Text("• #${r.rowNumber}: ${r.fullName} (${r.phone})", style = MaterialTheme.typography.bodySmall, color = AmberTertiary)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = preview.validRows.isNotEmpty()) {
                Text(if (isAr) "تأكيد استيراد ${preview.validRows.size}" else "Confirm ${preview.validRows.size}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
        shape = RoundedCornerShape(22.dp)
    )
}

@Composable
fun MergePatientDialog(
    source: Patient,
    candidates: List<Patient>,
    onConfirm: (Patient) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var selectedTarget by remember { mutableStateOf(candidates.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.mergeFile, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isAr) "سيتم نقل جميع المواعيد والعلاجات والدفعات والخطط والمرفقات من (${source.fullName}) إلى الملف المختار وأرشفة المصدر."
                    else "All records from (${source.fullName}) will move into the selected target file and the source will be archived.",
                    style = MaterialTheme.typography.bodySmall
                )
                candidates.forEach { cand ->
                    FilterChip(
                        selected = selectedTarget?.id == cand.id,
                        onClick = { selectedTarget = cand },
                        label = { Text("${cand.fullName} (${cand.fileNumber})") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { selectedTarget?.let(onConfirm) }, enabled = selectedTarget != null) {
                Text(s.mergeFile)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
        shape = RoundedCornerShape(22.dp)
    )
}
