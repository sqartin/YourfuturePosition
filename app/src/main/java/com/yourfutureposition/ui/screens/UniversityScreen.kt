package com.yourfutureposition.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.University
import com.yourfutureposition.data.UniversityType
import com.yourfutureposition.data.shortName
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.theme.Display
import com.yourfutureposition.ui.theme.LocalFormColors

@Composable
fun UniversityScreen(state: AppState) {
    val catalog = state.catalog
    var query by rememberSaveable { mutableStateOf("") }
    var typeFilter by rememberSaveable { mutableStateOf<UniversityType?>(null) }
    val list = remember(catalog, query, typeFilter) { catalog?.searchUniversities(query, typeFilter).orEmpty() }
    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = "Üniversiteni seç",
            subtitle = catalog?.let { "${it.universities.size} üniversite, YÖK Atlas ${it.meta.referenceYear} verisi" },
            onBack = { state.back() },
        )
        SearchField(query, { query = it }, "Ad, kısaltma (İTÜ, ODTÜ) ya da şehir")
        PillGroup(
            options = listOf(null to "Tümü", UniversityType.DEVLET to "Devlet", UniversityType.VAKIF to "Vakıf"),
            selected = typeFilter,
            onSelect = { typeFilter = it },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        when {
            catalog == null -> Loading()
            list.isEmpty() -> EmptyResult("“$query” için üniversite bulunamadı. Kısaltmayı ya da şehri dene.")
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            ) {
                items(list, key = { it.id }) { u ->
                    UniversityRow(u, catalog) { state.selectUniversity(u) }
                }
                item { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }
}

@Composable
private fun UniversityRow(u: University, catalog: Catalog, onClick: () -> Unit) {
    val count = remember(u) { catalog.programsFor(u).size }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Monogram(u.shortName)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                u.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${u.city}, ${if (u.type == UniversityType.DEVLET) "devlet" else "vakıf"}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("$count", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text("bölüm", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Kısaltma rozeti; uzun kısaltmalarda yazı küçülür. */
@Composable
fun Monogram(text: String, modifier: Modifier = Modifier) {
    val form = LocalFormColors.current
    val size = when {
        text.length <= 3 -> 17.sp
        text.length <= 4 -> 14.sp
        text.length <= 6 -> 11.sp
        else -> 9.sp
    }
    Box(
        modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(form.inkTint),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, fontFamily = Display, fontSize = size, lineHeight = size,
            fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
            color = form.ink, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
fun EmptyResult(message: String) {
    Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
    )
}
