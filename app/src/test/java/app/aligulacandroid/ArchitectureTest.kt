package app.aligulacandroid

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Layering rules, read from the import lists so no extra tooling is needed. Screens and
 * ViewModels (`ui`) are meant to see the repository and their own UI models; the network client,
 * the database and the wire and row types behind them belong to `data`.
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
    fun uiDoesNotTouchTheClientOrTheDatabase() {
        val forbidden = setOf(
            "$APP.data.api.AligulacApi", // the HTTP client; page sizes are in data.repository.PageSize
            "$APP.data.api.HttpTransport",
            "$APP.data.api.OkHttpTransport",
            "$APP.data.repository.toEntity", // DTO to row mapping is the repository's business
            "$APP.data.db.CacheDao",
            "$APP.data.db.AligulacAndroidDatabase",
        )
        val offenders = importsOf("ui").filter { (_, imported) ->
            imported in forbidden || imported.startsWith("okhttp3.") || imported.startsWith("androidx.room3.")
        }
        assertEquals(emptyList<Pair<String, String>>(), offenders)
    }

    @Test
    fun lowerLayersDoNotImportTheUi() {
        val offenders = (importsOf("data") + importsOf("domain")).filter { (_, imported) ->
            imported.startsWith("$APP.ui.")
        }
        assertEquals(emptyList<Pair<String, String>>(), offenders)
    }

    @Test
    fun domainDependsOnNothingElseInTheApp() {
        val offenders = importsOf("domain").filter { (_, imported) ->
            imported.startsWith("$APP.") && !imported.startsWith("$APP.domain.")
        }
        assertEquals(emptyList<Pair<String, String>>(), offenders)
    }

    /**
     * The UI layer still imports wire models (`data.api`) and Room rows (`data.db`) in the places
     * listed in [KNOWN_LEAKS]. Those are known debt: the repository hands out DTOs and entities
     * instead of UI-neutral models. This keeps the list from growing, and from going stale.
     */
    @Test
    fun uiImportsOfWireAndRowTypesDoNotGrow() {
        val actual = importsOf("ui")
            .filter { (_, imported) -> imported.startsWith("$APP.data.db.") || imported.startsWith("$APP.data.api.") }
            .map { (path, imported) -> "$path -> ${imported.removePrefix("$APP.")}" }
            .toSet()
        val added = actual - KNOWN_LEAKS
        val fixed = KNOWN_LEAKS - actual
        assertTrue("New ui -> data.api / data.db imports; map them in the repository or ui.model instead: $added", added.isEmpty())
        assertTrue("These leaks are gone; delete them from KNOWN_LEAKS: $fixed", fixed.isEmpty())
    }

    private companion object {
        const val APP = "app.aligulacandroid"

        val KNOWN_LEAKS = setOf(
        "ui/calendar/CalendarViewModel.kt -> data.api.AligulacApiException",
        "ui/event/EventViewModel.kt -> data.api.AligulacApiException",
        "ui/event/EventViewModel.kt -> data.api.nextPageQuery",
        "ui/h2h/HeadToHeadViewModel.kt -> data.api.AligulacApiException",
        "ui/h2h/HeadToHeadViewModel.kt -> data.api.nextPageQuery",
        "ui/model/UiModels.kt -> data.api.AligulacApiException",
        "ui/model/UiModels.kt -> data.api.EventDto",
        "ui/model/UiModels.kt -> data.api.H2HPlayerDto",
        "ui/model/UiModels.kt -> data.api.HeadToHeadDto",
        "ui/model/UiModels.kt -> data.api.MatchDto",
        "ui/model/UiModels.kt -> data.api.MatchPredictionDto",
        "ui/model/UiModels.kt -> data.api.ResultsByDateDto",
        "ui/model/UiModels.kt -> data.db.MatchEntity",
        "ui/model/UiModels.kt -> data.db.PlayerEntity",
        "ui/model/UiModels.kt -> data.db.RankingEntryEntity",
        "ui/model/UiModels.kt -> data.db.TeamEntity",
        "ui/model/UiModels.kt -> data.db.TeamMemberEntity",
        "ui/model/UiModels.kt -> data.db.TeamRankingEntryEntity",
        "ui/predict/PredictModels.kt -> data.api.EnteredResult",
        "ui/predict/PredictModels.kt -> data.api.GroupPredictionDto",
        "ui/predict/PredictModels.kt -> data.api.PredictionFormat",
        "ui/predict/PredictViewModel.kt -> data.api.AligulacApiException",
        "ui/predict/PredictViewModel.kt -> data.api.EnteredResult",
        "ui/rankings/RankingsViewModel.kt -> data.db.PeriodEntity",
        "ui/results/ResultsViewModel.kt -> data.api.AligulacApiException",
        "ui/search/SearchViewModel.kt -> data.api.AligulacApiException",
        "ui/search/SearchViewModel.kt -> data.api.SearchResultDto",
        "ui/teams/TeamRankingsScreen.kt -> data.api.TeamSort",
        "ui/teams/TeamRankingsViewModel.kt -> data.api.TeamSort",
        )
    }
}
