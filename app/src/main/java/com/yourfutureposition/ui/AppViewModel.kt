package com.yourfutureposition.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.yourfutureposition.data.Catalog
import com.yourfutureposition.data.Department
import com.yourfutureposition.data.University
import com.yourfutureposition.domain.Projection
import com.yourfutureposition.domain.ProjectionEngine
import com.yourfutureposition.domain.Stage

enum class Screen { PROFILE, UNIVERSITY, DEPARTMENT, RESULT }
enum class StageType { PREPARING, STUDENT, GRADUATE }

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val catalog: Catalog by lazy {
        val assets = app.assets
        Catalog.parse(
            assets.open("universities.json").bufferedReader().use { it.readText() },
            assets.open("departments.json").bufferedReader().use { it.readText() },
        )
    }
    private val engine by lazy { ProjectionEngine(catalog) }

    var screen by mutableStateOf(Screen.PROFILE)
        private set

    var ageText by mutableStateOf("")
    var stageType by mutableStateOf(StageType.PREPARING)
    var grade by mutableIntStateOf(1)
    var gradYearsAgo by mutableIntStateOf(0)
    var horizon by mutableIntStateOf(5)

    var university by mutableStateOf<University?>(null)
        private set
    var department by mutableStateOf<Department?>(null)
        private set

    val age: Int? get() = ageText.toIntOrNull()?.takeIf { it in MIN_AGE..MAX_AGE }

    val stage: Stage
        get() = when (stageType) {
            StageType.PREPARING -> Stage.Preparing
            StageType.STUDENT -> Stage.Student(grade)
            StageType.GRADUATE -> Stage.Graduate(gradYearsAgo)
        }

    fun goToUniversity() { if (age != null) screen = Screen.UNIVERSITY }

    fun selectUniversity(u: University) {
        university = u
        if (department?.let { catalog.isOffered(u, it) } != true) department = null
        screen = Screen.DEPARTMENT
    }

    fun selectDepartment(d: Department) {
        department = d
        // Bölüm süresi seçilen sınıftan kısaysa sınıfı düzelt (ör. 6. sınıf -> 4 yıllık bölüm).
        if (grade > d.years) grade = d.years
        screen = Screen.RESULT
    }

    fun editProfile() { screen = Screen.PROFILE }

    /** Geri tuşu; ilk ekranda false döner (uygulama kapanır). */
    fun back(): Boolean {
        screen = when (screen) {
            Screen.PROFILE -> return false
            Screen.UNIVERSITY -> Screen.PROFILE
            Screen.DEPARTMENT -> Screen.UNIVERSITY
            Screen.RESULT -> Screen.DEPARTMENT
        }
        return true
    }

    fun projection(): Projection? {
        val u = university ?: return null
        val d = department ?: return null
        val a = age ?: return null
        return engine.project(u, d, a, stage, horizon)
    }

    fun timeline(): List<Projection> {
        val u = university ?: return emptyList()
        val d = department ?: return emptyList()
        val a = age ?: return emptyList()
        return engine.timeline(u, d, a, stage, MAX_HORIZON)
    }

    companion object {
        const val MIN_AGE = 14
        const val MAX_AGE = 65
        const val MAX_HORIZON = 10
    }
}
