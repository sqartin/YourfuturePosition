package com.yourfutureposition.domain

import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.Department
import com.yourfutureposition.data.Profile
import com.yourfutureposition.data.University
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/** Kullanıcının bulunduğu aşama. */
sealed interface Stage {
    /** Lisede / sınava hazırlanıyor. */
    data object Preparing : Stage
    /** Üniversitede, [grade]. sınıf (hazırlık = 0). */
    data class Student(val grade: Int) : Stage
    /** [yearsAgo] yıl önce mezun oldu (0 = bu yıl). */
    data class Graduate(val yearsAgo: Int) : Stage
}

/** Bir kişinin belli bir anda bulunabileceği durumlar. Sıra, grafik renk sırasıdır. */
enum class Outcome(val label: String, val shortLabel: String) {
    KAMU("Devlette (kamu) çalışıyor", "Kamu"),
    KURUMSAL("Kurumsal bir şirkette", "Kurumsal"),
    KOBI("Küçük / orta ölçekli işletmede", "KOBİ"),
    SERBEST("Kendi işi / serbest", "Serbest"),
    YURTDISI("Yurt dışında çalışıyor", "Yurt dışı"),
    AKADEMI("Akademi / lisansüstü", "Akademi"),
    OGRENCI("Hâlâ öğrenci", "Öğrenci"),
    ISSIZ("İşsiz / iş arıyor", "İşsiz"),
}

data class SalaryRange(val low: Int, val median: Int, val high: Int, val currency: String = "TRY")

data class OutcomeShare(
    val outcome: Outcome,
    val probability: Double,
    /** Bu durumdaki aylık net maaş aralığı; işsiz/öğrenci için null. */
    val salary: SalaryRange?,
    /** Yurt dışı maaşın TL karşılığı (medyan). */
    val salaryTryEquivalent: Int? = null,
)

data class Projection(
    val university: University,
    val department: Department,
    val horizonYears: Int,
    val ageAtHorizon: Int,
    /** Hedef anda mezuniyetin üzerinden geçen yıl; < 0 ise hâlâ öğrenci. */
    val yearsSinceGraduation: Double,
    val shares: List<OutcomeShare>,
    /** Çalışanlar arasında olasılık ağırlıklı ortalama aylık net gelir (TL). */
    val expectedMonthlyIncome: Int?,
    val roles: List<String>,
) {
    val mostLikely: OutcomeShare get() = shares.maxBy { it.probability }
    fun probabilityOf(outcome: Outcome) = shares.firstOrNull { it.outcome == outcome }?.probability ?: 0.0
}

/**
 * Tahmin modeli.
 *
 * 1. Bölüm profilini (grup + bölüm) üniversite düzeyi ve şehir etkisiyle ayarlar.
 * 2. Mezuniyet anındaki dağılımdan (yüksek işsizlik, düşük kamu payı — KPSS bekleme) uzun
 *    vadeli dağılıma üstel olarak yaklaşır: D(t) = S + (D0 - S)·e^(-t/τ).
 * 3. Maaşları deneyim yılıyla reel olarak büyütür (referans yıl TL'si).
 */
class ProjectionEngine(private val catalog: Catalog) {

    fun project(
        university: University,
        department: Department,
        age: Int,
        stage: Stage,
        horizonYears: Int,
    ): Projection {
        require(horizonYears >= 0) { "Ufuk negatif olamaz" }
        val gradIn = yearsUntilGraduation(age, stage, department)
        val t = (horizonYears - gradIn).toDouble()
        val profile = adjusted(catalog.profileOf(department), university)
        val roles = catalog.rolesOf(department)

        val shares = if (t < 0) {
            listOf(OutcomeShare(Outcome.OGRENCI, 1.0, null))
        } else {
            val dist = distributionAt(profile, t)
            dist.map { (outcome, p) ->
                val salary = salaryFor(profile, outcome, t)
                val tryEq = if (outcome == Outcome.YURTDISI && salary != null)
                    (salary.median * catalog.meta.eurTry).roundToInt() else null
                OutcomeShare(outcome, p, salary, tryEq)
            }
        }

        val employed = shares.filter { it.salary != null && it.probability > 0 }
        val employedP = employed.sumOf { it.probability }
        val expected = if (employedP > 0) {
            (employed.sumOf { it.probability * (it.salaryTryEquivalent ?: it.salary!!.median) } / employedP)
                .roundToInt()
        } else null

        return Projection(
            university = university,
            department = department,
            horizonYears = horizonYears,
            ageAtHorizon = age + horizonYears,
            yearsSinceGraduation = t,
            shares = shares,
            expectedMonthlyIncome = expected,
            roles = roles,
        )
    }

    /** 0..maxYears arası her yıl için projeksiyon (zaman çizelgesi grafiği için). */
    fun timeline(
        university: University,
        department: Department,
        age: Int,
        stage: Stage,
        maxYears: Int = 10,
    ): List<Projection> = (1..maxYears).map { project(university, department, age, stage, it) }

    companion object {
        /** Dağılımın uzun vadeye yaklaşma süresi (yıl). */
        const val TAU = 2.5
        private const val KAMU_GROWTH = 0.035
        private const val AKADEMI_GROWTH = 0.045
        private const val YURTDISI_GROWTH = 0.05
        private val BIG_CITIES = setOf("İstanbul", "Ankara", "İzmir", "Kocaeli")

        fun yearsUntilGraduation(age: Int, stage: Stage, department: Department): Int = when (stage) {
            Stage.Preparing -> max(1, 18 - age) + department.years
            is Stage.Student -> max(1, department.years - stage.grade + 1)
            is Stage.Graduate -> -stage.yearsAgo
        }
    }

    private data class Tier(val unemployment: Double, val kurumsal: Double, val yurtdisi: Double,
                            val akademi: Double, val kamu: Double, val salary: Double)

    private fun tierOf(tier: Int) = when (tier) {
        1 -> Tier(0.55, 1.30, 2.0, 1.5, 0.85, 1.22)
        2 -> Tier(0.80, 1.12, 1.3, 1.15, 0.95, 1.10)
        3 -> Tier(1.00, 1.00, 1.0, 1.0, 1.0, 1.00)
        else -> Tier(1.18, 0.82, 0.6, 0.8, 1.1, 0.93)
    }

    /** Üniversite düzeyi + şehir etkisi uygulanmış profil. */
    private fun adjusted(p: Profile, u: University): Profile {
        val tier = tierOf(u.tier)
        val city = if (u.city in BIG_CITIES) 1.10 else 1.0
        fun Double?.x(f: Double) = (this ?: 0.0) * f
        fun Int?.s(f: Double) = ((this ?: 0) * f).roundToInt()
        val salaryF = tier.salary * (if (u.city in BIG_CITIES) 1.05 else 1.0)
        return Profile(
            unemploymentStart = (p.unemploymentStart.x(tier.unemployment)).coerceIn(0.01, 0.85),
            unemploymentLongRun = (p.unemploymentLongRun.x(tier.unemployment)).coerceIn(0.005, 0.6),
            kamu = p.kamu.x(tier.kamu),
            kurumsal = p.kurumsal.x(tier.kurumsal * city),
            kobi = p.kobi.x(1.0),
            serbest = p.serbest.x(1.0),
            yurtdisi = p.yurtdisi.x(tier.yurtdisi),
            akademi = p.akademi.x(tier.akademi),
            salaryKamu = p.salaryKamu.s(1.0), // kamu maaşları üniversiteden bağımsız
            salaryKurumsal = p.salaryKurumsal.s(salaryF),
            salaryKobi = p.salaryKobi.s(salaryF),
            salarySerbest = p.salarySerbest.s(salaryF),
            salaryAkademi = p.salaryAkademi.s(1.0),
            salaryYurtdisiEur = p.salaryYurtdisiEur.s(tier.salary),
            growth = p.growth ?: 0.05,
        )
    }

    private fun employedWeights(p: Profile) = linkedMapOf(
        Outcome.KAMU to (p.kamu ?: 0.0),
        Outcome.KURUMSAL to (p.kurumsal ?: 0.0),
        Outcome.KOBI to (p.kobi ?: 0.0),
        Outcome.SERBEST to (p.serbest ?: 0.0),
        Outcome.YURTDISI to (p.yurtdisi ?: 0.0),
        Outcome.AKADEMI to (p.akademi ?: 0.0),
    )

    private fun withUnemployment(weights: Map<Outcome, Double>, u: Double): Map<Outcome, Double> {
        val total = weights.values.sum().takeIf { it > 0 } ?: 1.0
        return weights.mapValues { (_, w) -> w / total * (1 - u) } + (Outcome.ISSIZ to u)
    }

    internal fun distributionAt(p: Profile, t: Double): Map<Outcome, Double> {
        val base = employedWeights(p)
        val steady = withUnemployment(base, p.unemploymentLongRun!!)
        // Mezuniyet anı: KPSS bekleme nedeniyle kamu düşük, lisansüstü yüksek, yurt dışı henüz az.
        val startWeights = base.mapValues { (o, w) ->
            when (o) {
                Outcome.KAMU -> w * 0.45
                Outcome.AKADEMI -> w * 1.6
                Outcome.YURTDISI -> w * 0.5
                else -> w
            }
        }
        val start = withUnemployment(startWeights, p.unemploymentStart!!)
        val k = exp(-t / TAU)
        val mixed = steady.mapValues { (o, s) -> s + (start.getValue(o) - s) * k }
        val sum = mixed.values.sum()
        return mixed.mapValues { it.value / sum }
    }

    private fun salaryFor(p: Profile, o: Outcome, t: Double): SalaryRange? {
        val years = max(0.0, t)
        fun range(base: Int?, growth: Double, lowF: Double = 0.78, highF: Double = 1.32, cur: String = "TRY"): SalaryRange? {
            if (base == null || base <= 0) return null
            val med = base * (1 + growth).pow(years)
            return SalaryRange(round(med * lowF), round(med), round(med * highF), cur)
        }
        val g = p.growth ?: 0.05
        return when (o) {
            Outcome.KAMU -> range(p.salaryKamu, KAMU_GROWTH, 0.9, 1.15)
            Outcome.KURUMSAL -> range(p.salaryKurumsal, g)
            Outcome.KOBI -> range(p.salaryKobi, g * 0.8)
            Outcome.SERBEST -> range(p.salarySerbest, g * 1.15, 0.5, 1.8)
            Outcome.AKADEMI -> range(p.salaryAkademi, AKADEMI_GROWTH, 0.85, 1.2)
            Outcome.YURTDISI -> range(p.salaryYurtdisiEur, YURTDISI_GROWTH, 0.75, 1.4, "EUR")
            Outcome.OGRENCI, Outcome.ISSIZ -> null
        }
    }

    /** Okunabilirlik için 500'lük yuvarlama (EUR için 50). */
    private fun round(v: Double): Int = if (v < 20000) ((v / 50).roundToInt() * 50) else ((v / 500).roundToInt() * 500)
}
