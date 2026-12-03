package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Mauve,
    onPrimary = PureWhite,
    primaryContainer = SoftPink,
    onPrimaryContainer = EspressoPlum,
    secondary = RosePink,
    onSecondary = PureWhite,
    secondaryContainer = WarmBlushSurface,
    onSecondaryContainer = EspressoPlum,
    tertiary = SageSuccess,
    onTertiary = PureWhite,
    tertiaryContainer = SoftSageContainer,
    onTertiaryContainer = EspressoPlum,
    background = CreamBackground,
    onBackground = EspressoPlum,
    surface = PureWhite,
    onSurface = EspressoPlum,
    surfaceVariant = WarmBlushSurface,
    onSurfaceVariant = MutedMauveText,
    outline = SoftBorderPink,
    outlineVariant = SoftPink,
    error = RoseError,
    onError = PureWhite,
    errorContainer = SoftErrorContainer,
    onErrorContainer = EspressoPlum
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkRosePrimary,
    onPrimary = DarkPlumBackground,
    primaryContainer = Mauve,
    onPrimaryContainer = DarkSoftPinkText,
    secondary = RosePink,
    onSecondary = DarkPlumBackground,
    secondaryContainer = DarkPlumSurfaceVariant,
    onSecondaryContainer = DarkSoftPinkText,
    background = DarkPlumBackground,
    onBackground = DarkSoftPinkText,
    surface = DarkPlumSurface,
    onSurface = DarkSoftPinkText,
    surfaceVariant = DarkPlumSurfaceVariant,
    onSurfaceVariant = SoftPink,
    outline = Mauve,
    error = DarkRosePrimary,
    onError = DarkPlumBackground
)

val OurLittleHomeShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OurLittleHomeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OurLittleHomeTypography,
        shapes = OurLittleHomeShapes,
        content = content
    )
}
