package com.yourfutureposition.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yourfutureposition.R
import com.yourfutureposition.domain.Outcome

/*
 * Görsel kimlik: "gece yarısı + kuzey ışıkları". Koyu mürekkep mavisi zemin, arkada yavaşça
 * süzülen mor-pembe-turuncu ışık lekeleri, üzerinde buzlu cam kartlar ve degrade vurgular.
 */

@Immutable
data class AppColors(
    /** En alttaki zemin. */
    val night: Color = Color(0xFF0B0A1A),
    /** Işık lekeleri. */
    val auroraViolet: Color = Color(0xFF7C3AED),
    val auroraPink: Color = Color(0xFFDB2777),
    val auroraOrange: Color = Color(0xFFF97316),
    val auroraCyan: Color = Color(0xFF0891B2),
    /** Cam kart dolgusu ve kenarı. */
    val glass: Color = Color(0x14FFFFFF),
    val glassStrong: Color = Color(0x24FFFFFF),
    val glassBorder: Color = Color(0x1FFFFFFF),
    /** Metin. */
    val text: Color = Color(0xFFF7F5FF),
    val textMuted: Color = Color(0xFFB4AFD3),
    val textFaint: Color = Color(0xFF7D78A0),
    /** Degrade vurgunun durakları. */
    val accentStart: Color = Color(0xFFA78BFA),
    val accentMid: Color = Color(0xFFF472B6),
    val accentEnd: Color = Color(0xFFFDBA74),
) {
    /** Ana degrade (düğmeler, seçili öğeler, büyük sayılar). */
    val accent: Brush get() = Brush.linearGradient(listOf(accentStart, accentMid, accentEnd))
    val accentHorizontal: Brush get() = Brush.horizontalGradient(listOf(accentStart, accentMid, accentEnd))
}

/** Başlıklar ve büyük sayılar. */
val Display = FontFamily(
    Font(R.font.bricolage_regular, FontWeight.Normal),
    Font(R.font.bricolage_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_extrabold, FontWeight.ExtraBold),
)

/** Gövde metni. */
val Body = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
)

private fun display(size: Int, line: Int, weight: FontWeight = FontWeight.ExtraBold, tracking: Double = -0.02) =
    TextStyle(fontFamily = Display, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.em)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Body, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val AppTypography = Typography(
    displayLarge = display(80, 80, tracking = -0.045),
    displayMedium = display(56, 58, tracking = -0.035),
    displaySmall = display(40, 44, tracking = -0.03),
    headlineLarge = display(34, 38, tracking = -0.025),
    headlineMedium = display(26, 30, FontWeight.SemiBold),
    headlineSmall = display(22, 27, FontWeight.SemiBold),
    titleLarge = display(20, 24, FontWeight.SemiBold, -0.01),
    titleMedium = body(16, 22, FontWeight.SemiBold),
    titleSmall = body(14, 20, FontWeight.SemiBold),
    bodyLarge = body(16, 24),
    bodyMedium = body(14, 21),
    bodySmall = body(13, 19),
    labelLarge = body(15, 20, FontWeight.SemiBold),
    labelMedium = body(13, 18, FontWeight.Medium),
    labelSmall = body(12, 16, FontWeight.Medium),
)

/**
 * Kategorik grafik renkleri: sabit sırada atanır (Outcome sırası), döngüye girmez.
 * Koyu zemin için doğrulanmış adımlar.
 */
@Immutable
data class ChartColors(val series: List<Color>) {
    fun of(outcome: Outcome): Color = series[outcome.ordinal]
}

private val Chart = ChartColors(
    listOf(
        Color(0xFF338CED), Color(0xFFE76624), Color(0xFF00A888), Color(0xFFD28E05),
        Color(0xFFE24D8B), Color(0xFF0AAC23), Color(0xFF9887EF), Color(0xFFEB6263),
    ),
)

val LocalAppColors = staticCompositionLocalOf { AppColors() }
val LocalChartColors = staticCompositionLocalOf { Chart }

/** true ise animasyonlar atlanır (sistem "animasyonları kaldır" ayarı ve ekran görüntüsü testleri). */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun AppTheme(reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    val c = AppColors()
    val scheme = darkColorScheme(
        primary = c.accentMid, onPrimary = c.night,
        secondary = c.accentStart, tertiary = c.accentEnd,
        background = c.night, onBackground = c.text,
        surface = c.night, onSurface = c.text, onSurfaceVariant = c.textMuted,
        surfaceContainer = Color(0xFF1A1833), surfaceContainerHigh = Color(0xFF221F40),
        outline = c.glassBorder, outlineVariant = c.glassBorder,
    )
    CompositionLocalProvider(
        LocalAppColors provides c,
        LocalChartColors provides Chart,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
