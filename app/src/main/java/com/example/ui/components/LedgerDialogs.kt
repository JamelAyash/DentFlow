package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.ClinicInvoice
import com.example.data.model.InventoryItem
import com.example.data.model.Patient
import com.example.data.model.PaymentMethod
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.CashEmerald
import com.example.util.BackupPreview
import com.example.util.ClinicDateUtils
import com.example.util.SypFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceFormDialog(
    patients: List<Patient>,
    onDismiss: () -> Unit,
    onSave: (Patient, String, Long, Long, String, String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var selectedPatient by remember { mutableStateOf(patients.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("0") }
    var dateIso by remember { mutableStateOf(ClinicDateUtils.todayIso()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إصدار فاتورة جديدة" else "New Invoice", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = selectedPatient?.fullName ?: (if (isAr) "اختر مريضاً" else "Select patient"),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isAr) "المريض" else "Patient") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        patients.forEach { pat ->
                            DropdownMenuItem(
                                text = { Text("${pat.fullName} (${pat.fileNumber})") },
                                onClick = { selectedPatient = pat; expanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    label = { Text(if (isAr) "بيان الفاتورة" else "Description") },
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("invoice_desc_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalText, onValueChange = { totalText = it.filter(Char::isDigit) },
                        label = { Text(if (isAr) "الإجمالي (ل.س)" else "Total SYP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("invoice_total_input")
                    )
                    OutlinedTextField(
                        value = paidText, onValueChange = { paidText = it.filter(Char::isDigit) },
                        label = { Text(if (isAr) "المدفوع" else "Paid SYP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dateIso, onValueChange = { dateIso = it },
                    label = { Text(if (isAr) "التاريخ (YYYY-MM-DD)" else "Date (YYYY-MM-DD)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text(if (isAr) "ملاحظات (اختياري)" else "Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = selectedPatient ?: return@Button
                    val total = totalText.toLongOrNull() ?: 0L
                    val paid = (paidText.toLongOrNull() ?: 0L).coerceIn(0L, total)
                    onSave(p, description, total, paid, dateIso, notes)
                },
                enabled = selectedPatient != null && description.trim().length >= 2 && (totalText.toLongOrNull() ?: 0L) > 0L,
                modifier = Modifier.testTag("save_invoice_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun VoidInvoiceDialog(
    invoice: ClinicInvoice,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إلغاء الفاتورة تاريخياً" else "Void Invoice", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isAr) "لحماية سلامة البيانات المالية، لا تُحذف الفاتورة ${invoice.invoiceNumber} بل تُعلَّم كملغاة مع الاحتفاظ بسجلها التاريخي."
                    else "To preserve financial audit history, invoice ${invoice.invoiceNumber} will be marked Voided rather than deleted.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = reason, onValueChange = { reason = it },
                    label = { Text(if (isAr) "سبب الإلغاء" else "Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(reason) }, modifier = Modifier.testTag("confirm_void_invoice")) {
                Text(if (isAr) "تأكيد الإلغاء" else "Void")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseFormDialog(
    inventoryItems: List<InventoryItem>,
    onDismiss: () -> Unit,
    onSave: (InventoryItem, Long, Long, String, PaymentMethod, String, String, Boolean) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var selectedItem by remember { mutableStateOf(inventoryItems.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var qtyText by remember { mutableStateOf("1") }
    var unitCostText by remember { mutableStateOf("") }
    var supplier by remember(selectedItem) { mutableStateOf(selectedItem?.supplier.orEmpty()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var dateIso by remember { mutableStateOf(ClinicDateUtils.todayIso()) }
    var notes by remember { mutableStateOf("") }
    var logAsExpense by remember { mutableStateOf(true) }

    val qty = qtyText.toLongOrNull() ?: 0L
    val unitCost = unitCostText.toLongOrNull() ?: 0L
    val totalPreview = qty * unitCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "تسجيل عملية شراء (توريد مخزون)" else "Record Stock Purchase", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isAr) "الإصدار الأول: بدون رقم تشغيلة أو صورة فاتورة شراء أو إرجاع مورد."
                    else "v1 scope: no batch number, invoice photo, or supplier return.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = selectedItem?.let { "${it.name} (${it.quantity} ${it.unit})" } ?: (if (isAr) "اختر مادة" else "Select item"),
                        onValueChange = {}, readOnly = true,
                        label = { Text(if (isAr) "المادة" else "Item") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        inventoryItems.forEach { inv ->
                            DropdownMenuItem(
                                text = { Text("${inv.name} (${inv.quantity} ${inv.unit})") },
                                onClick = { selectedItem = inv; expanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText, onValueChange = { qtyText = it.filter(Char::isDigit) },
                        label = { Text(if (isAr) "الكمية" else "Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("purchase_qty_input")
                    )
                    OutlinedTextField(
                        value = unitCostText, onValueChange = { unitCostText = it.filter(Char::isDigit) },
                        label = { Text(if (isAr) "سعر الوحدة (ل.س)" else "Unit Cost SYP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("purchase_cost_input")
                    )
                }
                if (totalPreview > 0L) {
                    Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${if (isAr) "الإجمالي" else "Total"}: ${SypFormatter.format(totalPreview, isAr)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text(if (isAr) "المورّد (اختياري)" else "Supplier (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { pm ->
                        FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.label(isAr)) })
                    }
                }
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text(if (isAr) "التاريخ" else "Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "إدراج تلقائي كمصروف مدفوع" else "Auto-log as paid expense", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = logAsExpense, onCheckedChange = { logAsExpense = it })
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(if (isAr) "ملاحظات" else "Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val item = selectedItem ?: return@Button
                    onSave(item, qty, unitCost, supplier, method, dateIso, notes, logAsExpense)
                },
                enabled = selectedItem != null && qty > 0L,
                modifier = Modifier.testTag("save_purchase_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun BackupPassphraseDialog(
    isExport: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    var passphrase by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isExport) (if (isAr) "تشفير النسخة الاحتياطية (AES-256)" else "Backup Encryption (AES-256)")
                else (if (isAr) "فك تشفير النسخة الاحتياطية" else "Unlock Encrypted Backup"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isExport) (if (isAr) "أدخل كلمة مرور لتشفير ملف النسخة بـ AES-256-GCM (أو اتركه فارغاً لحفظ نسخة غير مشفرة موثقة ببصمة SHA-256)."
                    else "Enter a passphrase to encrypt with AES-256-GCM (or leave blank for SHA-256 verified JSON).")
                    else (if (isAr) "هذا الملف مشفر؛ يرجى إدخال كلمة المرور المستخدمة عند التصدير."
                    else "This backup file is encrypted; enter the passphrase used during export."),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(if (isAr) "كلمة المرور" else "Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase.trim().ifEmpty { null }) },
                enabled = isExport || passphrase.isNotBlank(),
                modifier = Modifier.testTag("confirm_backup_passphrase")
            ) {
                Text(if (isExport) (if (isAr) "متابعة وتصدير" else "Export") else (if (isAr) "فك التشفير" else "Unlock"))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun RestorePreviewDialog(
    preview: BackupPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val isAr = LocalAppLanguage.current == AppLanguage.AR
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "معاينة الاستعادة" else "Restore Preview", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (isAr) "تم التحقق من سلامة الملف (SHA-256 ✓)" else "Checksum verified (SHA-256 ✓)",
                    color = CashEmerald,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
                if (preview.wasEncrypted) {
                    Text(if (isAr) "نوع الملف: مشفر AES-256-GCM" else "Format: AES-256-GCM encrypted", style = MaterialTheme.typography.bodySmall)
                }
                Text("${if (isAr) "تاريخ النسخة" else "Created"}: ${ClinicDateUtils.formatDateTimeMillis(preview.createdAtMillis, "-")}", style = MaterialTheme.typography.bodySmall)
                Text("${if (isAr) "المرضى" else "Patients"}: ${preview.patientsCount}", style = MaterialTheme.typography.bodySmall)
                Text("${if (isAr) "المواعيد" else "Appointments"}: ${preview.appointmentsCount}", style = MaterialTheme.typography.bodySmall)
                Text("${if (isAr) "السجلات الطبية" else "Clinical records"}: ${preview.clinicalCount}", style = MaterialTheme.typography.bodySmall)
                Text("${if (isAr) "الدفعات والمصاريف" else "Payments & expenses"}: ${preview.paymentsCount} / ${preview.expensesCount}", style = MaterialTheme.typography.bodySmall)
                Text("${if (isAr) "الفواتير" else "Invoices"}: ${preview.invoicesCount}", style = MaterialTheme.typography.bodySmall)
                Text("${if (isAr) "المخزون والمشتريات" else "Inventory & purchases"}: ${preview.inventoryCount} / ${preview.purchasesCount}", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_restore_backup")) {
                Text(if (isAr) "تأكيد الاستعادة (${preview.totalRecords})" else "Restore (${preview.totalRecords})")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
