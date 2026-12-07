package com.yourfutureposition.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.Program
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.GradientText
import com.yourfutureposition.ui.components.glass
import com.yourfutureposition.ui.components.pressable
import com.yourfutureposition.ui.components.staggerIn
import com.yourfutureposition.ui.theme.LocalAppColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DepartmentScreen(state: AppState) {
    val university = state.university ?: return
    val catalog = state.catalog ?: return
    val c = LocalAppColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val programs = remember(university) { catalog.programsFor(university) }
    val grouped = remember(programs, query) {
        catalog.searchPrograms(programs, query)
            .groupBy { it.info.faculty }
            .toSortedMap(Catalog.turkishCollator)
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(title = "Bölümünü seç", subtitle = university.name, onBack = { state.back() })
        SearchField(query, { query = it }, "${programs.size} bölüm içinde ara (ör. YBS, PDR)", Modifier.staggerIn(2))
        if (grouped.isEmpty()) {
            EmptyResult("“$query” bu üniversitede yok. Bölümün kısaltmasını ya da adının bir kısmını dene.")
            return@Column
        }
        // İlk birkaç satır sırayla belirsin.
        val order = remember(grouped) {
            grouped.flatMap { (f, l) -> l.map { "$f/${it.department.id}" } }.withIndex().associate { (i, k) -> k to i }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            grouped.forEach { (faculty, list) ->
                stickyHeader(key = "h-$faculty") {
                    Text(
                        faculty,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                            .glass(CircleShape, strong = true)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
                itemsIndexed(list, key = { _, p -> "$faculty/${p.department.id}" }) { _, p ->
                    val n = order["$faculty/${p.department.id}"] ?: 99
                    ProgramRow(
                        p,
                        Modifier.animateItem().then(if (n < 8) Modifier.staggerIn(n, 200) else Modifier),
                    ) { state.selectProgram(p) }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun ProgramRow(p: Program, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        modifier.fillMaxWidth().pressable(onClick = onClick).glass(RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(p.department.name, style = MaterialTheme.typography.titleMedium, color = c.text,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(programSummary(p), style = MaterialTheme.typography.bodySmall, color = c.textMuted)
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            val score = p.topVariant?.minScore
            if (score != null) GradientText(formatScore(score), MaterialTheme.typography.titleLarge)
            else Text("–", style = MaterialTheme.typography.titleLarge, color = c.textMuted)
            Text("taban puan", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        }
    }
}

/** "4 yıl, 120 kontenjan, SAY" */
fun programSummary(p: Program): String = buildList {
    add("${p.info.years} yıl")
    add("${formatInt(p.totalQuota)} kontenjan")
    p.info.scoreType?.let { add(it) }
}.joinToString(", ")
