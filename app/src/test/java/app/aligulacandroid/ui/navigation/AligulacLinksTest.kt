package app.aligulacandroid.ui.navigation

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AligulacLinksTest {
    @Test
    fun playerPagesAndTheirSubpagesOpenThePlayer() {
        assertEquals(AppLink.Player(485), AligulacLinks.parse("https://aligulac.com/players/485-Serral/"))
        assertEquals(AppLink.Player(485), AligulacLinks.parse("http://www.aligulac.com/players/485-Serral/results/"))
        assertEquals(AppLink.Player(485), AligulacLinks.parse("https://aligulac.com/players/485/"))
    }

    @Test
    fun teamsEventsAndResults() {
        assertEquals(AppLink.Team(505), AligulacLinks.parse("https://aligulac.com/teams/505-BASILISK/"))
        assertEquals(AppLink.Teams, AligulacLinks.parse("https://aligulac.com/teams/"))
        assertEquals(AppLink.Event(159753), AligulacLinks.parse("https://aligulac.com/results/events/159753-GSL-2026/"))
        assertEquals(
            AppLink.Results(LocalDate.of(2026, 11, 13)),
            AligulacLinks.parse("https://aligulac.com/results/?d=2026-11-13"),
        )
        assertEquals(AppLink.Results(null), AligulacLinks.parse("https://aligulac.com/results/?d=garbage"))
    }

    @Test
    fun periodsCarryTheSiteFilters() {
        assertEquals(AppLink.Periods, AligulacLinks.parse("https://aligulac.com/periods/"))
        assertEquals(
            AppLink.Rankings(period = 400, race = "Z", country = "KR", matchup = "vp"),
            AligulacLinks.parse("https://aligulac.com/periods/400/?race=z&nats=kr&sort=vp"),
        )
        assertEquals(
            AppLink.Rankings(period = null, race = null, country = null, matchup = null),
            AligulacLinks.parse("https://aligulac.com/periods/latest/?race=ptzrs&nats=all"),
        )
    }

    @Test
    fun recordsEarningsAndCompare() {
        assertEquals(AppLink.Records(RecordsTab.PEAKS), AligulacLinks.parse("https://aligulac.com/records/race/"))
        assertEquals(AppLink.Earnings(2025), AligulacLinks.parse("https://aligulac.com/earnings/?year=2025"))
        assertEquals(AppLink.HeadToHead(485, 49), AligulacLinks.parse("https://aligulac.com/misc/compare/485-Serral,49-Maru/"))
        assertNull(AligulacLinks.parse("https://aligulac.com/misc/compare/485-Serral,49-Maru,5878-Clem/"))
    }

    @Test
    fun otherHostsAndUnknownPagesAreRefused() {
        assertNull(AligulacLinks.parse("https://example.com/players/485-Serral/"))
        assertNull(AligulacLinks.parse("https://aligulac.com/admin/"))
        assertNull(AligulacLinks.parse("not a url"))
    }

    @Test
    fun sharedUrlsUseTheSiteSlugs() {
        assertEquals("https://aligulac.com/players/485-Serral/", AligulacLinks.playerUrl(485, "Serral"))
        assertEquals("https://aligulac.com/teams/1-Team-Liquid/", AligulacLinks.teamUrl(1, "Team Liquid"))
        assertEquals(AppLink.Team(1), AligulacLinks.parse(AligulacLinks.teamUrl(1, "Team Liquid")))
    }
}
