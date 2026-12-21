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

private val VaaavLightColorScheme = lightColorScheme(
    primary = RoyalIndigo,
    onPrimary = CrispWhite,
    primaryContainer = DeepIndigoContainer,
    onPrimaryContainer = LuminousGold,
    secondary = MarigoldGold,
    onSecondary = CrispWhite,
    secondaryContainer = SoftGoldContainer,
    onSecondaryContainer = OnSoftGoldContainer,
    tertiary = FestiveRuby,
    onTertiary = CrispWhite,
    tertiaryContainer = SoftRubyContainer,
    onTertiaryContainer = OnSoftRubyContainer,
    background = WarmIvory,
    onBackground = SlateInk,
    surface = CrispWhite,
    onSurface = SlateInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = SubtleOutline,
    outlineVariant = Color(0xFFE7E1D6),
    error = FestiveRuby,
    onError = CrispWhite,
    errorContainer = SoftRubyContainer,
    onErrorContainer = OnSoftRubyContainer
)

private val VaaavDarkColorScheme = darkColorScheme(
    primary = LuminousGold,
    onPrimary = RoyalIndigo,
    primaryContainer = DeepIndigoContainer,
    onPrimaryContainer = LuminousGold,
    secondary = ElectricViolet,
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFFFB7185),
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = Color(0xFF881337),
    onTertiaryContainer = Color(0xFFFFE4E6),
    background = NightCanvas,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightMuted,
    outline = NightOutline,
    outlineVariant = Color(0xFF2B3058),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE4E6)
)

private val VaaavShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VaaavLotteryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isHindi: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VaaavDarkColorScheme else VaaavLightColorScheme
    val typography = buildAppTypography(isHindi = isHindi)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = VaaavShapes,
        content = content
    )
}
