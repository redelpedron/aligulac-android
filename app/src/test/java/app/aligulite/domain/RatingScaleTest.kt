package app.aligulite.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RatingScaleTest {
    // Serral's rating snapshot from match 499557 (captured API sample).
    private val serral = 2.7888221160652824
    private val serralVsZ = -0.21846064363395826

    @Test
    fun displayMatchesAligulacScale() {
        assertEquals(3789, RatingScale.display(serral))
        assertEquals(1000, RatingScale.display(0.0))
    }

    @Test
    fun versusRaceAddsTheOffset() {
        assertEquals(3570, RatingScale.displayVersus(serral, serralVsZ))
    }

    @Test
    fun diffsScaleWithoutTheOffset() {
        assertEquals(43, RatingScale.displayDiff(0.0427))
        assertEquals(-4, RatingScale.displayDiff(-0.004))
    }
}
