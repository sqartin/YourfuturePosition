package com.yourfutureposition.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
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
import com.yourfutureposition.data.UniversityType
import com.yourfutureposition.data.shortName
import com.yourfutureposition.ui.AppViewModel

@Composable
fun UniversityScreen(vm: AppViewModel) {
    val catalog = vm.catalog
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf<UniversityType?>(null) }
    val list = remember(catalog, query, typeFilter) { catalog?.searchUniversities(query, typeFilter).orEmpty() }
    val subtitle = catalog?.let { "${it.universities.size} üniversite · YÖK Atlas ${it.meta.referenceYear}" }
    Scaffold(topBar = { AppBar("Üniversiteni seç", subtitle, onBack = { vm.back() }) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).imePadding()) {
            SearchField(query, { query = it }, "Üniversite, kısaltma (İTÜ) veya şehir")
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(typeFilter == null, { typeFilter = null }, { Text("Tümü") })
                FilterChip(typeFilter == UniversityType.DEVLET, { typeFilter = UniversityType.DEVLET }, { Text("Devlet") })
                FilterChip(typeFilter == UniversityType.VAKIF, { typeFilter = UniversityType.VAKIF }, { Text("Vakıf") })
            }
            if (catalog == null) {
                Loading()
                return@Column
            }
            if (list.isEmpty()) {
                Text(
                    "Sonuç bulunamadı.",
                    Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { u ->
                    val count = catalog.programsFor(u).size
                    ListItem(
                        headlineContent = { Text(u.name) },
                        supportingContent = {
                            Text(
                                "${u.shortName} · ${u.city} · ${if (u.type == UniversityType.DEVLET) "Devlet" else "Vakıf"}" +
                                    " · $count bölüm",
                            )
                        },
                        modifier = Modifier.clickable { vm.selectUniversity(u) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
