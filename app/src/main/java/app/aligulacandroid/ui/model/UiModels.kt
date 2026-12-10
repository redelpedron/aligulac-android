package app.aligulacandroid.ui.model

import app.aligulacandroid.data.api.MatchDto
import app.aligulacandroid.data.api.ResultsByDateDto
import app.aligulacandroid.data.api.H2HPlayerDto
import app.aligulacandroid.data.api.HeadToHeadDto
import app.aligulacandroid.data.db.PlayerEntity
import app.aligulacandroid.data.db.RankingEntryEntity
import app.aligulacandroid.data.db.TeamEntity
import app.aligulacandroid.data.db.TeamMemberEntity
import app.aligulacandroid.data.db.TeamRankingEntryEntity
import app.aligulacandroid.data.repository.RefreshResult
import app.aligulacandroid.domain.Display
import app.aligulacandroid.domain.Event
import app.aligulacandroid.domain.Match
import app.aligulacandroid.domain.MatchPrediction
import app.aligulacandroid.domain.RatingScale
import app.aligulacandroid.domain.RemoteDataException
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

fun RankingEntryEntity.toUi() = RankingRowUi(
    rank = listRank,
    playerId = playerId,
    tag = tag,
    race = race,
    flag = Display.flag(country),
    team = teamShortName,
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
)

fun PlayerEntity.toUi(): PlayerHeaderUi {
    val base = rating
    return PlayerHeaderUi(
        id = id,
        tag = tag,
        race = race,
        country = country,
        flag = Display.flag(country),
        name = name,
        aliases = aliases.split('\n').filter { it.isNotBlank() },
        rating = base?.let(RatingScale::display),
        vsP = base?.let { RatingScale.displayVersus(it, ratingVsP ?: 0.0) },
        vsT = base?.let { RatingScale.displayVersus(it, ratingVsT ?: 0.0) },
        vsZ = base?.let { RatingScale.displayVersus(it, ratingVsZ ?: 0.0) },
        earnings = totalEarnings?.takeIf { it > 0 }?.let(Display::usd),
        teamId = teamId,
        teamName = teamName,
        hasDetail = detailFetchedAt != null,
    )
}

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

/**
 * The same view as [Match.toUi], straight from the wire model, for pages that are not kept as
 * match rows (head-to-head). The two must agree; UiModelsTest checks that on a real response.
 */
fun MatchDto.toUi(playerId: Int): PlayerMatchUi {
    val isA = pla.id == playerId
    val own = if (isA) sca else scb
    val opp = if (isA) scb else sca
    val opponent = if (isA) plb else pla
    return PlayerMatchUi(
        matchId = id,
        date = date,
        ownScore = own,
        opponentScore = opp,
        won = own > opp,
        ownRace = if (isA) rca else rcb,
        opponentId = opponent.id,
        opponentTag = opponent.tag,
        // The race actually played in this match, not the opponent's listed race.
        opponentRace = if (isA) rcb else rca,
        opponentFlag = Display.flag(opponent.country),
        event = eventobj?.fullname,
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
fun List<TeamRankingEntryEntity>.toTeamRows(): List<TeamRowUi> =
    filter { it.active }.mapIndexed { i, team ->
        TeamRowUi(
            rank = i + 1,
            teamId = team.teamId,
            name = team.name,
            shortName = team.shortName?.takeIf { it != team.name },
            allKill = team.scoreAk?.let(::formatScore),
            proleague = team.scorePl?.let(::formatScore),
            rating = teamRating(team.meanRating, team.smallRoster),
            smallRoster = team.smallRoster,
            playerCount = team.numPlayers,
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

fun TeamEntity.toUi() = TeamHeaderUi(
    id = id,
    name = name,
    shortName = shortName?.takeIf { it != name },
    allKill = scoreAk?.let(::formatScore),
    proleague = scorePl?.let(::formatScore),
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

/** [player] is the cached detail row for this member, if any. */
fun TeamMemberEntity.toUi(player: PlayerEntity? = null) = TeamMemberUi(
    playerId = playerId,
    tag = tag,
    race = race,
    flag = Display.flag(country),
    name = name,
    playing = playing,
    rating = player?.rating?.let(RatingScale::display),
    ratingKnown = player?.detailFetchedAt != null,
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

private fun H2HPlayerDto.toSide() = SideUi(
    id = id,
    tag = tag,
    race = race,
    flag = Display.flag(country),
    name = (displayName ?: name)?.takeIf { it.isNotBlank() },
)

fun HeadToHeadDto.toUi() = HeadToHeadUi(
    a = playerA.toSide(),
    b = playerB.toSide(),
    matchesA = summary.matchesA,
    matchesB = summary.matchesB,
    gamesA = summary.gamesA,
    gamesB = summary.gamesB,
    matches = data.map { it.toUi(playerA.id) },
    totalMatches = page.total ?: data.size,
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

fun MatchDto.toResultUi() = ResultMatchUi(
    matchId = id,
    aId = pla.id,
    aTag = pla.tag,
    aRace = rca,
    aFlag = Display.flag(pla.country),
    bId = plb.id,
    bTag = plb.tag,
    bRace = rcb,
    bFlag = Display.flag(plb.country),
    scoreA = sca,
    scoreB = scb,
    date = date,
    event = eventobj?.fullname,
)

data class EventGroupUi(val eventId: Int, val eventName: String, val matches: List<ResultMatchUi>)

data class ResultsUi(
    val date: LocalDate,
    val dateLabel: String,
    val matchCount: Int,
    val groups: List<EventGroupUi>,
    /** Nearest earlier/later days with results, when the server knows them. */
    val previousDate: LocalDate?,
    val nextDate: LocalDate?,
)

private val DAY_LABEL = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.US)

fun dayLabel(date: LocalDate): String = date.format(DAY_LABEL)

fun ResultsByDateDto.toUi(): ResultsUi {
    val day = LocalDate.parse(date)
    return ResultsUi(
        date = day,
        dateLabel = dayLabel(day),
        matchCount = matchCount,
        groups = events.map { group ->
            EventGroupUi(group.event.id, group.event.fullname, group.matches.map { it.toResultUi() })
        },
        previousDate = prevDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        nextDate = nextDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    )
}

data class EventUi(
    val id: Int,
    val name: String,
    val fullName: String,
    val kind: String?,
    val dates: String?,
)

fun Event.toUi() = EventUi(
    id = id,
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
fun RefreshResult.userMessage(): String? {
    if (this !is RefreshResult.Failed) return null
    val reason = error.userMessage()
    return if (hasCachedData) "$reason · showing saved data" else reason
}

/** Why a request to Aligulac failed, as one line for the screen. (The calendar words its own, for TL.net.) */
fun RemoteDataException.userMessage(): String = when (this) {
    is RemoteDataException.RateLimited -> "Aligulac asked us to slow down (retry in ${retryAfterSeconds}s)"
    is RemoteDataException.Network -> "No connection to Aligulac"
    is RemoteDataException.Http -> "Aligulac returned an error ($status)"
    is RemoteDataException.Malformed -> "Unexpected response from Aligulac"
}
