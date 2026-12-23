package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.PregnantWoman
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.KpiLavenderTint
import com.example.ui.theme.KpiPeachTint
import com.example.ui.theme.ShamCashIndigo

enum class MedicalRiskTag(
    val labelAr: String,
    val labelEn: String,
    val isCritical: Boolean,
    val isAllergyField: Boolean,
    val icon: ImageVector,
    val keywords: List<String>
) {
    PENICILLIN_ALLERGY(
        labelAr = "حساسية بنسلين",
        labelEn = "Penicillin Allergy",
        isCritical = true,
        isAllergyField = true,
        icon = Icons.Outlined.Medication,
        keywords = listOf("بنسلين", "بنسيلي", "أموكسيسيلين", "اموكسيسيلين", "أوغمنتين", "اوغمنتين", "penicillin", "amox", "augmentin", "beta-lactam")
    ),
    ANESTHETIC_ALLERGY(
        labelAr = "حساسية بنج",
        labelEn = "Anesthetic Allergy",
        isCritical = true,
        isAllergyField = true,
        icon = Icons.Outlined.WarningAmber,
        keywords = listOf("بنج", "تخدير", "مخدر", "ليدوكائين", "أرتيكائين", "anesthe", "anaesthe", "lidocaine", "articaine", "novocaine", "mepivacaine")
    ),
    BLOOD_THINNERS(
        labelAr = "مميّعات دم",
        labelEn = "Blood Thinners",
        isCritical = true,
        isAllergyField = false,
        icon = Icons.Outlined.Bloodtype,
        keywords = listOf("مميع", "مميّع", "مسيل", "وارفارين", "أسبرين", "اسبرين", "بلافيكس", "هيبارين", "thinner", "warfarin", "aspirin", "anticoag", "plavix", "clopidogrel", "heparin")
    ),
    HYPERTENSION(
        labelAr = "ضغط دم",
        labelEn = "Hypertension",
        isCritical = false,
        isAllergyField = false,
        icon = Icons.Outlined.FavoriteBorder,
        keywords = listOf("ضغط", "ارتفاع الضغط", "hypertension", "high blood pressure", "htn")
    ),
    DIABETES(
        labelAr = "سكري",
        labelEn = "Diabetes",
        isCritical = false,
        isAllergyField = false,
        icon = Icons.Outlined.MedicalInformation,
        keywords = listOf("سكري", "السكري", "سكر الدم", "أنسولين", "انسولين", "diabet", "insulin")
    ),
    PREGNANCY(
        labelAr = "حمل",
        labelEn = "Pregnancy",
        isCritical = false,
        isAllergyField = false,
        icon = Icons.Outlined.PregnantWoman,
        keywords = listOf("حامل", "حمل", "pregnan", "gestation")
    );

    fun label(isAr: Boolean): String = if (isAr) labelAr else labelEn

    fun colors(): Pair<Color, Color> = when (this) {
        PENICILLIN_ALLERGY, ANESTHETIC_ALLERGY, BLOOD_THINNERS -> AlertRedContainer to AlertRed
        HYPERTENSION, DIABETES -> AmberContainer to AmberTertiary
        PREGNANCY -> KpiLavenderTint to ShamCashIndigo
    }
}

data class MedicalAlertSummary(
    val detectedTags: List<MedicalRiskTag>,
    val allergiesText: String,
    val medicalNotesText: String
) {
    val hasAllergyText: Boolean get() = allergiesText.isNotBlank()
    val hasCritical: Boolean get() = hasAllergyText || detectedTags.any { it.isCritical }
    val hasAnyAlert: Boolean get() = hasAllergyText || detectedTags.isNotEmpty()
    val hasPregnancyOnly: Boolean get() = !hasAllergyText && detectedTags.size == 1 && detectedTags.first() == MedicalRiskTag.PREGNANCY
}

fun extractMedicalAlerts(allergies: String, medicalNotes: String): MedicalAlertSummary {
    val cleanAllergies = allergies.trim()
    val cleanNotes = medicalNotes.trim()
    val combined = "$cleanAllergies $cleanNotes".lowercase()

    val detected = if (combined.isBlank()) {
        emptyList()
    } else {
        MedicalRiskTag.entries.filter { tag ->
            tag.keywords.any { kw -> combined.contains(kw) }
        }
    }

    return MedicalAlertSummary(
        detectedTags = detected,
        allergiesText = cleanAllergies,
        medicalNotesText = cleanNotes
    )
}

/**
 * Prominent top safety banner for PatientDetailScreen.
 * Highlights drug/anesthetic allergies, blood thinners, hypertension, diabetes, and pregnancy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicalAlertBanner(
    allergies: String,
    medicalNotes: String,
    isAr: Boolean,
    modifier: Modifier = Modifier,
    onEditAlerts: (() -> Unit)? = null
) {
    val summary = extractMedicalAlerts(allergies, medicalNotes)
    if (!summary.hasAnyAlert) return

    val (bg, accent, icon) = when {
        summary.hasCritical -> Triple(AlertRedContainer.copy(alpha = 0.85f), AlertRed, Icons.Outlined.WarningAmber)
        summary.hasPregnancyOnly -> Triple(KpiLavenderTint, ShamCashIndigo, Icons.Outlined.PregnantWoman)
        else -> Triple(KpiPeachTint, AmberTertiary, Icons.Outlined.MedicalInformation)
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("medical_alert_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (summary.hasCritical) {
                            if (isAr) "تنبيه طبي هام" else "Critical Medical Alert"
                        } else {
                            if (isAr) "ملاحظة طبية / حالة مزمنة" else "Medical Precaution"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAr) "يُرجى المراجعة قبل التخدير أو وصف الدواء" else "Review before anesthesia or prescribing",
                        style = MaterialTheme.typography.labelSmall,
                        color = DentFlowNavy.copy(alpha = 0.75f)
                    )
                }
                if (onEditAlerts != null) {
                    IconButton(
                        onClick = onEditAlerts,
                        modifier = Modifier.testTag("edit_medical_alerts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = if (isAr) "إضافة أو تعديل التنبيهات الطبية" else "Add or edit medical alerts",
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (summary.detectedTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    summary.detectedTags.forEach { tag ->
                        val (chipBg, chipFg) = tag.colors()
                        Surface(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, chipFg.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = tag.icon,
                                    contentDescription = null,
                                    tint = chipFg,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = tag.label(isAr),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chipFg,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (summary.allergiesText.isNotBlank()) {
                Text(
                    text = "${if (isAr) "الحساسية" else "Allergies"}: ${summary.allergiesText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DentFlowNavy,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (summary.medicalNotesText.isNotBlank()) {
                Text(
                    text = "${if (isAr) "ملاحظات طبية" else "Medical Notes"}: ${summary.medicalNotesText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DentFlowNavy.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/**
 * Compact scrollable alert pills for appointment cards and patient list rows.
 */
@Composable
fun CompactMedicalAlertChips(
    allergies: String,
    medicalNotes: String,
    isAr: Boolean,
    modifier: Modifier = Modifier,
    maxVisible: Int = 3
) {
    val summary = extractMedicalAlerts(allergies, medicalNotes)
    if (!summary.hasAnyAlert) return

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (summary.detectedTags.isEmpty() && summary.hasAllergyText) {
            Surface(
                color = AlertRedContainer,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.8.dp, AlertRed.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = AlertRed,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "${if (isAr) "حساسية" else "Allergy"}: ${summary.allergiesText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlertRed,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            summary.detectedTags.take(maxVisible).forEach { tag ->
                val (chipBg, chipFg) = tag.colors()
                Surface(
                    color = chipBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.8.dp, chipFg.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = tag.icon,
                            contentDescription = null,
                            tint = chipFg,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = tag.label(isAr),
                            style = MaterialTheme.typography.labelSmall,
                            color = chipFg,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
            val extraCount = summary.detectedTags.size - maxVisible
            if (extraCount > 0) {
                Surface(
                    color = AlertRedContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "+$extraCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = AlertRed,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Quick-toggle chips for PatientFormDialog so doctors can log common risk conditions in one tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientMedicalPresetSelector(
    allergies: String,
    medicalNotes: String,
    isAr: Boolean,
    onAllergiesChange: (String) -> Unit,
    onMedicalNotesChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (isAr) "تنبيهات طبية سريعة (اضغط للإضافة/الإزالة)" else "Quick Medical Alerts (tap to toggle)",
            style = MaterialTheme.typography.labelMedium,
            color = DentFlowNavy,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MedicalRiskTag.entries.forEach { tag ->
                val targetText = if (tag.isAllergyField) allergies else medicalNotes
                val isSelected = tag.keywords.any { targetText.lowercase().contains(it) }
                val (chipBg, chipFg) = tag.colors()
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val updated = togglePresetText(targetText, tag.label(isAr), tag.keywords, isSelected)
                        if (tag.isAllergyField) onAllergiesChange(updated) else onMedicalNotesChange(updated)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = tag.icon,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White,
                        labelColor = DentFlowNavy,
                        iconColor = chipFg,
                        selectedContainerColor = chipBg,
                        selectedLabelColor = chipFg,
                        selectedLeadingIconColor = chipFg
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = chipFg.copy(alpha = 0.25f),
                        selectedBorderColor = chipFg.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    label = {
                        Text(
                            text = tag.label(isAr),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }
    }
}

private fun togglePresetText(
    current: String,
    label: String,
    keywords: List<String>,
    currentlySelected: Boolean
): String {
    val parts = current.split(",", "،")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toMutableList()
    if (currentlySelected) {
        parts.removeAll { part -> keywords.any { kw -> part.lowercase().contains(kw) } }
    } else if (parts.none { part -> keywords.any { kw -> part.lowercase().contains(kw) } }) {
        parts.add(label)
    }
    return parts.joinToString("، ")
}

/**
 * Doctor-only quick dialog to add, customize, or update a patient's medical alerts
 * (drug/anesthetic allergies, chronic conditions, custom warnings).
 */
@Composable
fun MedicalAlertsDialog(
    patientName: String,
    initialAllergies: String,
    initialMedicalNotes: String,
    isAr: Boolean,
    onDismiss: () -> Unit,
    onSave: (allergies: String, medicalNotes: String) -> Unit
) {
    var allergies by remember { mutableStateOf(initialAllergies) }
    var medicalNotes by remember { mutableStateOf(initialMedicalNotes) }
    var customAllergyDraft by remember { mutableStateOf("") }
    var customNoteDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isAr) "التنبيهات الطبية" else "Medical Alerts",
                    style = MaterialTheme.typography.titleMedium,
                    color = DentFlowNavy,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = patientName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PatientMedicalPresetSelector(
                    allergies = allergies,
                    medicalNotes = medicalNotes,
                    isAr = isAr,
                    onAllergiesChange = { allergies = it },
                    onMedicalNotesChange = { medicalNotes = it }
                )

                // Quick add custom drug allergy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customAllergyDraft,
                        onValueChange = { customAllergyDraft = it },
                        label = { Text(if (isAr) "إضافة حساسية مخصّصة" else "Add custom allergy") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = dentFlowTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("custom_allergy_input")
                    )
                    IconButton(
                        onClick = {
                            val trimmed = customAllergyDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                allergies = appendUniqueAlertItem(allergies, trimmed)
                                customAllergyDraft = ""
                            }
                        },
                        modifier = Modifier.testTag("add_custom_allergy_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(AlertRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = AlertRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Quick add custom chronic condition / precaution
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customNoteDraft,
                        onValueChange = { customNoteDraft = it },
                        label = { Text(if (isAr) "إضافة حالة مزمنة / ملاحظة" else "Add condition / note") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = dentFlowTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("custom_medical_note_input")
                    )
                    IconButton(
                        onClick = {
                            val trimmed = customNoteDraft.trim()
                            if (trimmed.isNotEmpty()) {
                                medicalNotes = appendUniqueAlertItem(medicalNotes, trimmed)
                                customNoteDraft = ""
                            }
                        },
                        modifier = Modifier.testTag("add_custom_medical_note_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(KpiPeachTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = AmberTertiary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text(if (isAr) "قائمة الحساسية المسجّلة" else "Recorded Allergies") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = dentFlowTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("medical_alerts_allergies_field")
                )

                OutlinedTextField(
                    value = medicalNotes,
                    onValueChange = { medicalNotes = it },
                    label = { Text(if (isAr) "قائمة الملاحظات الطبية" else "Recorded Medical Notes") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = dentFlowTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("medical_alerts_notes_field")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalAllergies = appendUniqueAlertItem(allergies, customAllergyDraft.trim())
                    val finalNotes = appendUniqueAlertItem(medicalNotes, customNoteDraft.trim())
                    onSave(finalAllergies, finalNotes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_medical_alerts_button")
            ) {
                Text(if (isAr) "حفظ التنبيهات" else "Save Alerts", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إلغاء" else "Cancel", color = DentFlowNavy)
            }
        }
    )
}

private fun appendUniqueAlertItem(current: String, item: String): String {
    val cleanItem = item.trim()
    val parts = current.split(",", "،")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toMutableList()
    if (cleanItem.isNotEmpty() && parts.none { it.equals(cleanItem, ignoreCase = true) }) {
        parts.add(cleanItem)
    }
    return parts.joinToString("، ")
}

