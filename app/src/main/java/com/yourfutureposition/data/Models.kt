package com.yourfutureposition.data

import kotlinx.serialization.Serializable

@Serializable
enum class UniversityType { DEVLET, VAKIF }

/** Üniversitenin ağırlıklı alanı; hangi bölümlerin açık olduğunu belirler. */
@Serializable
enum class UniversityKind { GENEL, TEKNIK, SAGLIK, SANAT, SOSYAL }

@Serializable
data class University(
    val id: String,
    val name: String,
    /** Yaygın kısaltma (ör. "TOBB ETÜ"); yoksa adın baş harflerinden üretilir. */
    val abbreviation: String? = null,
    /** Ek arama anahtarları (ör. "METU", "BOUN"). */
    val aliases: List<String> = emptyList(),
    val city: String,
    val type: UniversityType,
    val kind: UniversityKind,
    /** 1 = en yüksek tercih edilen / en güçlü mezun ağı, 4 = yeni / küçük. */
    val tier: Int,
    /** Gerçek program listesi biliniyorsa bölüm id'leri; null ise kurallarla türetilir. */
    val programs: List<String>? = null,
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
    val kinds: List<UniversityKind>,
    val profile: Profile,
    val roles: List<String> = emptyList(),
)

@Serializable
data class Department(
    val id: String,
    val name: String,
    val faculty: String,
    val group: String,
    val years: Int = 4,
    /** Bu bölümü açabilecek en yüksek tier numarası (ör. Tıp için 3). */
    val minTier: Int = 4,
    val devletOnly: Boolean = false,
    /** Arama için kısaltmalar (ör. "YBS", "PDR"). */
    val aliases: List<String> = emptyList(),
    val profile: Profile = Profile(),
    val roles: List<String> = emptyList(),
)

@Serializable
data class DatasetMeta(
    val version: Int,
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
