package com.yourfutureposition.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.University
import com.yourfutureposition.data.UniversityType
import com.yourfutureposition.data.shortName
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.glass
import com.yourfutureposition.ui.components.pressable
import com.yourfutureposition.ui.components.staggerIn
import com.yourfutureposition.ui.theme.Display
import com.yourfutureposition.ui.theme.LocalAppColors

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
        SearchField(query, { query = it }, "Ad, kısaltma (İTÜ, ODTÜ) ya da şehir", Modifier.staggerIn(2))
        PillGroup(
            options = listOf(null to "Tümü", UniversityType.DEVLET to "Devlet", UniversityType.VAKIF to "Vakıf"),
            selected = typeFilter,
            onSelect = { typeFilter = it },
            modifier = Modifier.padding(horizontal = 20.dp).staggerIn(3),
        )
        when {
            catalog == null -> Loading()
            list.isEmpty() -> EmptyResult("“$query” için üniversite bulunamadı. Kısaltmayı ya da şehri dene.")
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(list, key = { _, u -> u.id }) { i, u ->
                    UniversityRow(
                        u, catalog,
                        Modifier.animateItem().then(if (i < 8) Modifier.staggerIn(i, 220) else Modifier),
                    ) { state.selectUniversity(u) }
                }
                item { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }
}

@Composable
private fun UniversityRow(u: University, catalog: Catalog, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val count = remember(u) { catalog.programsFor(u).size }
    Row(
        modifier.fillMaxWidth().pressable(onClick = onClick).glass(RoundedCornerShape(24.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Monogram(u.shortName, u.id)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(u.name, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "${u.city}, ${if (u.type == UniversityType.DEVLET) "devlet" else "vakıf"}",
                style = MaterialTheme.typography.bodySmall, color = c.textMuted,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 6.dp)) {
            Text("$count", style = MaterialTheme.typography.titleLarge, color = c.text)
            Text("bölüm", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        }
    }
}

/** Kısaltma rozeti: her üniversiteye sabit bir degrade; uzun kısaltmalarda yazı küçülür. */
@Composable
fun Monogram(text: String, seed: String, modifier: Modifier = Modifier) {
    val c = LocalAppColors.current
    val pairs = listOf(
        c.auroraViolet to c.auroraPink,
        c.auroraPink to c.auroraOrange,
        c.auroraCyan to c.auroraViolet,
        Color(0xFF4F46E5) to c.auroraCyan,
        c.auroraOrange to Color(0xFFE11D48),
    )
    val (a, b) = pairs[Math.floorMod(seed.hashCode(), pairs.size)]
    val size = when {
        text.length <= 3 -> 17.sp
        text.length <= 4 -> 14.sp
        text.length <= 6 -> 11.sp
        else -> 9.sp
    }
    Box(
        modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(a, b))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, fontFamily = Display, fontSize = size, lineHeight = size, fontWeight = FontWeight.ExtraBold,
            color = Color.White, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
