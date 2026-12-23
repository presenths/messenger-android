package com.example.messenger.ui.theme

import android.app.Activity
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

object AppColors {
    var Accent: Color = Color(0xFF5288C1)
    val AccentDim = Color(0xFF3E6E9E)
    val BgDark = Color(0xFF17212B)
    val SurfaceDark = Color(0xFF17212B)
    val SurfaceDark2 = Color(0xFF232E3C)
    val BorderDark = Color(0xFF101921)
    val TextPrimaryDark = Color(0xFFF4F7FB)
    val TextSecondaryDark = Color(0xFF7F91A4)
    val Danger = Color(0xFFFF5C5C)
    val Warning = Color(0xFFFFB020)

    val accentPresets = listOf(
        Color(0xFF5288C1),
        Color(0xFF8774E1),
        Color(0xFF64B5F6),
        Color(0xFFE91E63),
        Color(0xFF00BFA5)
    )
}

enum class ThemeMode { SYSTEM, DARK, AMOLED, LIGHT }

private val DarkColors = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B5278),
    onPrimaryContainer = Color(0xFFE6ECF0),
    secondary = Color(0xFF8774E1),
    background = AppColors.BgDark,
    onBackground = AppColors.TextPrimaryDark,
    surface = AppColors.SurfaceDark,
    onSurface = AppColors.TextPrimaryDark,
    surfaceVariant = AppColors.SurfaceDark2,
    onSurfaceVariant = AppColors.TextSecondaryDark,
    outline = AppColors.BorderDark,
    error = AppColors.Danger
)

private val AmoledColors = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFE6ECF0),
    secondary = Color(0xFF8774E1),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF0F1720),
    onSurfaceVariant = Color(0xFF8FA0B8),
    outline = Color(0xFF1A232E),
    error = AppColors.Danger
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5288C1),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E9FF),
    onPrimaryContainer = Color(0xFF0B2A4A),
    secondary = Color(0xFF8774E1),
    background = Color.White,
    onBackground = Color(0xFF0B1220),
    surface = Color.White,
    onSurface = Color(0xFF0B1220),
    surfaceVariant = Color(0xFFF1F3F5),
    onSurfaceVariant = Color(0xFF707579),
    outline = Color(0xFFE3E6EA),
    error = Color(0xFFDC2626)
)

private val AppTypography = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

@Composable
fun MessengerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accent: Color = AppColors.Accent,
    isSystemDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val base = when (themeMode) {
        ThemeMode.LIGHT -> LightColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.AMOLED -> AmoledColors
        ThemeMode.SYSTEM -> if (isSystemDark) DarkColors else LightColors
    }
    val colorScheme = base.copy(
        primary = accent,
        onPrimary = Color.White,
        onPrimaryContainer = accent
    )
    val isLight = colorScheme.background.luminanceCompat() > 0.5f

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLight
        }
    }

    MaterialTheme(colorScheme = colorScheme, typography = AppTypography, content = content)
}

private fun Color.luminanceCompat(): Float = 0.299f * red + 0.587f * green + 0.114f * blue