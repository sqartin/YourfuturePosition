package com.yourfutureposition.ui.theme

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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yourfutureposition.R
import com.yourfutureposition.domain.Outcome

/*
 * Görsel kimlik: YKS optik formu. Kırmızı-pembe form mürekkebi, beyaz kâğıt ve
 * işaretlenen yuvarlakların kurşun kalem grisi.
 */

/** Optik formun renkleri; Material renk şemasına ek olarak bileşenlerde kullanılır. */
@Immutable
data class FormColors(
    /** Kâğıt (ekran zemini). */
    val paper: Color,
    /** Kart / form alanı. */
    val sheet: Color,
    /** Form mürekkebi: çizgiler, boş yuvarlakların kenarı, vurgu. */
    val ink: Color,
    /** Açık mürekkep: ızgara, seçili satır zemini. */
    val inkTint: Color,
    /** Kurşun kalem: dolu yuvarlak ve ana metin. */
    val graphite: Color,
    /** Dolu yuvarlağın içindeki yazı. */
    val onGraphite: Color,
    /** İkincil metin. */
    val eraser: Color,
)

private val LightForm = FormColors(
    paper = Color(0xFFFCF8F9),
    sheet = Color(0xFFFFFFFF),
    ink = Color(0xFFC9184A),
    inkTint = Color(0xFFF7D6DF),
    graphite = Color(0xFF26272B),
    onGraphite = Color(0xFFFFFFFF),
    eraser = Color(0xFF6B6870),
)

private val DarkForm = FormColors(
    paper = Color(0xFF17171A),
    sheet = Color(0xFF212125),
    ink = Color(0xFFFF6B8E),
    inkTint = Color(0xFF4A2230),
    graphite = Color(0xFFEEEDF0),
    onGraphite = Color(0xFF17171A),
    eraser = Color(0xFFA29FA6),
)

private fun schemeOf(f: FormColors, dark: Boolean) = if (dark) darkColorScheme(
    primary = f.ink, onPrimary = Color(0xFF2A0A14),
    primaryContainer = f.inkTint, onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = f.graphite, onSecondary = f.onGraphite,
    background = f.paper, onBackground = f.graphite,
    surface = f.paper, onSurface = f.graphite,
    surfaceContainerLow = f.sheet, surfaceContainer = f.sheet, surfaceContainerHigh = f.sheet,
    surfaceContainerHighest = Color(0xFF2C2C31),
    onSurfaceVariant = f.eraser,
    outline = Color(0xFF6E4A55), outlineVariant = Color(0xFF3A2E33),
) else lightColorScheme(
    primary = f.ink, onPrimary = Color.White,
    primaryContainer = f.inkTint, onPrimaryContainer = Color(0xFF5C0A24),
    secondary = f.graphite, onSecondary = f.onGraphite,
    background = f.paper, onBackground = f.graphite,
    surface = f.paper, onSurface = f.graphite,
    surfaceContainerLow = f.sheet, surfaceContainer = f.sheet, surfaceContainerHigh = f.sheet,
    surfaceContainerHighest = Color(0xFFF3ECEE),
    onSurfaceVariant = f.eraser,
    outline = Color(0xFFE7AFC0), outlineVariant = Color(0xFFF1DDE3),
)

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
    TextStyle(fontFamily = Display, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
        letterSpacing = tracking.em)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Body, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val AppTypography = Typography(
    displayLarge = display(72, 72, tracking = -0.04),
    displayMedium = display(48, 50, tracking = -0.03),
    displaySmall = display(36, 40),
    headlineLarge = display(32, 36),
    headlineMedium = display(26, 30, FontWeight.SemiBold),
    headlineSmall = display(22, 26, FontWeight.SemiBold),
    titleLarge = display(20, 24, FontWeight.SemiBold, -0.01),
    titleMedium = body(16, 22, FontWeight.SemiBold),
    titleSmall = body(14, 20, FontWeight.SemiBold),
    bodyLarge = body(16, 24),
    bodyMedium = body(14, 21),
    bodySmall = body(13, 19),
    labelLarge = body(14, 20, FontWeight.SemiBold),
    labelMedium = body(13, 18, FontWeight.Medium),
    labelSmall = body(12, 16, FontWeight.Medium),
)

/**
 * Kategorik grafik renkleri: sabit sırada atanır (Outcome sırası), asla döngüye girmez.
 * Açık ve koyu mod için ayrı ayrı doğrulanmış adımlar.
 */
@Immutable
data class ChartColors(val series: List<Color>, val gap: Color) {
    fun of(outcome: Outcome): Color = series[outcome.ordinal]
}

private val LightChart = ChartColors(
    series = listOf(
        Color(0xFF257DE0), Color(0xFFF47230), Color(0xFF00B894), Color(0xFFF2A600),
        Color(0xFFEE7FAC), Color(0xFF008A17), Color(0xFF6A4CE2), Color(0xFFEC4647),
    ),
    gap = Color(0xFFFFFFFF),
)
private val DarkChart = ChartColors(
    series = listOf(
        Color(0xFF338CED), Color(0xFFE76624), Color(0xFF00A888), Color(0xFFD28E05),
        Color(0xFFE24D8B), Color(0xFF0AAC23), Color(0xFF9887EF), Color(0xFFEB6263),
    ),
    gap = Color(0xFF212125),
)

val LocalChartColors = staticCompositionLocalOf { LightChart }
val LocalFormColors = staticCompositionLocalOf { LightForm }

/** true ise animasyonlar atlanır (sistem "animasyonları kaldır" ayarı ve ekran görüntüsü testleri). */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun AppTheme(
    dark: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val form = if (dark) DarkForm else LightForm
    CompositionLocalProvider(
        LocalChartColors provides if (dark) DarkChart else LightChart,
        LocalFormColors provides form,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(colorScheme = schemeOf(form, dark), typography = AppTypography, content = content)
    }
}
