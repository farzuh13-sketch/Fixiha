package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val FixihaLightColorScheme = lightColorScheme(
    primary = FixihaPrimary,
    onPrimary = Color.White,
    primaryContainer = FixihaPrimarySoft,
    onPrimaryContainer = FixihaPrimary,
    secondary = FixihaAccent,
    onSecondary = Color.White,
    secondaryContainer = FixihaAccentSoft,
    onSecondaryContainer = FixihaAccentDark,
    tertiary = FixihaSuccess,
    onTertiary = Color.White,
    tertiaryContainer = FixihaSuccessSoft,
    onTertiaryContainer = FixihaSuccess,
    background = FixihaBg,
    onBackground = FixihaInk,
    surface = FixihaSurface,
    onSurface = FixihaInk,
    surfaceVariant = FixihaSurfaceVariant,
    onSurfaceVariant = FixihaMuted,
    outline = FixihaBorder,
    outlineVariant = FixihaBorder,
    error = FixihaDanger,
    onError = Color.White,
    errorContainer = FixihaDangerSoft,
    onErrorContainer = FixihaDanger
)

private val FixihaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFFFB74D),
    onSecondary = Color(0xFF1F1200),
    secondaryContainer = Color(0xFF5C3400),
    onSecondaryContainer = Color(0xFFFFE0B2),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF14532D),
    onTertiaryContainer = Color(0xFFDCFCE7),
    background = FixihaDarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = FixihaDarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = FixihaDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = FixihaDarkBorder,
    outlineVariant = FixihaDarkBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val FixihaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun FixihaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FixihaDarkColorScheme else FixihaLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FixihaTypography,
            shapes = FixihaShapes,
            content = content
        )
    }
}
