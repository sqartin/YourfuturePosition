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
 * Sade, yerel uygulama hissi: gruplanmış listeler, tek bir düz marka rengi (koyu yeşil),
 * renk geçişi / parlama / gölge süsü yok. Açık ve koyu mod telefona göre.
 */

@Immutable
data class AppColors(
    /** Ekran zemini (gruplanmış liste arka planı). */
    val bg: Color,
    /** Kart / liste bölümü. */
    val card: Color,
    /** Seçici zemini, basılı satır, boş çubuk izi. */
    val fill: Color,
    val separator: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Marka rengi: ana düğme, seçili öğe, bağlantı. */
    val brand: Color,
    val onBrand: Color,
    /** Marka renginin açık tonu (seçili satır zemini). */
    val brandTint: Color,
    /** Kayan seçim parçası (segment kontrolünün başparmağı). */
    val thumb: Color,
    val dark: Boolean,
)

val LightColors = AppColors(
    bg = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    fill = Color(0xFFE4E4EA),
    separator = Color(0xFFDCDCE1),
    text = Color(0xFF1C1C1E),
    textSecondary = Color(0xFF636368),
    textTertiary = Color(0xFF8E8E93),
    brand = Color(0xFF0B7A5C),
    onBrand = Color(0xFFFFFFFF),
    brandTint = Color(0xFFE1F2EC),
    thumb = Color(0xFFFFFFFF),
    dark = false,
)

val DarkColors = AppColors(
    bg = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    fill = Color(0xFF2C2C2E),
    separator = Color(0xFF38383A),
    text = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA1A1A6),
    textTertiary = Color(0xFF7C7C80),
    brand = Color(0xFF3CCB9A),
    onBrand = Color(0xFF00241A),
    brandTint = Color(0xFF12352A),
    thumb = Color(0xFF636366),
    dark = true,
)

val Sans = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
)

/** Değişen sayılar kıpırdamasın diye eşit genişlikli rakamlar. */
private const val TABULAR = "tnum"

private fun t(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = Sans, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
    letterSpacing = tracking.em, fontFeatureSettings = TABULAR,
)

private val AppTypography = Typography(
    displayLarge = t(64, 68, FontWeight.Bold, -0.03),
    displayMedium = t(48, 52, FontWeight.Bold, -0.025),
    displaySmall = t(34, 40, FontWeight.Bold, -0.02),
    headlineLarge = t(34, 41, FontWeight.Bold, -0.015),
    headlineMedium = t(28, 34, FontWeight.Bold, -0.01),
    headlineSmall = t(22, 28, FontWeight.Bold, -0.005),
    titleLarge = t(20, 25, FontWeight.SemiBold),
    titleMedium = t(17, 22, FontWeight.SemiBold),
    titleSmall = t(15, 20, FontWeight.SemiBold),
    bodyLarge = t(17, 22, FontWeight.Normal),
    bodyMedium = t(15, 20, FontWeight.Normal),
    bodySmall = t(13, 18, FontWeight.Normal),
    labelLarge = t(15, 20, FontWeight.Medium),
    labelMedium = t(13, 18, FontWeight.Medium),
    labelSmall = t(12, 16, FontWeight.Normal),
)

/**
 * Kategorik grafik renkleri: sabit sırada atanır (Outcome sırası), döngüye girmez.
 * Açık ve koyu mod için ayrı doğrulanmış adımlar.
 */
@Immutable
data class ChartColors(val series: List<Color>) {
    fun of(outcome: Outcome): Color = series[outcome.ordinal]
}

private val LightChart = ChartColors(
    listOf(
        Color(0xFF257DE0), Color(0xFFF47230), Color(0xFF00B894), Color(0xFFF2A600),
        Color(0xFFEE7FAC), Color(0xFF008A17), Color(0xFF6A4CE2), Color(0xFFEC4647),
    ),
)
private val DarkChart = ChartColors(
    listOf(
        Color(0xFF338CED), Color(0xFFE76624), Color(0xFF00A888), Color(0xFFD28E05),
        Color(0xFFE24D8B), Color(0xFF0AAC23), Color(0xFF9887EF), Color(0xFFEB6263),
    ),
)

val LocalAppColors = staticCompositionLocalOf { LightColors }
val LocalChartColors = staticCompositionLocalOf { LightChart }

/** true ise animasyonlar atlanır (sistem "animasyonları kaldır" ayarı ve ekran görüntüsü testleri). */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun AppTheme(dark: Boolean = isSystemInDarkTheme(), reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.brand, onPrimary = c.onBrand, background = c.bg, onBackground = c.text,
            surface = c.bg, onSurface = c.text, onSurfaceVariant = c.textSecondary,
            surfaceContainer = c.card, outline = c.separator, outlineVariant = c.separator,
        )
    } else {
        lightColorScheme(
            primary = c.brand, onPrimary = c.onBrand, background = c.bg, onBackground = c.text,
            surface = c.bg, onSurface = c.text, onSurfaceVariant = c.textSecondary,
            surfaceContainer = c.card, outline = c.separator, outlineVariant = c.separator,
        )
    }
    CompositionLocalProvider(
        LocalAppColors provides c,
        LocalChartColors provides if (dark) DarkChart else LightChart,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
