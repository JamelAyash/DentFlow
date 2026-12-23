package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DiagnosisRecord
import com.example.data.model.PlanItemStatus
import com.example.data.model.Treatment
import com.example.data.model.TreatmentPlan
import com.example.data.model.TreatmentPlanItem
import com.example.data.model.UserRole
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowLightBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.DentFlowSoftWhite
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.ToothCrownGold
import com.example.ui.theme.ToothEnamelOutline
import com.example.ui.theme.ToothEndoBlue
import com.example.ui.theme.ToothGumBorder
import com.example.ui.theme.ToothGumSoft
import com.example.util.SypFormatter
import kotlin.math.abs

private val UpperRightFdi = listOf("18", "17", "16", "15", "14", "13", "12", "11")
private val UpperLeftFdi = listOf("21", "22", "23", "24", "25", "26", "27", "28")
private val LowerRightFdi = listOf("48", "47", "46", "45", "44", "43", "42", "41")
private val LowerLeftFdi = listOf("31", "32", "33", "34", "35", "36", "37", "38")
private val AllFdiTeeth: Set<String> = (UpperRightFdi + UpperLeftFdi + LowerRightFdi + LowerLeftFdi).toSet()
private val FdiNumberRegex = Regex("\\b([1-4][1-8])\\b")

private data class ToothClinicalSummary(
    val toothNumber: String,
    val diagnoses: List<DiagnosisRecord>,
    val activePlanItems: List<Pair<TreatmentPlan, TreatmentPlanItem>>,
    val executedTreatments: List<Treatment>
) {
    val hasDiagnosis: Boolean get() = diagnoses.isNotEmpty()
    val hasPlanned: Boolean get() = activePlanItems.any { it.second.status != PlanItemStatus.CANCELLED.key }
    val hasExecuted: Boolean get() = executedTreatments.isNotEmpty()

    val primaryStatus: ToothVisualStatus
        get() = when {
            hasExecuted -> ToothVisualStatus.EXECUTED
            hasPlanned -> ToothVisualStatus.PLANNED
            hasDiagnosis -> ToothVisualStatus.DIAGNOSED
            else -> ToothVisualStatus.HEALTHY
        }

    val conditions: Set<ToothConditionMark>
        get() = detectToothConditions(
            buildList {
                diagnoses.forEach { add(it.findings); add(it.notes) }
                activePlanItems.forEach { (_, item) ->
                    if (item.status != PlanItemStatus.CANCELLED.key) add(item.procedureName)
                }
                executedTreatments.forEach { add(it.procedure); add(it.diagnosis); add(it.notes) }
            }
        )
}

private fun normalizeDigits(input: String): String = buildString(input.length) {
    for (ch in input) {
        when (ch) {
            in '\u0660'..'\u0669' -> append(('0' + (ch - '\u0660')))
            in '\u06F0'..'\u06F9' -> append(('0' + (ch - '\u06F0')))
            else -> append(ch)
        }
    }
}

private fun extractToothNumbers(raw: String): Set<String> {
    if (raw.isBlank()) return emptySet()
    return FdiNumberRegex.findAll(normalizeDigits(raw))
        .map { it.groupValues[1] }
        .filter { it in AllFdiTeeth }
        .toSet()
}

private fun toothAnatomicalName(tooth: String, isAr: Boolean): String {
    if (tooth.length != 2) return if (isAr) "سن #$tooth" else "Tooth #$tooth"
    val quad = if (isAr) {
        when (tooth[0]) { '1' -> "علوي أيمن"; '2' -> "علوي أيسر"; '3' -> "سفلي أيسر"; '4' -> "سفلي أيمن"; else -> "" }
    } else {
        when (tooth[0]) { '1' -> "Upper Right"; '2' -> "Upper Left"; '3' -> "Lower Left"; '4' -> "Lower Right"; else -> "" }
    }
    val pos = if (isAr) {
        when (tooth[1]) {
            '1' -> "قاطع مركزي"; '2' -> "قاطع جانبي"; '3' -> "ناب"; '4' -> "ضاحك أول"
            '5' -> "ضاحك ثاني"; '6' -> "رحى أولى"; '7' -> "رحى ثانية"; '8' -> "ضرس عقل"; else -> "سن"
        }
    } else {
        when (tooth[1]) {
            '1' -> "Central Incisor"; '2' -> "Lateral Incisor"; '3' -> "Canine"; '4' -> "First Premolar"
            '5' -> "Second Premolar"; '6' -> "First Molar"; '7' -> "Second Molar"; '8' -> "Third Molar"; else -> "Tooth"
        }
    }
    return if (isAr) "$pos $quad" else "$quad $pos"
}

private fun statusLabel(status: ToothVisualStatus, isAr: Boolean): String = when (status) {
    ToothVisualStatus.HEALTHY -> if (isAr) "سليم" else "Healthy"
    ToothVisualStatus.DIAGNOSED -> if (isAr) "تشخيص" else "Diagnosed"
    ToothVisualStatus.PLANNED -> if (isAr) "ضمن الخطة" else "Planned"
    ToothVisualStatus.EXECUTED -> if (isAr) "علاج منفّذ" else "Treated"
}

private fun conditionBadgeLabel(mark: ToothConditionMark, isAr: Boolean): Pair<String, Color> = when (mark) {
    ToothConditionMark.MISSING -> (if (isAr) "مفقود/قلع" else "Missing") to AlertRed
    ToothConditionMark.ROOT_CANAL -> (if (isAr) "علاج عصب" else "Root Canal") to ToothEndoBlue
    ToothConditionMark.CROWN -> (if (isAr) "تاج/تلبيسة" else "Crown") to ToothCrownGold
    ToothConditionMark.IMPLANT -> (if (isAr) "زرعة" else "Implant") to DentFlowAqua
    ToothConditionMark.CARIES_OR_FILLING -> (if (isAr) "تسوس/حشوة" else "Filling/Caries") to AmberTertiary
}

/**
 * Natural parabolic arch curve offset: incisors gently elevated toward the bite midline,
 * molars gently stepped back along the jaw arc.
 */
private fun archCurveOffsetDp(indexInRow: Int, isUpper: Boolean, zoomMode: Boolean): Dp {
    val distFromMid = abs(indexInRow - 7.5f)
    val curve = (distFromMid * distFromMid) * (if (zoomMode) 0.14f else 0.11f)
    return if (isUpper) (-curve).dp else curve.dp
}

@Composable
fun DentalChartSection(
    diagnoses: List<DiagnosisRecord>,
    treatmentPlans: List<TreatmentPlan>,
    treatments: List<Treatment>,
    activeRole: UserRole,
    isAr: Boolean,
    onAddDiagnosis: (String) -> Unit,
    onCreatePlan: (String) -> Unit,
    onAddTreatment: (String) -> Unit
) {
    var selectedTooth by remember { mutableStateOf<String?>(null) }
    var isZoomMode by remember { mutableStateOf(false) }

    val summaries = remember(diagnoses, treatmentPlans, treatments) {
        val diagMap = mutableMapOf<String, MutableList<DiagnosisRecord>>()
        diagnoses.forEach { d -> extractToothNumbers(d.toothNumber).forEach { diagMap.getOrPut(it) { mutableListOf() }.add(d) } }
        val planMap = mutableMapOf<String, MutableList<Pair<TreatmentPlan, TreatmentPlanItem>>>()
        treatmentPlans.forEach { plan ->
            plan.items.forEach { item ->
                extractToothNumbers(item.toothNumber).forEach { planMap.getOrPut(it) { mutableListOf() }.add(plan to item) }
            }
        }
        val treatMap = mutableMapOf<String, MutableList<Treatment>>()
        treatments.forEach { t -> extractToothNumbers(t.toothNumber).forEach { treatMap.getOrPut(it) { mutableListOf() }.add(t) } }
        AllFdiTeeth.associateWith { num ->
            ToothClinicalSummary(num, diagMap[num].orEmpty(), planMap[num].orEmpty(), treatMap[num].orEmpty())
        }
    }

    val diagnosedCount = remember(summaries) { summaries.values.count { it.hasDiagnosis } }
    val plannedCount = remember(summaries) { summaries.values.count { it.hasPlanned } }
    val executedCount = remember(summaries) { summaries.values.count { it.hasExecuted } }
    val healthyCount = remember(summaries) { summaries.values.count { it.primaryStatus == ToothVisualStatus.HEALTHY } }
    val hasActivePlan = remember(treatmentPlans) { treatmentPlans.any { it.status == "active" } }

    val archScrollState = rememberScrollState()
    LaunchedEffect(isZoomMode) {
        if (isZoomMode && archScrollState.maxValue > 0) {
            archScrollState.scrollTo(archScrollState.maxValue / 2)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, SubtleOutline),
            modifier = Modifier.fillMaxWidth().testTag("dental_chart_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header with Fit-to-Screen / Zoom pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (isAr) "مخطط الأسنان التفاعلي" else "Interactive Dental Chart",
                            style = MaterialTheme.typography.titleMedium,
                            color = DentFlowNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "FDI (11–48) • اضغط على أي سن للتفاصيل" else "FDI (11–48) • Tap any tooth to inspect",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = { isZoomMode = !isZoomMode },
                        color = if (isZoomMode) DentFlowBlue else KpiBlueTint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("dental_chart_zoom_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isZoomMode) Icons.Outlined.ZoomOutMap else Icons.Outlined.ZoomIn,
                                contentDescription = null,
                                tint = if (isZoomMode) Color.White else DentFlowBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isZoomMode) (if (isAr) "عرض كامل" else "Fit All") else (if (isAr) "تكبير" else "Zoom"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isZoomMode) Color.White else DentFlowBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Compact live status counts row
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendChip(Color.White, ToothEnamelOutline, if (isAr) "سليم ($healthyCount)" else "Healthy ($healthyCount)")
                    ChartLegendChip(AmberContainer, AmberTertiary, if (isAr) "تشخيص ($diagnosedCount)" else "Diagnosed ($diagnosedCount)")
                    ChartLegendChip(DentFlowLightBlue, DentFlowBlue, if (isAr) "مخطط ($plannedCount)" else "Planned ($plannedCount)")
                    ChartLegendChip(CashEmeraldContainer, CashEmerald, if (isAr) "منفّذ ($executedCount)" else "Treated ($executedCount)")
                }

                // Condition icon key (compact, scannable)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConditionKeyItem("X", AlertRed, if (isAr) "مفقود/قلع" else "Missing")
                    ConditionKeyItem("│", ToothEndoBlue, if (isAr) "عصب" else "Endo")
                    ConditionKeyItem("∩", ToothCrownGold, if (isAr) "تاج/زرعة" else "Crown/Implant")
                    ConditionKeyItem("●", AmberTertiary, if (isAr) "تسوس/حشوة" else "Caries/Fill")
                }

                // Strictly LTR anatomical panoramic jaw tray
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(DentFlowSoftWhite)
                            .border(1.dp, SubtleOutline, RoundedCornerShape(18.dp))
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                    ) {
                        val midlineGapDp = if (isZoomMode) 12.dp else 6.dp
                        val toothWidthDp = if (isZoomMode) {
                            42.dp
                        } else {
                            // Fit all 16 teeth + midline comfortably across ANY phone width (320dp–440dp+)
                            ((maxWidth - midlineGapDp - 2.dp) / 16f).coerceIn(15.dp, 40.dp)
                        }
                        val toothHeightDp = (toothWidthDp * 1.62f).coerceIn(28.dp, 58.dp)
                        val rowModifier = if (isZoomMode) {
                            Modifier.horizontalScroll(archScrollState).padding(horizontal = 8.dp)
                        } else {
                            Modifier.fillMaxWidth()
                        }

                        Column(
                            modifier = rowModifier,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Upper Right / Left labels
                            Row(
                                modifier = Modifier.width(toothWidthDp * 16 + midlineGapDp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isAr) "يمين R" else "Right R", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                Text(if (isAr) "الفك العلوي • Upper" else "Upper Arch", style = MaterialTheme.typography.labelSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                Text(if (isAr) "يسار L" else "Left L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }

                            // Upper Gum Band + 16 Teeth
                            Box(
                                modifier = Modifier.padding(top = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(toothWidthDp * 16 + midlineGapDp)
                                        .height(toothHeightDp * 0.42f)
                                        .align(Alignment.TopCenter)
                                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                                        .background(Brush.verticalGradient(listOf(ToothGumSoft, ToothGumSoft.copy(alpha = 0.25f))))
                                        .border(0.8.dp, ToothGumBorder.copy(alpha = 0.5f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                                )
                                ArchTeethRow(
                                    rightTeeth = UpperRightFdi,
                                    leftTeeth = UpperLeftFdi,
                                    isUpper = true,
                                    toothWidth = toothWidthDp,
                                    toothHeight = toothHeightDp,
                                    midlineGap = midlineGapDp,
                                    zoomMode = isZoomMode,
                                    summaries = summaries,
                                    selectedTooth = selectedTooth,
                                    isAr = isAr,
                                    onSelect = { selectedTooth = it }
                                )
                            }

                            // Subtle Occlusion Midline Guide
                            Row(
                                modifier = Modifier.width(toothWidthDp * 16 + midlineGapDp).padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = SubtleOutline)
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(DentFlowAqua.copy(alpha = 0.7f)))
                                HorizontalDivider(modifier = Modifier.weight(1f), color = SubtleOutline)
                            }

                            // Lower Gum Band + 16 Teeth
                            Box(
                                modifier = Modifier.padding(bottom = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(toothWidthDp * 16 + midlineGapDp)
                                        .height(toothHeightDp * 0.42f)
                                        .align(Alignment.BottomCenter)
                                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp, topStart = 6.dp, topEnd = 6.dp))
                                        .background(Brush.verticalGradient(listOf(ToothGumSoft.copy(alpha = 0.25f), ToothGumSoft)))
                                        .border(0.8.dp, ToothGumBorder.copy(alpha = 0.5f), RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp, topStart = 6.dp, topEnd = 6.dp))
                                )
                                ArchTeethRow(
                                    rightTeeth = LowerRightFdi,
                                    leftTeeth = LowerLeftFdi,
                                    isUpper = false,
                                    toothWidth = toothWidthDp,
                                    toothHeight = toothHeightDp,
                                    midlineGap = midlineGapDp,
                                    zoomMode = isZoomMode,
                                    summaries = summaries,
                                    selectedTooth = selectedTooth,
                                    isAr = isAr,
                                    onSelect = { selectedTooth = it }
                                )
                            }

                            // Lower Right / Left labels
                            Row(
                                modifier = Modifier.width(toothWidthDp * 16 + midlineGapDp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isAr) "يمين R" else "Right R", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                Text(if (isAr) "الفك السفلي • Lower" else "Lower Arch", style = MaterialTheme.typography.labelSmall, color = DentFlowNavy, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                Text(if (isAr) "يسار L" else "Left L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // Animated Selected Tooth Inspection Card with magnified Canvas preview
        AnimatedVisibility(
            visible = selectedTooth != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            selectedTooth?.let { tooth ->
                SelectedToothDetailCard(
                    summary = summaries.getValue(tooth),
                    activeRole = activeRole,
                    hasActivePlan = hasActivePlan,
                    isAr = isAr,
                    onClear = { selectedTooth = null },
                    onAddDiagnosis = { onAddDiagnosis(tooth) },
                    onCreatePlan = { onCreatePlan(tooth) },
                    onAddTreatment = { onAddTreatment(tooth) }
                )
            }
        }
    }
}

@Composable
private fun ArchTeethRow(
    rightTeeth: List<String>,
    leftTeeth: List<String>,
    isUpper: Boolean,
    toothWidth: Dp,
    toothHeight: Dp,
    midlineGap: Dp,
    zoomMode: Boolean,
    summaries: Map<String, ToothClinicalSummary>,
    selectedTooth: String?,
    isAr: Boolean,
    onSelect: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        rightTeeth.forEachIndexed { idx, num ->
            ToothSlot(
                summary = summaries.getValue(num),
                isUpper = isUpper,
                slotWidth = toothWidth,
                toothHeight = toothHeight,
                offsetY = archCurveOffsetDp(idx, isUpper, zoomMode),
                selected = selectedTooth == num,
                isCompact = !zoomMode && toothWidth < 26.dp,
                isAr = isAr,
                onClick = { onSelect(num) }
            )
        }
        Box(
            modifier = Modifier
                .width(midlineGap)
                .height(toothHeight * 0.85f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(toothHeight * 0.72f)
                    .background(DentFlowBlue.copy(alpha = 0.35f), RoundedCornerShape(1.dp))
            )
        }
        leftTeeth.forEachIndexed { idx, num ->
            ToothSlot(
                summary = summaries.getValue(num),
                isUpper = isUpper,
                slotWidth = toothWidth,
                toothHeight = toothHeight,
                offsetY = archCurveOffsetDp(idx + 8, isUpper, zoomMode),
                selected = selectedTooth == num,
                isCompact = !zoomMode && toothWidth < 26.dp,
                isAr = isAr,
                onClick = { onSelect(num) }
            )
        }
    }
}

@Composable
private fun ToothSlot(
    summary: ToothClinicalSummary,
    isUpper: Boolean,
    slotWidth: Dp,
    toothHeight: Dp,
    offsetY: Dp,
    selected: Boolean,
    isCompact: Boolean,
    isAr: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "toothScale"
    )
    val labelColor = when (summary.primaryStatus) {
        ToothVisualStatus.EXECUTED -> CashEmerald
        ToothVisualStatus.PLANNED -> DentFlowBlue
        ToothVisualStatus.DIAGNOSED -> OnAmberContainer
        ToothVisualStatus.HEALTHY -> DentFlowNavy.copy(alpha = 0.75f)
    }
    val accessibilityDesc = "${if (isAr) "سن" else "Tooth"} ${summary.toothNumber}, ${toothAnatomicalName(summary.toothNumber, isAr)}, ${statusLabel(summary.primaryStatus, isAr)}"

    Column(
        modifier = Modifier
            .width(slotWidth)
            .offset(y = offsetY)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) KpiBlueTint else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.5.dp, DentFlowBlue, RoundedCornerShape(10.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .semantics { contentDescription = accessibilityDesc }
            .testTag("tooth_${summary.toothNumber}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (!isUpper) {
            Text(
                text = summary.toothNumber,
                fontSize = if (isCompact) 7.5.sp else 10.sp,
                lineHeight = 10.sp,
                fontWeight = if (selected || summary.primaryStatus != ToothVisualStatus.HEALTHY) FontWeight.Bold else FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                softWrap = false
            )
        }

        AnatomicalToothCanvas(
            toothNumber = summary.toothNumber,
            isUpper = isUpper,
            status = summary.primaryStatus,
            conditions = summary.conditions,
            selected = selected,
            modifier = Modifier
                .width((slotWidth - 1.dp).coerceAtLeast(14.dp))
                .height(toothHeight)
        )

        if (isUpper) {
            Text(
                text = summary.toothNumber,
                fontSize = if (isCompact) 7.5.sp else 10.sp,
                lineHeight = 10.sp,
                fontWeight = if (selected || summary.primaryStatus != ToothVisualStatus.HEALTHY) FontWeight.Bold else FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ChartLegendChip(color: Color, borderColor: Color, label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White,
        border = BorderStroke(1.dp, SubtleOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.2.dp, borderColor, CircleShape)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = DentFlowNavy, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ConditionKeyItem(symbol: String, color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(symbol, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
    }
}

@Composable
private fun SelectedToothDetailCard(
    summary: ToothClinicalSummary,
    activeRole: UserRole,
    hasActivePlan: Boolean,
    isAr: Boolean,
    onClear: () -> Unit,
    onAddDiagnosis: () -> Unit,
    onCreatePlan: () -> Unit,
    onAddTreatment: () -> Unit
) {
    val primaryColor = when (summary.primaryStatus) {
        ToothVisualStatus.EXECUTED -> CashEmerald
        ToothVisualStatus.PLANNED -> DentFlowBlue
        ToothVisualStatus.DIAGNOSED -> AmberTertiary
        ToothVisualStatus.HEALTHY -> DentFlowNavy
    }
    val isUpper = summary.toothNumber.startsWith("1") || summary.toothNumber.startsWith("2")
    val detectedConditions = summary.conditions

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("selected_tooth_detail_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Magnified live anatomical preview inside detail card
                    Box(
                        modifier = Modifier
                            .size(width = 52.dp, height = 60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(DentFlowSoftWhite)
                            .border(1.dp, SubtleOutline, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnatomicalToothCanvas(
                            toothNumber = summary.toothNumber,
                            isUpper = isUpper,
                            status = summary.primaryStatus,
                            conditions = detectedConditions,
                            selected = false,
                            modifier = Modifier.size(width = 38.dp, height = 46.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "#${summary.toothNumber} • ${toothAnatomicalName(summary.toothNumber, isAr)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = DentFlowNavy,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            statusLabel(summary.primaryStatus, isAr),
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (detectedConditions.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                detectedConditions.forEach { cond ->
                                    val (lbl, clr) = conditionBadgeLabel(cond, isAr)
                                    Surface(
                                        color = clr.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = clr,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                IconButton(onClick = onClear) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = if (isAr) "إغلاق" else "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (activeRole == UserRole.DOCTOR) {
                val btnPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onAddDiagnosis,
                        contentPadding = btnPadding,
                        modifier = Modifier.weight(1f).testTag("tooth_quick_diagnosis_btn")
                    ) {
                        Icon(Icons.Outlined.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "تشخيص" else "Diagnose", maxLines = 1, softWrap = false, fontSize = 12.sp)
                    }
                    if (!hasActivePlan) {
                        OutlinedButton(
                            onClick = onCreatePlan,
                            contentPadding = btnPadding,
                            modifier = Modifier.weight(1f).testTag("tooth_quick_plan_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "خطة" else "Plan", maxLines = 1, softWrap = false, fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = onAddTreatment,
                        colors = ButtonDefaults.buttonColors(containerColor = DentFlowBlue),
                        contentPadding = btnPadding,
                        modifier = Modifier.weight(1f).testTag("tooth_quick_treatment_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "منفّذ" else "Treat", maxLines = 1, softWrap = false, fontSize = 12.sp)
                    }
                }
            }

            val hasAny = summary.diagnoses.isNotEmpty() ||
                summary.activePlanItems.isNotEmpty() ||
                summary.executedTreatments.isNotEmpty()

            if (!hasAny) {
                Text(
                    if (isAr) "لا توجد تشخيصات أو خطط أو علاجات مسجّلة على هذا السن بعد."
                    else "No diagnoses, plan items, or treatments recorded for this tooth yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start
                )
            } else {
                HorizontalDivider(color = SubtleOutline)
                if (summary.diagnoses.isNotEmpty()) {
                    Text(if (isAr) "التشخيصات (${summary.diagnoses.size})" else "Diagnoses (${summary.diagnoses.size})", style = MaterialTheme.typography.labelLarge, color = AmberTertiary, fontWeight = FontWeight.Bold)
                    summary.diagnoses.forEach { d ->
                        ToothMiniRecordRow(AmberTertiary, d.findings, listOfNotNull(d.recordedDate.takeIf { it.isNotBlank() }, d.notes.takeIf { it.isNotBlank() }).joinToString(" • "))
                    }
                }
                if (summary.activePlanItems.isNotEmpty()) {
                    Text(if (isAr) "ضمن الخطط العلاجية (${summary.activePlanItems.size})" else "Treatment Plans (${summary.activePlanItems.size})", style = MaterialTheme.typography.labelLarge, color = DentFlowBlue, fontWeight = FontWeight.Bold)
                    summary.activePlanItems.forEach { (plan, item) ->
                        val st = PlanItemStatus.fromKey(item.status)
                        ToothMiniRecordRow(
                            if (st == PlanItemStatus.CANCELLED) MaterialTheme.colorScheme.outline else DentFlowBlue,
                            item.procedureName,
                            "${plan.title} • ${st.label(isAr)} • ${SypFormatter.formatCompact(item.estimatedCostSyp, isAr)}"
                        )
                    }
                }
                if (summary.executedTreatments.isNotEmpty()) {
                    Text(if (isAr) "العلاج المنفّذ (${summary.executedTreatments.size})" else "Executed Treatments (${summary.executedTreatments.size})", style = MaterialTheme.typography.labelLarge, color = CashEmerald, fontWeight = FontWeight.Bold)
                    summary.executedTreatments.forEach { t ->
                        ToothMiniRecordRow(
                            CashEmerald,
                            t.procedure,
                            listOfNotNull(t.diagnosis.takeIf { it.isNotBlank() }, SypFormatter.formatCompact(t.costSyp, isAr)).joinToString(" • "),
                            showCheck = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToothMiniRecordRow(
    dotColor: Color,
    title: String,
    subtitle: String,
    showCheck: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DentFlowSoftWhite)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showCheck) {
            Icon(Icons.Outlined.TaskAlt, contentDescription = null, tint = dotColor, modifier = Modifier.size(16.dp))
        } else {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = DentFlowNavy, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
