package com.yourfutureposition.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yourfutureposition.ads.LocalAds
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.Program
import com.yourfutureposition.data.shortName
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.RowDivider
import com.yourfutureposition.ui.components.groupedItem
import com.yourfutureposition.ui.components.rowClickable
import com.yourfutureposition.ui.theme.LocalAppColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DepartmentScreen(state: AppState) {
    val university = state.university ?: return
    val catalog = state.catalog ?: return
    val c = LocalAppColors.current
    var query by rememberSaveable { mutableStateOf("") }
    val ads = LocalAds.current
    LaunchedEffect(Unit) { ads.prepare() }
    val programs = remember(university) { catalog.programsFor(university) }
    val grouped = remember(programs, query) {
        catalog.searchPrograms(programs, query)
            .groupBy { it.info.faculty }
            .toSortedMap(Catalog.turkishCollator)
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(title = "Bölüm", subtitle = university.name, onBack = { state.back() }, backLabel = university.shortName)
        SearchField(query, { query = it }, "${programs.size} bölümde ara: YBS, PDR…")
        if (grouped.isEmpty()) {
            EmptyResult("“$query” bu üniversitede yok. Bölümün kısaltmasını ya da adının bir kısmını dene.")
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            grouped.forEach { (faculty, list) ->
                stickyHeader(key = "h-$faculty") {
                    Text(
                        faculty,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        modifier = Modifier.fillMaxWidth().background(c.bg)
                            .padding(start = 16.dp, top = 18.dp, bottom = 7.dp),
                    )
                }
                itemsIndexed(list, key = { _, p -> "$faculty/${p.department.id}" }) { i, p ->
                    Column(Modifier.animateItem().groupedItem(i, list.size)) {
                        ProgramRow(p) { ads.beforeResult { state.selectProgram(p) } }
                        if (i < list.lastIndex) RowDivider()
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun ProgramRow(p: Program, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).rowClickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(p.department.name, style = MaterialTheme.typography.bodyLarge, color = c.text,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(programSummary(p), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        }
        val score = p.topVariant?.minScore
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
            Text(score?.let(::formatScore) ?: "–", style = MaterialTheme.typography.bodyMedium, color = c.text)
            Text("taban puan", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(22.dp))
    }
}

/** "4 yıl, 120 kontenjan, SAY" */
fun programSummary(p: Program): String = buildList {
    add("${p.info.years} yıl")
    add("${formatInt(p.totalQuota)} kontenjan")
    p.info.scoreType?.let { add(it) }
}.joinToString(", ")
