package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage

// DentFlow Official Light Theme (Dark Mode intentionally deferred in v1)
private val LightColorScheme = lightColorScheme(
    primary = DentFlowBlue,
    onPrimary = Color.White,
    primaryContainer = DentFlowLightBlue,
    onPrimaryContainer = DentFlowNavy,
    secondary = DentFlowAqua,
    onSecondary = DentFlowNavy,
    secondaryContainer = DentFlowAquaContainer,
    onSecondaryContainer = DentFlowNavy,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = DentFlowSoftWhite,
    onBackground = DentFlowNavy,
    surface = PureSurface,
    onSurface = DentFlowNavy,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = DentFlowTextGray,
    outline = SoftOutline,
    outlineVariant = SubtleOutline,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRed
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClinicTheme(
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = clinicTypography(language),
        shapes = AppShapes,
        content = content
    )
}
