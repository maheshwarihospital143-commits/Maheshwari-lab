package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightLabColorScheme = lightColorScheme(
    primary = ClinicalSapphire,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EAF8),
    onPrimaryContainer = ClinicalNavy,
    secondary = DiagnosticTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2F4F0),
    onSecondaryContainer = Color(0xFF063B37),
    tertiary = MedicalGold,
    onTertiary = ClinicalNavy,
    tertiaryContainer = MedicalGoldSoft,
    onTertiaryContainer = Color(0xFF543900),
    background = ClinicalCanvas,
    onBackground = InkPrimary,
    surface = ClinicalSurface,
    onSurface = InkPrimary,
    surfaceVariant = ClinicalSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = ClinicalOutline,
    outlineVariant = ClinicalOutlineSubtle,
    error = StatusHighFg,
    onError = Color.White,
    errorContainer = StatusHighBg,
    onErrorContainer = StatusCriticalFg
)

private val DarkLabColorScheme = darkColorScheme(
    primary = Color(0xFF5CB8F6),
    onPrimary = ClinicalNavy,
    primaryContainer = Color(0xFF123C5E),
    onPrimaryContainer = Color(0xFFD6EAF8),
    secondary = DiagnosticAqua,
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF0D4D48),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFF5C76B),
    onTertiary = Color(0xFF3E2900),
    tertiaryContainer = Color(0xFF563A00),
    onTertiaryContainer = MedicalGoldSoft,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1D354F),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1414),
    onErrorContainer = Color(0xFFFEE2E2)
)

val LabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaheshwariLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkLabColorScheme else LightLabColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LabTypography,
        shapes = LabShapes,
        content = content
    )
}
