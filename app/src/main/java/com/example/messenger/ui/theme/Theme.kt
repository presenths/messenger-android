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
    var Accent: Color = Color(0xFF00E5C3)
    val AccentDim = Color(0xFF0D9488)
    val BgDark = Color(0xFF070B14)
    val SurfaceDark = Color(0xFF101826)
    val SurfaceDark2 = Color(0xFF162033)
    val BorderDark = Color(0xFF1F2D42)
    val TextPrimaryDark = Color(0xFFF1F5F9)
    val TextSecondaryDark = Color(0xFF94A3B8)
    val Danger = Color(0xFFFF5C5C)
    val Warning = Color(0xFFFFB020)

    val accentPresets = listOf(
        Color(0xFF00E5C3),
        Color(0xFF8B5CF6),
        Color(0xFF3B82F6),
        Color(0xFFEC4899),
        Color(0xFF10B981)
    )
}

enum class ThemeMode { SYSTEM, DARK, AMOLED, LIGHT }

private val DarkColors = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = Color(0xFF00251F),
    primaryContainer = Color(0xFF0B3B36),
    onPrimaryContainer = AppColors.Accent,
    secondary = Color(0xFF7C3AED),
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
    onPrimary = Color(0xFF00251F),
    primaryContainer = Color(0xFF062420),
    onPrimaryContainer = AppColors.Accent,
    secondary = Color(0xFF8B5CF6),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0A0A0C),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF141418),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF222228),
    error = AppColors.Danger
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF00332E),
    secondary = Color(0xFF6D28D9),
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626)
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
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
        onPrimary = Color(0xFF00251F),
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