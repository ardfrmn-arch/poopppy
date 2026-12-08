package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NutriPrimary,
    onPrimary = Color.White,
    primaryContainer = NutriPrimaryContainer,
    onPrimaryContainer = NutriOnPrimaryContainer,
    secondary = NutriProtein,
    onSecondary = Color.White,
    secondaryContainer = NutriProteinContainer,
    onSecondaryContainer = Color(0xFF5A2A0E),
    tertiary = NutriHydration,
    onTertiary = Color.White,
    tertiaryContainer = NutriHydrationContainer,
    onTertiaryContainer = Color(0xFF1D3557),
    background = NutriBackground,
    onBackground = NutriTextPrimary,
    surface = NutriSurface,
    onSurface = NutriTextPrimary,
    surfaceVariant = NutriSurfaceVariant,
    onSurfaceVariant = NutriTextSecondary,
    outline = NutriOutline,
    outlineVariant = NutriOutlineSubtle,
    error = NutriError,
    onError = Color.White,
    errorContainer = NutriErrorContainer,
    onErrorContainer = Color(0xFF6B1F11)
)

private val DarkColorScheme = darkColorScheme(
    primary = NutriDarkPrimary,
    onPrimary = Color(0xFF0A2A1C),
    primaryContainer = NutriDarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFD2F3E3),
    secondary = Color(0xFFEF9B6C),
    onSecondary = Color(0xFF3E1904),
    secondaryContainer = Color(0xFF472716),
    onSecondaryContainer = Color(0xFFFFDFCD),
    tertiary = Color(0xFF8BB2E6),
    onTertiary = Color(0xFF0D2545),
    tertiaryContainer = Color(0xFF1F3452),
    onTertiaryContainer = Color(0xFFDCEBFF),
    background = NutriDarkBackground,
    onBackground = NutriDarkTextPrimary,
    surface = NutriDarkSurface,
    onSurface = NutriDarkTextPrimary,
    surfaceVariant = NutriDarkSurfaceVariant,
    onSurfaceVariant = NutriDarkTextSecondary,
    outline = NutriDarkOutline,
    outlineVariant = Color(0xFF25352E),
    error = Color(0xFFF28B73),
    onError = Color(0xFF4A1106),
    errorContainer = Color(0xFF5C1E12),
    onErrorContainer = Color(0xFFFFDAD2)
)

val NutriPopShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NutriPopTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NutriPopTypography,
        shapes = NutriPopShapes,
        content = content
    )
}
