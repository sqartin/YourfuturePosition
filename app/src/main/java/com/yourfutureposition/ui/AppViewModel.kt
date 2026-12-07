package com.yourfutureposition.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.Program
import com.yourfutureposition.data.University
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.domain.ProjectionEngine
import com.yourfutureposition.domain.Stage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { PROFILE, UNIVERSITY, DEPARTMENT, RESULT }
enum class StageType { PREPARING, STUDENT, GRADUATE }

/** Android ViewModel: yalnızca kataloğu arka planda yükler; ekran durumu [AppState]'tedir. */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val state = AppState()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.Default) {
                val assets = app.assets
                fun read(name: String) = assets.open(name).bufferedReader().use { it.readText() }
                Catalog.parse(read("universities.json"), read("departments.json"), read("programs.json"))
            }
            state.useCatalog(loaded)
        }
    }
}

/** Uygulamanın tüm ekran durumu (Android'e bağımlı değil; testlerde doğrudan kullanılabilir). */
class AppState {

    /** Katalog (~3 MB JSON) arka planda yüklenir; yüklenene kadar null. */
    var catalog by mutableStateOf<Catalog?>(null)
        private set
    private var engine: ProjectionEngine? = null

    fun useCatalog(c: Catalog) {
        catalog = c
        engine = ProjectionEngine(c)
    }

    var screen by mutableStateOf(Screen.PROFILE)
        private set

    /** Son gezinmenin yönü (ekran geçiş animasyonu için). */
    var navigatingBack by mutableStateOf(false)
        private set

    private fun go(to: Screen) {
        navigatingBack = to.ordinal < screen.ordinal
        screen = to
    }

    /** Optik formdaki gibi basamak basamak yaş: onlar ve birler. */
    var ageTens by mutableStateOf<Int?>(null)
    var ageOnes by mutableStateOf<Int?>(null)

    var stageType by mutableStateOf(StageType.PREPARING)
    var grade by mutableIntStateOf(1)
    var gradYearsAgo by mutableIntStateOf(0)
    var horizon by mutableIntStateOf(5)

    var university by mutableStateOf<University?>(null)
        private set
    var program by mutableStateOf<Program?>(null)
        private set

    val age: Int?
        get() {
            val t = ageTens ?: return null
            val o = ageOnes ?: return null
            return (t * 10 + o).takeIf { it in MIN_AGE..MAX_AGE }
        }

    fun setAge(value: Int) {
        ageTens = value / 10
        ageOnes = value % 10
    }

    val stage: Stage
        get() = when (stageType) {
            StageType.PREPARING -> Stage.Preparing
            StageType.STUDENT -> Stage.Student(grade)
            StageType.GRADUATE -> Stage.Graduate(gradYearsAgo)
        }

    fun goToUniversity() { if (age != null) go(Screen.UNIVERSITY) }

    fun selectUniversity(u: University) {
        if (university?.id != u.id) program = null
        university = u
        go(Screen.DEPARTMENT)
    }

    fun selectProgram(p: Program) {
        program = p
        // Bölüm süresi seçilen sınıftan kısaysa sınıfı düzelt (ör. 6. sınıf -> 4 yıllık bölüm).
        if (grade > p.info.years) grade = p.info.years
        go(Screen.RESULT)
    }

    fun editProfile() { go(Screen.PROFILE) }

    /** Geri tuşu; ilk ekranda false döner (uygulama kapanır). */
    fun back(): Boolean {
        go(
            when (screen) {
                Screen.PROFILE -> return false
                Screen.UNIVERSITY -> Screen.PROFILE
                Screen.DEPARTMENT -> Screen.UNIVERSITY
                Screen.RESULT -> Screen.DEPARTMENT
            },
        )
        return true
    }

    /** Ekran görüntüsü testleri ve önizlemeler için doğrudan bir ekrana geç. */
    fun showForPreview(university: University?, program: Program?, screen: Screen) {
        this.university = university
        this.program = program
        this.screen = screen
    }

    fun projection(): Projection? {
        val p = program ?: return null
        val a = age ?: return null
        return engine?.project(p, a, stage, horizon)
    }

    fun timeline(): List<Projection> {
        val p = program ?: return emptyList()
        val a = age ?: return emptyList()
        return engine?.timeline(p, a, stage, MAX_HORIZON).orEmpty()
    }

    companion object {
        const val MIN_AGE = 14
        const val MAX_AGE = 65
        const val MAX_HORIZON = 10
    }
}
