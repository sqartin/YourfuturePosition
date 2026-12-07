package com.yourfutureposition

import com.yourfutureposition.data.Catalog
import java.io.File

object TestCatalog {
    val catalog: Catalog by lazy {
        val assets = listOf("src/main/assets", "app/src/main/assets").map(::File).first { it.isDirectory }
        Catalog.parse(
            File(assets, "universities.json").readText(),
            File(assets, "departments.json").readText(),
            File(assets, "programs.json").readText(),
        )
    }
}
