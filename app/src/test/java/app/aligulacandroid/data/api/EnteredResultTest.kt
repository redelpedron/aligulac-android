package app.aligulacandroid.data.api

import app.aligulacandroid.domain.EnteredResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnteredResultTest {
    @Test
    fun queryValueIsSortedSoTheCacheKeyIsStable() {
        val results = listOf(EnteredResult("w", 2, 1), EnteredResult("1", 2, 0), EnteredResult("2", 1, 2))
        assertEquals("1:2-0,2:1-2,w:2-1", results.toQueryValue())
    }

    @Test
    fun bracketIdsWithDashesKeepTheirScoreAfterTheLastColon() {
        assertEquals("1-2:0-2", listOf(EnteredResult("1-2", 0, 2)).toQueryValue())
    }

    @Test
    fun noResultsMeansNoParameter() {
        assertNull(emptyList<EnteredResult>().toQueryValue())
    }
}
