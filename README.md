# Gelecek Pozisyonum (YourFuturePosition)

Android uygulaması: Kullanıcı yaşını ve durumunu (sınava hazırlanıyor / üniversitede / mezun) girer,
Türkiye'deki **202 üniversiteden** (128 devlet, 74 vakıf) birini ve o üniversitedeki **bölümü**
(118 lisans programı) seçer. Uygulama, o bölümün mezunlarının nerede çalıştığına ve ne kazandığına
dayanarak, seçilen yıl sayısı sonrası (1–10 yıl) için şunu gösterir:

- **Olasılık dağılımı**: ör. 5 yıl sonra %20 işsiz, %30 kurumsal şirkette, %35 devlette…
  (Kamu, Kurumsal, KOBİ, Serbest/kendi işi, Yurt dışı, Akademi, Öğrenci, İşsiz)
- **Her durum için maaş aralığı**: aylık net, alt–üst aralık ve medyan (yurt dışı için € ve ₺ karşılığı)
- **Beklenen ortalama gelir** (çalışıyorsan)
- **Yıllara göre grafik**: 1–10 yıl sonrası; bir yıla dokununca o yılın sonucu açılır
- **Mezunların çalıştığı yerler**: bölüme özgü tipik işverenler / pozisyonlar
- **Akıllı arama**: üniversite adı, şehir veya kısaltma (İTÜ, ODTÜ/METU, BOUN, YTÜ, DEÜ, İYTE,
  TOBB ETÜ, MSGSÜ…); Türkçe karakter ve aksan fark etmez (`odtu`, `odtú`, `ODTÜ` aynı). Kısaltma,
  veri setindeki `abbreviation` alanından ya da adın baş harflerinden üretilir; `aliases` ek anahtarlar
  ekler. Bölümlerde de kısaltma çalışır (YBS, PDR, BÖTE, CENG…).

## ⚠️ Veri hakkında — önemli

Türkiye'de mezunların **kişi bazında** nerede çalıştığı ve maaşı (KVKK nedeniyle) açık veri değildir.
Bu yüzden uygulama **program bazında toplu (aggregate) göstergeler** üzerine kuruludur.

İlk sürümdeki veri seti **TAHMİNİDİR**: alan bazlı kamuya açık istatistiklerden (TÜİK yükseköğretim
mezunları işgücü göstergeleri, YÖK Atlas mezun göstergeleri, kamu maaş katsayıları) türetilmiş bir
modeldir ve uygulama içinde de böyle etiketlenir. Model:

1. **Alan profili** (`departments.json` → `groups` + bölüm bazlı düzeltmeler): mezuniyetteki ve uzun
   vadeli işsizlik, sektör dağılımı, sektöre göre giriş maaşı, reel maaş artışı.
2. **Üniversite düzeyi** (`tier` 1–4) ve **büyük şehir** etkisi: işsizlik, kurumsal/yurt dışı payı, maaş.
3. **Zaman**: Mezuniyet anındaki dağılımdan (yüksek işsizlik, KPSS beklemesi nedeniyle düşük kamu
   payı) uzun vadeli dağılıma üstel yaklaşım: `D(t) = S + (D0 − S)·e^(−t/2.5)`.
4. **Maaş**: deneyim yılıyla reel büyüme; değerler referans yılın (2026) TL'si cinsinden.

### Gerçek veriyle değiştirme

Veri `app/src/main/assets/` altındaki iki JSON dosyasındadır; kod değişmeden değiştirilebilir:

- `universities.json` — `id, name, city, type (DEVLET|VAKIF), kind, tier`, isteğe bağlı
  `abbreviation` / `aliases` (arama kısaltmaları) ve isteğe bağlı
  `programs` (gerçek bölüm id listesi; verilirse kural tabanlı bölüm listesi yerine bu kullanılır).
- `departments.json` — `groups` (alan profilleri) ve `departments` (bölüm + isteğe bağlı profil
  düzeltmeleri). Program bazında gerçek veri (YÖK Atlas / Cumhurbaşkanlığı İK Ofisi mezun istihdam
  göstergeleri, SGK) elde edildiğinde her bölüm için `profile` alanları doldurulabilir.

Önerilen sonraki adım: YÖK Atlas program listesini ve mezun istihdam göstergelerini program bazında
çekip bu iki dosyayı üreten bir veri hattı (sunucu tarafında) kurmak; uygulama da veriyi bir API'den
güncelleyebilir.

## Proje yapısı

```
app/src/main/java/com/yourfutureposition/
  data/Models.kt            Veri modelleri (University, Department, Profile…)
  data/Catalog.kt           JSON yükleme, üniversite→bölüm eşleştirme, Türkçe arama
  domain/ProjectionEngine.kt Tahmin motoru (olasılıklar + maaş)
  ui/                       Jetpack Compose ekranları (profil, üniversite, bölüm, sonuç)
app/src/main/assets/        universities.json, departments.json
app/src/test/               Birim testleri (katalog + tahmin motoru)
```

## Derleme

Gereksinimler: JDK 17+, Android SDK (platform 35).

```bash
./gradlew :app:assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest      # birim testleri
```

Teknoloji: Kotlin 2.0, Jetpack Compose (Material 3), kotlinx.serialization, minSdk 24.
