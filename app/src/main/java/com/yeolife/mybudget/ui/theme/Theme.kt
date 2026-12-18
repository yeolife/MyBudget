package com.yeolife.mybudget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = BlueContainer,
    onPrimaryContainer = OnBlueContainer,
    secondary = InkSub,
    onSecondary = Color.White,
    secondaryContainer = Line,
    onSecondaryContainer = Ink,
    tertiary = Amber,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = Red,
    errorContainer = RedContainer,
    onErrorContainer = OnRedContainer,
    background = Bg,
    onBackground = Ink,
    surface = Bg,
    onSurface = Ink,
    onSurfaceVariant = InkSub,
    surfaceVariant = CardLow,
    surfaceContainerLowest = Card,
    surfaceContainerLow = CardLow,
    surfaceContainer = Card,
    surfaceContainerHigh = Card,
    surfaceContainerHighest = Line,
    outline = Color(0xFFB0B8C1),
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
    inversePrimary = BlueD,
    outlineVariant = Line,
)

private val DarkColors = darkColorScheme(
    primary = BlueD,
    onPrimary = Color(0xFF0A1A4A),
    primaryContainer = BlueContainerD,
    onPrimaryContainer = OnBlueContainerD,
    secondary = InkSubD,
    onSecondary = BgD,
    secondaryContainer = LineD,
    onSecondaryContainer = InkD,
    tertiary = AmberD,
    tertiaryContainer = AmberContainerD,
    onTertiaryContainer = OnAmberContainerD,
    error = RedD,
    errorContainer = RedContainerD,
    onErrorContainer = OnRedContainerD,
    background = BgD,
    onBackground = InkD,
    surface = BgD,
    onSurface = InkD,
    onSurfaceVariant = InkSubD,
    surfaceVariant = CardLowD,
    surfaceContainerLowest = CardD,
    surfaceContainerLow = CardLowD,
    surfaceContainer = CardD,
    surfaceContainerHigh = CardD,
    surfaceContainerHighest = LineD,
    outline = Color(0xFF4A5059),
    inverseSurface = LineD,
    inverseOnSurface = InkD,
    inversePrimary = BlueD,
    outlineVariant = LineD,
)

@Composable
fun MyBudgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
