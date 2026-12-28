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

private val LightColorScheme = lightColorScheme(
    primary = SignalOrange,
    onPrimary = Color.White,
    primaryContainer = SignalOrangeSoft,
    onPrimaryContainer = Color(0xFF7C2D12),
    secondary = AsphaltSlate,
    onSecondary = Color.White,
    secondaryContainer = TarmacVariant,
    onSecondaryContainer = AsphaltInk,
    tertiary = EmeraldGo,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldGoBg,
    onTertiaryContainer = Color(0xFF065F46),
    background = TarmacCanvas,
    onBackground = AsphaltInk,
    surface = TarmacSurface,
    onSurface = AsphaltInk,
    surfaceVariant = TarmacVariant,
    onSurfaceVariant = SteelMuted,
    outline = HairlineBorder,
    outlineVariant = Color(0xFFEEF0F4),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = CrimsonAlertBg,
    onErrorContainer = Color(0xFF991B1B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFC),
    surfaceContainer = Color(0xFFF3F4F6),
    surfaceContainerHigh = Color(0xFFEBEDF1),
    surfaceContainerHighest = Color(0xFFE3E6EC)
)

private val DarkColorScheme = darkColorScheme(
    primary = SignalAmberGlow,
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFCBD5E1),
    onSecondary = NightCanvas,
    secondaryContainer = NightElevated,
    onSecondaryContainer = NightInk,
    tertiary = EmeraldDark,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = EmeraldDarkBg,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightElevated,
    onSurfaceVariant = NightMuted,
    outline = NightBorder,
    outlineVariant = Color(0xFF1E2936),
    error = CrimsonDark,
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
    surfaceContainerLowest = Color(0xFF080C10),
    surfaceContainerLow = NightSurface,
    surfaceContainer = Color(0xFF18202B),
    surfaceContainerHigh = NightElevated,
    surfaceContainerHighest = Color(0xFF242F3E)
)

val RoadSideShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoadSideFixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = RoadSideShapes,
        content = content
    )
}
