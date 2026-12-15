package com.echoguard.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 首页声纹和设备状态共用深色底与浅色信号，避免切换主题时改变状态含义。 */
@Immutable
data class EchoPalette(
    val isDark: Boolean,
    val console: Color = Color(0xFF1D4141),
    val onConsole: Color = Color(0xFFFFFFFF),
    val consoleMuted: Color = Color(0xFFE1E5CD),
    val signal: Color = Color(0xFFFFD681),
    val bgBase: Color,
    val surfaceNav: Color,
    val cardBg: Color,
    val cardBgSoft: Color,
    val cardBorder: Color,
    val divider: Color,
    val accent: Color,
    val accentSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val rose: Color,
    val roseSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val onAccent: Color
)

/** 日间旗舰极简主题（默认） */
val LightEchoPalette = EchoPalette(
    isDark = false,
    bgBase = Color(0xFFF7EFDD),
    surfaceNav = Color(0xFFFFF8E9),
    cardBg = Color(0xFFFFFBF0),
    cardBgSoft = Color(0xFFF4E9D2),
    cardBorder = Color(0xFFB6986C),
    divider = Color(0xFFDCCCC0),
    accent = Color(0xFFAC3525),
    accentSoft = Color(0xFFFFE0C7),
    emerald = Color(0xFF146956),
    emeraldSoft = Color(0xFFE7F5F3),
    amber = Color(0xFF925000),
    amberSoft = Color(0xFFFCF3E3),
    rose = Color(0xFFDC2626),
    roseSoft = Color(0xFFFDECEC),
    textPrimary = Color(0xFF203B3D),
    textSecondary = Color(0xFF474D44),
    textMuted = Color(0xFF69604F),
    onAccent = Color(0xFFFFFFFF)
)

/** 夜间旗舰极简主题 */
val DarkEchoPalette = EchoPalette(
    isDark = true,
    console = Color(0xFF172D43),
    bgBase = Color(0xFF101D30),
    surfaceNav = Color(0xFF16273B),
    cardBg = Color(0xFF1A2D42),
    cardBgSoft = Color(0xFF23394D),
    cardBorder = Color(0xFF516477),
    divider = Color(0xFF516477),
    accent = Color(0xFFFFAB84),
    accentSoft = Color(0xFF543A39),
    emerald = Color(0xFF86E1CA),
    emeraldSoft = Color(0xFF122C25),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xFF2E2614),
    rose = Color(0xFFF87171),
    roseSoft = Color(0xFF311B1D),
    textPrimary = Color(0xFFF7EFDD),
    textSecondary = Color(0xFFD2DBDC),
    textMuted = Color(0xFFB3C4D6),
    onAccent = Color(0xFF321D19)
)

val LocalEchoPalette = staticCompositionLocalOf { LightEchoPalette }

object EchoTheme {
    val colors: EchoPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalEchoPalette.current
}

/** 兼容常量对象，新界面统一通过 EchoTheme.colors 访问。 */
object EchoColors {
    val BgDark = Color(0xFF101D30)
    val SurfaceDark = Color(0xFF16273B)
    val CardBg = Color(0xFF1A2D42)
    val CardBgElevated = Color(0xFF23394D)
    val CardBorder = Color(0xFF516477)

    val Cyan = Color(0xFFAC3525)
    val Emerald = Color(0xFF146956)
    val Amber = Color(0xFF925000)
    val Rose = Color(0xFFDC2626)
    val Indigo = Color(0xFFAC3525)

    val TextPrimary = Color(0xFF203B3D)
    val TextSecondary = Color(0xFF474D44)
    val TextMuted = Color(0xFF8A94A3)
}

private val EchoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private val EchoTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.5.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    )
)

/**
 * 全局 Compose 主题容器，提供日/夜双主题无缝切换。
 */
@Composable
fun EchoGuardTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkEchoPalette else LightEchoPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.emerald,
            onSecondary = palette.onAccent,
            tertiary = palette.amber,
            background = palette.bgBase,
            onBackground = palette.textPrimary,
            surface = palette.cardBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardBgSoft,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.textMuted,
            outlineVariant = palette.cardBorder,
            error = palette.rose
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.accent,
            secondary = palette.emerald,
            onSecondary = palette.onAccent,
            tertiary = palette.amber,
            background = palette.bgBase,
            onBackground = palette.textPrimary,
            surface = palette.cardBg,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardBgSoft,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.textMuted,
            outlineVariant = palette.cardBorder,
            error = palette.rose
        )
    }

    CompositionLocalProvider(LocalEchoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = EchoShapes,
            typography = EchoTypography,
            content = content
        )
    }
}
