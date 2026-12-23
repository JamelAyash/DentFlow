package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CashEmerald
import com.example.ui.theme.CashEmeraldContainer
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowLightBlue
import com.example.ui.theme.ToothCariesAmber
import com.example.ui.theme.ToothCrownGold
import com.example.ui.theme.ToothEnamelOutline
import com.example.ui.theme.ToothEndoBlue

enum class ToothVisualStatus {
    HEALTHY,
    DIAGNOSED,
    PLANNED,
    EXECUTED
}

enum class ToothConditionMark {
    MISSING,
    ROOT_CANAL,
    CROWN,
    IMPLANT,
    CARIES_OR_FILLING
}

/**
 * Classifies clinical keywords (Arabic & English) recorded on a tooth
 * into crisp visual odontogram overlays without modifying the database schema.
 */
fun detectToothConditions(texts: List<String>): Set<ToothConditionMark> {
    if (texts.isEmpty()) return emptySet()
    val joined = texts.joinToString(" ").lowercase()
    val result = mutableSetOf<ToothConditionMark>()

    val hasWord: (String) -> Boolean = { word ->
        Regex("(^|[^a-zA-Z])$word([^a-zA-Z]|$)").containsMatchIn(joined)
    }

    if (listOf("مفقود", "مقلوع", "قلع", "خالع", "خلع", "missing", "extract").any { joined.contains(it) } || hasWord("exo")) {
        result.add(ToothConditionMark.MISSING)
    }
    if (listOf("عصب", "سحب عصب", "معالجة لبية", "التهاب لب", "التهاب اللب", "لب السن", "أقنية", "اقنية", "root canal", "pulpectomy").any { joined.contains(it) } ||
        listOf("endo", "rct").any(hasWord)
    ) {
        result.add(ToothConditionMark.ROOT_CANAL)
    }
    if (listOf("زرع", "زرعة", "زراعة", "implant", "غرسة").any { joined.contains(it) }) {
        result.add(ToothConditionMark.IMPLANT)
    }
    if (listOf("تاج", "تلبيس", "تلبيسة", "زيركون", "بورسلان", "خزف", "فينير", "جسر", "crown", "zircon", "bridge", "veneer").any { joined.contains(it) } ||
        hasWord("cap")
    ) {
        result.add(ToothConditionMark.CROWN)
    }
    if (listOf("تسوس", "نخر", "حشو", "حشوة", "كومبوزيت", "املغم", "أملغم", "ترميم", "caries", "decay", "cavity", "composite", "restor").any { joined.contains(it) } ||
        listOf("fill", "filling", "filled").any(hasWord)
    ) {
        result.add(ToothConditionMark.CARIES_OR_FILLING)
    }
    return result
}

/**
 * Renders a crisp, proportional, unclipped anatomical tooth silhouette:
 * - Incisors (1, 2): slender chisel crown + single tapered root
 * - Canine (3): pointed cusp crown + long strong root
 * - Premolars (4, 5): oval dual-cusp crown + sturdy tapered root
 * - Molars (6, 7, 8): wide multi-cusp crown + bifurcated/trifurcated roots
 */
@Composable
fun AnatomicalToothCanvas(
    toothNumber: String,
    isUpper: Boolean,
    status: ToothVisualStatus,
    conditions: Set<ToothConditionMark>,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val isMissing = ToothConditionMark.MISSING in conditions
    val isImplant = ToothConditionMark.IMPLANT in conditions
    val isCrown = ToothConditionMark.CROWN in conditions
    val hasEndo = ToothConditionMark.ROOT_CANAL in conditions
    val hasCaries = ToothConditionMark.CARIES_OR_FILLING in conditions
    val toothPos = toothNumber.getOrNull(1) ?: '1'

    val fillColor = when {
        isMissing -> Color(0xFFF1F5F9)
        status == ToothVisualStatus.EXECUTED -> CashEmeraldContainer
        status == ToothVisualStatus.PLANNED -> DentFlowLightBlue
        status == ToothVisualStatus.DIAGNOSED -> AmberContainer
        else -> Color.White
    }
    val strokeColor = when {
        isMissing -> ToothEnamelOutline.copy(alpha = 0.7f)
        status == ToothVisualStatus.EXECUTED -> CashEmerald
        status == ToothVisualStatus.PLANNED -> DentFlowBlue
        status == ToothVisualStatus.DIAGNOSED -> AmberTertiary
        else -> ToothEnamelOutline
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = if (selected) 2.2.dp.toPx() else 1.15.dp.toPx()

        // Always draw in canonical LOWER orientation (crown UP, roots DOWN), flip vertically for UPPER!
        withTransform({
            if (isUpper) {
                scale(scaleX = 1f, scaleY = -1f, pivot = Offset(w / 2f, h / 2f))
            }
        }) {
            val toothPath = buildCanonicalLowerToothPath(w, h, toothPos)

            // Enamel fill with gentle vertical sheen
            drawPath(
                path = toothPath,
                brush = Brush.verticalGradient(
                    colors = listOf(fillColor, fillColor.copy(alpha = 0.88f)),
                    startY = h * 0.06f,
                    endY = h * 0.94f
                )
            )

            // Implant screw fixture rendered clearly in the root zone (on top of translucent root fill)
            if (isImplant && !isMissing) {
                drawImplantFixture(w, h)
            }

            // Outline (dashed if missing/extracted)
            drawPath(
                path = toothPath,
                color = if (selected) DentFlowBlue else strokeColor,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = if (isMissing) PathEffect.dashPathEffect(floatArrayOf(6f, 5f)) else null
                )
            )

            // Subtle occlusal groove line on molars/premolars
            if (!isMissing && (toothPos == '4' || toothPos == '5' || toothPos == '6' || toothPos == '7' || toothPos == '8')) {
                val grooveY = h * 0.25f
                drawLine(
                    color = strokeColor.copy(alpha = 0.45f),
                    start = Offset(w * 0.30f, grooveY),
                    end = Offset(w * 0.70f, grooveY),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Crown / Cap metallic teal rim overlay
            if (isCrown && !isMissing) {
                val crownBand = Path().apply {
                    moveTo(w * 0.16f, h * 0.44f)
                    quadraticTo(w * 0.50f, h * 0.50f, w * 0.84f, h * 0.44f)
                }
                drawPath(
                    path = crownBand,
                    color = ToothCrownGold,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = toothPath,
                    color = DentFlowAqua.copy(alpha = 0.55f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Root Canal (Endo) vertical canal lines
            if (hasEndo && !isMissing) {
                val isMolar = toothPos == '6' || toothPos == '7' || toothPos == '8'
                val endoColor = ToothEndoBlue
                val lw = 1.6.dp.toPx()
                if (isMolar) {
                    drawLine(endoColor, Offset(w * 0.36f, h * 0.34f), Offset(w * 0.30f, h * 0.86f), lw, StrokeCap.Round)
                    drawLine(endoColor, Offset(w * 0.64f, h * 0.34f), Offset(w * 0.70f, h * 0.86f), lw, StrokeCap.Round)
                } else {
                    drawLine(endoColor, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.88f), lw, StrokeCap.Round)
                }
            }

            // Caries / Filling dot on crown
            if (hasCaries && !isMissing) {
                val dotColor = if (status == ToothVisualStatus.EXECUTED) CashEmerald else ToothCariesAmber
                drawCircle(
                    color = dotColor,
                    radius = (w * 0.13f).coerceIn(2.2.dp.toPx(), 5.dp.toPx()),
                    center = Offset(w * 0.50f, h * 0.25f)
                )
            }
        }

        // Crisp diagonal red X overlay (never flipped) for missing / extracted teeth
        if (isMissing) {
            val padX = w * 0.18f
            val padY = h * 0.16f
            val xStroke = 2.dp.toPx()
            drawLine(AlertRed, Offset(padX, padY), Offset(w - padX, h - padY), xStroke, StrokeCap.Round)
            drawLine(AlertRed, Offset(w - padX, padY), Offset(padX, h - padY), xStroke, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawImplantFixture(w: Float, h: Float) {
    val cx = w / 2f
    val top = h * 0.48f
    val bottom = h * 0.90f
    val halfW = w * 0.14f
    val lineColor = ToothCrownGold
    val sw = 1.4.dp.toPx()
    drawLine(lineColor, Offset(cx, top), Offset(cx, bottom), sw * 1.4f, StrokeCap.Round)
    val steps = 4
    for (i in 0 until steps) {
        val y = top + (bottom - top) * (i + 0.5f) / steps
        drawLine(lineColor, Offset(cx - halfW, y), Offset(cx + halfW, y), sw, StrokeCap.Round)
    }
}

/**
 * Strictly bounded within [0.06h .. 0.94h] and [0.08w .. 0.92w] so NO tooth ever clips.
 */
private fun buildCanonicalLowerToothPath(w: Float, h: Float, toothPos: Char): Path {
    val midX = w * 0.50f
    val isMolar = toothPos == '6' || toothPos == '7' || toothPos == '8'
    val isPremolar = toothPos == '4' || toothPos == '5'
    val isCanine = toothPos == '3'
    val crownHalf = when {
        isMolar -> w * 0.42f
        isPremolar -> w * 0.36f
        isCanine -> w * 0.32f
        else -> w * 0.29f
    }
    val left = midX - crownHalf
    val right = midX + crownHalf

    return Path().apply {
        when {
            isMolar -> {
                // Broad dual-cusp molar crown
                moveTo(left + crownHalf * 0.14f, h * 0.48f)
                cubicTo(left - w * 0.03f, h * 0.26f, left + w * 0.04f, h * 0.08f, left + crownHalf * 0.52f, h * 0.08f)
                quadraticTo(midX, h * 0.15f, right - crownHalf * 0.52f, h * 0.08f)
                cubicTo(right - w * 0.04f, h * 0.08f, right + w * 0.03f, h * 0.26f, right - crownHalf * 0.14f, h * 0.48f)
                // Bifurcated sturdy roots
                quadraticTo(right - crownHalf * 0.05f, h * 0.78f, right - crownHalf * 0.34f, h * 0.93f)
                quadraticTo(midX + crownHalf * 0.16f, h * 0.94f, midX + crownHalf * 0.06f, h * 0.72f)
                quadraticTo(midX, h * 0.58f, midX - crownHalf * 0.06f, h * 0.72f)
                quadraticTo(midX - crownHalf * 0.16f, h * 0.94f, left + crownHalf * 0.34f, h * 0.93f)
                quadraticTo(left + crownHalf * 0.05f, h * 0.78f, left + crownHalf * 0.14f, h * 0.48f)
                close()
            }
            isCanine -> {
                // Pointed cusp canine + long strong root
                moveTo(left + crownHalf * 0.22f, h * 0.46f)
                cubicTo(left, h * 0.28f, left + crownHalf * 0.30f, h * 0.12f, midX, h * 0.07f)
                cubicTo(right - crownHalf * 0.30f, h * 0.12f, right, h * 0.28f, right - crownHalf * 0.22f, h * 0.46f)
                cubicTo(right - crownHalf * 0.26f, h * 0.74f, midX + crownHalf * 0.24f, h * 0.94f, midX, h * 0.94f)
                cubicTo(midX - crownHalf * 0.24f, h * 0.94f, left + crownHalf * 0.26f, h * 0.74f, left + crownHalf * 0.22f, h * 0.46f)
                close()
            }
            isPremolar -> {
                // Oval dual-cusp premolar crown + sturdy tapering root
                moveTo(left + crownHalf * 0.22f, h * 0.47f)
                cubicTo(left, h * 0.26f, left + crownHalf * 0.14f, h * 0.09f, midX - crownHalf * 0.18f, h * 0.09f)
                quadraticTo(midX, h * 0.15f, midX + crownHalf * 0.18f, h * 0.09f)
                cubicTo(right - crownHalf * 0.14f, h * 0.09f, right, h * 0.26f, right - crownHalf * 0.22f, h * 0.47f)
                cubicTo(right - crownHalf * 0.20f, h * 0.74f, midX + crownHalf * 0.26f, h * 0.92f, midX, h * 0.92f)
                cubicTo(midX - crownHalf * 0.26f, h * 0.92f, left + crownHalf * 0.20f, h * 0.74f, left + crownHalf * 0.22f, h * 0.47f)
                close()
            }
            else -> {
                // Slender chisel incisor + single tapered root
                moveTo(left + crownHalf * 0.20f, h * 0.46f)
                cubicTo(left, h * 0.28f, left + crownHalf * 0.04f, h * 0.09f, left + crownHalf * 0.34f, h * 0.09f)
                lineTo(right - crownHalf * 0.34f, h * 0.09f)
                cubicTo(right - crownHalf * 0.04f, h * 0.09f, right, h * 0.28f, right - crownHalf * 0.20f, h * 0.46f)
                cubicTo(right - crownHalf * 0.28f, h * 0.74f, midX + crownHalf * 0.22f, h * 0.92f, midX, h * 0.92f)
                cubicTo(midX - crownHalf * 0.22f, h * 0.92f, left + crownHalf * 0.28f, h * 0.74f, left + crownHalf * 0.20f, h * 0.46f)
                close()
            }
        }
    }
}
