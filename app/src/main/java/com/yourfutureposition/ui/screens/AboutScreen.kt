package com.yourfutureposition.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yourfutureposition.BuildConfig
import com.yourfutureposition.ui.AppState
import com.yourfutureposition.ui.components.GroupedSection
import com.yourfutureposition.ui.components.RowDivider
import com.yourfutureposition.ui.theme.LocalAppColors

/** Hakkında: ne olduğu, resmî olmadığı, veri kaynağı ve gizlilik. */
@Composable
fun AboutScreen(state: AppState) {
    val c = LocalAppColors.current
    val version = BuildConfig.VERSION_NAME
    val year = state.catalog?.meta?.referenceYear

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title = "Hakkında", onBack = { state.back() })
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Paragraphs(
                null,
                "Gelecek Pozisyonum, seçtiğin bölümü bitirenlerin birkaç yıl sonra ne iş yapıyor " +
                    "olabileceğini ve ne kadar kazanabileceğini tahmin eder.",
            )
            Paragraphs(
                "Resmî bir uygulama değildir",
                "YÖK, YÖK Atlas, ÖSYM ya da herhangi bir üniversiteyle bağlantısı yoktur.",
                "Gösterilen oranlar ve maaşlar tahmindir, kesin sonuç değildir. Tercihini yalnızca " +
                    "bu uygulamaya bakarak yapma; YÖK Atlas'ı ve üniversitenin kendi sayfasını da incele.",
            )
            Paragraphs(
                "Veriler nereden geliyor?",
                "Üniversite, bölüm, kontenjan ve taban puanlar YÖK Atlas'ın herkese açık verilerinden " +
                    "alındı" + (year?.let { " ($it)." } ?: "."),
                "İş durumu ve maaş tahminleri, genel mezun istatistiklerine dayanan basit bir modelden " +
                    "hesaplanır. Veriler uygulamanın içinde gelir, internet gerekmez.",
            )
            Paragraphs(
                "Gizlilik",
                "Uygulama hiçbir kişisel bilgi toplamaz, kaydetmez ya da kimseyle paylaşmaz.",
                "Girdiğin yaş ve seçimler yalnızca uygulama açıkken telefonunda kullanılır. " +
                    "Hesap, reklam, analiz aracı ve internet izni yoktur.",
            )
            GroupedSection {
                InfoRow("Sürüm", version)
                RowDivider()
                InfoRow("Yazı tipi", "Figtree, SIL Open Font License 1.1")
            }
            Spacer(Modifier.navigationBarsPadding().padding(bottom = 8.dp))
        }
    }
}

@Composable
private fun Paragraphs(title: String?, vararg texts: String) {
    val c = LocalAppColors.current
    Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
        texts.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, color = c.textSecondary) }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val c = LocalAppColors.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = c.text)
    }
}
