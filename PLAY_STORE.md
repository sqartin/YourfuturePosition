# Play Store'a yükleme rehberi

Uygulama Play Store kurallarına göre hazırlandı. Bu sayfa, Play Console'da neyi nereye yazacağını adım adım anlatır.

## Hazır olanlar

| Ne | Nerede |
|---|---|
| İmzalı uygulama paketi (AAB), gerçek reklamlı | `gradle :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab` (önce AdMob kimlikleri gerekir, bkz. 2. adım) |
| Test reklamlı AAB ve APK | `gradle :app:bundleRelease :app:assembleRelease -PtestAds=true` (aşağıda "Üç sürüm") |
| Simge 512×512 | `store/icon-512.png` |
| Öne çıkan görsel 1024×500 | `store/feature-graphic.png` |
| Telefon ekran görüntüleri 1080×1920 (8 adet) | Yazılı: `store/screenshots-yazili/`, yazısız: `store/screenshots/` |
| Gizlilik politikası (Türkçe ve İngilizce) | `docs/privacy-policy.md`, `docs/privacy-policy.html` |

Uygulamada yapılan Play ve güvenlik ayarları:

- Hedef Android sürümü API 36 (Android 16); Play'in şu anki zorunluluğu bu.
- En düşük Android sürümü 8.0 (API 26).
- Reklamlar: Google AdMob geçiş reklamı. Yalnızca bölüm seçip sonuca geçerken çıkar; ilk iki sonuç reklamsız, sonra en çok 3 sonuçta bir ve en az 90 saniye arayla. Ayarlar `app/src/main/java/com/yourfutureposition/ads/AdMobController.kt` içinde.
- Avrupa'daki kullanıcılar için Google'ın izin penceresi (UMP) var; Hakkında ekranında "Reklam gizlilik ayarları".
- 18 yaşından küçük kullanıcılara kişiselleştirilmiş reklam istenmez; tüm reklamlar gençlere uygun içerikle (T) sınırlı.
- İzinler yalnızca reklam SDK'sının eklediği izinler: internet, ağ durumu, reklam kimliği.
- Uygulamanın kendisi veri toplamıyor; girdiğin bilgiler telefonda kalıyor.
- Telefon yedeğine veri alınmıyor, şifresiz (http) bağlantı kapalı.
- Kod küçültülüyor ve karıştırılıyor (R8).
- Yerel kütüphaneler 16 KB sayfa boyutuna uygun.
- Bağlantılar yalnızca YÖK Atlas adreslerine gidiyor; tarayıcı yoksa uygulama çökmüyor.
- "Hakkında" ekranında ve sonuç ekranının altında "resmî uygulama değildir, tahmindir" uyarısı var.

## 1. İmza anahtarı (çok önemli)

`release-keys/` klasöründe iki dosya var:

- `upload-keystore.jks`: yükleme anahtarı
- `keystore.properties`: anahtarın şifresi

Bu iki dosyayı **güvenli bir yere yedekle** (ör. şifreli bir bulut klasörü). GitHub'a **koyma**; `.gitignore` bunu zaten engelliyor.

Yeni bir AAB derlemek için `keystore.properties` dosyasını projenin ana klasörüne koy; dosyadaki `storeFile` satırı anahtarın yerini gösterir.

Play Console ilk yüklemede **Play Uygulama İmzalama**'yı (Play App Signing) açar. Asıl anahtarı Google saklar. Yükleme anahtarını kaybedersen Play Console'dan yenisini isteyebilirsin.

## 2. AdMob hesabı ve reklam kimlikleri

Test sürümü (debug) her zaman Google'ın **deneme reklamlarını** gösterir. Kendi gerçek reklamına asla tıklama: AdMob hesabın kapatılabilir.

1. https://admob.google.com adresinden AdMob hesabı aç (Play Console'daki Google hesabınla). Ödeme ve vergi bilgilerini doldur.
2. **Uygulamalar → Uygulama ekle → Android**. "Uygulama desteklenen bir mağazada yayınlandı mı?" sorusuna şimdilik **Hayır** de. Ad: Gelecek Pozisyonum.
3. Uygulamanın **Uygulama kimliğini** kopyala: `ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY`
4. **Reklam birimleri → Reklam birimi ekle → Geçiş**. Ad: "Sonuç öncesi". **Reklam birimi kimliğini** kopyala: `ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ`
5. İki kimliği projedeki `gradle.properties` dosyasına yaz (ya da bana gönder, ben yazayım):
   ```
   admob.appId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
   admob.interstitialId=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
   ```
   Bu kimlikler şifre değildir; GitHub'a girmesinde sakınca yok. Kimlikler yazılmadan yayın sürümü derlenmez.
   ✅ Yapıldı (8 Aralık 2026): kimlikler `gradle.properties` dosyasında, reklamlı 1.1.0 AAB hazır.
6. **Gizlilik ve mesajlaşma → Avrupa düzenlemeleri** bölümünde bir izin mesajı oluştur ve yayınla. Uygulamadaki izin penceresi bu mesajı gösterir.
7. Uygulama Play'de yayınlandıktan sonra AdMob'da uygulamayı **Play mağazasına bağla** (Uygulama ayarları → Uygulama mağazası ayrıntıları).
8. **app-ads.txt:** AdMob yeni uygulamaların tam reklam alması için bu dosyayla doğrulama isteyebilir. Play mağaza sayfasına bir **geliştirici web sitesi** yaz ve sitenin ana dizinine AdMob'un verdiği satırı içeren `app-ads.txt` dosyasını koy (ör. `siten.com/app-ads.txt`).
   ✅ Hazır: geliştirici web sitesi olarak **https://sqartin.github.io** yaz. Oradaki `app-ads.txt` bu AdMob hesabının satırını zaten içeriyor.

## 3. Play Console hesabı

1. https://play.google.com/console adresinden geliştirici hesabı aç (tek seferlik 25 dolar).
2. Kimlik doğrulamasını tamamla.
3. **Kişisel hesap** açtıysan, uygulamayı herkese açmadan önce **kapalı test** yapman gerekir. En az 12 kişi uygulamayı 14 gün boyunca denemeli. Bu Google'ın kuralı.

## 4. Uygulama oluştur

- Uygulama adı: **Gelecek Pozisyonum**
- Paket adı: **com.rapstargaming.gelecekpozisyonum** (`app/build.gradle.kts` içindeki `applicationId`; yayından sonra değiştirilemez)
- Varsayılan dil: Türkçe
- Uygulama mı, oyun mu: Uygulama
- Ücretsiz mi, ücretli mi: Ücretsiz

## 5. Mağaza sayfası

**Kısa açıklama** (en fazla 80 karakter, bu 72):

> Mezun olunca nerede çalışırsın? 202 üniversite, 7.259 bölüm için tahmin.

**Tam açıklama** (en fazla 4000 karakter, bu 1849):

> Mezun olunca nerede çalışırsın, ne kazanırsın? Gelecek Pozisyonum, Türkiye'deki üniversite bölümlerinden mezun olanların birkaç yıl sonra nerede çalışıyor olabileceğini tahmin eder.
>
> İçinde 202 üniversite ve 7.259 bölüm var. Tercih yapacaksan, üniversitede okuyorsan ya da yeni mezunsan, bölümünün seni nereye götürebileceğini birkaç dokunuşla gör.
>
> Nasıl çalışır?
> • Yaşını gir ve şu an ne yaptığını seç: sınava hazırlanıyorum, üniversitede okuyorum ya da mezun oldum.
> • Kaç yıl sonrasına bakmak istediğini seç: 1 ile 10 yıl arası.
> • Üniversiteni ara. Kısaltmayla da bulursun: İTÜ, ODTÜ, YTÜ, KTÜ…
> • Devlet ve vakıf üniversitelerini ayrı listeleyebilirsin.
> • Bölümünü seç. Bölümleri de kısaltmayla arayabilirsin: YBS, PDR… Her bölümün kontenjanını ve taban puanını görürsün.
>
> Sonuç ekranında neler var?
> • Mezunların ne kadarının kamuda, kurumsal bir şirkette, küçük ve orta ölçekli bir işletmede, kendi işinde, yurt dışında ya da akademide olduğu
> • Hâlâ okuyanların ve iş arayanların oranı
> • Beklenen aylık net maaş ve maaş aralığı
> • Yıllara göre değişimi gösteren grafik
> • Bölümün YÖK Atlas bilgileri ve YÖK Atlas sayfasına bağlantı
> • Açık ve koyu tema
>
> Kimler için?
> • Tercih dönemindeki öğrenciler ve aileleri
> • Bölüm değiştirmeyi düşünen üniversite öğrencileri
> • Kendi bölümünden mezun olanların nereye gittiğini merak edenler
>
> Gizlilik
> Hesap açman gerekmez. Girdiğin bilgiler telefonunda kalır ve uygulama kapanınca silinir. Uygulama reklam içerir; 18 yaşından küçüklere kişiselleştirilmiş reklam gösterilmez.
>
> Önemli
> Bu resmî bir uygulama değildir. YÖK, YÖK Atlas, ÖSYM ya da herhangi bir üniversiteyle bağlantısı yoktur. Üniversite ve bölüm bilgileri YÖK Atlas'ın herkese açık verilerinden alınmıştır (yokatlas.yok.gov.tr). İş ve maaş oranları bu verilere dayanan tahminlerdir, kesin sonuç değildir. Tercih yaparken tek kaynak olarak kullanma.

**Görseller:**

- Uygulama simgesi: `store/icon-512.png`
- Öne çıkan görsel: `store/feature-graphic.png`
- Telefon ekran görüntüleri: `store/screenshots-yazili/` içindeki 8 dosya, sırayla s1 … s8 (üstünde kısa yazı olan haller). Yazısız halleri `store/screenshots/` klasöründe.

**Kategori:** Eğitim

## 6. Uygulama içeriği (Policy → App content)

| Soru | Cevap |
|---|---|
| Gizlilik politikası | Gizlilik politikasının herkese açık bağlantısı (aşağıya bak) |
| Uygulama erişimi | Tüm özellikler giriş yapmadan kullanılabilir |
| Reklamlar | **Evet**, uygulama reklam içeriyor |
| Reklam kimliği (Advertising ID) | **Evet**, kullanıyor. Amaç: **Reklam veya pazarlama** |
| İçerik derecelendirmesi | Kategori: "Referans, Haber veya Eğitim". Şiddet, kumar gibi tüm sorulara **Hayır** |
| Hedef kitle | **13-15, 16-17, 18 ve üzeri**. 13 yaş altını **seçme** |
| Çocuklara hitap ediyor mu? | Hayır |
| Veri güvenliği | **Evet**, toplanıyor (reklam SDK'sı yüzünden). Ayrıntılar aşağıda |
| Haber uygulaması mı? | Hayır |
| Devlet uygulaması mı? | **Hayır** |
| Finans / sağlık özellikleri | Yok |

**Veri güvenliği formu (reklamlar yüzünden):**

Verileri uygulamanın kendisi değil, Google AdMob SDK'sı topluyor; formda yine de beyan edilmesi gerekir. Aşağıdaki türleri işaretle ve her biri için **"Toplanır" ve "Paylaşılır"** de (eksik beyan kural ihlalidir, fazla beyan değildir):

| Veri türü | Amaç |
|---|---|
| Konum → **Yaklaşık konum** (IP adresinden) | Reklam veya pazarlama; Analiz; Dolandırıcılık önleme, güvenlik ve uyumluluk |
| Uygulama etkinliği → **Uygulama etkileşimleri** | Reklam veya pazarlama; Analiz; Dolandırıcılık önleme, güvenlik ve uyumluluk |
| Uygulama bilgileri ve performansı → **Kilitlenme günlükleri** ve **Teşhis** | Analiz; Dolandırıcılık önleme, güvenlik ve uyumluluk |
| **Cihaz veya diğer kimlikler** | Reklam veya pazarlama; Analiz; Dolandırıcılık önleme, güvenlik ve uyumluluk |

- Veriler aktarım sırasında şifreleniyor mu? **Evet**
- Toplama isteğe bağlı mı? **Hayır, gerekli** (reklamlar için)
- Kullanıcı veri silme isteyebilir mi? Uygulamanın kendisi veri saklamıyor; **Hayır** diyebilirsin.

Google bu listeyi SDK sürümüne göre güncelleyebilir. Formu doldurmadan önce Google'ın resmi sayfasına bir kez bak: https://developers.google.com/admob/android/privacy/play-data-disclosure

**Gizlilik politikası bağlantısı:** Play herkese açık bir web adresi ister. Politika senin sitende yayında:

https://sqartin.github.io/gelecek-pozisyonum/privacy.html

Bu bağlantıyı Play Console'a yapıştır. Sitenin kaynağı `sqartin/sqartin.github.io` deposundaki `gelecek-pozisyonum/` klasörü. Politika değişirse `docs/privacy-policy.html` ile o klasördeki `privacy.html` dosyasını birlikte güncelle.

## 7. Yükle ve yayınla

1. Test → Kapalı test → Yeni sürüm oluştur.
2. AAB dosyasını yükle. Sürüm notu: "İlk sürüm."
   (Daha önce reklamsız 1.0.0 sürümünü yüklemediysen doğrudan reklamlı 1.1.0 sürümünü yükle.)
3. Test edecek kişilerin e-postalarını ekle; 14 gün bekle.
4. Sonra Üretim → Yeni sürüm → aynı AAB → İncelemeye gönder.

## Yeni sürüm çıkarırken

`app/build.gradle.kts` içinde `releaseCode` sayısını 2 artır (şu an 3) ve iki `versionName` değerini değiştir (şu an 1.1.0). Sonra aşağıdaki komutları çalıştır.

### Üç sürüm

| Dosya | Reklam | Numara | Ne için |
|---|---|---|---|
| `gelecek-pozisyonum-1.1.0-test.aab` | Deneme (test) | 2, sürüm adı 1.1.0-test | Play'de kapalı/dahili test. Test edenler reklama tıklasa da hesabın zarar görmez. |
| `gelecek-pozisyonum-1.1.0-test.apk` | Deneme (test) | 2 | Play'e yüklemeden telefona doğrudan kurup denemek. |
| `gelecek-pozisyonum-1.1.0.aab` | Gerçek | 3 | Üretim (herkese açık) sürüm. Para kazandırır. |

Test sürümünün numarası gerçek sürümden bir eksiktir. Böylece önce test sürümünü kapalı teste, sonra gerçek sürümü üretime yükleyebilirsin. Tersi olmaz: gerçek sürümü yükledikten sonra aynı numaralı test sürümü yüklenmez.

```
gradle :app:bundleRelease :app:assembleRelease -PtestAds=true   # test reklamlı AAB ve APK
gradle :app:bundleRelease                                       # gerçek reklamlı AAB
```

İkisi aynı `app/build/outputs/...` klasörüne yazar; ilkini çalıştırdıktan sonra dosyaları kopyala, sonra ikincisini çalıştır.

## Mağaza görsellerini yeniden üretmek

```
gradle :app:recordPaparazziDebug --tests '*StoreScreenshotTest*'
python3 tools/store_assets.py
```

## Kaynaklar

- Hedef API kuralı: https://support.google.com/googleplay/android-developer/answer/11926878
- Hedef API ayrıntıları: https://developer.android.com/google/play/requirements/target-sdk
- Kapalı test kuralı (kişisel hesaplar): https://support.google.com/googleplay/android-developer/answer/14151465
- Veri güvenliği formu: https://support.google.com/googleplay/android-developer/answer/10787469
- AdMob SDK'sının topladığı veriler: https://developers.google.com/admob/android/privacy/play-data-disclosure
- AdMob uygulama doğrulaması (app-ads.txt): https://support.google.com/admob/answer/14538460
- app-ads.txt kurulumu: https://support.google.com/admob/answer/9363762
