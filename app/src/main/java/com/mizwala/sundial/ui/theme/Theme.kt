package com.mizwala.sundial.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mizwala.sundial.data.ThemeMode

private val DayScheme = lightColorScheme(
    primary = Color(0xFFB0722A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDDB0),
    onPrimaryContainer = Color(0xFF3A2405),
    secondary = Color(0xFF7A5B36),
    background = Color(0xFFFFF8EE),
    onBackground = Color(0xFF2A1D0E),
    surface = Color(0xFFFFF8EE),
    onSurface = Color(0xFF2A1D0E),
    surfaceVariant = Color(0xFFF0E0C8),
    onSurfaceVariant = Color(0xFF52432E),
    outline = Color(0xFF867359),
)

private val NightScheme = darkColorScheme(
    primary = Color(0xFF9EB6F0),
    onPrimary = Color(0xFF11224A),
    primaryContainer = Color(0xFF2B3B66),
    onPrimaryContainer = Color(0xFFD8E2FF),
    secondary = Color(0xFFB9C4E8),
    background = Color(0xFF0B0E22),
    onBackground = Color(0xFFE6EAFB),
    surface = Color(0xFF0B0E22),
    onSurface = Color(0xFFE6EAFB),
    surfaceVariant = Color(0xFF232A48),
    onSurfaceVariant = Color(0xFFC2C9E2),
    outline = Color(0xFF8E96B4),
)

private val MizwalaTypography = Typography(
    displayLarge = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.Bold, lineHeight = 52.sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

/**
 * @param isNight whether the Sun is currently below the horizon, which is what
 *        [ThemeMode.FOLLOW_SUN] keys off - the app is dark at night because it *is* night,
 *        not because of a system setting.
 */
@Composable
fun MizwalaTheme(
    isNight: Boolean,
    themeMode: ThemeMode = ThemeMode.FOLLOW_SUN,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.FOLLOW_SUN -> isNight
        ThemeMode.ALWAYS_DARK -> true
        ThemeMode.ALWAYS_LIGHT -> false
    }
    MaterialTheme(
        colorScheme = if (dark) NightScheme else DayScheme,
        typography = MizwalaTypography,
        content = content,
    )
}

/** Kept for previews that want the system setting rather than the sky. */
@Composable
fun MizwalaSystemTheme(content: @Composable () -> Unit) {
    MizwalaTheme(isNight = isSystemInDarkTheme(), content = content)
}
