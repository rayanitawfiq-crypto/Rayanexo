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
import com.example.core.AppThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = AppleBlueDark,
    onPrimary = Color.White,
    primaryContainer = AppleBlueContainerDark,
    onPrimaryContainer = Color(0xFFD6EAFF),
    secondary = AppleVioletDark,
    onSecondary = Color.White,
    secondaryContainer = AppleVioletContainerDark,
    onSecondaryContainer = Color(0xFFF2D6FF),
    tertiary = AppleGreenDark,
    onTertiary = Color(0xFF022B0D),
    tertiaryContainer = AppleGreenContainerDark,
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = AppleDarkBg,
    onBackground = Color(0xFFF5F5F7),
    surface = AppleDarkSurface,
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = AppleDarkSurfaceElevated,
    onSurfaceVariant = Color(0xFF98989F),
    outline = AppleDarkOutline,
    outlineVariant = Color(0xFF23232B),
    error = AppleRedDark,
    onError = Color.White,
    errorContainer = AppleRedContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
    primary = AppleBlueLight,
    onPrimary = Color.White,
    primaryContainer = AppleBlueContainerLight,
    onPrimaryContainer = Color(0xFF003B80),
    secondary = AppleVioletLight,
    onSecondary = Color.White,
    secondaryContainer = AppleVioletContainerLight,
    onSecondaryContainer = Color(0xFF4A156B),
    tertiary = AppleGreenLight,
    onTertiary = Color.White,
    tertiaryContainer = AppleGreenContainerLight,
    onTertiaryContainer = Color(0xFF084B1B),
    background = AppleLightBg,
    onBackground = Color(0xFF1C1C1E),
    surface = AppleLightSurface,
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = AppleLightSurfaceElevated,
    onSurfaceVariant = Color(0xFF636366),
    outline = AppleLightOutline,
    outlineVariant = Color(0xFFE5E5EA),
    error = AppleRedLight,
    onError = Color.White,
    errorContainer = AppleRedContainerLight,
    onErrorContainer = Color(0xFF7D110A)
)

private val RayanexoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RayanexoTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    isRtl: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        typography = buildRayanexoTypography(isRtl = isRtl),
        shapes = RayanexoShapes,
        content = content
    )
}
