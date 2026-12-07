package com.yourfutureposition.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.OutcomeShare
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.ui.theme.LocalChartColors

private val GAP = 2.dp

/** Tek satırlık yatay yığılmış çubuk: olasılık dağılımı. */
@Composable
fun DistributionBar(shares: List<OutcomeShare>, modifier: Modifier = Modifier) {
    val colors = LocalChartColors.current
    val visible = shares.filter { it.probability > 0.001 }
    Row(
        modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(4.dp))
            .semantics { contentDescription = visible.joinToString { "${it.outcome.shortLabel} ${formatPercent(it.probability)}" } },
        horizontalArrangement = Arrangement.spacedBy(GAP),
    ) {
        visible.forEach { s ->
            Box(Modifier.weight(s.probability.toFloat()).fillMaxHeight().background(colors.of(s.outcome)))
        }
    }
}

/** Renk kutusu + kısa ad lejantı. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend(outcomes: List<Outcome>) {
    val colors = LocalChartColors.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        outcomes.forEach { o ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(colors.of(o)))
                Spacer(Modifier.width(4.dp))
                Text(o.shortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Yıllara göre yığılmış sütunlar. Bir sütuna dokunmak o yılı seçer (mobilde "hover" yerine).
 * Alt-üst sırası, dağılım çubuğunun sol-sağ sırasıyla aynıdır.
 */
@Composable
fun TimelineChart(timeline: List<Projection>, selectedYear: Int, onSelect: (Int) -> Unit) {
    val colors = LocalChartColors.current
    Column {
        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            timeline.forEach { p ->
                val selected = p.horizonYears == selectedYear
                val top = p.mostLikely
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable { onSelect(p.horizonYears) }
                        .semantics {
                            this.selected = selected
                            contentDescription = "${p.horizonYears} yıl sonra: en olası ${top.outcome.shortLabel} ${formatPercent(top.probability)}"
                        }
                        .alpha(if (selected) 1f else 0.42f)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                    verticalArrangement = Arrangement.spacedBy(GAP),
                ) {
                    // Column yukarıdan aşağı dizer; alttan başlaması için ters sırada.
                    p.shares.filter { it.probability > 0.001 }.asReversed().forEach { s ->
                        Box(Modifier.fillMaxWidth().weight(s.probability.toFloat()).background(colors.of(s.outcome)))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            timeline.forEach { p ->
                val selected = p.horizonYears == selectedYear
                Text(
                    "${p.horizonYears}",
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
