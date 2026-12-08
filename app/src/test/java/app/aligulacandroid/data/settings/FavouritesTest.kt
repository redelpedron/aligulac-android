package app.aligulacandroid.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FavouritesTest {
    private val serral = Favourite(Favourite.Kind.PLAYER, 485, "Serral", "Z", "FI")
    private val basilisk = Favourite(Favourite.Kind.TEAM, 505, "BASILISK")

    @Test
    fun toggleAddsThenRemoves() {
        val added = emptyList<Favourite>().toggled(serral)
        assertEquals(listOf(serral), added)
        assertTrue(added.toggled(serral).isEmpty())
    }

    @Test
    fun newFavouritesGoToTheEnd() {
        assertEquals(listOf(serral, basilisk), listOf(serral).toggled(basilisk))
    }

    @Test
    fun matchingIsByKindAndIdNotLabel() {
        // A renamed player still toggles off.
        val renamed = serral.copy(label = "SerraL")
        assertTrue(listOf(serral).toggled(renamed).isEmpty())
        // The same number for a team and a player are different favourites.
        val teamWithSameId = Favourite(Favourite.Kind.TEAM, 485, "Some team")
        assertEquals(2, listOf(serral).toggled(teamWithSameId).size)
    }

    @Test
    fun codecRoundTripsAndToleratesGarbage() {
        val list = listOf(serral, basilisk)
        assertEquals(list, FavouritesCodec.decode(FavouritesCodec.encode(list)))
        assertTrue(FavouritesCodec.decode(null).isEmpty())
        assertTrue(FavouritesCodec.decode("not json").isEmpty())
    }
}
