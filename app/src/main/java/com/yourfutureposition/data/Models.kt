package com.yourfutureposition.data

import kotlinx.serialization.Serializable

@Serializable
enum class UniversityType { DEVLET, VAKIF }

@Serializable
data class University(
    val id: String,
    /** YÖK Atlas üniversite kimliği. */
    val yokId: Long? = null,
    val name: String,
    /** Yaygın kısaltma (ör. "TOBB ETÜ"); yoksa adın baş harflerinden üretilir. */
    val abbreviation: String? = null,
    /** Ek arama anahtarları (ör. "METU", "BOUN"). */
    val aliases: List<String> = emptyList(),
    val city: String,
    val type: UniversityType,
    /** Seçicilik düzeyi 1 (en seçici) – 4; YÖK Atlas başarı sıralarından hesaplanır. */
    val tier: Int,
)

/**
 * Bir alanın mezun profili. Tüm alanlar null olabilir: bölüm profili, grup profilinin
 * üzerine yazılır (bkz. [overriding]).
 */
@Serializable
data class Profile(
    /** Mezuniyetten sonraki ilk yıl işsiz/iş arayan oranı. */
    val unemploymentStart: Double? = null,
    /** Uzun vadede (6+ yıl) işsiz oranı. */
    val unemploymentLongRun: Double? = null,
    // Uzun vadeli çalışma dağılımı (göreli ağırlıklar; normalize edilir).
    val kamu: Double? = null,
    val kurumsal: Double? = null,
    val kobi: Double? = null,
    val serbest: Double? = null,
    val yurtdisi: Double? = null,
    val akademi: Double? = null,
    // Mezuniyetteki aylık NET medyan maaş (referans yıl TL'si).
    val salaryKamu: Int? = null,
    val salaryKurumsal: Int? = null,
    val salaryKobi: Int? = null,
    val salarySerbest: Int? = null,
    val salaryAkademi: Int? = null,
    val salaryYurtdisiEur: Int? = null,
    /** Özel sektörde deneyim yılı başına reel maaş artışı. */
    val growth: Double? = null,
) {
    fun overriding(base: Profile) = Profile(
        unemploymentStart ?: base.unemploymentStart,
        unemploymentLongRun ?: base.unemploymentLongRun,
        kamu ?: base.kamu,
        kurumsal ?: base.kurumsal,
        kobi ?: base.kobi,
        serbest ?: base.serbest,
        yurtdisi ?: base.yurtdisi,
        akademi ?: base.akademi,
        salaryKamu ?: base.salaryKamu,
        salaryKurumsal ?: base.salaryKurumsal,
        salaryKobi ?: base.salaryKobi,
        salarySerbest ?: base.salarySerbest,
        salaryAkademi ?: base.salaryAkademi,
        salaryYurtdisiEur ?: base.salaryYurtdisiEur,
        growth ?: base.growth,
    )
}

@Serializable
data class FieldGroup(
    val id: String,
    val name: String,
    val profile: Profile,
    val roles: List<String> = emptyList(),
)

/** Bir bölüm (YÖK Atlas program grubu, ör. "Bilgisayar Mühendisliği"). */
@Serializable
data class Department(
    val id: String,
    val yokGroupId: Long? = null,
    val name: String,
    /** En sık görülen fakülte adı. */
    val faculty: String,
    val group: String,
    val years: Int = 4,
    /** Puan türü: SAY, EA, SÖZ, DİL. */
    val scoreType: String? = null,
    /** Arama için kısaltmalar (ör. "YBS", "PDR"). */
    val aliases: List<String> = emptyList(),
    val profile: Profile = Profile(),
    val roles: List<String> = emptyList(),
)

/** YÖK Atlas'taki tek bir tercih kodu (dil / burs / kampüs varyantı). */
@Serializable
data class ProgramVariant(
    /** ÖSYM program (kılavuz) kodu. */
    val code: Long,
    val name: String,
    val language: String? = null,
    val quota: Int = 0,
    val scholarship: String? = null,
    /** Programın ana fakültesinden farklıysa. */
    val faculty: String? = null,
    /** Üniversitenin şehrinden farklıysa (ör. başka il kampüsü). */
    val city: String? = null,
    /** Son yerleştirmedeki en küçük puan. */
    val minScore: Double? = null,
    /** Son yerleştirmedeki başarı sırası. */
    val rank: Int? = null,
    /** Yıllık öğrenim ücreti (TL, vakıf). */
    val fee: Long? = null,
) {
    val yokAtlasUrl: String get() = "https://yokatlas.yok.gov.tr/detay/$code"
}

/** Bir üniversitedeki bir bölüm. */
@Serializable
data class ProgramInfo(
    val university: String,
    val department: String,
    val faculty: String,
    val years: Int,
    val scoreType: String? = null,
    /** Programın bölüm içindeki seçicilik düzeyi (1–4). */
    val tier: Int,
    val variants: List<ProgramVariant>,
)

/** Çözülmüş program: üniversite + bölüm + YÖK Atlas bilgileri. */
data class Program(val university: University, val department: Department, val info: ProgramInfo) {
    val totalQuota: Int get() = info.variants.sumOf { it.quota }
    /** En yüksek taban puanlı (en iyi başarı sıralı) varyant. */
    val topVariant: ProgramVariant? get() = info.variants.filter { it.rank != null }.minByOrNull { it.rank!! }
}

@Serializable
data class DatasetMeta(
    val version: Int,
    val source: String = "",
    val referenceYear: Int,
    val currency: String,
    val eurTry: Double,
    val dataQuality: String,
    val note: String,
)

@Serializable
data class DepartmentDataset(
    val meta: DatasetMeta,
    val groups: List<FieldGroup>,
    val departments: List<Department>,
)
