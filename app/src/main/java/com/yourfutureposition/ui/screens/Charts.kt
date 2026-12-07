package com.yourfutureposition.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.OutcomeShare
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.components.OptikBubble
import com.yourfutureposition.ui.theme.LocalChartColors
import com.yourfutureposition.ui.theme.LocalFormColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

private val GAP = 2.dp

/** Ekran ilk açıldığında 0'dan 1'e giden açılış ilerlemesi (hareket azaltılmışsa hep 1). */
@Composable
fun rememberReveal(durationMs: Int = 900, delayMs: Int = 0): Float {
    val reduce = LocalReduceMotion.current
    val anim = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(reduce) {
        if (reduce) anim.snapTo(1f)
        else anim.animateTo(1f, tween(durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing))
    }
    return anim.value
}

/** Her durumun olasılığını ayrı ayrı canlandırır; yıl değişince çubuklar akarak yeni yerine geçer. */
@Composable
private fun animatedShares(shares: List<OutcomeShare>): Map<Outcome, Float> {
    val reduce = LocalReduceMotion.current
    return Outcome.entries.associateWith { o ->
        val target = shares.firstOrNull { it.outcome == o }?.probability?.toFloat() ?: 0f
        val v by animateFloatAsState(target, if (reduce) tween(0) else tween(520, easing = FastOutSlowInEasing), label = "share")
        v
    }
}

/** Tek satırlık yığılmış çubuk: olasılık dağılımı. Açılışta soldan sağa dolar. */
@Composable
fun DistributionBar(shares: List<OutcomeShare>, reveal: Float, modifier: Modifier = Modifier, height: Int = 28) {
    val colors = LocalChartColors.current
    val values = animatedShares(shares)
    val visible = shares.filter { it.probability > 0.001 }
    Canvas(
        modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(8.dp))
            .semantics { contentDescription = visible.joinToString { "${it.outcome.shortLabel} ${formatPercent(it.probability)}" } },
    ) {
        val gap = GAP.toPx()
        val total = values.values.sum().coerceAtLeast(0.0001f)
        val active = values.count { it.value > 0.002f }
        val usable = size.width - gap * (active - 1).coerceAtLeast(0)
        var x = 0f
        val limit = size.width * reveal
        Outcome.entries.forEach { o ->
            val v = values.getValue(o)
            if (v <= 0.002f) return@forEach
            val w = usable * v / total
            val right = minOf(x + w, limit)
            if (right > x) drawRect(colors.of(o), Offset(x, 0f), Size(right - x, size.height))
            x += w + gap
        }
    }
}

/** Renk kutusu + kısa ad lejantı. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(outcomes: List<Outcome>) {
    val colors = LocalChartColors.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        outcomes.forEach { o ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colors.of(o)))
                Spacer(Modifier.width(6.dp))
                Text(o.shortLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Yıllara göre yığılmış sütunlar; sütunlar soldan sağa sırayla yükselir. Altlarındaki optik
 * yuvarlaklar yıl seçicidir (dokunmak mobilde "üzerine gelme"nin yerini tutar).
 * Alttan üste sıra, dağılım çubuğunun soldan sağa sırasıyla aynıdır.
 */
@Composable
fun TimelineChart(timeline: List<Projection>, selectedYear: Int, onSelect: (Int) -> Unit) {
    val colors = LocalChartColors.current
    val form = LocalFormColors.current
    val reduce = LocalReduceMotion.current
    val reveal = rememberReveal(durationMs = 1100)
    val n = timeline.size.coerceAtLeast(1)
    // Koyu zeminde soluk sütunlar çamurlaşmasın diye biraz daha opak.
    val dim = if (form.paper.luminance() < 0.5f) 0.45f else 0.32f
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        timeline.forEachIndexed { i, p ->
            val selected = p.horizonYears == selectedYear
            val alpha by animateFloatAsState(if (selected) 1f else dim, if (reduce) tween(0) else tween(240), label = "colAlpha")
            // Her sütun bir öncekinden biraz sonra başlar.
            val start = i.toFloat() / n * 0.45f
            val local = ((reveal - start) / 0.55f).coerceIn(0f, 1f)
            val top = p.mostLikely
            Column(
                Modifier.weight(1f)
                    .selectable(selected, role = Role.RadioButton) { onSelect(p.horizonYears) }
                    .semantics {
                        contentDescription = "${p.horizonYears} yıl sonra: en olası ${top.outcome.shortLabel} ${formatPercent(top.probability)}"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.padding(horizontal = 3.dp).fillMaxWidth().height(156.dp)) {
                    val gap = GAP.toPx()
                    val shares = p.shares.filter { it.probability > 0.001 }
                    val usable = size.height - gap * (shares.size - 1).coerceAtLeast(0)
                    val total = shares.sumOf { it.probability }.toFloat().coerceAtLeast(0.0001f)
                    val limitTop = size.height * (1f - local)
                    var bottom = size.height
                    shares.forEach { s ->
                        val h = usable * s.probability.toFloat() / total
                        val segTop = maxOf(bottom - h, limitTop)
                        if (bottom > segTop) {
                            drawRect(colors.of(s.outcome).copy(alpha = alpha), Offset(0f, segTop), Size(size.width, bottom - segTop))
                        }
                        bottom -= h + gap
                    }
                    if (selected) {
                        // Seçili yılın altında mürekkep çizgisi.
                        drawRoundRect(form.ink, Offset(0f, size.height + 3.dp.toPx()), Size(size.width, 2.dp.toPx()), CornerRadius(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.TopCenter) {
                    OptikBubble("${p.horizonYears}", selected, size = 28.dp)
                }
            }
        }
    }
}

/**
 * Aylık net maaş aralıkları ortak bir ₺ ekseninde: alt–üst aralık çubuğu ve medyan noktası.
 * Yurt dışı maaşları (€) TL karşılığına çevrilerek aynı eksene konur.
 */
@Composable
fun SalaryRangeChart(shares: List<OutcomeShare>, reveal: Float) {
    val colors = LocalChartColors.current
    val form = LocalFormColors.current
    val reduce = LocalReduceMotion.current
    val rows = shares.filter { it.salary != null && it.probability > 0.01 }
    if (rows.isEmpty()) return

    fun tryRange(s: OutcomeShare): Triple<Float, Float, Float> {
        val r = s.salary!!
        val k = if (r.currency == "EUR") (s.salaryTryEquivalent ?: r.median).toFloat() / r.median else 1f
        return Triple(r.low * k, r.median * k, r.high * k)
    }
    val axisMax = niceCeil(rows.maxOf { tryRange(it).third })

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        rows.forEach { s ->
            val (low, median, high) = tryRange(s)
            val color = colors.of(s.outcome)
            val spec = if (reduce) tween<Float>(0) else tween(520, easing = FastOutSlowInEasing)
            val aLow by animateFloatAsState(low / axisMax, spec, label = "low")
            val aMed by animateFloatAsState(median / axisMax, spec, label = "med")
            val aHigh by animateFloatAsState(high / axisMax, spec, label = "high")
            val r = s.salary!!
            val fmt: (Int) -> String = if (r.currency == "EUR") ::formatEur else ::formatTry
            Column(
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "${s.outcome.label}: ${fmt(r.low)} ile ${fmt(r.high)} arası, medyan ${fmt(r.median)}"
                },
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(s.outcome.shortLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f))
                    Text(fmt(r.median), style = MaterialTheme.typography.titleMedium.copy(fontFamily = com.yourfutureposition.ui.theme.Display),
                        color = MaterialTheme.colorScheme.onSurface)
                }
                Canvas(Modifier.fillMaxWidth().height(18.dp)) {
                    val cy = size.height / 2
                    val w = size.width
                    // Eksen izi
                    drawRoundRect(form.inkTint.copy(alpha = 0.6f), Offset(0f, cy - 1.dp.toPx()), Size(w, 2.dp.toPx()), CornerRadius(2f))
                    val x0 = aLow * w * reveal
                    val x1 = aHigh * w * reveal
                    val bar = 8.dp.toPx()
                    drawRoundRect(color.copy(alpha = 0.45f), Offset(x0, cy - bar / 2), Size((x1 - x0).coerceAtLeast(0f), bar), CornerRadius(bar / 2))
                    val xm = aMed * w * reveal
                    drawCircle(form.sheet, radius = 7.dp.toPx(), center = Offset(xm, cy))
                    drawCircle(color, radius = 5.dp.toPx(), center = Offset(xm, cy))
                }
                Text(
                    "${fmt(r.low)} ile ${fmt(r.high)} arası" + (s.salaryTryEquivalent?.let { ", yaklaşık ${formatTry(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // Ortak eksen etiketleri
        Row(Modifier.fillMaxWidth()) {
            listOf(0f, axisMax / 2, axisMax).forEachIndexed { i, v ->
                Text(
                    if (v == 0f) "0" else formatTryShort(v),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = when (i) { 0 -> TextAlign.Start; 1 -> TextAlign.Center; else -> TextAlign.End },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Eksen için yuvarlak üst sınır (ör. 187.000 -> 200.000). */
private fun niceCeil(v: Float): Float {
    if (v <= 0f) return 1f
    val step = when {
        v <= 50_000 -> 10_000f
        v <= 200_000 -> 25_000f
        v <= 500_000 -> 50_000f
        else -> 100_000f
    }
    return kotlin.math.ceil(v / step) * step
}
