package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode

private val StudioLightColors = lightColorScheme(
    primary = StudioCoral,
    onPrimary = Color.White,
    primaryContainer = StudioCoralSoft,
    onPrimaryContainer = StudioPlumInk,
    secondary = StudioAmber,
    onSecondary = StudioPlumInk,
    secondaryContainer = StudioAmberSoft,
    onSecondaryContainer = StudioPlumInk,
    tertiary = StudioSage,
    onTertiary = Color.White,
    tertiaryContainer = StudioSageSoft,
    onTertiaryContainer = StudioPlumInk,
    background = StudioCream,
    onBackground = StudioPlumInk,
    surface = StudioCreamSurface,
    onSurface = StudioPlumInk,
    surfaceVariant = StudioSand,
    onSurfaceVariant = StudioPlumMuted,
    surfaceContainerLow = StudioSand,
    surfaceContainer = StudioSand,
    surfaceContainerHigh = StudioSandStrong,
    outline = Color(0xFFD5C9BA),
    outlineVariant = Color(0xFFE7DDD0)
)

private val StudioDarkColors = darkColorScheme(
    primary = StudioCoralDark,
    onPrimary = Color(0xFF3E0015),
    primaryContainer = Color(0xFF6B1E32),
    onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = StudioAmberDark,
    onSecondary = Color(0xFF382300),
    secondaryContainer = Color(0xFF56390A),
    onSecondaryContainer = Color(0xFFFFE5BA),
    tertiary = StudioSageDark,
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF144F47),
    onTertiaryContainer = Color(0xFFC3F5EC),
    background = StudioDarkBg,
    onBackground = StudioDarkInk,
    surface = StudioDarkSurface,
    onSurface = StudioDarkInk,
    surfaceVariant = StudioDarkSurfaceHigh,
    onSurfaceVariant = StudioDarkMuted,
    surfaceContainerLow = StudioDarkSurface,
    surfaceContainer = StudioDarkSurface,
    surfaceContainerHigh = StudioDarkSurfaceHigh,
    outline = Color(0xFF493D63),
    outlineVariant = Color(0xFF352B49)
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyIdolWidgetTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> StudioDarkColors
        else -> StudioLightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
