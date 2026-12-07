package com.yourfutureposition.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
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
import com.yourfutureposition.data.University
import com.yourfutureposition.data.UniversityType
import com.yourfutureposition.data.shortName
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.Monogram
import com.yourfutureposition.ui.components.RowDivider
import com.yourfutureposition.ui.components.SegmentedControl
import com.yourfutureposition.ui.components.groupedItem
import com.yourfutureposition.ui.components.rowClickable
import com.yourfutureposition.ui.theme.LocalAppColors

private val FILTERS = listOf(null, UniversityType.DEVLET, UniversityType.VAKIF)

@Composable
fun UniversityScreen(state: AppState) {
    val catalog = state.catalog
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf<UniversityType?>(null) }
    val list = remember(catalog, query, typeFilter) { catalog?.searchUniversities(query, typeFilter).orEmpty() }
    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(title = "Üniversite", onBack = { state.back() }, backLabel = "Bilgilerin")
        SearchField(query, { query = it }, "Ara: İTÜ, ODTÜ, şehir…")
        SegmentedControl(
            labels = listOf("Tümü", "Devlet", "Vakıf"),
            selected = FILTERS.indexOf(typeFilter),
            onSelect = { typeFilter = FILTERS[it] },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        when {
            catalog == null -> Loading()
            list.isEmpty() -> EmptyResult("“$query” için üniversite bulunamadı. Kısaltmayı ya da şehri dene.")
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            ) {
                item {
                    Text(
                        "${list.size} üniversite",
                        style = MaterialTheme.typography.bodySmall, color = LocalAppColors.current.textSecondary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 7.dp),
                    )
                }
                itemsIndexed(list, key = { _, u -> u.id }) { i, u ->
                    Column(Modifier.animateItem().groupedItem(i, list.size)) {
                        UniversityRow(u, catalog) { state.selectUniversity(u) }
                        if (i < list.lastIndex) RowDivider(startInset = 72.dp)
                    }
                }
                item { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }
}

@Composable
private fun UniversityRow(u: University, catalog: Catalog, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val count = remember(u) { catalog.programsFor(u).size }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).rowClickable(onClick = onClick)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Monogram(u.shortName)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(u.name, style = MaterialTheme.typography.bodyLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "${u.city}, ${if (u.type == UniversityType.DEVLET) "devlet" else "vakıf"}",
                style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
            )
        }
        Text("$count bölüm", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(start = 8.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(22.dp))
    }
}
