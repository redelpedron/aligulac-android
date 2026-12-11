package app.aligulacandroid

import app.aligulacandroid.data.repository.AligulacRepository
import java.io.File
import java.lang.reflect.Modifier
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Layering rules. The import rules read the import lists under src/main, so no extra tooling is
 * needed; the repository rule uses reflection, since a type can reach a screen by inference
 * without any import.
 *
 *     ui  ->  data.repository (its public API)  ->  data.api, data.db
 *      \________________ domain ________________/
 *
 * Screens and ViewModels see the repositories' public APIs and the domain models. The network
 * client, the database, the feed parser, and the wire and row types behind them belong to `data`.
 */
class ArchitectureTest {
    private val root: File = listOf("src/main/java/app/aligulacandroid", "app/src/main/java/app/aligulacandroid")
        .map(::File)
        .firstOrNull { it.isDirectory }
        ?: error("main sources not found from ${File(".").absolutePath}")

    /** (path under the package root, imported name) for every import in files below [layer]. */
    private fun importsOf(layer: String): List<Pair<String, String>> =
        File(root, layer).walkTopDown().toList()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                val path = file.relativeTo(root).invariantSeparatorsPath
                file.readLines()
                    .filter { it.startsWith("import ") }
                    .map { path to it.removePrefix("import ").substringBefore(" as ").trim() }
            }

    @Test
    fun uiSeesTheRepositoryAndNothingBehindIt() {
        val offenders = importsOf("ui").filter { (_, imported) ->
            imported.startsWith("okhttp3.") ||
                imported.startsWith("androidx.room3.") ||
                (imported.startsWith("$APP.data.") && imported !in DATA_API)
        }
        assertTrue(
            "ui may import from data only its public API ($DATA_API) and domain models, " +
                "never wire (data.api), row (data.db) or parser types: $offenders",
            offenders.isEmpty(),
        )
    }

    @Test
    fun theRepositoryHandsOutNoWireOrRowTypes() {
        val offenders = AligulacRepository::class.java.declaredMethods
            .filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic && !it.name.contains('$') }
            .flatMap { method ->
                (listOf(method.genericReturnType) + method.genericParameterTypes)
                    .map { it.typeName }
                    .filter { it.contains("$APP.data.api.") || it.contains("$APP.data.db.") }
                    .map { "${method.name}: $it" }
            }
        assertTrue(
            "AligulacRepository's public functions must use domain types, not DTOs or entities: $offenders",
            offenders.isEmpty(),
        )
    }

    @Test
    fun lowerLayersDoNotImportTheUi() {
        val offenders = (importsOf("data") + importsOf("domain")).filter { (_, imported) ->
            imported.startsWith("$APP.ui.")
        }
        assertTrue("data and domain must not depend on ui: $offenders", offenders.isEmpty())
    }

    @Test
    fun domainIsPlainKotlinAndJava() {
        val offenders = importsOf("domain").filter { (_, imported) ->
            !(imported.startsWith("java.") || imported.startsWith("kotlin."))
        }
        assertTrue("domain must not depend on the rest of the app, Android or libraries: $offenders", offenders.isEmpty())
    }

    private companion object {
        const val APP = "app.aligulacandroid"

        /**
         * What the data layer offers screens; everything else in it is for the data layer only.
         * A new entry here is a deliberate widening of the boundary, not a way to silence the test.
         */
        val DATA_API = (
            listOf("AligulacRepository", "PageSize", "RankingFilter", "RefreshResult", "hasData")
                .map { "$APP.data.repository.$it" } +
                "$APP.data.calendar.CalendarRepository" +
                listOf("AppLanguage", "Favourite", "FavouritesRepository", "ThemeMode").map { "$APP.data.settings.$it" }
            ).toSet()
    }
}
