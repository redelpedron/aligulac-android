package app.aligulite.data.repository

import app.aligulite.data.api.MatchDto
import app.aligulite.data.api.PeriodDto
import app.aligulite.data.api.PlayerDto
import app.aligulite.data.api.PlayerLiteDto
import app.aligulite.data.api.RankingRowDto
import app.aligulite.data.api.TeamDetailDto
import app.aligulite.data.api.TeamDto
import app.aligulite.data.api.TeamMemberDto
import app.aligulite.data.db.MatchEntity
import app.aligulite.data.db.PeriodEntity
import app.aligulite.data.db.PlayerEntity
import app.aligulite.data.db.RankingEntryEntity
import app.aligulite.data.db.TeamEntity
import app.aligulite.data.db.TeamMemberEntity
import app.aligulite.data.db.TeamRankingEntryEntity
import app.aligulite.domain.RatingScale

/**
 * Identifies one state of the server's ratings. It changes when a new period starts or when games
 * are added to (or recomputed in) the current one, which is when rating-derived data goes stale.
 */
internal fun generationOf(periodId: Int, numGames: Int?, needsRecompute: Boolean): String =
    "$periodId:${numGames ?: 0}:$needsRecompute"

internal fun PeriodDto.generation(): String = generationOf(id, numGames, needsRecompute)

internal fun PeriodEntity.generation(): String = generationOf(id, numGames, needsRecompute)

internal fun PeriodDto.toEntity(fetchedAt: Long) = PeriodEntity(
    id = id,
    startDate = start,
    endDate = end,
    computed = computed,
    needsRecompute = needsRecompute,
    numGames = numGames,
    fetchedAt = fetchedAt,
)

internal fun PlayerLiteDto.toIdentityEntity() = PlayerEntity(id = id, tag = tag, race = race, country = country)

internal fun PlayerDto.toEntity(fetchedAt: Long) = PlayerEntity(
    id = id,
    tag = tag,
    race = race,
    country = country,
    name = name?.takeIf { it.isNotBlank() },
    aliases = aliases.joinToString("\n"),
    rating = currentRating?.rating,
    ratingVsP = currentRating?.ratingVsP,
    ratingVsT = currentRating?.ratingVsT,
    ratingVsZ = currentRating?.ratingVsZ,
    dev = currentRating?.dev,
    decay = currentRating?.decay,
    ratingPeriod = currentRating?.period,
    totalEarnings = totalEarnings,
    teamId = currentTeams.firstOrNull()?.id,
    teamName = currentTeams.firstOrNull()?.name?.takeIf { it.isNotBlank() },
    detailFetchedAt = fetchedAt,
)

internal fun RankingRowDto.toEntity(filterKey: String, listIndex: Int) = RankingEntryEntity(
    filterKey = filterKey,
    listIndex = listIndex,
    listRank = rank,
    overallPosition = position,
    positionDelta = positionDelta,
    playerId = player.id,
    tag = player.tag,
    race = player.race,
    country = player.country,
    teamShortName = team?.shortname ?: team?.name?.takeIf { it.isNotBlank() },
    rating = rating.rating,
    ratingVsP = rating.ratingVsP,
    ratingVsT = rating.ratingVsT,
    ratingVsZ = rating.ratingVsZ,
    dev = rating.dev,
    decay = rating.decay,
    displayRating = rating.displayRating ?: RatingScale.display(rating.rating),
    ratingDiff = ratingDiff,
)

/** Also used by screens to show matches that arrive outside the match cache (e.g. head-to-head). */
fun MatchDto.toEntity(fetchedAt: Long) = MatchEntity(
    id = id,
    matchDate = date,
    period = period,
    plaId = pla.id,
    plaTag = pla.tag,
    plaRace = pla.race,
    plaCountry = pla.country,
    plbId = plb.id,
    plbTag = plb.tag,
    plbRace = plb.race,
    plbCountry = plb.country,
    sca = sca,
    scb = scb,
    rca = rca,
    rcb = rcb,
    bestOf = bestof,
    offline = offline,
    game = game,
    eventId = eventobj?.id,
    eventName = eventobj?.fullname,
    rtaRating = rta?.rating,
    rtaVsP = rta?.ratingVsP,
    rtaVsT = rta?.ratingVsT,
    rtaVsZ = rta?.ratingVsZ,
    rtbRating = rtb?.rating,
    rtbVsP = rtb?.ratingVsP,
    rtbVsT = rtb?.ratingVsT,
    rtbVsZ = rtb?.ratingVsZ,
    fetchedAt = fetchedAt,
)

internal fun TeamDto.toRankingEntity(sortKey: String, listIndex: Int) = TeamRankingEntryEntity(
    sortKey = sortKey,
    listIndex = listIndex,
    teamId = id,
    name = name,
    shortName = shortname?.takeIf { it.isNotBlank() },
    active = active,
    meanRating = meanrating,
    smallRoster = smallRoster,
    scoreAk = scoreak,
    scorePl = scorepl,
    numPlayers = numPlayers,
)

internal fun TeamDetailDto.toEntity(fetchedAt: Long) = TeamEntity(
    id = id,
    name = name,
    shortName = shortname?.takeIf { it.isNotBlank() },
    active = active,
    meanRating = meanrating,
    smallRoster = smallRoster,
    scoreAk = scoreak,
    scorePl = scorepl,
    founded = founded,
    disbanded = disbanded,
    fetchedAt = fetchedAt,
)

internal fun TeamMemberDto.toEntity(teamId: Int) = TeamMemberEntity(
    teamId = teamId,
    playerId = player.id,
    tag = player.tag,
    race = player.race,
    country = player.country,
    name = (player.displayName ?: player.name)?.takeIf { it.isNotBlank() },
    playing = playing,
    since = start,
)

internal fun TeamMemberDto.toIdentityEntity() =
    PlayerEntity(id = player.id, tag = player.tag, race = player.race, country = player.country)
