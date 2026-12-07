package com.yourfutureposition

import com.yourfutureposition.data.UniversityType
import com.yourfutureposition.data.initialsOf
import com.yourfutureposition.data.matchesQuery
import com.yourfutureposition.data.shortName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    private val catalog = TestCatalog.catalog

    @Test fun `YOK Atlas'taki tum devlet ve vakif universiteleri yuklenir`() {
        assertTrue(catalog.universities.size >= 200)
        assertTrue(catalog.universities.count { it.type == UniversityType.DEVLET } >= 125)
        assertTrue(catalog.universities.count { it.type == UniversityType.VAKIF } >= 70)
        assertEquals(catalog.universities.size, catalog.universities.map { it.id }.toSet().size)
        assertTrue(catalog.universities.all { it.tier in 1..4 && it.yokId != null })
        assertTrue(catalog.departments.size >= 300)
    }

    @Test fun `her bolumun profili eksiksizdir`() {
        for (d in catalog.departments) {
            val p = catalog.profileOf(d)
            listOf(p.unemploymentStart, p.unemploymentLongRun, p.kamu, p.kurumsal, p.kobi, p.serbest,
                p.yurtdisi, p.akademi, p.salaryKamu, p.salaryKurumsal, p.salaryKobi, p.salarySerbest,
                p.salaryAkademi, p.salaryYurtdisiEur, p.growth).forEach { assertNotNull("${d.id} eksik alan", it) }
            assertTrue("${d.id} işsizlik zamanla düşmeli", p.unemploymentStart!! >= p.unemploymentLongRun!!)
            assertTrue(catalog.rolesOf(d).isNotEmpty())
        }
    }

    @Test fun `her universitede gercek program listesi vardir`() {
        for (u in catalog.universities) {
            val programs = catalog.programsFor(u)
            assertTrue(u.name, programs.isNotEmpty())
            assertTrue(programs.all { it.info.variants.isNotEmpty() && it.info.tier in 1..4 })
        }
    }

    @Test fun `program listesi YOK Atlas ile tutarlidir`() {
        assertNotNull(catalog.program("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi"))
        assertNotNull(catalog.program("koc-universitesi", "tip"))
        assertNotNull(catalog.program("hacettepe-universitesi", "tip"))
        assertEquals(null, catalog.program("istanbul-teknik-universitesi", "tip"))
        val odtuCeng = catalog.program("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi")!!
        assertEquals(1, odtuCeng.info.tier)
        assertTrue(odtuCeng.topVariant!!.rank!! < 10_000)
        assertTrue(odtuCeng.totalQuota > 0)
        val tip = catalog.program("hacettepe-universitesi", "tip")!!
        assertEquals(6, tip.info.years)
    }

    @Test fun `arama turkce karakterden bagimsizdir`() {
        assertTrue("Boğaziçi Üniversitesi".matchesQuery("bogazici"))
        assertTrue("İstanbul Teknik Üniversitesi".matchesQuery("istanbul teknik"))
        assertTrue("Orta Doğu Teknik Üniversitesi".matchesQuery("ODTÜ".let { "orta dogu" }))
        assertFalse("Ege Üniversitesi".matchesQuery("marmara"))
    }

    private fun first(q: String) = catalog.searchUniversities(q).first().id

    @Test fun `kisaltmayla arama`() {
        assertEquals("istanbul-teknik-universitesi", first("itu"))
        assertEquals("istanbul-teknik-universitesi", first("İTÜ"))
        assertEquals("orta-dogu-teknik-universitesi", first("odtú"))
        assertEquals("orta-dogu-teknik-universitesi", first("ODTÜ"))
        assertEquals("orta-dogu-teknik-universitesi", first("metu"))
        assertEquals("bogazici-universitesi", first("boun"))
        assertEquals("yildiz-teknik-universitesi", first("ytü"))
        assertEquals("dokuz-eylul-universitesi", first("deu"))
        assertEquals("izmir-yuksek-teknoloji-enstitusu", first("iyte"))
        assertEquals("tobb-ekonomi-ve-teknoloji-universitesi", first("tobb etü"))
        assertEquals("istanbul-universitesi-cerrahpasa", first("iüc"))
        assertEquals("mimar-sinan-guzel-sanatlar-universitesi", first("msgsü"))
        assertEquals("canakkale-onsekiz-mart-universitesi", first("çomü"))
        assertEquals("ihsan-dogramaci-bilkent-universitesi", first("bilkent"))
    }

    @Test fun `ayni kisaltmada bilinen universite once gelir`() {
        val r = catalog.searchUniversities("itu").map { it.id }
        assertEquals("istanbul-teknik-universitesi", r.first())
        assertFalse("iskenderun-teknik-universitesi" in r)   // kısaltması İSTE
        assertTrue(catalog.searchUniversities("iste").first().id == "iskenderun-teknik-universitesi")
        assertEquals("İTİCÜ", catalog.university("istanbul-ticaret-universitesi")!!.shortName)
    }

    @Test fun `bas harf kisaltmasi`() {
        assertEquals("İTÜ", initialsOf("İstanbul Teknik Üniversitesi"))
        assertEquals("ODTÜ", initialsOf("Orta Doğu Teknik Üniversitesi"))
        assertEquals("İÜC", initialsOf("İstanbul Üniversitesi-Cerrahpaşa"))
        assertEquals("GİBTÜ", initialsOf("Gaziantep İslam Bilim ve Teknoloji Üniversitesi"))
    }

    @Test fun `isim ve sehir aramasi hala calisir, devlet filtresi uygulanir`() {
        assertTrue(catalog.searchUniversities("trabzon").any { it.id == "karadeniz-teknik-universitesi" })
        assertTrue(catalog.searchUniversities("istanbul teknik").first().id == "istanbul-teknik-universitesi")
        assertTrue(catalog.searchUniversities("ku", UniversityType.DEVLET).none { it.type == UniversityType.VAKIF })
        assertEquals(catalog.universities.size, catalog.searchUniversities("  ").size)
    }

    @Test fun `bolum kisaltmasi`() {
        val odtu = catalog.university("orta-dogu-teknik-universitesi")!!
        val gazi = catalog.university("gazi-universitesi")!!
        fun first(u: com.yourfutureposition.data.University, q: String) =
            catalog.searchPrograms(catalog.programsFor(u), q).first().department.id
        assertEquals("yonetim-bilisim-sistemleri", first(gazi, "ybs"))
        assertEquals("bilgisayar-muhendisligi", first(odtu, "ceng"))
        assertEquals("rehberlik-ve-psikolojik-danismanlik", first(gazi, "pdr"))
    }
}
