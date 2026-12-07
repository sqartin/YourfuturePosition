package com.yourfutureposition.data

import kotlinx.serialization.json.Json
import java.text.Collator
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

/** Türkçe karakterlerden bağımsız arama ("bogazici" -> "Boğaziçi"). */
fun String.searchKey(): String = lowercase(Locale("tr", "TR"))
    .replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i').replace('ö', 'o')
    .replace('ş', 's').replace('ü', 'u').replace('â', 'a').replace('î', 'i').replace('û', 'u')

fun String.matchesQuery(query: String): Boolean {
    val q = query.trim().searchKey()
    if (q.isEmpty()) return true
    val key = searchKey()
    return q.split(' ').filter { it.isNotBlank() }.all { key.contains(it) }
}
