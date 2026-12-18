package com.example.hijricalendar.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class HijriExtendedColors(
    val cardBorder: Color,
    val footerBackground: Color,
    val goldAccent: Color,
    val goldText: Color,
    val softGoldBg: Color,
    val goldBorder: Color,
    val mutedText: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val softGreenBg: Color,
)

private val LightExtendedColors = HijriExtendedColors(
    cardBorder = WarmCardBorder,
    footerBackground = WarmFooterBg,
    goldAccent = GoldAccent,
    goldText = GoldText,
    softGoldBg = SoftGoldBg,
    goldBorder = GoldBorder,
    mutedText = MutedText,
    heroStart = PrimaryGreen,
    heroEnd = DeepGreenBottom,
    softGreenBg = SoftGreenSurface,
)

private val DarkExtendedColors = HijriExtendedColors(
    cardBorder = DarkCardBorder,
    footerBackground = DarkFooterBg,
    goldAccent = GoldAccent,
    goldText = Color(0xFFE0BC6A),
    softGoldBg = DarkSoftGoldBg,
    goldBorder = Color(0xFF6B572A),
    mutedText = DarkTextMuted,
    heroStart = Color(0xFF184433),
    heroEnd = Color(0xFF0D271D),
    softGreenBg = Color(0xFF1D352B),
)

val LocalHijriColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = SoftGreenSurface,
    onPrimaryContainer = PrimaryGreen,
    secondary = GoldAccent,
    onSecondary = PrimaryGreen,
    secondaryContainer = SoftGoldBg,
    onSecondaryContainer = DeepText,
    background = WarmCreamBg,
    onBackground = DeepText,
    surface = WarmCardBg,
    onSurface = DeepText,
    surfaceVariant = WarmFooterBg,
    onSurfaceVariant = MutedText,
    outline = WarmCardBorder,
    error = ErrorCrimson,
    errorContainer = SoftErrorBg,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D3A2E),
    onPrimaryContainer = DarkTextPrimary,
    secondary = GoldAccent,
    onSecondary = Color(0xFF11221B),
    secondaryContainer = DarkSoftGoldBg,
    onSecondaryContainer = Color(0xFFEBD7A7),
    background = DarkCreamBg,
    onBackground = DarkTextPrimary,
    surface = DarkCardBg,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkFooterBg,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkCardBorder,
    error = Color(0xFFF2B8B5),
    errorContainer = Color(0xFF4B1D1B),
)

val HijriTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun HijriCalendarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalHijriColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HijriTypography,
            content = content,
        )
    }
}
