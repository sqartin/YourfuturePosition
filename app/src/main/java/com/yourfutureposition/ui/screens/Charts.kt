package com.yourfutureposition.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.OutcomeShare
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.components.EaseInOutCubic
import com.yourfutureposition.ui.components.EaseOutQuint
import com.yourfutureposition.ui.components.rememberReveal
import com.yourfutureposition.ui.components.rowClickable
import com.yourfutureposition.ui.theme.LocalAppColors
import com.yourfutureposition.ui.theme.LocalChartColors
import com.yourfutureposition.ui.theme.LocalReduceMotion

/** Her durumun olasılığını ayrı ayrı canlandırır; yıl değişince parçalar akarak yeni yerine geçer. */
@Composable
private fun animatedShares(shares: List<OutcomeShare>): Map<Outcome, Float> {
    val reduce = LocalReduceMotion.current
    return Outcome.entries.associateWith { o ->
        val target = shares.firstOrNull { it.outcome == o }?.probability?.toFloat() ?: 0f
        val v by animateFloatAsState(target, if (reduce) tween(0) else tween(550, easing = EaseInOutCubic), label = "share")
        v
    }
}

/**
 * Yatay yığılmış çubuk: olasılık dağılımı. Açılışta soldan dolar; bir durum vurgulanınca
 * diğerleri solar.
 */
@Composable
fun DistributionBar(shares: List<OutcomeShare>, reveal: Float, highlighted: Outcome?, modifier: Modifier = Modifier) {
    val colors = LocalChartColors.current
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val values = animatedShares(shares)
    val dim = Outcome.entries.associateWith { o ->
        val v by animateFloatAsState(
            if (highlighted == null || highlighted == o) 1f else 0.25f, tween(if (reduce) 0 else 200), label = "dim",
        )
        v
    }
    val visible = shares.filter { it.probability > 0.001 }
    Canvas(
        modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))
            .semantics { contentDescription = visible.joinToString { "${it.outcome.shortLabel} ${formatPercent(it.probability)}" } },
    ) {
        drawRect(c.fill)
        val gap = 2.dp.toPx()
        val total = values.values.sum().coerceAtLeast(0.0001f)
        val active = values.count { it.value > 0.002f }
        val usable = size.width - gap * (active - 1).coerceAtLeast(0)
        val limit = size.width * reveal
        var x = 0f
        Outcome.entries.forEach { o ->
            val v = values.getValue(o)
            if (v <= 0.002f) return@forEach
            val w = usable * v / total
            val right = minOf(x + w, limit)
            if (right > x) drawRect(colors.of(o).copy(alpha = dim.getValue(o)), Offset(x, 0f), Size(right - x, size.height))
            x += w + gap
        }
    }
}

/** Olasılık satırı: renk noktası, ad, yüzde. Dokununca çubukta vurgulanır. */
@Composable
fun OutcomeRow(s: OutcomeShare, highlighted: Boolean, dimmed: Boolean, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val color = LocalChartColors.current.of(s.outcome)
    val alpha by animateFloatAsState(if (dimmed) 0.4f else 1f, tween(200), label = "rowAlpha")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp)
            .semantics { selected = highlighted }
            .rowClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color.copy(alpha = alpha)))
        Spacer(Modifier.width(12.dp))
        Text(
            s.outcome.label, style = MaterialTheme.typography.bodyLarge, color = c.text.copy(alpha = alpha),
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f),
        )
        Text(formatPercent(s.probability), style = MaterialTheme.typography.bodyLarge, color = c.textSecondary.copy(alpha = alpha))
    }
}

/** Renk + kısa ad lejantı. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(outcomes: List<Outcome>) {
    val colors = LocalChartColors.current
    val c = LocalAppColors.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        outcomes.forEach { o ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(colors.of(o)))
                Spacer(Modifier.width(5.dp))
                Text(o.shortLabel, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
        }
    }
}

/**
 * Yıllara göre yığılmış sütunlar; açılışta soldan sağa sırayla yükselir. Dokunmak yılı seçer.
 * Alttan üste sıra, lejant sırasıyla aynıdır.
 */
@Composable
fun TimelineChart(timeline: List<Projection>, selectedYear: Int, onSelect: (Int) -> Unit) {
    val colors = LocalChartColors.current
    val c = LocalAppColors.current
    val reduce = LocalReduceMotion.current
    val reveal = rememberReveal(durationMs = 1100, delayMs = 150)
    val n = timeline.size.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        timeline.forEachIndexed { i, p ->
            val selected = p.horizonYears == selectedYear
            val alpha by animateFloatAsState(if (selected) 1f else 0.35f, if (reduce) tween(0) else tween(220), label = "colAlpha")
            val start = i.toFloat() / n * 0.5f
            val local = EaseOutQuint.transform(((reveal - start) / 0.5f).coerceIn(0f, 1f))
            val top = p.mostLikely
            Column(
                Modifier.weight(1f)
                    .selectable(selected, interactionSource = null, indication = null, role = Role.RadioButton) { onSelect(p.horizonYears) }
                    .semantics {
                        contentDescription = "${p.horizonYears} yıl sonra: en olası ${top.outcome.shortLabel} ${formatPercent(top.probability)}"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.padding(horizontal = 3.dp).fillMaxWidth().height(140.dp).clip(RoundedCornerShape(4.dp))) {
                    val gap = 1.5.dp.toPx()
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
                }
                Text(
                    "${p.horizonYears}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) c.text else c.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/**
 * Aylık net maaş aralıkları ortak bir ₺ ekseninde: alt–üst aralık çubuğu ve ortanca noktası.
 * Yurt dışı maaşları (€) TL karşılığına çevrilerek aynı eksene konur.
 */
@Composable
fun SalaryRangeChart(shares: List<OutcomeShare>, reveal: Float) {
    val colors = LocalChartColors.current
    val c = LocalAppColors.current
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
            val spec = if (reduce) tween<Float>(0) else tween(550, easing = EaseInOutCubic)
            val aLow by animateFloatAsState(low / axisMax, spec, label = "low")
            val aMed by animateFloatAsState(median / axisMax, spec, label = "med")
            val aHigh by animateFloatAsState(high / axisMax, spec, label = "high")
            val r = s.salary!!
            val fmt: (Int) -> String = if (r.currency == "EUR") ::formatEur else ::formatTry
            Column(
                Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "${s.outcome.label}: ${fmt(r.low)} ile ${fmt(r.high)} arası, ortanca ${fmt(r.median)}"
                },
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(s.outcome.shortLabel, style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
                    Text(fmt(r.median), style = MaterialTheme.typography.titleSmall, color = c.text)
                }
                Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                    val cy = size.height / 2
                    val w = size.width
                    drawRoundRect(c.fill, Offset(0f, cy - 2.dp.toPx()), Size(w, 4.dp.toPx()), CornerRadius(2.dp.toPx()))
                    val x0 = aLow * w * reveal
                    val x1 = aHigh * w * reveal
                    val bar = 8.dp.toPx()
                    drawRoundRect(color.copy(alpha = 0.4f), Offset(x0, cy - bar / 2), Size((x1 - x0).coerceAtLeast(0f), bar), CornerRadius(bar / 2))
                    val xm = aMed * w * reveal
                    drawCircle(c.card, 6.dp.toPx(), Offset(xm, cy))
                    drawCircle(color, 4.5.dp.toPx(), Offset(xm, cy))
                }
                Text(
                    "${fmt(r.low)} ile ${fmt(r.high)} arası" + (s.salaryTryEquivalent?.let { ", yaklaşık ${formatTry(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(0f, axisMax / 2, axisMax).forEachIndexed { i, v ->
                Text(
                    if (v == 0f) "0" else formatTryShort(v),
                    style = MaterialTheme.typography.labelSmall, color = c.textSecondary,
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
