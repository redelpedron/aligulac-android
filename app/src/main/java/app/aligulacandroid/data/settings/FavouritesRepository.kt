package app.aligulacandroid.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * A pinned player or team. The label and race are stored with it so favourites still show
 * properly when the cache has been wiped or the device is offline.
 */
@Serializable
data class Favourite(
    val kind: Kind,
    val id: Int,
    val label: String,
    val race: String? = null,
    val country: String? = null,
) {
    enum class Kind { PLAYER, TEAM }
}

/** Adds [favourite] if absent (at the end), removes it if present. Matching is by kind and id. */
fun List<Favourite>.toggled(favourite: Favourite): List<Favourite> =
    if (any { it.kind == favourite.kind && it.id == favourite.id }) {
        filterNot { it.kind == favourite.kind && it.id == favourite.id }
    } else {
        this + favourite
    }

internal object FavouritesCodec {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Favourite.serializer())

    fun decode(raw: String?): List<Favourite> =
        raw?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }.orEmpty()

    fun encode(favourites: List<Favourite>): String = json.encodeToString(serializer, favourites)
}

private val Context.favouritesDataStore: DataStore<Preferences> by preferencesDataStore(name = "favourites")

/** User data, kept in DataStore so cache wipes never touch it. */
class FavouritesRepository(context: Context) {
    private val dataStore = context.favouritesDataStore

    val favourites: Flow<List<Favourite>> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { FavouritesCodec.decode(it[KEY]) }
        .distinctUntilChanged()

    fun isFavourite(kind: Favourite.Kind, id: Int): Flow<Boolean> =
        favourites.map { list -> list.any { it.kind == kind && it.id == id } }.distinctUntilChanged()

    suspend fun toggle(favourite: Favourite) {
        dataStore.edit { prefs ->
            prefs[KEY] = FavouritesCodec.encode(FavouritesCodec.decode(prefs[KEY]).toggled(favourite))
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("favourites")
    }
}
