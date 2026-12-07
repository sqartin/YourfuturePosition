package com.yourfutureposition.data

import kotlinx.serialization.json.Json
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Üniversite + bölüm kataloğu. Veri JSON'dan gelir, böylece resmi veriyle değiştirilebilir. */
class Catalog(
    val universities: List<University>,
    val dataset: DepartmentDataset,
) {
    private val groupsById = dataset.groups.associateBy { it.id }
    private val departmentsById = dataset.departments.associateBy { it.id }

    val departments: List<Department> get() = dataset.departments
    val meta: DatasetMeta get() = dataset.meta

    fun group(department: Department): FieldGroup =
        groupsById[department.group] ?: error("Bilinmeyen grup: ${department.group}")

    fun department(id: String): Department? = departmentsById[id]
    fun university(id: String): University? = universities.firstOrNull { it.id == id }

    /** Bölümün tam (grup + bölüm birleşik) profili. */
    fun profileOf(department: Department): Profile =
        department.profile.overriding(group(department).profile)

    fun rolesOf(department: Department): List<String> =
        department.roles.ifEmpty { group(department).roles }

    /** Üniversitede okunabilecek bölümler, Türkçe alfabetik sırada. */
    fun programsFor(university: University): List<Department> {
        val list = university.programs?.mapNotNull { departmentsById[it] }
            ?: departments.filter { isOffered(university, it) }
        return list.sortedWith(compareBy(turkishCollator) { it.name })
    }

    fun isOffered(university: University, department: Department): Boolean {
        university.programs?.let { return department.id in it }
        if (university.kind !in group(department).kinds) return false
        if (university.tier > department.minTier) return false
        if (department.devletOnly && university.type != UniversityType.DEVLET) return false
        return true
    }

    /**
     * Üniversite arama. Sıralama: kısaltması tam eşleşenler (ör. "itu" -> İTÜ), kısaltması
     * sorguyla başlayanlar, sonra ad/şehir eşleşmeleri.
     */
    fun searchUniversities(query: String, type: UniversityType? = null): List<University> {
        val candidates = universities.filter { type == null || it.type == type }
        return rankedSearch(candidates, query, { it.searchKeys() }, { "${it.name} ${it.city}" }) { it.tier }
    }

    /** Bölüm arama: kısaltma ("YBS", "PDR") veya ad/fakülte. */
    fun searchPrograms(programs: List<Department>, query: String): List<Department> =
        rankedSearch(programs, query, { d -> d.aliases.map { it.compactKey() } }, { "${it.name} ${it.faculty}" })

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        val turkishCollator: Collator = Collator.getInstance(Locale("tr", "TR"))

        fun parse(universitiesJson: String, departmentsJson: String): Catalog {
            val unis = json.decodeFromString<List<University>>(universitiesJson)
                .sortedWith(compareBy(turkishCollator) { it.name })
            val ds = json.decodeFromString<DepartmentDataset>(departmentsJson)
            return Catalog(unis, ds)
        }
    }
}

private val TR = Locale("tr", "TR")
private val COMBINING_MARKS = Regex("\\p{Mn}+")

/**
 * Türkçe karakter ve aksanlardan bağımsız arama anahtarı:
 * "Boğaziçi" -> "bogazici", "ODTÜ" / "odtú" / "odtu" -> "odtu".
 */
fun String.searchKey(): String {
    val lower = lowercase(TR).replace('ı', 'i')
    return COMBINING_MARKS.replace(Normalizer.normalize(lower, Normalizer.Form.NFD), "")
}

/** Boşluk ve noktalama olmadan anahtar: "TOBB ETÜ" -> "tobbetu", "İ.T.Ü." -> "itu". */
fun String.compactKey(): String = searchKey().filter { it.isLetterOrDigit() }

/** Adın baş harfleri ("ve" hariç): "İstanbul Teknik Üniversitesi" -> "İTÜ". */
fun initialsOf(name: String): String = name.split(' ', '-')
    .filter { it.isNotBlank() && it.lowercase(TR) != "ve" }
    .joinToString("") { it.first().toString() }

/** Listede gösterilen kısaltma. */
val University.shortName: String get() = abbreviation ?: initialsOf(name)

fun University.searchKeys(): List<String> = (listOf(shortName) + aliases).map { it.compactKey() }.distinct()

private fun <T> rankedSearch(
    items: List<T>,
    query: String,
    keys: (T) -> List<String>,
    text: (T) -> String,
    /** Kısaltma eşleşmelerinde öncelik (küçük olan önce); ör. aynı kısaltmada bilinen üniversite. */
    priority: (T) -> Int = { 0 },
): List<T> {
    if (query.isBlank()) return items
    val q = query.compactKey()
    val exact = ArrayList<T>()
    val prefix = ArrayList<T>()
    val other = ArrayList<T>()
    for (item in items) {
        val k = keys(item)
        when {
            q.isNotEmpty() && q in k -> exact += item
            q.length >= 2 && k.any { it.startsWith(q) } -> prefix += item
            text(item).matchesQuery(query) -> other += item
        }
    }
    return exact.sortedBy(priority) + prefix.sortedBy(priority) + other
}

fun String.matchesQuery(query: String): Boolean {
    val q = query.trim().searchKey()
    if (q.isEmpty()) return true
    val key = searchKey()
    return q.split(' ').filter { it.isNotBlank() }.all { key.contains(it) }
}
