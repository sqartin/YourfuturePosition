package com.yourfutureposition.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.Program
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.theme.LocalFormColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DepartmentScreen(state: AppState) {
    val university = state.university ?: return
    val catalog = state.catalog ?: return
    val form = LocalFormColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val programs = remember(university) { catalog.programsFor(university) }
    val grouped = remember(programs, query) {
        catalog.searchPrograms(programs, query)
            .groupBy { it.info.faculty }
            .toSortedMap(Catalog.turkishCollator)
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(title = "Bölümünü seç", subtitle = university.name, onBack = { state.back() })
        SearchField(query, { query = it }, "${programs.size} bölüm içinde ara (ör. YBS, PDR)")
        if (grouped.isEmpty()) {
            EmptyResult("“$query” bu üniversitede yok. Bölümün kısaltmasını ya da adının bir kısmını dene.")
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            grouped.forEach { (faculty, list) ->
                stickyHeader(key = "h-$faculty") {
                    Text(
                        faculty,
                        style = MaterialTheme.typography.labelLarge,
                        color = form.ink,
                        modifier = Modifier.fillMaxWidth().background(form.paper)
                            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
                    )
                }
                items(list, key = { "$faculty/${it.department.id}" }) { p ->
                    ProgramRow(p) { state.selectProgram(p) }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun ProgramRow(p: Program, onClick: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                p.department.name, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                programSummary(p), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val score = p.topVariant?.minScore
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                score?.let(::formatScore) ?: "–",
                style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface,
            )
            Text("taban puan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** "4 yıl, 120 kontenjan, SAY" */
fun programSummary(p: Program): String = buildList {
    add("${p.info.years} yıl")
    add("${formatInt(p.totalQuota)} kontenjan")
    p.info.scoreType?.let { add(it) }
}.joinToString(", ")
