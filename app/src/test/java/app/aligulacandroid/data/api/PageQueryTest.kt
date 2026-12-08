package app.aligulacandroid.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageQueryTest {
    @Test
    fun offsetLinksDropLimit() {
        // next link from the captured head-to-head response
        val meta = PageMeta(limit = 2, offset = 0, total = 37, next = "/aligulac/api/v1/players/49/vs/485/matches?limit=2&offset=2")
        assertEquals(mapOf("offset" to "2"), meta.nextPageQuery())
    }

    @Test
    fun cursorLinksAreDecoded() {
        val meta = PageMeta(next = "/aligulac/api/v1/events/1/matches?cursor=abc%3D%3D&limit=50")
        assertEquals(mapOf("cursor" to "abc=="), meta.nextPageQuery())
    }

    @Test
    fun otherParametersAreKept() {
        val meta = PageMeta(next = "/aligulac/api/v1/teams?limit=2&offset=2&sort=-ak")
        assertEquals(mapOf("offset" to "2", "sort" to "-ak"), meta.nextPageQuery())
    }

    @Test
    fun lastPageHasNoNext() {
        assertNull(PageMeta(next = null).nextPageQuery())
        assertNull(PageMeta(next = "/aligulac/api/v1/teams?limit=2").nextPageQuery())
    }
}
