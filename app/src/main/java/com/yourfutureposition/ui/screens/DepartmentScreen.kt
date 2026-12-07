package com.yourfutureposition.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.matchesQuery
import com.yourfutureposition.ui.AppViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DepartmentScreen(vm: AppViewModel) {
    val university = vm.university ?: return
    var query by rememberSaveable { mutableStateOf("") }
    val programs = remember(university) { vm.catalog.programsFor(university) }
    val grouped = remember(programs, query) {
        programs.filter { "${it.name} ${it.faculty}".matchesQuery(query) }
            .groupBy { it.faculty }
            .toSortedMap(Catalog.turkishCollator)
    }
    Scaffold(topBar = { AppBar("Bölümünü seç", university.name, onBack = { vm.back() }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).imePadding()) {
            SearchField(query, { query = it }, "${programs.size} bölüm içinde ara")
            if (grouped.isEmpty()) {
                Text("Sonuç bulunamadı.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(Modifier.fillMaxSize()) {
                grouped.forEach { (faculty, deps) ->
                    stickyHeader(key = "h-$faculty") {
                        Text(
                            faculty,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(deps, key = { it.id }) { d ->
                        ListItem(
                            headlineContent = { Text(d.name) },
                            supportingContent = { Text("${d.years} yıl") },
                            modifier = Modifier.clickable { vm.selectDepartment(d) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
