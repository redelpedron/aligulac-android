package app.aligulacandroid.data.repository

import app.aligulacandroid.data.api.AligulacJson
import app.aligulacandroid.data.api.EarningsPageDto
import app.aligulacandroid.data.api.EventDto
import app.aligulacandroid.data.api.FormDto
import app.aligulacandroid.data.api.HallOfFameDto
import app.aligulacandroid.data.api.PeakRecordDto
import app.aligulacandroid.data.api.PeakRecordsDto
import app.aligulacandroid.data.api.RatingDto
import app.aligulacandroid.data.api.RatingTrajectoriesDto
import app.aligulacandroid.data.api.TeamSpellDto
import app.aligulacandroid.data.api.TransfersDto
import app.aligulacandroid.data.api.WinLossDto
import app.aligulacandroid.data.api.EventRefDto
import app.aligulacandroid.data.api.GroupPredictionDto
import app.aligulacandroid.data.api.H2HPlayerDto
import app.aligulacandroid.data.api.HeadToHeadDto
import app.aligulacandroid.data.api.MatchDto
import app.aligulacandroid.data.api.MatchNodeDto
import app.aligulacandroid.data.api.MatchPredictionDto
import app.aligulacandroid.data.api.Page
import app.aligulacandroid.data.api.PeriodDto
import app.aligulacandroid.data.api.PlayerDto
import app.aligulacandroid.data.api.PlayerLiteDto
import app.aligulacandroid.data.api.PlayerRefDto
import app.aligulacandroid.data.api.RankingRowDto
import app.aligulacandroid.data.api.ResultsByDateDto
import app.aligulacandroid.data.api.SearchPlayerDto
import app.aligulacandroid.data.api.SearchResultDto
import app.aligulacandroid.data.api.TeamDetailDto
import app.aligulacandroid.data.api.TeamDto
import app.aligulacandroid.data.api.TeamMemberDto
import app.aligulacandroid.data.api.TeamRefDto
import app.aligulacandroid.data.api.nextPageQuery
import app.aligulacandroid.data.db.MatchEntity
import app.aligulacandroid.data.db.PeriodEntity
import app.aligulacandroid.data.db.PlayerEntity
import app.aligulacandroid.data.db.RankingEntryEntity
import app.aligulacandroid.data.db.TeamEntity
import app.aligulacandroid.data.db.TeamMemberEntity
import app.aligulacandroid.data.db.TeamRankingEntryEntity
import app.aligulacandroid.domain.AppliedResult
import app.aligulacandroid.domain.DayResults
import app.aligulacandroid.domain.EarningsEntry
import app.aligulacandroid.domain.EarningsPage
import app.aligulacandroid.domain.Form
import app.aligulacandroid.domain.HallOfFameEntry
import app.aligulacandroid.domain.PeakRecord
import app.aligulacandroid.domain.PeakRecords
import app.aligulacandroid.domain.PeriodPage
import app.aligulacandroid.domain.PlayerRef
import app.aligulacandroid.domain.RatingPoint
import app.aligulacandroid.domain.RatingTrajectory
import app.aligulacandroid.domain.TeamSpell
import app.aligulacandroid.domain.Transfer
import app.aligulacandroid.domain.TrajectoryPoint
import app.aligulacandroid.domain.WinLoss
import kotlinx.serialization.builtins.ListSerializer
import app.aligulacandroid.domain.Event
import app.aligulacandroid.domain.EventMatches
import app.aligulacandroid.domain.EventRef
import app.aligulacandroid.domain.GroupPrediction
import app.aligulacandroid.domain.HeadToHead
import app.aligulacandroid.domain.HeadToHeadPlayer
import app.aligulacandroid.domain.Match
import app.aligulacandroid.domain.MatchPage
import app.aligulacandroid.domain.MatchPrediction
import app.aligulacandroid.domain.MatchSide
import app.aligulacandroid.domain.PageCursor
import app.aligulacandroid.domain.Period
import app.aligulacandroid.domain.Player
import app.aligulacandroid.domain.PredictedPlayer
import app.aligulacandroid.domain.RankingEntry
import app.aligulacandroid.domain.RatingScale
import app.aligulacandroid.domain.RemoteDataException
import app.aligulacandroid.domain.ScoreOutcome
import app.aligulacandroid.domain.SearchPlayer
import app.aligulacandroid.domain.SearchResults
import app.aligulacandroid.domain.SimulatedMatch
import app.aligulacandroid.domain.StandingRow
import app.aligulacandroid.domain.Team
import app.aligulacandroid.domain.TeamMember
import app.aligulacandroid.domain.TeamOdds
import app.aligulacandroid.domain.TeamRef
import app.aligulacandroid.domain.TeamStanding
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Identifies one state of the server's ratings. It changes when a new period starts or when games
 * are added to (or recomputed in) the current one, which is when rating-derived data goes stale.
 */
internal fun generationOf(periodId: Int, numGames: Int?, needsRecompute: Boolean): String =
    "$periodId:${numGames ?: 0}:$needsRecompute"

internal fun PeriodDto.generation(): String = generationOf(id, numGames, needsRecompute)

internal fun PeriodEntity.generation(): String = generationOf(id, numGames, needsRecompute)

internal fun TeamEntity.toDomain() = Team(
    id = id,
    name = name,
    shortName = shortName,
    meanRating = meanRating,
    smallRoster = smallRoster,
    allKillScore = scoreAk,
    proleagueScore = scorePl,
    founded = founded,
    disbanded = disbanded,
)

internal fun TeamRankingEntryEntity.toDomain() = TeamStanding(
    teamId = teamId,
    name = name,
    shortName = shortName,
    active = active,
    meanRating = meanRating,
    smallRoster = smallRoster,
    allKillScore = scoreAk,
    proleagueScore = scorePl,
    playerCount = numPlayers,
)

internal fun PlayerEntity.toDomain() = Player(
    id = id,
    tag = tag,
    race = race,
    country = country,
    name = name,
    // Stored newline-separated in one column.
    aliases = aliases.split('\n').filter { it.isNotBlank() },
    rating = rating,
    ratingVsP = ratingVsP,
    ratingVsT = ratingVsT,
    ratingVsZ = ratingVsZ,
    totalEarnings = totalEarnings,
    teamId = teamId,
    teamName = teamName,
    position = position,
    positionVsP = positionVsP,
    positionVsT = positionVsT,
    positionVsZ = positionVsZ,
    form = decodeForm(formJson),
    pastTeams = decodeTeamSpells(pastTeamsJson),
    hasDetail = detailFetchedAt != null,
)

internal fun TeamMemberEntity.toDomain() =
    TeamMember(playerId = playerId, tag = tag, race = race, country = country, name = name, playing = playing)

internal fun RankingEntryEntity.toDomain() = RankingEntry(
    rank = listRank,
    playerId = playerId,
    tag = tag,
    race = race,
    country = country,
    team = teamShortName,
    displayRating = displayRating,
    rating = rating,
    ratingVsP = ratingVsP,
    ratingVsT = ratingVsT,
    ratingVsZ = ratingVsZ,
    ratingDiff = ratingDiff,
)

internal fun HeadToHeadDto.toDomain() = HeadToHead(
    playerA = playerA.toDomain(),
    playerB = playerB.toDomain(),
    matchesA = summary.matchesA,
    matchesB = summary.matchesB,
    gamesA = summary.gamesA,
    gamesB = summary.gamesB,
    meetings = Page(data = data, page = page).toDomain(),
)

internal fun H2HPlayerDto.toDomain() = HeadToHeadPlayer(
    id = id,
    tag = tag,
    race = race,
    country = country,
    name = (displayName ?: name)?.takeIf { it.isNotBlank() },
)

internal fun ResultsByDateDto.toDomain() = DayResults(
    date = parseDay(date),
    matchCount = matchCount,
    groups = events.map { group ->
        EventMatches(event = group.event.toDomain(), matches = group.matches.map { it.toDomain() })
    },
    previousDate = prevDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    nextDate = nextDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
)

/** The day the response is for. A date we cannot read means the response is malformed, not a crash. */
private fun parseDay(text: String): LocalDate =
    try {
        LocalDate.parse(text)
    } catch (e: DateTimeParseException) {
        throw RemoteDataException.Malformed(e)
    }

internal fun EventDto.toDomain() =
    Event(id = id, name = name, fullname = fullname, type = type, parentId = parent, earliest = earliest, latest = latest)

internal fun MatchDto.toDomain() = Match(
    id = id,
    date = date,
    sideA = MatchSide(playerId = pla.id, tag = pla.tag, country = pla.country, race = rca, score = sca),
    sideB = MatchSide(playerId = plb.id, tag = plb.tag, country = plb.country, race = rcb, score = scb),
    offline = offline,
    event = eventobj?.toDomain(),
)

internal fun Page<MatchDto>.toDomain() = MatchPage(
    matches = data.map { it.toDomain() },
    total = page.total,
    next = page.nextPageQuery()?.let { PageCursor(it) },
)

internal fun MatchEntity.toDomain() = Match(
    id = id,
    date = matchDate,
    sideA = MatchSide(playerId = plaId, tag = plaTag, country = plaCountry, race = rca, score = sca),
    sideB = MatchSide(playerId = plbId, tag = plbTag, country = plbCountry, race = rcb, score = scb),
    offline = offline,
    // The id and name are stored together, so either both are here or neither is.
    event = if (eventId != null && eventName != null) EventRef(id = eventId, fullname = eventName) else null,
)

internal fun MatchPredictionDto.toDomain() = MatchPrediction(
    probabilityA = proba,
    probabilityB = probb,
    outcomes = outcomes.map { ScoreOutcome(scoreA = it.sca, scoreB = it.scb, probability = it.prob) },
)

internal fun GroupPredictionDto.toDomain() = GroupPrediction(
    standings = table.map { StandingRow(player = it.player.toDomain(), probabilities = it.probs) },
    likelyMatches = meanres.map { it.toDomain() },
    openMatches = matches.map { it.toDomain() },
    applied = applied.map { AppliedResult(id = it.id, ok = it.ok, skipped = it.skipped) },
    teamOdds = if (proba != null && probb != null) TeamOdds(teamA = proba, draw = probDraw, teamB = probb) else null,
)

internal fun MatchNodeDto.toDomain() = SimulatedMatch(
    identifier = identifier,
    stage = eventText,
    playerA = pla.toDomain(),
    playerB = plb.toDomain(),
    scoreA = scoreA,
    scoreB = scoreB,
)

internal fun PlayerRefDto.toDomain() = PredictedPlayer(id = id, tag = tag, race = race)

internal fun SearchResultDto.toDomain() = SearchResults(
    query = query,
    players = players.map { it.toDomain() },
    teams = teams.map { it.toDomain() },
    events = events.map { it.toDomain() },
)

internal fun SearchPlayerDto.toDomain() = SearchPlayer(
    id = id,
    tag = tag,
    race = race,
    country = country,
    name = name,
    teams = teams.map { it.toDomain() },
)

internal fun TeamRefDto.toDomain() = TeamRef(id = id, name = name, shortname = shortname)

internal fun EventRefDto.toDomain() = EventRef(id = id, fullname = fullname)

internal fun PeriodEntity.toDomain() = Period(id = id, startDate = startDate, endDate = endDate)

internal fun PeriodDto.toDomain() = Period(
    id = id,
    startDate = start,
    endDate = end,
    numGames = numGames,
    newPlayers = numNewPlayers,
    returningPlayers = numReturningPlayers,
    dominanceP = dominanceP,
    dominanceT = dominanceT,
    dominanceZ = dominanceZ,
)

internal fun Page<PeriodDto>.toPeriodPage() = PeriodPage(
    periods = data.map { it.toDomain() },
    total = page.total,
    nextOffset = nextOffset(page.offset, data.size, page.total, page.next),
)

/** Where the next page starts, or null when this one was the last. */
internal fun nextOffset(offset: Int, size: Int, total: Int?, next: String?): Int? {
    if (size == 0) return null
    val following = offset + size
    return when {
        total != null -> following.takeIf { it < total }
        else -> following.takeIf { next != null }
    }
}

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
    position = currentRating?.position,
    positionVsP = currentRating?.positionVsP,
    positionVsT = currentRating?.positionVsT,
    positionVsZ = currentRating?.positionVsZ,
    formJson = form?.let { AligulacJson.encodeToString(FormDto.serializer(), it) },
    pastTeamsJson = AligulacJson.encodeToString(TEAM_SPELLS, pastTeams),
    detailFetchedAt = fetchedAt,
)

private val TEAM_SPELLS = ListSerializer(TeamSpellDto.serializer())

private fun decodeForm(json: String?): Form? =
    json?.let { runCatching { AligulacJson.decodeFromString(FormDto.serializer(), it) }.getOrNull() }?.toDomain()

private fun decodeTeamSpells(json: String?): List<TeamSpell> =
    json?.let { runCatching { AligulacJson.decodeFromString(TEAM_SPELLS, it) }.getOrNull() }
        .orEmpty()
        .map { TeamSpell(teamId = it.team.id, teamName = it.team.name, start = it.start, end = it.end) }
        .sortedByDescending { it.start.orEmpty() }

private fun WinLossDto?.toDomain() = WinLoss(wins = this?.w ?: 0, losses = this?.l ?: 0)

internal fun FormDto.toDomain() = Form(
    overall = overall.toDomain(),
    vsP = vp.toDomain(),
    vsT = vt.toDomain(),
    vsZ = vz.toDomain(),
    since = windowStart,
)

internal fun PlayerLiteDto.toRef() = PlayerRef(id = id, tag = tag, race = race, country = country)

/** Rating history on the display scale; versus-race values include the base rating, as on the site. */
internal fun List<RatingDto>.toRatingPoints(): List<RatingPoint> =
    distinctBy { it.period }.sortedBy { it.period }.map {
        RatingPoint(
            period = it.period,
            rating = it.displayRating ?: RatingScale.display(it.rating),
            vsP = RatingScale.displayVersus(it.rating, it.ratingVsP),
            vsT = RatingScale.displayVersus(it.rating, it.ratingVsT),
            vsZ = RatingScale.displayVersus(it.rating, it.ratingVsZ),
            position = it.position,
        )
    }

internal fun HallOfFameDto.toDomain() = data.map {
    HallOfFameEntry(
        rank = it.rank,
        player = it.player.toRef(),
        domination = it.domination,
        from = it.start?.start,
        to = it.end?.end,
    )
}

private fun PeakRecordDto.toDomain() =
    PeakRecord(player = player.toRef(), rating = displayValue, period = period, date = periodEnd)

internal fun PeakRecordsDto.toDomain() = PeakRecords(
    overall = overall.map { it.toDomain() },
    vsP = vp.map { it.toDomain() },
    vsT = vt.map { it.toDomain() },
    vsZ = vz.map { it.toDomain() },
)

internal fun RatingTrajectoriesDto.toDomain() = data.map { trajectory ->
    RatingTrajectory(
        player = trajectory.player.toRef(),
        peak = trajectory.peakDisplayRating,
        points = trajectory.ratings.map { TrajectoryPoint(period = it.period, rating = it.displayRating, date = it.date) },
    )
}

internal fun EarningsPageDto.toDomain() = EarningsPage(
    entries = data.map { EarningsEntry(rank = it.rank, player = it.player.toRef(), usd = it.totalUsd.toLong()) },
    total = page.total,
    nextOffset = nextOffset(page.offset, data.size, page.total, page.next),
    totalUsd = summary?.totalUsd?.toLong(),
)

internal fun TransfersDto.toDomain() = data.map {
    Transfer(
        player = it.player.toRef(),
        date = it.date,
        joined = it.joined.map { team -> team.toDomain() },
        left = it.left.map { team -> team.toDomain() },
    )
}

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

internal fun MatchDto.toEntity(fetchedAt: Long) = MatchEntity(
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
