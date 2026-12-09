package app.aligulacandroid.data.repository

import app.aligulacandroid.domain.RemoteDataException
import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshResultTest {
    private val offline = RemoteDataException.Network(IOException("offline"))

    @Test
    fun freshAndUpdatedResultsHaveData() {
        assertTrue(RefreshResult.Fresh.hasData)
        assertTrue(RefreshResult.Updated.hasData)
    }

    @Test
    fun aFailureHasDataOnlyWhenSomethingWasAlreadyCached() {
        assertTrue(RefreshResult.Failed(offline, hasCachedData = true).hasData)
        assertFalse(RefreshResult.Failed(offline, hasCachedData = false).hasData)
    }
}
