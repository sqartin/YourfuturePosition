# Reels paylaşımı

- **Video:** `gelecek-pozisyonum-reels.mp4` (1080×1920, 23,5 sn). Instagram Reels, TikTok ve YouTube Shorts'a aynen yüklenir.
- **Kapak:** `kapak.png`. Instagram'da yüklerken "Kapağı düzenle" → "Film rulosundan ekle" ile seç.

## Ses

Videoda müzik yok. Instagram'da yüklerken **o hafta popüler olan bir ses** ekle (müzik simgesi → "Trend"). Popüler sesler videonun daha çok kişiye gösterilmesine yardım eder.

## Açıklama (kopyala-yapıştır)

```
Tercih yapmadan önce bak: seçtiğin bölümü bitirenler 5 yıl sonra nerede çalışıyor?

Gelecek Pozisyonum ile üniversiteni ve bölümünü seç. Şirket, devlet, yurt dışı ve işsizlik oranlarını, tahmini maaşı yıl yıl gör. İTÜ, ODTÜ gibi kısaltmalarla da arayabilirsin.

Google Play'de ücretsiz: "Gelecek Pozisyonum"

Not: Sonuçlar tahminidir. Resmî bir YÖK ya da ÖSYM uygulaması değildir.

#yks #yks2027 #tercih #üniversite #bölümseçimi #yökatlas #kariyer #meslek #öğrenci #lise
```

## Ne zaman paylaşmalı?

- Uygulama Google Play'de **herkese açık olduktan sonra** paylaş. Video "Google Play'de ücretsiz" diyor.
- En çok ilgi YKS sonuçları ve tercih döneminde olur (temmuz-ağustos), ama deneme sınavı dönemlerinde de paylaşabilirsin.

## Videoyu yeniden üretmek

```
gradle :app:recordPaparazziDebug --tests '*ReelRecordingTest*'
python3 tools/reel/make_reel.py
```

Yazılar ve zamanlama `tools/reel/make_reel.py` içinde. Uygulamadaki hareketler `app/src/test/java/com/yourfutureposition/snap/ReelRecordingTest.kt` içinde.

## Devamı: 7 videoluk seri

`seri/` klasöründe 7 kısa video daha var. Açıklamaları ve paylaşım sırası `seri/PAYLASIM.md` içinde.
