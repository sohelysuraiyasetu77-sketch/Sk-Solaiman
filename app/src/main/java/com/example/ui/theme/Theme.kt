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
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = OnSoftMintContainer,
    secondary = ForestSecondary,
    onSecondary = Color.White,
    secondaryContainer = SoftSageContainer,
    onSecondaryContainer = OnSoftSageContainer,
    tertiary = WarmGoldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SoftAmberContainer,
    error = DueRed,
    onError = Color.White,
    errorContainer = DueRedContainer,
    onErrorContainer = OnDueRedContainer,
    background = MintWhiteBackground,
    onBackground = DeepForestText,
    surface = PureWhiteSurface,
    onSurface = DeepForestText,
    surfaceVariant = SoftGreenSurfaceVariant,
    onSurfaceVariant = MutedForestText,
    outline = SubtleGreenOutline,
    outlineVariant = Color(0xFFD5E6DC)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = Color(0xFF003820),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = Color(0xFFAEF3CC),
    secondary = Color(0xFF8FD4AE),
    onSecondary = Color(0xFF053820),
    secondaryContainer = Color(0xFF17452F),
    onSecondaryContainer = Color(0xFFCDEEE0),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5F0000),
    errorContainer = Color(0xFF5C1414),
    onErrorContainer = Color(0xFFFFD6D6),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF253F31)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BakirKhataTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
