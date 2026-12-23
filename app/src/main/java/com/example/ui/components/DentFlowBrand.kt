package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.DentFlowAqua
import com.example.ui.theme.DentFlowBlue
import com.example.ui.theme.DentFlowNavy
import com.example.ui.theme.DentFlowWaveAqua
import com.example.ui.theme.DentFlowWaveDeep
import com.example.ui.theme.DentFlowWaveMid
import com.example.ui.theme.DentFlowWaveMist
import com.example.ui.theme.KpiBlueTint
import com.example.ui.theme.SubtleOutline
import com.example.util.SypFormatter

/**
 * Official two-tone DentFlow wordmark: "Dent" (Deep Navy or White) + "Flow" (Aqua Teal).
 */
@Composable
fun DentFlowWordmark(
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    onDarkBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = if (onDarkBackground) Color.White else DentFlowNavy,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append("Dent")
            }
            withStyle(
                SpanStyle(
                    color = DentFlowAqua,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append("Flow")
            }
        },
        style = style,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

/**
 * Luminous DentFlow bottom-wave background inspired directly by the official mobile preview.
 */
@Composable
fun DentFlowWaveBackdrop(
    modifier: Modifier = Modifier,
    waveHeightFraction: Float = 0.24f
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseTop = h * (1f - waveHeightFraction)

        // Subtle mist glow in top-left corner
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DentFlowWaveMist.copy(alpha = 0.7f), Color.Transparent),
                center = Offset(w * 0.12f, h * 0.08f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.12f, h * 0.08f)
        )

        // Back aqua-mist sweeping ribbon
        val backPath = Path().apply {
            moveTo(0f, baseTop + h * 0.055f)
            cubicTo(
                w * 0.30f, baseTop - h * 0.015f,
                w * 0.62f, baseTop + h * 0.09f,
                w, baseTop - h * 0.045f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    DentFlowWaveMist,
                    DentFlowWaveAqua.copy(alpha = 0.42f),
                    DentFlowWaveMid.copy(alpha = 0.55f)
                )
            )
        )

        // Middle medical blue wave
        val midPath = Path().apply {
            moveTo(0f, baseTop + h * 0.12f)
            cubicTo(
                w * 0.28f, baseTop + h * 0.025f,
                w * 0.58f, baseTop + h * 0.135f,
                w, baseTop + h * 0.015f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = midPath,
            brush = Brush.linearGradient(
                colors = listOf(DentFlowWaveMid.copy(alpha = 0.85f), DentFlowWaveDeep.copy(alpha = 0.92f)),
                start = Offset(0f, baseTop),
                end = Offset(w, h)
            )
        )

        // Deep navy anchor wave
        val frontPath = Path().apply {
            moveTo(0f, baseTop + h * 0.18f)
            cubicTo(
                w * 0.38f, baseTop + h * 0.105f,
                w * 0.72f, baseTop + h * 0.19f,
                w, baseTop + h * 0.07f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = frontPath,
            color = DentFlowWaveDeep
        )
    }
}

/**
 * Pastel-tinted DentFlow KPI stat card matching the identity preview aesthetic.
 */
@Composable
fun DentFlowKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    tintBackground: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeColor: Color = iconTint,
    showWarningIcon: Boolean = false,
    onClick: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        color = tintBackground,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, iconTint.copy(alpha = 0.12f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (showWarningIcon) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = AmberTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crisp Financial Overview card with real Canvas Donut Chart comparing Cash vs Sham Cash.
 */
@Composable
fun DentFlowFinancialDonutCard(
    title: String,
    subtitle: String,
    detailsLabel: String,
    cashLabel: String,
    shamCashLabel: String,
    debtsLabel: String,
    cashAmount: Long,
    shamCashAmount: Long,
    debtsAmount: Long,
    isAr: Boolean,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = (cashAmount + shamCashAmount).coerceAtLeast(0L)
    val cashPct = if (total > 0L) ((cashAmount * 100.0) / total).toInt() else 0
    val shamPct = if (total > 0L) (100 - cashPct) else 0

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = detailsLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = DentFlowBlue,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDetailsClick)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Canvas Donut Ring
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 18.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(inset, inset)

                        // Track ring
                        drawArc(
                            color = DentFlowWaveMist,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        if (total > 0L) {
                            val cashSweep = (cashAmount.toFloat() / total.toFloat()) * 360f
                            val shamSweep = 360f - cashSweep
                            // Cash segment — Medical Blue -> Deep Navy
                            if (cashSweep > 0f) {
                                drawArc(
                                    color = DentFlowBlue,
                                    startAngle = -90f,
                                    sweepAngle = cashSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                            }
                            // Sham Cash segment — Aqua Teal
                            if (shamSweep > 0f) {
                                drawArc(
                                    color = DentFlowAqua,
                                    startAngle = -90f + cashSweep,
                                    sweepAngle = shamSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (total > 0L) "$cashPct%" else "—",
                        style = MaterialTheme.typography.titleSmall,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = SypFormatter.format(total, isAr),
                        style = MaterialTheme.typography.titleLarge,
                        color = DentFlowNavy,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LegendRow(
                        dotColor = DentFlowBlue,
                        label = cashLabel,
                        value = "${SypFormatter.formatCompact(cashAmount, isAr)} ($cashPct%)"
                    )
                    LegendRow(
                        dotColor = DentFlowAqua,
                        label = shamCashLabel,
                        value = "${SypFormatter.formatCompact(shamCashAmount, isAr)} ($shamPct%)"
                    )
                    if (debtsAmount > 0L) {
                        LegendRow(
                            dotColor = AmberTertiary,
                            label = debtsLabel,
                            value = SypFormatter.formatCompact(debtsAmount, isAr)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(dotColor: Color, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = DentFlowNavy,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Shared screen header with rounded pastel icon tile, Deep Navy title, subtle subtitle,
 * and optional trailing badge or action control — keeps all tabs aligned with HomeDashboard.
 */
@Composable
fun DentFlowScreenHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color = DentFlowBlue,
    iconBackground: Color = KpiBlueTint,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (leadingContent != null) {
            leadingContent()
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = DentFlowNavy,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
fun dentFlowFilterChipColors(): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = Color.White,
    labelColor = DentFlowNavy,
    iconColor = DentFlowBlue,
    selectedContainerColor = KpiBlueTint,
    selectedLabelColor = DentFlowBlue,
    selectedLeadingIconColor = DentFlowBlue
)

@Composable
fun dentFlowFilterChipBorder(
    enabled: Boolean = true,
    selected: Boolean
): BorderStroke = FilterChipDefaults.filterChipBorder(
    enabled = enabled,
    selected = selected,
    borderColor = SubtleOutline,
    selectedBorderColor = DentFlowBlue.copy(alpha = 0.45f),
    borderWidth = 1.dp,
    selectedBorderWidth = 1.2.dp
)

@Composable
fun dentFlowTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = DentFlowBlue,
    unfocusedBorderColor = SubtleOutline,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    cursorColor = DentFlowBlue,
    focusedLabelColor = DentFlowBlue,
    focusedLeadingIconColor = DentFlowBlue,
    unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
)

