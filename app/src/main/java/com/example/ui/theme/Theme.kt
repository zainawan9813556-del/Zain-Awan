package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SchoolLightColorScheme = lightColorScheme(
    primary = JinnahCrimson,
    onPrimary = PureWhite,
    primaryContainer = JinnahSoftRose,
    onPrimaryContainer = JinnahDeepCrimson,
    secondary = JinnahDeepCrimson,
    onSecondary = PureWhite,
    secondaryContainer = RoseSurfaceHigh,
    onSecondaryContainer = JinnahDeepCrimson,
    tertiary = JinnahBrandCoral,
    onTertiary = PureWhite,
    background = WarmIvory,
    onBackground = CharcoalInk,
    surface = PureWhite,
    onSurface = CharcoalInk,
    surfaceVariant = RoseSurfaceContainer,
    onSurfaceVariant = MutedCharcoal,
    outline = SubtleOutline,
    outlineVariant = JinnahRoseBorder,
    error = StatusRed,
    onError = PureWhite,
    errorContainer = StatusRedContainer,
    onErrorContainer = StatusRed
)

private val SchoolDarkColorScheme = darkColorScheme(
    primary = DarkCrimsonPrimary,
    onPrimary = DarkOnCrimson,
    primaryContainer = DarkCrimsonContainer,
    onPrimaryContainer = JinnahSoftRose,
    secondary = JinnahBrandCoral,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkOnSurface,
    tertiary = JinnahBrandCoral,
    onTertiary = PureWhite,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkMuted,
    outline = DarkSurfaceHigh,
    outlineVariant = DarkCrimsonContainer,
    error = DarkCrimsonPrimary,
    onError = DarkOnCrimson
)

val SchoolShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JinnahSchoolTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isUrdu: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SchoolDarkColorScheme else SchoolLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildSchoolTypography(isUrdu = isUrdu),
        shapes = SchoolShapes,
        content = content
    )
}
