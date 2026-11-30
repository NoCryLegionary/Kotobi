package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KotoBiWashiColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOnPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = TerracottaOnContainer,
    secondary = MatchaSuccess,
    onSecondary = MatchaOnSecondary,
    secondaryContainer = MatchaContainer,
    onSecondaryContainer = MatchaOnContainer,
    tertiary = OchreTertiary,
    onTertiary = OchreOnTertiary,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OchreOnContainer,
    background = WashiBackground,
    onBackground = SumiTextPrimary,
    surface = WashiBackground,
    onSurface = SumiTextPrimary,
    surfaceVariant = WashiSecondarySurface,
    onSurfaceVariant = SumiTextSecondary,
    surfaceContainerLowest = WashiCard,
    surfaceContainerLow = WashiCard,
    surfaceContainer = WashiSecondarySurface,
    surfaceContainerHigh = WashiSecondarySurface,
    surfaceContainerHighest = WashiBorder,
    outline = WashiMutedBorder,
    outlineVariant = WashiBorder,
    error = CrimsonError,
    onError = CrimsonOnError,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonOnContainer
)

val KotoBiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KotoBiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KotoBiWashiColorScheme,
        typography = KotoBiTypography,
        shapes = KotoBiShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    KotoBiTheme(content = content)
}
