package app.aligulacandroid.data.repository

import app.aligulacandroid.data.db.PeriodEntity
import app.aligulacandroid.domain.Period
import org.junit.Assert.assertEquals
import org.junit.Test

class DomainMappersTest {
    @Test
    fun periodKeepsWhatTheRankingsScreenShows() {
        val row = PeriodEntity(
            id = 437, startDate = "2026-11-01", endDate = "2026-11-15",
            computed = true, needsRecompute = false, numGames = 76, fetchedAt = 123,
        )
        assertEquals(Period(id = 437, startDate = "2026-11-01", endDate = "2026-11-15"), row.toDomain())
    }
}
