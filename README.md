# Gelecek Pozisyonum (YourFuturePosition)

Android uygulaması: Kullanıcı yaşını ve durumunu (sınava hazırlanıyor / üniversitede / mezun) girer,
Türkiye'deki **202 üniversiteden** (128 devlet, 74 vakıf) birini ve o üniversitede **gerçekten açık
olan bölümü** seçer (YÖK Atlas 2026: 351 lisans bölümü, 7.259 program). Uygulama şunları gösterir:

- **YÖK Atlas bilgileri (gerçek veri)**: fakülte, öğrenim süresi, puan türü; her tercih kodu (dil,
  burs/indirim, kampüs) için taban puan, başarı sırası, kontenjan ve yıllık ücret. Satıra dokununca
  programın YÖK Atlas sayfası açılır.
- **Olasılık dağılımı (tahmini)**: ör. 5 yıl sonra %20 işsiz, %30 kurumsal şirkette, %35 devlette…
  (Kamu, Kurumsal, KOBİ, Serbest/kendi işi, Yurt dışı, Akademi, Öğrenci, İşsiz)
- **Her durum için maaş aralığı (tahmini)**: aylık net, alt–üst aralık ve medyan (yurt dışı için € ve ₺)
- **Beklenen ortalama gelir** ve **yıllara göre grafik** (1–10 yıl; bir yıla dokununca o yıl açılır)
- **Mezunların çalıştığı yerler**: bölüme özgü tipik işverenler / pozisyonlar
- **Akıllı arama**: üniversite adı, şehir veya kısaltma (İTÜ, ODTÜ/METU, BOUN, YTÜ, DEÜ, İYTE,
  TOBB ETÜ, MSGSÜ…); Türkçe karakter ve aksan fark etmez (`odtu`, `odtú`, `ODTÜ` aynı). Bölümlerde de
  kısaltma çalışır (YBS, PDR, BÖTE, CENG…).

## ⚠️ Veri hakkında — önemli

| Bilgi | Kaynak |
|---|---|
| Üniversite listesi, hangi üniversitede hangi bölüm var, fakülte, süre, kontenjan, taban puan, başarı sırası, ücret | **YÖK Atlas** (gerçek, `tools/yokatlas_fetch.py` ile çekilir) |
| Programın seçicilik düzeyi (1–4) | YÖK Atlas başarı sıralarından **hesaplanır** |
| Mezunların çalışma durumu ve maaşları | **TAHMİNİ model** |

YÖK Atlas'ın güncel sürümü program bazında **mezun istihdam/maaş verisi yayımlamıyor**; Türkiye'de
mezunların kişi bazında nerede çalıştığı ve maaşı da (KVKK nedeniyle) açık veri değil. Bu yüzden mezun
sonuçları, alan bazlı kamuya açık göstergelerden türetilmiş bir modelle hesaplanır ve uygulamada da
"tahmini" diye etiketlenir:

1. **Alan profili** (`tools/field_profiles.py` → `departments.json`): mezuniyetteki ve uzun vadeli
   işsizlik, sektör dağılımı, sektöre göre giriş maaşı, reel maaş artışı. YÖK'teki 351 bölümün 111'i
   doğrudan tanımlı, geri kalanı anahtar kelime kurallarıyla en yakın alana bağlanır.
2. **Programın seçicilik düzeyi** (tier 1–4): programın başarı sırasının (en iyi kontenjan ile kontenjan
   ağırlıklı medyanın geometrik ortalaması), aynı bölümü açan tüm programlar içindeki yüzdelik dilimi.
   KKTC/yurt dışı kampüsleri ve uyruk kontenjanları hesaba katılmaz. Büyük şehir etkisi de eklenir.
3. **Zaman**: Mezuniyet anındaki dağılımdan (yüksek işsizlik, KPSS beklemesi nedeniyle düşük kamu
   payı) uzun vadeli dağılıma üstel yaklaşım: `D(t) = S + (D0 − S)·e^(−t/2.5)`.
4. **Maaş**: deneyim yılıyla reel büyüme; değerler referans yılın (2026) TL'si cinsinden.

### Veri setini güncelleme

```bash
python3 tools/yokatlas_fetch.py build/yokatlas_lisans.json            # YÖK Atlas'tan tüm lisans programları (~1 dk)
python3 tools/build_dataset.py build/yokatlas_lisans.json app/src/main/assets
```

Üretilen dosyalar (`app/src/main/assets/`):

- `universities.json` — `id, yokId, name, abbreviation?, aliases?, city, type (DEVLET|VAKIF), tier`
  (kısaltmalar `tools/university_aliases.json` dosyasından gelir)
- `departments.json` — `meta`, `groups` (alan profilleri) ve `departments` (YÖK program grupları +
  profil düzeltmeleri). Program bazında resmi mezun verisi bulunursa bölümün `profile` alanı doldurulabilir.
- `programs.json` — üniversite × bölüm; her biri için tercih kodu varyantları (dil, burs, kampüs,
  kontenjan, taban puan, başarı sırası, ücret)

## Arayüz

Sade, telefonun kendi uygulamaları gibi: gruplanmış listeler, tek düz marka rengi (koyu yeşil),
renk geçişi ya da parlama yok. Açık/koyu mod telefona göre.

- **Giriş 3 adım**: yaş kaydırmalı çarkla seçilir (her sayıda hafif titreşim), durum listeden
  seçilir (üniversitedeysen sınıf seçimi altta açılır), kaç yıl sonrası kaydırıcıyla seçilir.
- **Hareket**: sayfalar itilerek açılır/kapanır, seçim çubukları kayar, sayılar sayarak değişir,
  çubuklar yıl değişince yeni değerlerine akar. Telefonda "animasyonları kaldır" açıksa atlanır.

Yazı tipi: Figtree (SIL Open Font License, `licenses/`).

Ekran görüntüleri `app/src/test/snapshots/images/` klasöründedir (Paparazzi ile üretilir):

```bash
gradle :app:recordPaparazziDebug --tests '*Snapshot*'
```

## Proje yapısı

```
app/src/main/java/com/yourfutureposition/
  data/Models.kt            Veri modelleri (University, Department, Profile…)
  data/Catalog.kt           JSON yükleme, üniversite→program listesi, Türkçe/kısaltma arama
  ads/                      AdMob geçiş reklamı ve Google izin penceresi (UMP)
  domain/ProjectionEngine.kt Tahmin motoru (olasılıklar + maaş)
  ui/                       Jetpack Compose ekranları (profil, üniversite, bölüm, sonuç, hakkında)
  ui/components/Ui.kt       Düğmeler, gruplanmış liste, segment kontrolü, sayfa geçişi
  ui/components/Pickers.kt  Yaş çarkı ve adımlı kaydırıcı
app/src/main/assets/        universities.json, departments.json, programs.json (üretilmiş)
tools/                      YÖK Atlas veri çekme + veri seti üretme betikleri, alan profilleri,
                            store_assets.py (Play Store görselleri)
store/                      Play Store simgesi, öne çıkan görsel, ekran görüntüleri
docs/                       Gizlilik politikası
app/src/test/               Birim testleri (katalog + tahmin motoru) ve ekran görüntüsü testleri
```

## Derleme

Gereksinimler: JDK 17+, Android SDK (platform 36).

```bash
./gradlew :app:assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest      # birim testleri
./gradlew :app:bundleRelease          # Play Store paketi (AAB), gerçek reklamlı, keystore.properties gerekir
./gradlew :app:bundleRelease :app:assembleRelease -PtestAds=true   # test reklamlı AAB ve APK
```

Play Store'a yükleme ve AdMob kurulumu: [PLAY_STORE.md](PLAY_STORE.md).

Teknoloji: Kotlin 2.1, Jetpack Compose (Material 3), kotlinx.serialization. minSdk 26, targetSdk 36.
