package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EduPathLightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = PureWhite,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy900,
    secondary = Teal600,
    onSecondary = PureWhite,
    secondaryContainer = Teal100,
    onSecondaryContainer = Teal700,
    tertiary = Navy700,
    onTertiary = PureWhite,
    tertiaryContainer = Navy50,
    onTertiaryContainer = Navy900,
    background = CoolCanvas,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = Slate600,
    outline = SlateBorder,
    outlineVariant = Navy50,
    error = Rose600,
    onError = PureWhite,
    errorContainer = Rose100,
    onErrorContainer = Rose600
)

private val EduPathDarkColorScheme = darkColorScheme(
    primary = Teal400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Teal100,
    secondary = Teal500,
    onSecondary = Navy950,
    secondaryContainer = Teal700,
    onSecondaryContainer = Teal50,
    tertiary = Navy100,
    onTertiary = Navy950,
    tertiaryContainer = Navy700,
    onTertiaryContainer = PureWhite,
    background = Navy950,
    onBackground = PureWhite,
    surface = Navy900,
    onSurface = PureWhite,
    surfaceVariant = Navy800,
    onSurfaceVariant = Navy100,
    outline = Navy700,
    outlineVariant = Navy800,
    error = Rose100,
    onError = Rose600,
    errorContainer = Rose600,
    onErrorContainer = PureWhite
)

val EduPathShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun EduPathTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EduPathDarkColorScheme else EduPathLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EduPathTypography,
        shapes = EduPathShapes,
        content = content
    )
}
