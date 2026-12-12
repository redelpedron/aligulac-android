package app.aligulacandroid.ui.model

import app.aligulacandroid.R
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.domain.DayResults
import app.aligulacandroid.domain.Display
import app.aligulacandroid.domain.Event
import app.aligulacandroid.domain.HeadToHead
import app.aligulacandroid.domain.HeadToHeadPlayer
import app.aligulacandroid.domain.Match
import app.aligulacandroid.domain.MatchPrediction
import app.aligulacandroid.domain.Player
import app.aligulacandroid.domain.RankingEntry
import app.aligulacandroid.domain.RatingScale
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.Team
import app.aligulacandroid.domain.TeamMember
import app.aligulacandroid.domain.TeamStanding
import app.aligulacandroid.domain.WinLoss
import app.aligulacandroid.ui.text.UiText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Screen-ready models: everything already scaled and formatted, so composables only lay out.

data class RankingRowUi(
    val rank: Int,
    val playerId: Int,
    val tag: String,
    val race: String,
    val flag: String?,
    val team: String?,
    val rating: Int,
    val vsP: Int,
    val vsT: Int,
    val vsZ: Int,
    /** Change since last period, display scale; null when unknown. */
    val diff: Int?,
)

fun RankingEntry.toUi() = RankingRowUi(
    rank = rank,
    playerId = playerId,
    tag = tag,
    race = race,
    flag = Display.flag(country),
    team = team,
    rating = displayRating,
    vsP = RatingScale.displayVersus(rating, ratingVsP),
    vsT = RatingScale.displayVersus(rating, ratingVsT),
    vsZ = RatingScale.displayVersus(rating, ratingVsZ),
    diff = ratingDiff?.let(RatingScale::displayDiff),
)

data class PlayerHeaderUi(
    val id: Int,
    val tag: String,
    val race: String,
    val country: String?,
    val flag: String?,
    val name: String?,
    val aliases: List<String>,
    /** Null until the detail fetch lands, or when the player has no current rating. */
    val rating: Int?,
    val vsP: Int?,
    val vsT: Int?,
    val vsZ: Int?,
    val earnings: String?,
    val teamId: Int? = null,
    val teamName: String? = null,
    val hasDetail: Boolean,
    /** Place on the current overall list. */
    val position: Int? = null,
    /** Versus-race breakdown, P, T, Z; empty while unrated. */
    val matchups: List<MatchupUi> = emptyList(),
    /** Recent games won and lost overall, and since when; null when unknown. */
    val form: WinLossUi? = null,
    val formSince: String? = null,
    val pastTeams: List<PastTeamUi> = emptyList(),
)

data class WinLossUi(val wins: Int, val losses: Int) {
    val games: Int get() = wins + losses
}

/** One row of the matchup breakdown: rating and place against [race], and recent games against it. */
data class MatchupUi(val race: String, val rating: Int, val position: Int?, val form: WinLossUi?)

data class PastTeamUi(val teamId: Int, val name: String, val start: String?, val end: String?)

fun Player.toUi(): PlayerHeaderUi {
    val base = rating
    return PlayerHeaderUi(
        id = id,
        tag = tag,
        race = race,
        country = country,
        flag = Display.flag(country),
        name = name,
        aliases = aliases,
        rating = base?.let(RatingScale::display),
        vsP = base?.let { RatingScale.displayVersus(it, ratingVsP ?: 0.0) },
        vsT = base?.let { RatingScale.displayVersus(it, ratingVsT ?: 0.0) },
        vsZ = base?.let { RatingScale.displayVersus(it, ratingVsZ ?: 0.0) },
        earnings = totalEarnings?.takeIf { it > 0 }?.let(Display::usd),
        teamId = teamId,
        teamName = teamName,
        hasDetail = hasDetail,
        position = position,
        matchups = if (base == null) {
            emptyList()
        } else {
            listOf(
                MatchupUi("P", RatingScale.displayVersus(base, ratingVsP ?: 0.0), positionVsP, form?.vsP?.toUi()),
                MatchupUi("T", RatingScale.displayVersus(base, ratingVsT ?: 0.0), positionVsT, form?.vsT?.toUi()),
                MatchupUi("Z", RatingScale.displayVersus(base, ratingVsZ ?: 0.0), positionVsZ, form?.vsZ?.toUi()),
            )
        },
        form = form?.overall?.toUi()?.takeIf { it.games > 0 },
        formSince = form?.since,
        pastTeams = pastTeams.map { PastTeamUi(it.teamId, it.teamName, it.start, it.end) },
    )
}

private fun WinLoss.toUi() = WinLossUi(wins, losses)

/** A match seen from one player's side. */
data class PlayerMatchUi(
    val matchId: Long,
    val date: String,
    val ownScore: Int,
    val opponentScore: Int,
    val won: Boolean,
    val ownRace: String,
    val opponentId: Int,
    val opponentTag: String,
    val opponentRace: String,
    val opponentFlag: String?,
    val event: String?,
    val offline: Boolean,
)

fun Match.toUi(playerId: Int): PlayerMatchUi {
    val own = if (sideA.playerId == playerId) sideA else sideB
    val opponent = if (sideA.playerId == playerId) sideB else sideA
    return PlayerMatchUi(
        matchId = id,
        date = date,
        ownScore = own.score,
        opponentScore = opponent.score,
        won = own.score > opponent.score,
        ownRace = own.race,
        opponentId = opponent.playerId,
        opponentTag = opponent.tag,
        // The race actually played in this match, not the opponent's listed race.
        opponentRace = opponent.race,
        opponentFlag = Display.flag(opponent.country),
        event = event?.fullname,
        offline = offline,
    )
}

data class TeamRowUi(
    /** Position among the active teams shown. */
    val rank: Int,
    val teamId: Int,
    val name: String,
    val shortName: String?,
    val allKill: String?,
    val proleague: String?,
    /** Display-scale mean rating; null for small rosters (fewer than 5 rated players). */
    val rating: Int?,
    val smallRoster: Boolean,
    val playerCount: Int?,
)

/** Active teams only, ranked 1..n in the server's order. */
fun List<TeamStanding>.toTeamRows(): List<TeamRowUi> =
    filter { it.active }.mapIndexed { i, team ->
        TeamRowUi(
            rank = i + 1,
            teamId = team.teamId,
            name = team.name,
            shortName = team.shortName?.takeIf { it != team.name },
            allKill = team.allKillScore?.let(::formatScore),
            proleague = team.proleagueScore?.let(::formatScore),
            rating = teamRating(team.meanRating, team.smallRoster),
            smallRoster = team.smallRoster,
            playerCount = team.playerCount,
        )
    }

data class TeamHeaderUi(
    val id: Int,
    val name: String,
    val shortName: String?,
    val allKill: String?,
    val proleague: String?,
    val rating: Int?,
    val smallRoster: Boolean,
    val founded: String?,
    val disbanded: String?,
)

fun Team.toUi() = TeamHeaderUi(
    id = id,
    name = name,
    shortName = shortName?.takeIf { it != name },
    allKill = allKillScore?.let(::formatScore),
    proleague = proleagueScore?.let(::formatScore),
    rating = teamRating(meanRating, smallRoster),
    smallRoster = smallRoster,
    founded = founded,
    disbanded = disbanded,
)

data class TeamMemberUi(
    val playerId: Int,
    val tag: String,
    val race: String,
    val flag: String?,
    val name: String?,
    val playing: Boolean,
    /** Display rating, once the player's detail is cached; null when unrated or not fetched yet. */
    val rating: Int? = null,
    /** Whether the player's detail has been fetched, so a missing [rating] means unrated. */
    val ratingKnown: Boolean = false,
)

/** [player] is the cached detail for this member, if any. */
fun TeamMember.toUi(player: Player? = null) = TeamMemberUi(
    playerId = playerId,
    tag = tag,
    race = race,
    flag = Display.flag(country),
    name = name,
    playing = playing,
    rating = player?.rating?.let(RatingScale::display),
    ratingKnown = player?.hasDetail == true,
)

private fun formatScore(value: Double): String = String.format(Locale.US, "%.2f", value)

/** The server sends -10 for teams with fewer than 5 rated players; that isn't a rating. */
private fun teamRating(meanRating: Double?, smallRoster: Boolean): Int? =
    if (smallRoster || meanRating == null || meanRating <= -9.0) null else RatingScale.display(meanRating)

data class SideUi(
    val id: Int,
    val tag: String,
    val race: String,
    val flag: String?,
    val name: String?,
)

data class HeadToHeadUi(
    val a: SideUi,
    val b: SideUi,
    val matchesA: Int,
    val matchesB: Int,
    val gamesA: Int,
    val gamesB: Int,
    /** Newest first, seen from [a]'s side. */
    val matches: List<PlayerMatchUi>,
    val totalMatches: Int,
)

private fun HeadToHeadPlayer.toSide() = SideUi(
    id = id,
    tag = tag,
    race = race,
    flag = Display.flag(country),
    name = name,
)

fun HeadToHead.toUi() = HeadToHeadUi(
    a = playerA.toSide(),
    b = playerB.toSide(),
    matchesA = matchesA,
    matchesB = matchesB,
    gamesA = gamesA,
    gamesB = gamesB,
    matches = meetings.matches.map { it.toUi(playerA.id) },
    totalMatches = meetings.total ?: meetings.matches.size,
)

data class OutcomeUi(val scoreA: Int, val scoreB: Int, val probability: String, val aWins: Boolean)

data class MatchPredictionUi(
    val bestOf: Int,
    val probA: Float,
    val percentA: String,
    val percentB: String,
    /** Every possible final score, A's wins first, as Aligulac lists them. */
    val outcomes: List<OutcomeUi>,
)

fun MatchPrediction.toUi(bestOf: Int) = MatchPredictionUi(
    bestOf = bestOf,
    probA = probabilityA.toFloat(),
    percentA = Display.percent(probabilityA),
    percentB = Display.percent(probabilityB),
    outcomes = outcomes.map { OutcomeUi(it.scoreA, it.scoreB, Display.percent(it.probability), it.scoreA > it.scoreB) },
)

/** A match seen neutrally, as in results lists: A on the left, B on the right. */
data class ResultMatchUi(
    val matchId: Long,
    val aId: Int,
    val aTag: String,
    val aRace: String,
    val aFlag: String?,
    val bId: Int,
    val bTag: String,
    val bRace: String,
    val bFlag: String?,
    val scoreA: Int,
    val scoreB: Int,
    val date: String,
    val event: String?,
)

fun Match.toResultUi() = ResultMatchUi(
    matchId = id,
    aId = sideA.playerId,
    aTag = sideA.tag,
    aRace = sideA.race,
    aFlag = Display.flag(sideA.country),
    bId = sideB.playerId,
    bTag = sideB.tag,
    bRace = sideB.race,
    bFlag = Display.flag(sideB.country),
    scoreA = sideA.score,
    scoreB = sideB.score,
    date = date,
    event = event?.fullname,
)

data class EventGroupUi(val eventId: Int, val eventName: String, val matches: List<ResultMatchUi>)

data class ResultsUi(
    val date: LocalDate,
    val matchCount: Int,
    val groups: List<EventGroupUi>,
    /** Nearest earlier/later days with results, when the server knows them. */
    val previousDate: LocalDate?,
    val nextDate: LocalDate?,
)

/**
 * "Fri 13 Nov 2026" in English, with the order, words and punctuation of [locale]. Formatted at
 * display time, not in the ViewModel, so a language change shows at once.
 */
fun dayLabel(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern(dayPattern(locale), locale))

private fun dayPattern(locale: Locale): String =
    // CLDR's best pattern for weekday, day, abbreviated month and year; English keeps the
    // app's original day-month order.
    if (locale.language == "en") "EEE d MMM yyyy" else android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEdMMMyyyy")

fun DayResults.toUi() = ResultsUi(
    date = date,
    matchCount = matchCount,
    groups = groups.map { group ->
        EventGroupUi(group.event.id, group.event.fullname, group.matches.map { it.toResultUi() })
    },
    previousDate = previousDate,
    nextDate = nextDate,
)

data class EventUi(
    val id: Int,
    val parentId: Int? = null,
    val name: String,
    val fullName: String,
    val kind: String?,
    val dates: String?,
)

fun Event.toUi() = EventUi(
    id = id,
    parentId = parentId,
    name = name.ifBlank { fullname },
    fullName = fullname,
    kind = type?.replaceFirstChar { it.uppercase() },
    dates = when {
        earliest == null && latest == null -> null
        earliest == latest || latest == null -> earliest
        earliest == null -> latest
        else -> "$earliest – $latest"
    },
)

/** One line for a snackbar; null when there's nothing worth telling the user. */
fun RefreshResult.userMessage(): UiText? {
    if (this !is RefreshResult.Failed) return null
    val reason = error.userMessage()
    return if (hasCachedData) UiText.of(R.string.error_showing_saved_data, reason) else reason
}

/** Why a request to Aligulac failed, as one line for the screen. (The calendar words its own, for TL.net.) */
fun RemoteDataException.userMessage(): UiText = when (this) {
    is RemoteDataException.RateLimited -> UiText.of(R.string.error_aligulac_rate_limited, retryAfterSeconds)
    is RemoteDataException.Network -> UiText.of(R.string.error_aligulac_network)
    is RemoteDataException.Http -> UiText.of(R.string.error_aligulac_http, status)
    is RemoteDataException.Malformed -> UiText.of(R.string.error_aligulac_malformed)
}
