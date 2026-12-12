package app.aligulacandroid.ui.navigation

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** A screen of the app that an aligulac.com address points to. */
sealed interface AppLink {
    data class Player(val id: Int) : AppLink

    data class Team(val id: Int) : AppLink

    data class Event(val id: Int) : AppLink

    data class Results(val date: LocalDate?) : AppLink

    /** A rankings list; [period] null for the current one. */
    data class Rankings(val period: Int?, val race: String?, val country: String?, val matchup: String?) : AppLink

    data object Periods : AppLink

    data object Teams : AppLink

    data object Transfers : AppLink

    data class Records(val tab: RecordsTab) : AppLink

    data class Earnings(val year: Int?) : AppLink

    data object Predict : AppLink

    data class Search(val query: String?) : AppLink

    data class HeadToHead(val playerA: Int, val playerB: Int) : AppLink
}

enum class RecordsTab { HALL_OF_FAME, PEAKS, HISTORY }

/**
 * Reads aligulac.com addresses (the site's own URL scheme) and writes the ones the app shares.
 * Pure Kotlin, so the mapping is unit-tested.
 */
object AligulacLinks {
    private const val SITE = "https://aligulac.com"
    private val HOSTS = setOf("aligulac.com", "www.aligulac.com")

    fun playerUrl(id: Int, tag: String) = "$SITE/players/$id-${slug(tag)}/"

    fun teamUrl(id: Int, name: String) = "$SITE/teams/$id-${slug(name)}/"

    fun eventUrl(id: Int, fullname: String) = "$SITE/results/events/$id-${slug(fullname)}/"

    fun periodUrl(id: Int) = "$SITE/periods/$id/"

    /** The site's URL-safe form of a name: spaces become dashes, slashes go. */
    private fun slug(name: String): String =
        URLEncoder.encode(name.replace(' ', '-').replace("/", ""), "UTF-8").replace("+", "%20")

    /** The screen [url] points to, or null when it isn't an aligulac.com page the app has. */
    fun parse(url: String): AppLink? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        if (uri.host?.lowercase() !in HOSTS) return null
        val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }
        val query = parseQuery(uri.rawQuery)
        return when (segments.firstOrNull()) {
            null -> AppLink.Rankings(period = null, race = null, country = null, matchup = null)
            "players" -> leadingId(segments.getOrNull(1))?.let { AppLink.Player(it) }
            "teams" -> if (segments.size == 1) AppLink.Teams else leadingId(segments[1])?.let { AppLink.Team(it) }
            "transfers" -> AppLink.Transfers
            "results" -> when (segments.getOrNull(1)) {
                null -> AppLink.Results(query["d"]?.let(::date))
                "events" -> segments.getOrNull(2)?.let(::leadingId)?.let { AppLink.Event(it) }
                "search" -> AppLink.Search(null)
                else -> null
            }
            "periods" -> when (val second = segments.getOrNull(1)) {
                null -> AppLink.Periods
                else -> rankings(if (second == "latest") null else leadingId(second) ?: return null, query)
            }
            "records" -> when (segments.getOrNull(1)) {
                "hof" -> AppLink.Records(RecordsTab.HALL_OF_FAME)
                "race" -> AppLink.Records(RecordsTab.PEAKS)
                "history" -> AppLink.Records(RecordsTab.HISTORY)
                else -> AppLink.Records(RecordsTab.HALL_OF_FAME)
            }
            "earnings" -> AppLink.Earnings(query["year"]?.toIntOrNull())
            "inference" -> AppLink.Predict
            "search" -> AppLink.Search(query["q"]?.takeIf { it.isNotBlank() })
            "misc" -> compare(segments)
            else -> null
        }
    }

    /** /misc/compare/485-Serral,49-Maru/ with exactly two players opens their head-to-head. */
    private fun compare(segments: List<String>): AppLink? {
        if (segments.getOrNull(1) != "compare") return null
        val ids = segments.getOrNull(2)?.split(',')?.map { leadingId(it) ?: return null } ?: return null
        return if (ids.size == 2 && ids[0] != ids[1]) AppLink.HeadToHead(ids[0], ids[1]) else null
    }

    /** The site's ranking filters: race is a set of letters (ptzrs), nats a country, sort a matchup. */
    private fun rankings(period: Int?, query: Map<String, String>): AppLink.Rankings {
        val race = query["race"]?.uppercase()?.takeIf { it.length == 1 && it in "PTZR" }
        val country = query["nats"]?.uppercase()?.takeIf { it.length == 2 && it.all { c -> c in 'A'..'Z' } }
        val matchup = query["sort"]?.lowercase()?.takeIf { it in setOf("vp", "vt", "vz") }
        return AppLink.Rankings(period = period, race = race, country = country, matchup = matchup)
    }

    /** "485-Serral" → 485. */
    private fun leadingId(segment: String?): Int? =
        segment?.takeWhile { it.isDigit() }?.takeIf { it.isNotEmpty() && it.length < 10 }?.toInt()?.takeIf { it > 0 }

    private fun date(text: String): LocalDate? =
        try {
            LocalDate.parse(text)
        } catch (_: DateTimeParseException) {
            null
        }

    private fun parseQuery(raw: String?): Map<String, String> =
        raw.orEmpty().split('&').filter { it.isNotEmpty() }.associate { part ->
            val name = URLDecoder.decode(part.substringBefore('='), "UTF-8")
            name to URLDecoder.decode(part.substringAfter('=', ""), "UTF-8")
        }
}
