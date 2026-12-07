package com.yourfutureposition.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.yourfutureposition.domain.Outcome

private val LightScheme = lightColorScheme(
    primary = Color(0xFF1757AC),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCE3FD),
    onPrimaryContainer = Color(0xFF0E3D7E),
    secondary = Color(0xFF2370CD),
    background = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191919),
    onSurfaceVariant = Color(0xFF666666),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF84B9F3),
    onPrimary = Color(0xFF0E3D7E),
    primaryContainer = Color(0xFF1757AC),
    onPrimaryContainer = Color(0xFFCCE3FD),
    secondary = Color(0xFF6AABF1),
    background = Color(0xFF111111),
    surface = Color(0xFF191919),
    surfaceContainerLow = Color(0xFF191919),
    onSurface = Color(0xFFEFEFEF),
    onSurfaceVariant = Color(0xFF9C9C9C),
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
    gap = Color(0xFF191919),
)

val LocalChartColors = staticCompositionLocalOf { LightChart }

@Composable
fun AppTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalChartColors provides if (dark) DarkChart else LightChart,
    ) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, content = content)
    }
}
