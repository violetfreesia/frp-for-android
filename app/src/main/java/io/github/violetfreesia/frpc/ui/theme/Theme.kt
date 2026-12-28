package io.github.violetfreesia.frpc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class FrpcTokens(
    val isDark: Boolean,
    val pageBg: Color,
    val cardBg: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val subtleDivider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val rose: Color,
    val roseSoft: Color,
    val indigo: Color,
    val indigoSoft: Color,
    val terminalBg: Color,
    val terminalHeader: Color,
    val terminalBorder: Color,
    val navBarBg: Color,
)

private val DarkTokens = FrpcTokens(
    isDark = true,
    pageBg = Color(0xFF090C12),
    cardBg = Color(0xFF111622),
    cardElevated = Color(0xFF171E2E),
    cardBorder = Color(0xFF222B3E),
    subtleDivider = Color(0xFF1C2436),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x2438BDF8),
    emerald = Color(0xFF10B981),
    emeraldSoft = Color(0x2210B981),
    amber = Color(0xFFF5B759),
    amberSoft = Color(0x24F5B759),
    rose = Color(0xFFF87171),
    roseSoft = Color(0x24F87171),
    indigo = Color(0xFF818CF8),
    indigoSoft = Color(0x24818CF8),
    terminalBg = Color(0xFF070A10),
    terminalHeader = Color(0xFF0E1420),
    terminalBorder = Color(0xFF1D2638),
    navBarBg = Color(0xFF0D121C),
)

private val LightTokens = FrpcTokens(
    isDark = false,
    pageBg = Color(0xFFF4F6FA),
    cardBg = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF8FAFC),
    cardBorder = Color(0xFFE2E8F0),
    subtleDivider = Color(0xFFEEF2F6),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF94A3B8),
    accent = Color(0xFF0284C7),
    accentSoft = Color(0x180284C7),
    emerald = Color(0xFF059669),
    emeraldSoft = Color(0x18059669),
    amber = Color(0xFFD97706),
    amberSoft = Color(0x1AD97706),
    rose = Color(0xFFE11D48),
    roseSoft = Color(0x18E11D48),
    indigo = Color(0xFF4F46E5),
    indigoSoft = Color(0x184F46E5),
    terminalBg = Color(0xFF0C111B),
    terminalHeader = Color(0xFF141B29),
    terminalBorder = Color(0xFF1E293B),
    navBarBg = Color(0xFFFFFFFF),
)

val LocalFrpcTokens = staticCompositionLocalOf { LightTokens }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF041C2B),
    primaryContainer = Color(0xFF0C3854),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFF5B759),
    onSecondary = Color(0xFF2B1B04),
    background = Color(0xFF090C12),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF111622),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF171E2E),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF222B3E),
    error = Color(0xFFF87171),
    onError = Color(0xFF2B0707),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
)

private val AppTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 21.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun AndroidFrpcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) DarkTokens else LightTokens
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalFrpcTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
