package app.aligulacandroid.ui.picker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PickedPlayerTest {
    @Test
    fun roundTripsThroughSavedState() {
        val player = PickedPlayer(5414, "Reynor", "Z", "IT")
        assertEquals(player, PickedPlayer.decode(player.encode()))
    }

    @Test
    fun tagsWithSeparatorsSurvive() {
        val player = PickedPlayer(23829, "南忧|x", "Z", null)
        assertEquals(player, PickedPlayer.decode(player.encode()))
    }

    @Test
    fun missingOrBrokenValuesDecodeToNull() {
        assertNull(PickedPlayer.decode(null))
        assertNull(PickedPlayer.decode("garbage"))
    }
}
