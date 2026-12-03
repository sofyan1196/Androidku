package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePalette

private val BlushLightColorScheme = lightColorScheme(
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

private val BlushDarkColorScheme = darkColorScheme(
    primary = DarkRosePrimary,
    onPrimary = DarkPlumBackground,
    primaryContainer = DarkPlumSurfaceVariant,
    onPrimaryContainer = DarkSoftPinkText,
    secondary = RosePink,
    onSecondary = DarkPlumBackground,
    secondaryContainer = DarkPlumSurfaceVariant,
    onSecondaryContainer = DarkSoftPinkText,
    tertiary = SageDarkPrimary,
    onTertiary = SageDarkBackground,
    tertiaryContainer = SageDarkSurfaceVariant,
    onTertiaryContainer = SageDarkText,
    background = DarkPlumBackground,
    onBackground = DarkSoftPinkText,
    surface = DarkPlumSurface,
    onSurface = DarkSoftPinkText,
    surfaceVariant = DarkPlumSurfaceVariant,
    onSurfaceVariant = DarkMutedMauveText,
    outline = Mauve,
    error = DarkRosePrimary,
    onError = DarkPlumBackground
)

private val SageLightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = PureWhite,
    primaryContainer = SageContainer,
    onPrimaryContainer = EspressoPlum,
    secondary = RosePink,
    onSecondary = PureWhite,
    secondaryContainer = SageSurfaceVariant,
    onSecondaryContainer = EspressoPlum,
    tertiary = WarmAmber,
    onTertiary = PureWhite,
    tertiaryContainer = SoftAmberContainer,
    onTertiaryContainer = EspressoPlum,
    background = SageBackground,
    onBackground = EspressoPlum,
    surface = PureWhite,
    onSurface = EspressoPlum,
    surfaceVariant = SageSurfaceVariant,
    onSurfaceVariant = MutedMauveText,
    outline = SageContainer,
    outlineVariant = SageContainer,
    error = RoseError,
    onError = PureWhite,
    errorContainer = SoftErrorContainer,
    onErrorContainer = EspressoPlum
)

private val SageDarkColorScheme = darkColorScheme(
    primary = SageDarkPrimary,
    onPrimary = SageDarkBackground,
    primaryContainer = SageDarkSurfaceVariant,
    onPrimaryContainer = SageDarkText,
    secondary = DarkRosePrimary,
    onSecondary = DarkPlumBackground,
    secondaryContainer = SageDarkSurfaceVariant,
    onSecondaryContainer = SageDarkText,
    tertiary = WarmAmber,
    onTertiary = PureWhite,
    background = SageDarkBackground,
    onBackground = SageDarkText,
    surface = SageDarkSurface,
    onSurface = SageDarkText,
    surfaceVariant = SageDarkSurfaceVariant,
    onSurfaceVariant = SageDarkPrimary,
    outline = SagePrimary,
    error = DarkRosePrimary,
    onError = DarkPlumBackground
)

private val LavenderLightColorScheme = lightColorScheme(
    primary = LavenderPrimary,
    onPrimary = PureWhite,
    primaryContainer = LavenderContainer,
    onPrimaryContainer = EspressoPlum,
    secondary = LavenderSecondary,
    onSecondary = PureWhite,
    secondaryContainer = LavenderSurfaceVariant,
    onSecondaryContainer = EspressoPlum,
    tertiary = SageSuccess,
    onTertiary = PureWhite,
    tertiaryContainer = SoftSageContainer,
    onTertiaryContainer = EspressoPlum,
    background = LavenderBackground,
    onBackground = EspressoPlum,
    surface = PureWhite,
    onSurface = EspressoPlum,
    surfaceVariant = LavenderSurfaceVariant,
    onSurfaceVariant = MutedMauveText,
    outline = LavenderContainer,
    outlineVariant = LavenderContainer,
    error = RoseError,
    onError = PureWhite,
    errorContainer = SoftErrorContainer,
    onErrorContainer = EspressoPlum
)

private val LavenderDarkColorScheme = darkColorScheme(
    primary = LavenderDarkPrimary,
    onPrimary = LavenderDarkBackground,
    primaryContainer = LavenderDarkSurfaceVariant,
    onPrimaryContainer = LavenderDarkText,
    secondary = DarkRosePrimary,
    onSecondary = DarkPlumBackground,
    secondaryContainer = LavenderDarkSurfaceVariant,
    onSecondaryContainer = LavenderDarkText,
    tertiary = SageDarkPrimary,
    onTertiary = SageDarkBackground,
    background = LavenderDarkBackground,
    onBackground = LavenderDarkText,
    surface = LavenderDarkSurface,
    onSurface = LavenderDarkText,
    surfaceVariant = LavenderDarkSurfaceVariant,
    onSurfaceVariant = LavenderDarkPrimary,
    outline = LavenderPrimary,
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
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePalette: ThemePalette = ThemePalette.BLUSH,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when (themePalette) {
        ThemePalette.BLUSH -> if (isDark) BlushDarkColorScheme else BlushLightColorScheme
        ThemePalette.SAGE -> if (isDark) SageDarkColorScheme else SageLightColorScheme
        ThemePalette.LAVENDER -> if (isDark) LavenderDarkColorScheme else LavenderLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OurLittleHomeTypography,
        shapes = OurLittleHomeShapes,
        content = content
    )
}
