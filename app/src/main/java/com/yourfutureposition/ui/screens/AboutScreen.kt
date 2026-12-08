package com.yourfutureposition.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.yourfutureposition.ads.LocalAds
import com.yourfutureposition.ui.components.rowClickable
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
    val ads = LocalAds.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    fun open(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            Toast.makeText(context, "Bağlantıyı açacak bir tarayıcı bulunamadı.", Toast.LENGTH_SHORT).show()
        }
    }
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
                    "hesaplanır. Bu veriler uygulamanın içinde gelir; internet yalnızca reklamlar için kullanılır.",
            )
            Paragraphs(
                "Gizlilik ve reklamlar",
                "Uygulama senden hesap, ad ya da iletişim bilgisi istemez. Girdiğin yaş ve seçimler " +
                    "telefonunda kalır, hiçbir sunucuya gönderilmez.",
                "Uygulamada Google AdMob reklamları gösterilir. Google, reklamları göstermek, ölçmek ve " +
                    "dolandırıcılığı önlemek için reklam kimliği, IP adresi (buna bağlı yaklaşık konum) ve " +
                    "reklamlarla etkileşim gibi bilgileri toplayabilir.",
                "18 yaşından küçük olduğunu girdiysen kişiselleştirilmiş reklam istenmez. Tüm reklamlar " +
                    "gençlere uygun içerikle sınırlıdır. Reklam kimliğini telefonunun ayarlarındaki " +
                    "Reklamlar bölümünden sıfırlayabilir ya da silebilirsin.",
            )
            GroupedSection {
                if (ads.privacyOptionsRequired) {
                    LinkRow("Reklam gizlilik ayarları", onClick = ads::showPrivacyOptions)
                    RowDivider()
                }
                LinkRow("Google reklam verilerini nasıl kullanır?") { open(GOOGLE_PARTNER_SITES) }
            }
            GroupedSection {
                InfoRow("Sürüm", version)
                RowDivider()
                InfoRow("Yazı tipi", "Figtree, SIL Open Font License 1.1")
            }
            Spacer(Modifier.navigationBarsPadding().padding(bottom = 8.dp))
        }
    }
}

private const val GOOGLE_PARTNER_SITES = "https://policies.google.com/technologies/partner-sites?hl=tr"

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).rowClickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = c.brand, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = c.textTertiary,
            modifier = Modifier.size(22.dp))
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
