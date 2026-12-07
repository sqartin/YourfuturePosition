package com.yourfutureposition

import com.yourfutureposition.data.UniversityType
import com.yourfutureposition.data.matchesQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    private val catalog = TestCatalog.catalog

    @Test fun `tum devlet ve vakif universiteleri yuklenir`() {
        assertTrue(catalog.universities.size >= 200)
        assertTrue(catalog.universities.count { it.type == UniversityType.DEVLET } >= 125)
        assertTrue(catalog.universities.count { it.type == UniversityType.VAKIF } >= 70)
        assertEquals(catalog.universities.size, catalog.universities.map { it.id }.toSet().size)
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

    @Test fun `her universitede en az bir bolum vardir`() {
        for (u in catalog.universities) assertTrue(u.name, catalog.programsFor(u).isNotEmpty())
    }

    @Test fun `program kurallari mantiklidir`() {
        val odtu = catalog.university("orta-dogu-teknik-universitesi")!!
        val itu = catalog.university("istanbul-teknik-universitesi")!!
        val koc = catalog.university("koc-universitesi")!!
        val hakkari = catalog.university("hakkari-universitesi")!!
        val bilgisayar = catalog.department("bilgisayar-muhendisligi")!!
        val tip = catalog.department("tip")!!
        val veteriner = catalog.department("veteriner-hekimlik")!!

        assertTrue(catalog.isOffered(odtu, bilgisayar))
        assertFalse(catalog.isOffered(itu, tip))          // teknik üniversite
        assertFalse(catalog.isOffered(hakkari, tip))      // yeni/küçük üniversite
        assertTrue(catalog.isOffered(koc, tip))
        assertFalse(catalog.isOffered(koc, veteriner))    // vakıfta veteriner yok
    }

    @Test fun `arama turkce karakterden bagimsizdir`() {
        assertTrue("Boğaziçi Üniversitesi".matchesQuery("bogazici"))
        assertTrue("İstanbul Teknik Üniversitesi".matchesQuery("istanbul teknik"))
        assertTrue("Orta Doğu Teknik Üniversitesi".matchesQuery("ODTÜ".let { "orta dogu" }))
        assertFalse("Ege Üniversitesi".matchesQuery("marmara"))
    }
}
