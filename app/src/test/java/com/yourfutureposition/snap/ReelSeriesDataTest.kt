package com.yourfutureposition.snap

import com.yourfutureposition.TestCatalog
import com.yourfutureposition.domain.ProjectionEngine
import com.yourfutureposition.domain.Stage
import com.yourfutureposition.ui.screens.formatEur
import com.yourfutureposition.ui.screens.formatPercent
import com.yourfutureposition.ui.screens.formatTry
import org.junit.Test
import java.io.File

/**
 * Tanıtım videolarındaki yazılar için rakamları uygulamanın kendi hesabından ve kendi biçimlendirmesiyle
 * `app/build/reel-series/data.json` dosyasına yazar. Böylece videodaki yazı ile telefonda görünen rakam hep aynıdır.
 */
class ReelSeriesDataTest {
    private val cat = TestCatalog.catalog
    private val engine = ProjectionEngine(cat)

    private fun case(university: String, department: String, age: Int, stage: Stage, horizon: Int): String {
        val p = engine.project(cat.program(university, department)!!, age, stage, horizon)
        val shares = p.shares.joinToString(",") { "\"${it.outcome.name}\":\"${formatPercent(it.probability)}\"" }
        val salaries = p.shares.filter { it.salary != null }.joinToString(",") {
            val s = it.salary!!
            "\"${it.outcome.name}\":\"${if (s.currency == "TRY") formatTry(s.median) else formatEur(s.median)}\""
        }
        val income = p.expectedMonthlyIncome
        return "{\"top\":\"${p.mostLikely.outcome.name}\",\"shares\":{$shares},\"salaries\":{$salaries}," +
            "\"income\":${income ?: "null"},\"incomeText\":\"${income?.let(::formatTry) ?: ""}\"}"
    }

    @Test fun write() {
        val prep = Stage.Preparing
        val entries = listOf(
            "tip" to case("hacettepe-universitesi", "tip", 18, prep, 10),
            "hukuk" to case("ankara-universitesi", "hukuk", 18, prep, 10),
            "bilgisayar" to case("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi", 18, prep, 10),
            "isletme" to case("istanbul-universitesi", "isletme", 18, prep, 10),
            "ogretmenlik" to case("gazi-universitesi", "sinif-ogretmenligi", 18, prep, 10),
            "psikoloji8" to case("istanbul-universitesi", "psikoloji", 18, prep, 8),
            "quiz" to case("orta-dogu-teknik-universitesi", "bilgisayar-muhendisligi", 23, Stage.Graduate(0), 5),
            "eczacilik8" to case("hacettepe-universitesi", "eczacilik", 18, prep, 8),
        ) + listOf(1, 3, 6, 10).map { "ogretmen$it" to case("gazi-universitesi", "sinif-ogretmenligi", 22, Stage.Student(4), it) } +
            listOf(1, 3, 5).map { "mezun$it" to case("istanbul-universitesi", "isletme", 23, Stage.Graduate(0), it) }
        val out = File("build/reel-series/data.json")
        out.parentFile.mkdirs()
        out.writeText(entries.joinToString(",\n", "{\n", "\n}\n") { (k, v) -> "\"$k\":$v" })
    }
}
