package com.yourfutureposition

import com.yourfutureposition.domain.Outcome
import com.yourfutureposition.domain.ProjectionEngine
import com.yourfutureposition.domain.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectionEngineTest {
    private val catalog = TestCatalog.catalog
    private val engine = ProjectionEngine(catalog)
    private fun program(u: String, d: String) = catalog.program(u, d) ?: error("$u/$d yok")
    private val odtuCeng = program("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi")
    private val odtuIsletme = program("orta-dogu-teknik-universitesi", "isletme")

    /** En az seçici (tier 4) İşletme programı. */
    private val smallIsletme = catalog.universities.asSequence()
        .mapNotNull { catalog.program(it.id, "isletme") }
        .first { it.info.tier == 4 }

    @Test fun `tum programlar icin olasiliklar 1 eder`() {
        for (u in catalog.universities) for (p in catalog.programsFor(u)) for (h in listOf(1, 5, 10)) {
            val proj = engine.project(p, 20, Stage.Graduate(0), h)
            assertEquals("${u.id}/${p.department.id}", 1.0, proj.shares.sumOf { it.probability }, 1e-9)
            assertTrue(proj.shares.all { it.probability in 0.0..1.0 })
        }
    }

    @Test fun `mezuniyetten once ogrenci gorunur`() {
        val p = engine.project(odtuCeng, 17, Stage.Preparing, 3)
        assertEquals(1.0, p.probabilityOf(Outcome.OGRENCI), 1e-9)
        assertNull(p.expectedMonthlyIncome)
        assertTrue(p.yearsSinceGraduation < 0)
    }

    @Test fun `mezuniyet suresi asamaya ve gercek ogrenim suresine gore hesaplanir`() {
        assertEquals(5, ProjectionEngine.yearsUntilGraduation(17, Stage.Preparing, 4))
        assertEquals(6, ProjectionEngine.yearsUntilGraduation(16, Stage.Preparing, 4))
        assertEquals(1, ProjectionEngine.yearsUntilGraduation(21, Stage.Student(4), 4))
        assertEquals(-2, ProjectionEngine.yearsUntilGraduation(25, Stage.Graduate(2), 4))
        val tip = program("hacettepe-universitesi", "tip")
        assertEquals(6, ProjectionEngine.yearsUntilGraduation(21, Stage.Student(1), tip.info.years))
    }

    @Test fun `issizlik zamanla azalir, kamu payi artar`() {
        val early = engine.project(smallIsletme, 22, Stage.Graduate(0), 1)
        val late = engine.project(smallIsletme, 22, Stage.Graduate(0), 10)
        assertTrue(early.probabilityOf(Outcome.ISSIZ) > late.probabilityOf(Outcome.ISSIZ))
        assertTrue(early.probabilityOf(Outcome.KAMU) < late.probabilityOf(Outcome.KAMU))
    }

    @Test fun `secici program daha dusuk issizlik ve daha yuksek maas verir`() {
        assertTrue(odtuIsletme.info.tier < smallIsletme.info.tier)
        val top = engine.project(odtuIsletme, 22, Stage.Graduate(0), 5)
        val small = engine.project(smallIsletme, 22, Stage.Graduate(0), 5)
        assertTrue(top.probabilityOf(Outcome.ISSIZ) < small.probabilityOf(Outcome.ISSIZ))
        assertTrue(top.expectedMonthlyIncome!! > small.expectedMonthlyIncome!!)
    }

    @Test fun `maaslar deneyimle artar ve aralik sirasi dogrudur`() {
        val y1 = engine.project(odtuCeng, 22, Stage.Graduate(0), 1)
        val y8 = engine.project(odtuCeng, 22, Stage.Graduate(0), 8)
        val s1 = y1.shares.first { it.outcome == Outcome.KURUMSAL }.salary!!
        val s8 = y8.shares.first { it.outcome == Outcome.KURUMSAL }.salary!!
        assertTrue(s8.median > s1.median)
        assertTrue(s1.low < s1.median && s1.median < s1.high)
        val abroad = y8.shares.first { it.outcome == Outcome.YURTDISI }
        assertEquals("EUR", abroad.salary!!.currency)
        assertNotNull(abroad.salaryTryEquivalent)
        assertNull(y8.shares.first { it.outcome == Outcome.ISSIZ }.salary)
    }

    @Test fun `zaman cizelgesi 10 yil uretir`() {
        val tl = engine.timeline(odtuCeng, 18, Stage.Preparing)
        assertEquals(10, tl.size)
        assertEquals((1..10).toList(), tl.map { it.horizonYears })
    }
}
