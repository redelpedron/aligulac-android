package app.aligulite.ui.model

import app.aligulite.data.api.AligulacApiException
import app.aligulite.data.db.MatchEntity
import app.aligulite.data.db.PlayerEntity
import app.aligulite.data.db.RankingEntryEntity
import app.aligulite.data.repository.RefreshResult
import app.aligulite.domain.Display
import app.aligulite.domain.RatingScale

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
    val flag: String?,
    val name: String?,
    val aliases: List<String>,
    /** Null until the detail fetch lands, or when the player has no current rating. */
    val rating: Int?,
    val vsP: Int?,
    val vsT: Int?,
    val vsZ: Int?,
    val earnings: String?,
    val hasDetail: Boolean,
)

fun PlayerEntity.toUi(): PlayerHeaderUi {
    val base = rating
    return PlayerHeaderUi(
        id = id,
        tag = tag,
        race = race,
        flag = Display.flag(country),
        name = name,
        aliases = aliases.split('\n').filter { it.isNotBlank() },
        rating = base?.let(RatingScale::display),
        vsP = base?.let { RatingScale.displayVersus(it, ratingVsP ?: 0.0) },
        vsT = base?.let { RatingScale.displayVersus(it, ratingVsT ?: 0.0) },
        vsZ = base?.let { RatingScale.displayVersus(it, ratingVsZ ?: 0.0) },
        earnings = totalEarnings?.takeIf { it > 0 }?.let(Display::usd),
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

fun MatchEntity.toUi(playerId: Int): PlayerMatchUi {
    val isA = plaId == playerId
    val own = if (isA) sca else scb
    val opp = if (isA) scb else sca
    return PlayerMatchUi(
        matchId = id,
        date = matchDate,
        ownScore = own,
        opponentScore = opp,
        won = own > opp,
        ownRace = if (isA) rca else rcb,
        opponentId = if (isA) plbId else plaId,
        opponentTag = if (isA) plbTag else plaTag,
        // The race actually played in this match, not the opponent's listed race.
        opponentRace = if (isA) rcb else rca,
        opponentFlag = Display.flag(if (isA) plbCountry else plaCountry),
        event = eventName,
        offline = offline,
    )
}

/** One line for a snackbar; null when there's nothing worth telling the user. */
fun RefreshResult.userMessage(): String? {
    if (this !is RefreshResult.Failed) return null
    val reason = when (val e = error) {
        is AligulacApiException.RateLimited -> "Aligulac asked us to slow down (retry in ${e.retryAfterSeconds}s)"
        is AligulacApiException.Network -> "No connection to Aligulac"
        is AligulacApiException.Http -> "Aligulac returned an error (${e.status})"
        is AligulacApiException.Malformed -> "Unexpected response from Aligulac"
    }
    return if (hasCachedData) "$reason · showing saved data" else reason
}
