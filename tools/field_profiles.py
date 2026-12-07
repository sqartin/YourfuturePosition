"""Alan (meslek grubu) profilleri ve bölüm -> alan eşleştirmesi.

Değerler TAHMİNİDİR: alan bazlı kamuya açık göstergelerden (TÜİK yükseköğretim mezunları işgücü
göstergeleri, kamu maaş katsayıları, ilan/maaş anketleri) türetilmiştir. Program bazında resmi mezun
verisi bulunduğunda bölümün `profile` alanı doğrudan bu veriyle doldurulmalıdır.
"""
import re

TR = str.maketrans("çğıöşüâîûÇĞİÖŞÜÂÎÛ", "cgiosuaiuCGIOSUAIU")


def slug(s):
    return re.sub(r"[^a-z0-9]+", "-", s.translate(TR).lower()).strip("-")


def P(u0, uL, kamu, kur, kobi, serb, yd, ak, sk, skur, skobi, sserb, sak, eur, g):
    return dict(unemploymentStart=u0, unemploymentLongRun=uL, kamu=kamu, kurumsal=kur, kobi=kobi,
                serbest=serb, yurtdisi=yd, akademi=ak, salaryKamu=sk, salaryKurumsal=skur,
                salaryKobi=skobi, salarySerbest=sserb, salaryAkademi=sak, salaryYurtdisiEur=eur, growth=g)

G = lambda **kw: kw
groups = [
 dict(id="TIP", name="Tıp ve Hekimlik",
      profile=P(.05,.01,.68,.12,.05,.07,.05,.03,120000,135000,100000,140000,110000,5500,.05),
      roles=["Kamu hastaneleri","Özel hastane zincirleri","Muayenehane / klinik","Tıpta uzmanlık (asistanlık)"]),
 dict(id="SAGLIK", name="Sağlık Bilimleri",
      profile=P(.18,.06,.55,.25,.12,.03,.03,.02,60000,45000,36000,45000,55000,3200,.04),
      roles=["Kamu hastaneleri","Özel hastaneler","Rehabilitasyon ve bakım merkezleri"]),
 dict(id="HUKUK", name="Hukuk",
      profile=P(.15,.05,.33,.15,.05,.42,.01,.02,95000,60000,40000,55000,60000,3500,.07),
      roles=["Serbest avukatlık / hukuk bürosu","Hakimlik-savcılık","Şirket hukuk departmanları","Kamu kurumu avukatlığı"]),
 dict(id="MUHENDISLIK", name="Mühendislik",
      profile=P(.18,.07,.15,.40,.30,.04,.07,.04,62000,55000,42000,50000,50000,4000,.07),
      roles=["Sanayi ve üretim şirketleri","Savunma sanayii","Proje / danışmanlık firmaları","Kamu kurumları (DSİ, TCDD, belediyeler)"]),
 dict(id="FEN", name="Temel Bilimler",
      profile=P(.38,.16,.30,.15,.25,.04,.05,.21,55000,42000,33000,35000,50000,3200,.05),
      roles=["Öğretmenlik (pedagojik formasyon)","Ar-Ge laboratuvarları","Akademi / lisansüstü","Özel eğitim kurumları"]),
 dict(id="MIMARLIK", name="Mimarlık ve Tasarım",
      profile=P(.22,.08,.12,.18,.45,.18,.05,.02,60000,45000,36000,50000,48000,3500,.07),
      roles=["Mimarlık ofisleri","İnşaat ve gayrimenkul firmaları","Belediyeler","Kendi ofisi"]),
 dict(id="IKTISADI", name="İktisadi ve İdari Bilimler",
      profile=P(.30,.11,.25,.30,.30,.06,.03,.06,55000,45000,33000,40000,50000,3200,.07),
      roles=["Bankalar ve finans kuruluşları","Kurumsal şirketler (satış, İK, pazarlama)","Kamu kurumları (KPSS A)","KOBİ'ler"]),
 dict(id="TURIZM", name="Turizm",
      profile=P(.30,.12,.05,.35,.45,.10,.05,.00,50000,36000,30000,38000,48000,2600,.05),
      roles=["Otel zincirleri","Seyahat acenteleri","Restoranlar","Kendi işletmesi"]),
 dict(id="SOSYAL", name="Sosyal Bilimler ve Dil",
      profile=P(.42,.18,.30,.12,.30,.05,.03,.20,55000,36000,30000,32000,50000,2800,.04),
      roles=["Öğretmenlik (pedagojik formasyon)","Kamu kurumları","Yayıncılık ve medya","Akademi / lisansüstü"]),
 dict(id="EGITIM", name="Eğitim",
      profile=P(.45,.15,.55,.05,.32,.05,.02,.03,58000,40000,30000,35000,55000,2500,.03),
      roles=["MEB okulları","Özel okullar","Kurslar ve etüt merkezleri","Özel ders"]),
 dict(id="ILETISIM", name="İletişim",
      profile=P(.40,.16,.08,.30,.40,.15,.03,.04,52000,38000,30000,35000,48000,2800,.05),
      roles=["Ajanslar","Medya kuruluşları","Kurumsal iletişim departmanları","Serbest içerik üretimi"]),
 dict(id="SANAT", name="Güzel Sanatlar",
      profile=P(.45,.18,.12,.12,.35,.35,.03,.03,52000,36000,28000,32000,48000,2600,.05),
      roles=["Tasarım stüdyoları","Serbest sanatçılık","Öğretmenlik","Kültür kurumları"]),
 dict(id="ILAHIYAT", name="İlahiyat",
      profile=P(.38,.14,.65,.03,.20,.05,.02,.05,55000,32000,28000,30000,50000,2200,.03),
      roles=["Diyanet İşleri Başkanlığı","DKAB öğretmenliği","Vakıf ve dernekler"]),
 dict(id="ZIRAAT", name="Ziraat, Veterinerlik ve Su Ürünleri",
      profile=P(.45,.18,.30,.15,.35,.12,.03,.05,58000,40000,32000,35000,50000,2800,.05),
      roles=["Tarım ve Orman Bakanlığı","Tarım/gıda şirketleri","Kooperatifler","Kendi işletmesi"]),
 dict(id="SPOR", name="Spor Bilimleri",
      profile=P(.50,.20,.20,.15,.40,.20,.02,.03,52000,35000,28000,32000,48000,2400,.05),
      roles=["Spor kulüpleri","Spor salonları","Belediyeler","Özel antrenörlük"]),
 dict(id="ULASTIRMA", name="Havacılık ve Denizcilik",
      profile=P(.25,.08,.06,.55,.20,.04,.12,.03,70000,80000,60000,60000,60000,4500,.07),
      roles=["Havayolu şirketleri","Denizcilik şirketleri","Havalimanı işletmeleri","Yabancı bayraklı şirketler"]),
]

def D(name, faculty, group, years=4, minTier=4, devletOnly=False, roles=None, **ov):
    d = dict(id=slug(name), name=name, faculty=faculty, group=group, years=years, minTier=minTier, devletOnly=devletOnly)
    if ov: d["profile"] = ov
    if roles: d["roles"] = roles
    return d

T, S_, M = "Tıp Fakültesi", "Sağlık Bilimleri Fakültesi", "Mühendislik Fakültesi"
F, MI, I = "Fen-Edebiyat / Fen Fakültesi", "Mimarlık Fakültesi", "İktisadi ve İdari Bilimler Fakültesi"
E, IL, GS = "Eğitim Fakültesi", "İletişim Fakültesi", "Güzel Sanatlar Fakültesi"
SE = "Fen-Edebiyat / Edebiyat Fakültesi"
deps = [
 D("Tıp", T, "TIP", years=6, minTier=3),
 D("Diş Hekimliği", "Diş Hekimliği Fakültesi", "TIP", years=5, minTier=3, unemploymentStart=.08, unemploymentLongRun=.03, kamu=.30, kurumsal=.15, kobi=.25, serbest=.25, yurtdisi=.03, akademi=.02, salaryKamu=85000, salaryKurumsal=90000, salaryKobi=70000, salarySerbest=110000, salaryAkademi=80000, salaryYurtdisiEur=4500, growth=.07, roles=["Özel diş klinikleri","Kendi muayenehanesi","Ağız ve Diş Sağlığı Merkezleri"]),
 D("Eczacılık", "Eczacılık Fakültesi", "TIP", years=5, minTier=3, unemploymentStart=.08, unemploymentLongRun=.03, kamu=.15, kurumsal=.25, kobi=.15, serbest=.40, yurtdisi=.02, akademi=.03, salaryKamu=70000, salaryKurumsal=75000, salaryKobi=50000, salarySerbest=90000, salaryAkademi=65000, salaryYurtdisiEur=4000, roles=["Serbest eczane","İlaç firmaları","Hastane eczaneleri","Ecza depoları"]),
 D("Hemşirelik", S_, "SAGLIK", unemploymentStart=.10, unemploymentLongRun=.03, kamu=.65, kurumsal=.22, kobi=.06, serbest=.01, yurtdisi=.05),
 D("Ebelik", S_, "SAGLIK", unemploymentStart=.25, unemploymentLongRun=.08, kamu=.72),
 D("Fizyoterapi ve Rehabilitasyon", S_, "SAGLIK", unemploymentStart=.25, unemploymentLongRun=.10, kamu=.25, kurumsal=.25, kobi=.25, serbest=.20),
 D("Beslenme ve Diyetetik", S_, "SAGLIK", unemploymentStart=.25, unemploymentLongRun=.09, kamu=.20, kurumsal=.30, kobi=.20, serbest=.25),
 D("Odyoloji", S_, "SAGLIK", unemploymentStart=.22, kamu=.30, kurumsal=.30, kobi=.30),
 D("Dil ve Konuşma Terapisi", S_, "SAGLIK", unemploymentStart=.20, kamu=.25, kobi=.35, serbest=.25),
 D("Ergoterapi", S_, "SAGLIK", unemploymentStart=.30, unemploymentLongRun=.10),
 D("Sağlık Yönetimi", S_, "SAGLIK", unemploymentStart=.35, unemploymentLongRun=.15, kamu=.30, kurumsal=.30, kobi=.35, salaryKurumsal=40000),
 D("Sosyal Hizmet", S_, "SAGLIK", unemploymentStart=.30, unemploymentLongRun=.12, kamu=.55, kurumsal=.10, kobi=.25, serbest=.02),
 D("Acil Yardım ve Afet Yönetimi", S_, "SAGLIK", unemploymentStart=.30, unemploymentLongRun=.10, kamu=.65),
 D("Hukuk", "Hukuk Fakültesi", "HUKUK"),
 D("Bilgisayar Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.10, unemploymentLongRun=.04, kamu=.07, kurumsal=.48, kobi=.25, serbest=.05, yurtdisi=.12, akademi=.03, salaryKurumsal=70000, salaryKobi=55000, salarySerbest=65000, salaryYurtdisiEur=4500, growth=.09, roles=["Yazılım şirketleri","Bankalar ve fintech","Savunma sanayii","Yurt dışı teknoloji firmaları (uzaktan)"]),
 D("Yazılım Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.12, unemploymentLongRun=.05, kamu=.06, kurumsal=.46, kobi=.28, serbest=.06, yurtdisi=.11, akademi=.03, salaryKurumsal=68000, salaryKobi=53000, salarySerbest=62000, salaryYurtdisiEur=4400, growth=.09, roles=["Yazılım şirketleri","E-ticaret ve fintech","Oyun stüdyoları","Uzaktan yurt dışı işler"]),
 D("Yapay Zeka Mühendisliği", M, "MUHENDISLIK", minTier=3, unemploymentStart=.12, unemploymentLongRun=.05, kamu=.06, kurumsal=.45, kobi=.25, serbest=.06, yurtdisi=.13, akademi=.05, salaryKurumsal=72000, salaryKobi=56000, salaryYurtdisiEur=4600, growth=.09),
 D("Elektrik-Elektronik Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.14, unemploymentLongRun=.05, yurtdisi=.09, salaryKurumsal=60000, growth=.08, roles=["Savunma sanayii","Enerji şirketleri","Elektronik üretim","Telekom operatörleri"]),
 D("Elektronik ve Haberleşme Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.15, unemploymentLongRun=.06, yurtdisi=.09, salaryKurumsal=58000),
 D("Endüstri Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.16, unemploymentLongRun=.06, kurumsal=.50, kobi=.25, salaryKurumsal=55000, roles=["Üretim planlama","Danışmanlık firmaları","Bankalar (analist)","Lojistik şirketleri"]),
 D("Makine Mühendisliği", M, "MUHENDISLIK"),
 D("Mekatronik Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.20),
 D("İnşaat Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.22, unemploymentLongRun=.08, kamu=.18, kurumsal=.25, kobi=.40, serbest=.08, yurtdisi=.06, salaryKurumsal=48000, roles=["Müteahhitlik firmaları","Kamu (KGM, DSİ, belediyeler)","Yurt dışı şantiyeler","Proje büroları"]),
 D("Kimya Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.22, unemploymentLongRun=.08),
 D("Gıda Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.30, unemploymentLongRun=.12, kamu=.15, kurumsal=.30, kobi=.40, salaryKurumsal=42000, salaryKobi=34000),
 D("Çevre Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.35, unemploymentLongRun=.14, kamu=.20, kurumsal=.25, kobi=.40, salaryKurumsal=40000, salaryKobi=33000),
 D("Harita Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.22, unemploymentLongRun=.08, kamu=.30, serbest=.12),
 D("Jeoloji Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.35, unemploymentLongRun=.15, kamu=.25),
 D("Jeofizik Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.35, unemploymentLongRun=.15, kamu=.25),
 D("Maden Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.25, unemploymentLongRun=.09, kamu=.25, kurumsal=.40),
 D("Petrol ve Doğalgaz Mühendisliği", M, "MUHENDISLIK", minTier=3, unemploymentStart=.30, unemploymentLongRun=.10, yurtdisi=.12),
 D("Metalurji ve Malzeme Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.22, unemploymentLongRun=.08),
 D("Biyomedikal Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.28, unemploymentLongRun=.10),
 D("Havacılık ve Uzay Mühendisliği", M, "MUHENDISLIK", minTier=3, unemploymentStart=.15, unemploymentLongRun=.05, kurumsal=.50, yurtdisi=.10, salaryKurumsal=62000, roles=["TUSAŞ, ROKETSAN, ASELSAN","Havayolu bakım merkezleri","Ar-Ge merkezleri","Yurt dışı havacılık firmaları"]),
 D("Enerji Sistemleri Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.30, unemploymentLongRun=.11),
 D("Tekstil Mühendisliği", M, "MUHENDISLIK", unemploymentStart=.30, unemploymentLongRun=.11, kurumsal=.30, kobi=.50, salaryKurumsal=45000),
 D("Orman Mühendisliği", M, "MUHENDISLIK", devletOnly=True, unemploymentStart=.40, unemploymentLongRun=.15, kamu=.40, kurumsal=.10, kobi=.30),
 D("Gemi İnşaatı ve Gemi Makineleri Mühendisliği", M, "MUHENDISLIK", minTier=3, unemploymentStart=.25, yurtdisi=.12),
 D("Matematik", F, "FEN", unemploymentStart=.32, unemploymentLongRun=.12, kurumsal=.22),
 D("Fizik", F, "FEN", unemploymentStart=.38, unemploymentLongRun=.15),
 D("Kimya", F, "FEN", unemploymentStart=.35, unemploymentLongRun=.14, kurumsal=.20),
 D("Biyoloji", F, "FEN", unemploymentStart=.45, unemploymentLongRun=.20),
 D("Moleküler Biyoloji ve Genetik", F, "FEN", unemploymentStart=.38, unemploymentLongRun=.14, akademi=.30, yurtdisi=.10),
 D("İstatistik", F, "FEN", unemploymentStart=.25, unemploymentLongRun=.09, kurumsal=.40, salaryKurumsal=50000, roles=["Bankalar (risk, veri analizi)","Araştırma şirketleri","TÜİK ve kamu kurumları","Veri bilimi ekipleri"]),
 D("Aktüerya Bilimleri", F, "FEN", minTier=3, unemploymentStart=.15, unemploymentLongRun=.05, kamu=.10, kurumsal=.65, kobi=.15, akademi=.05, salaryKurumsal=60000, roles=["Sigorta şirketleri","Emeklilik şirketleri","Bankalar","SGK ve SEDDK"]),
 D("Mimarlık", MI, "MIMARLIK"),
 D("İç Mimarlık", MI, "MIMARLIK", unemploymentStart=.28, unemploymentLongRun=.10, kamu=.03),
 D("Şehir ve Bölge Planlama", MI, "MIMARLIK", unemploymentStart=.30, unemploymentLongRun=.12, kamu=.35),
 D("Peyzaj Mimarlığı", MI, "MIMARLIK", unemploymentStart=.35, unemploymentLongRun=.13, kamu=.30),
 D("Endüstriyel Tasarım", MI, "MIMARLIK", minTier=3, unemploymentStart=.25, kamu=.03, kurumsal=.30),
 D("İşletme", I, "IKTISADI"),
 D("İktisat", I, "IKTISADI", kamu=.30),
 D("Ekonomi ve Finans", I, "IKTISADI", kurumsal=.40, salaryKurumsal=48000),
 D("Uluslararası İlişkiler", I, "IKTISADI", unemploymentStart=.35, unemploymentLongRun=.13, kamu=.25, kurumsal=.25, yurtdisi=.06),
 D("Siyaset Bilimi ve Kamu Yönetimi", I, "IKTISADI", unemploymentStart=.38, unemploymentLongRun=.14, kamu=.40),
 D("Maliye", I, "IKTISADI", unemploymentStart=.32, unemploymentLongRun=.12, kamu=.45),
 D("Çalışma Ekonomisi ve Endüstri İlişkileri", I, "IKTISADI", unemploymentStart=.38, unemploymentLongRun=.14, kamu=.35),
 D("Ekonometri", I, "IKTISADI", unemploymentStart=.25, unemploymentLongRun=.09, kurumsal=.40, salaryKurumsal=50000),
 D("Uluslararası Ticaret ve Lojistik", I, "IKTISADI", unemploymentStart=.28, kobi=.40),
 D("Yönetim Bilişim Sistemleri", I, "IKTISADI", unemploymentStart=.18, unemploymentLongRun=.06, kamu=.10, kurumsal=.45, salaryKurumsal=55000, growth=.08, roles=["Yazılım ve danışmanlık şirketleri","Bankalar (IT, iş analizi)","ERP danışmanlığı","E-ticaret firmaları"]),
 D("Finans ve Bankacılık", I, "IKTISADI", unemploymentStart=.25, kurumsal=.50),
 D("Muhasebe ve Finans Yönetimi", I, "IKTISADI", serbest=.15),
 D("Turizm İşletmeciliği", "Turizm Fakültesi", "TURIZM"),
 D("Gastronomi ve Mutfak Sanatları", "Turizm Fakültesi", "TURIZM", serbest=.20, kobi=.50),
 D("Rekreasyon Yönetimi", "Turizm Fakültesi", "TURIZM", unemploymentStart=.40),
 D("Psikoloji", SE, "SOSYAL", unemploymentStart=.32, unemploymentLongRun=.12, kamu=.25, kurumsal=.20, kobi=.25, serbest=.20, salarySerbest=50000, roles=["Klinik ve danışmanlık merkezleri","Kurumsal İK departmanları","Okullar (rehberlik)","Kamu (aile ve sosyal hizmetler)"]),
 D("Sosyoloji", SE, "SOSYAL", unemploymentStart=.45),
 D("Felsefe", SE, "SOSYAL", unemploymentStart=.50, unemploymentLongRun=.20),
 D("Tarih", SE, "SOSYAL", unemploymentStart=.45, kamu=.35),
 D("Türk Dili ve Edebiyatı", SE, "SOSYAL", unemploymentStart=.42, kamu=.38),
 D("İngiliz Dili ve Edebiyatı", SE, "SOSYAL", unemploymentStart=.30, unemploymentLongRun=.12, kurumsal=.25),
 D("Alman Dili ve Edebiyatı", SE, "SOSYAL", unemploymentStart=.32, kurumsal=.22, yurtdisi=.08),
 D("İngilizce Mütercim ve Tercümanlık", SE, "SOSYAL", unemploymentStart=.25, unemploymentLongRun=.10, kurumsal=.30, serbest=.20),
 D("Arkeoloji", SE, "SOSYAL", unemploymentStart=.50, unemploymentLongRun=.20, kamu=.35),
 D("Coğrafya", SE, "SOSYAL", unemploymentStart=.48),
 D("Sanat Tarihi", SE, "SOSYAL", unemploymentStart=.48),
 D("Bilgi ve Belge Yönetimi", SE, "SOSYAL", unemploymentStart=.45, kamu=.45),
 D("Sınıf Öğretmenliği", E, "EGITIM"),
 D("Okul Öncesi Öğretmenliği", E, "EGITIM"),
 D("İngilizce Öğretmenliği", E, "EGITIM", unemploymentStart=.30, kobi=.40),
 D("İlköğretim Matematik Öğretmenliği", E, "EGITIM", unemploymentStart=.40),
 D("Fen Bilgisi Öğretmenliği", E, "EGITIM", unemploymentStart=.50, unemploymentLongRun=.18),
 D("Türkçe Öğretmenliği", E, "EGITIM", unemploymentStart=.45),
 D("Sosyal Bilgiler Öğretmenliği", E, "EGITIM", unemploymentStart=.55, unemploymentLongRun=.20),
 D("Rehberlik ve Psikolojik Danışmanlık", E, "EGITIM", unemploymentStart=.35),
 D("Özel Eğitim Öğretmenliği", E, "EGITIM", unemploymentStart=.25, unemploymentLongRun=.08, kamu=.60),
 D("Bilgisayar ve Öğretim Teknolojileri Öğretmenliği", E, "EGITIM", unemploymentStart=.40, kurumsal=.10),
 D("Din Kültürü ve Ahlak Bilgisi Öğretmenliği", E, "EGITIM", unemploymentStart=.45),
 D("Beden Eğitimi ve Spor Öğretmenliği", "Spor Bilimleri Fakültesi", "SPOR", unemploymentStart=.55, kamu=.40),
 D("Antrenörlük Eğitimi", "Spor Bilimleri Fakültesi", "SPOR"),
 D("Spor Yöneticiliği", "Spor Bilimleri Fakültesi", "SPOR"),
 D("Gazetecilik", IL, "ILETISIM", unemploymentStart=.45),
 D("Halkla İlişkiler ve Reklamcılık", IL, "ILETISIM", unemploymentStart=.38),
 D("Radyo, Televizyon ve Sinema", IL, "ILETISIM", unemploymentStart=.45, serbest=.25),
 D("Yeni Medya ve İletişim", IL, "ILETISIM", unemploymentStart=.32, kurumsal=.35),
 D("Görsel İletişim Tasarımı", IL, "ILETISIM", unemploymentStart=.35),
 D("Grafik Tasarımı", GS, "SANAT", unemploymentStart=.35, kurumsal=.20),
 D("Resim", GS, "SANAT", unemploymentStart=.55, unemploymentLongRun=.22),
 D("Heykel", GS, "SANAT", unemploymentStart=.55, unemploymentLongRun=.22),
 D("Müzik", "Müzik ve Sahne Sanatları Fakültesi", "SANAT", unemploymentStart=.45, kamu=.20),
 D("Tiyatro / Sahne Sanatları", "Müzik ve Sahne Sanatları Fakültesi", "SANAT", unemploymentStart=.50, kamu=.18),
 D("Tekstil ve Moda Tasarımı", GS, "SANAT", unemploymentStart=.40, kurumsal=.20),
 D("Seramik ve Cam Tasarımı", GS, "SANAT", unemploymentStart=.50),
 D("Fotoğraf ve Video", GS, "SANAT", unemploymentStart=.45, serbest=.40),
 D("İlahiyat", "İlahiyat Fakültesi", "ILAHIYAT"),
 D("İslami İlimler", "İslami İlimler Fakültesi", "ILAHIYAT", unemploymentStart=.42),
 D("Veteriner", "Veteriner Fakültesi", "ZIRAAT", years=5, devletOnly=True, unemploymentStart=.25, unemploymentLongRun=.08, kamu=.30, kurumsal=.20, kobi=.20, serbest=.28, salaryKamu=60000, salaryKurumsal=48000, salaryKobi=38000, salarySerbest=55000, roles=["Serbest veteriner klinikleri","Tarım ve Orman Bakanlığı","Hayvancılık işletmeleri","İlaç ve yem firmaları"]),
 D("Bahçe Bitkileri", "Ziraat Fakültesi", "ZIRAAT", devletOnly=True),
 D("Tarla Bitkileri", "Ziraat Fakültesi", "ZIRAAT", devletOnly=True),
 D("Bitki Koruma", "Ziraat Fakültesi", "ZIRAAT", devletOnly=True, serbest=.20),
 D("Zootekni", "Ziraat Fakültesi", "ZIRAAT", devletOnly=True),
 D("Tarım Ekonomisi", "Ziraat Fakültesi", "ZIRAAT", devletOnly=True),
 D("Su Ürünleri Mühendisliği", "Su Ürünleri Fakültesi", "ZIRAAT", devletOnly=True, unemploymentStart=.50, unemploymentLongRun=.20),
 D("Pilotaj", "Sivil Havacılık Yüksekokulu", "ULASTIRMA", minTier=3, unemploymentStart=.30, unemploymentLongRun=.08, kamu=.05, kurumsal=.75, kobi=.06, yurtdisi=.12, salaryKamu=90000, salaryKurumsal=160000, salaryKobi=110000, salarySerbest=100000, salaryYurtdisiEur=6000, roles=["Türk havayolu şirketleri","Kargo havayolları","Yabancı havayolları","Uçuş okulları (eğitmen)"]),
 D("Havacılık Yönetimi", "Sivil Havacılık Yüksekokulu", "ULASTIRMA", unemploymentStart=.30, unemploymentLongRun=.10, salaryKurumsal=45000),
 D("Uçak Gövde ve Motor Bakımı", "Sivil Havacılık Yüksekokulu", "ULASTIRMA", minTier=3, unemploymentStart=.18, salaryKurumsal=60000),
 D("Deniz Ulaştırma İşletme Mühendisliği", "Denizcilik Fakültesi", "ULASTIRMA", minTier=3, unemploymentStart=.20, kurumsal=.45, kobi=.25, yurtdisi=.15),
 D("Lojistik Yönetimi", I, "IKTISADI", unemploymentStart=.28, kurumsal=.40),
]

# Bilinen bölümler: ad -> tanım (grup, profil düzeltmeleri, roller)
KNOWN = {d["name"]: d for d in deps}

# Bölüm kısaltmaları (arama için)
DEPARTMENT_ALIASES = {
    "Yönetim Bilişim Sistemleri": ["YBS"],
    "Rehberlik ve Psikolojik Danışmanlık": ["PDR"],
    "Bilgisayar ve Öğretim Teknolojileri Öğretmenliği": ["BÖTE"],
    "Elektrik-Elektronik Mühendisliği": ["EEM", "EE"],
    "Uluslararası İlişkiler": ["Uİ", "IR"],
    "Siyaset Bilimi ve Kamu Yönetimi": ["SBKY"],
    "Bilgisayar Mühendisliği": ["CENG", "BM"],
    "Endüstri Mühendisliği": ["IE"],
    "Makine Mühendisliği": ["ME"],
    "Fizyoterapi ve Rehabilitasyon": ["FTR"],
    "Çalışma Ekonomisi ve Endüstri İlişkileri": ["ÇEEİ"],
    "Radyo, Televizyon ve Sinema": ["RTS"],
    "Türk Dili ve Edebiyatı": ["TDE"],
    "İngiliz Dili ve Edebiyatı": ["İDE"],
    "Moleküler Biyoloji ve Genetik": ["MBG"],
    "İş Sağlığı ve Güvenliği": ["İSG"],
    "Veri Bilimi ve Analitiği": ["Data Science"],
}

# Listede olmayan bölümler için kurallar: (anahtar kelimeler, grup, benzer bölüm, ek düzeltmeler).
# Sıra önemlidir: ilk eşleşen kural uygulanır.
RULES = [
    (["Uçak Mühendisliği", "Uzay Mühendisliği"], "MUHENDISLIK", "Havacılık ve Uzay Mühendisliği", {}),
    (["Uçak", "Havacılık", "Pilotaj", "Gemi Makineleri İşletme"], "ULASTIRMA", "Uçak Gövde ve Motor Bakımı", {}),
    (["Denizcilik İşletmeleri"], "ULASTIRMA", "Deniz Ulaştırma İşletme Mühendisliği", {"unemploymentStart": .28}),
    (["Yapay Zeka ve Veri Mühendisliği", "Yapay Zeka ve Makine Öğrenmesi", "Robotik ve Otonom"], "MUHENDISLIK", "Yapay Zeka Mühendisliği", {}),
    (["Siber Güvenlik", "Bilişim Sistemleri Mühendisliği", "Adli Bilişim Mühendisliği"], "MUHENDISLIK", "Yazılım Mühendisliği", {}),
    (["Yazılım Geliştirme", "Bilgisayar Bilimleri", "Veri Bilimi", "Bilgi Güvenliği",
      "Bilgisayar Teknolojisi", "Bilişim Sistemleri ve Teknolojileri", "Dijital Oyun"], "MUHENDISLIK", "Yazılım Mühendisliği",
     {"unemploymentStart": .16, "unemploymentLongRun": .06}),
    (["İstatistik ve Bilgisayar"], "FEN", "İstatistik", {}),
    (["Matematik ve Bilgisayar"], "FEN", "Matematik", {"unemploymentStart": .25, "kurumsal": .30}),
    (["Su Ürünleri", "Balıkçılık"], "ZIRAAT", "Su Ürünleri Mühendisliği", {}),
    (["Tarım", "Tarımsal", "Bitkisel", "Hayvansal", "Kanatlı", "Tohum", "Toprak", "Süt Teknolojisi",
      "Organik", "Tütün", "Ziraat", "Biyosistem", "Yaban Hayatı", "Doğa Koruma"], "ZIRAAT", None, {}),
    (["Gıda Teknolojisi"], "ZIRAAT", None, {}),
    (["Hidrojeoloji"], "MUHENDISLIK", "Jeoloji Mühendisliği", {}),
    (["Cevher Hazırlama"], "MUHENDISLIK", "Maden Mühendisliği", {}),
    (["Malzeme", "Polimer", "Nanoteknoloji Mühendisliği"], "MUHENDISLIK", "Metalurji ve Malzeme Mühendisliği", {}),
    (["Kontrol ve Otomasyon", "Elektrik Mühendisliği", "Elektronik Mühendisliği", "Optik"], "MUHENDISLIK", "Elektrik-Elektronik Mühendisliği", {}),
    (["Otomotiv", "İmalat", "Raylı Sistemler"], "MUHENDISLIK", "Makine Mühendisliği", {}),
    (["Orman", "Ağaç İşleri"], "MUHENDISLIK", "Orman Mühendisliği", {}),
    (["Gemi ve Deniz Teknolojisi", "Gemi ve Yat Tasarımı"], "MUHENDISLIK", "Gemi İnşaatı ve Gemi Makineleri Mühendisliği", {}),
    (["Genetik ve Biyomühendislik", "Biyomühendislik", "Kimya-Biyoloji"], "MUHENDISLIK", "Biyomedikal Mühendisliği", {}),
    (["İşletme Mühendisliği"], "MUHENDISLIK", "Endüstri Mühendisliği", {}),
    (["Mühendisliği", "Mühendislik"], "MUHENDISLIK", None, {"unemploymentStart": .25, "unemploymentLongRun": .09}),
    (["Öğretmenliği"], "EGITIM", None, {}),
    (["Paramedik", "Perfüzyon", "Ortez", "Gerontoloji", "İş Sağlığı", "Adli Bilimler", "Çocuk Gelişimi"], "SAGLIK", None,
     {"unemploymentStart": .30, "unemploymentLongRun": .11, "kamu": .40, "kobi": .30}),
    (["Mütercim", "Çeviribilimi"], "SOSYAL", "İngilizce Mütercim ve Tercümanlık", {}),
    (["Turizm", "Otel", "Seyahat", "Yiyecek ve İçecek", "Rekreasyon", "Gastronomi"], "TURIZM", None, {}),
    (["İslam İktisadı"], "IKTISADI", "İktisat", {}),
    (["İlahiyat", "İslami"], "ILAHIYAT", None, {}),
    (["Bankacılık", "Finans", "Sigortacılık", "Sermaye Piyasası"], "IKTISADI", "Finans ve Bankacılık", {}),
    (["Kamu Yönetimi", "Yerel Yönetimler", "Tapu Kadastro"], "IKTISADI", "Siyaset Bilimi ve Kamu Yönetimi", {}),
    (["Uluslararası İlişkiler", "Siyaset", "Politika"], "IKTISADI", "Uluslararası İlişkiler", {}),
    (["Pazarlama", "İnsan Kaynakları", "Ticaret", "İşletme", "Ekonomi", "Gümrük", "Girişimcilik",
      "Gayrimenkul", "Yönetim", "Lojistik"], "IKTISADI", None, {}),
    (["İletişim", "Medya", "Reklam", "Halkla İlişkiler", "Sinema", "Televizyon", "Film", "Kurgu",
      "Yayıncılık", "Gazetecilik"], "ILETISIM", None, {}),
    (["Arkeoloji", "Sanat Tarihi", "Sosyal Bilimler"], "SOSYAL", "Arkeoloji", {}),
    (["Peyzaj", "Kentsel", "Şehir"], "MIMARLIK", "Peyzaj Mimarlığı", {}),
    (["İç Mimarlık"], "MIMARLIK", "İç Mimarlık", {}),
    (["Tasarım", "Grafik", "Sanat", "Fotoğraf", "Animasyon", "Kuyumculuk", "Koruma ve Onarım",
      "Basım", "Güzellik", "Moda"], "SANAT", None, {}),
    (["Spor", "Antrenör", "Beden"], "SPOR", None, {}),
    (["Biyokimya", "Biyoteknoloji", "Genetik", "Nanobilim", "Fotonik", "Astronomi", "Uzay Bilimleri",
      "Enerji Bilimi", "Doğa Bilimleri"], "FEN", "Moleküler Biyoloji ve Genetik", {}),
    (["Dili", "Edebiyat", "Dilbilim", "Halkbilimi", "loji", "Lehçeleri", "Arkeoloji", "Antropoloji",
      "Tarih", "Müzecilik", "Felsefe", "Sosyal Bilimler"], "SOSYAL", None, {}),
]

# Kural bulunamazsa puan türüne göre grup
BY_SCORE_TYPE = {"SAY": "FEN", "EA": "IKTISADI", "SÖZ": "SOSYAL", "DİL": "SOSYAL"}


def classify(name, score_type):
    """Bölüm adı -> (grup, profil düzeltmeleri, roller, eşleşme türü)."""
    if name in KNOWN:
        d = KNOWN[name]
        return d["group"], d.get("profile", {}), d.get("roles", []), "bilinen"
    for keywords, group, like, extra in RULES:
        if any(k in name for k in keywords):
            base = KNOWN[like] if like else {}
            ov = dict(base.get("profile", {}))
            ov.update(extra)
            return group, ov, base.get("roles", []), "kural"
    return BY_SCORE_TYPE.get(score_type, "SOSYAL"), {}, [], "puan-türü"
