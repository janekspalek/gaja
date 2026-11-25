package com.gaja.app.data.saved

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gaja.app.domain.Place
import com.gaja.app.domain.Ride
import com.gaja.app.domain.SavedKind
import com.gaja.app.domain.SavedPlace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "gaja")

@Serializable
data class StoredTrip(val from: Place, val to: Place)

/** Saved places and recent trips, kept on the device in DataStore as JSON. */
class SavedStore(private val context: Context, private val json: Json) {
    private val savedKey = stringPreferencesKey("saved_places")
    private val recentsKey = stringPreferencesKey("recent_trips")
    private val ridesKey = stringPreferencesKey("rides")
    private val ridesSer = ListSerializer(Ride.serializer())
    private val placesSer = ListSerializer(SavedPlace.serializer())
    private val tripsSer = ListSerializer(StoredTrip.serializer())

    val saved: Flow<List<SavedPlace>> = context.dataStore.data.map { p ->
        p[savedKey]?.let { runCatching { json.decodeFromString(placesSer, it) }.getOrNull() } ?: emptyList()
    }

    val recents: Flow<List<StoredTrip>> = context.dataStore.data.map { p ->
        p[recentsKey]?.let { runCatching { json.decodeFromString(tripsSer, it) }.getOrNull() } ?: emptyList()
    }

    private suspend fun editSaved(block: (List<SavedPlace>) -> List<SavedPlace>) {
        context.dataStore.edit { p ->
            val cur = p[savedKey]?.let { runCatching { json.decodeFromString(placesSer, it) }.getOrNull() } ?: emptyList()
            p[savedKey] = json.encodeToString(placesSer, block(cur))
        }
    }

    /** Home and Work are single slots: setting one replaces the old one. */
    suspend fun setSlot(kind: SavedKind, place: Place) = editSaved { list ->
        list.filterNot { it.kind == kind } + SavedPlace("slot_${kind.name.lowercase()}", kind, place.name, place)
    }

    /** Adds a favourite or station; saving the same place twice keeps one row. */
    suspend fun add(place: Place, stationId: String? = null) = editSaved { list ->
        val kind = if (stationId != null) SavedKind.STATION else SavedKind.FAVORITE
        if (list.any { it.place.id == place.id && it.kind == kind }) list
        else list + SavedPlace(UUID.randomUUID().toString(), kind, place.name, place, stationId)
    }

    suspend fun rename(id: String, label: String) = editSaved { list ->
        list.map { if (it.id == id && label.isNotBlank()) it.copy(label = label.trim()) else it }
    }

    suspend fun remove(id: String) = editSaved { list -> list.filterNot { it.id == id } }

    suspend fun removeStation(stationId: String) = editSaved { list -> list.filterNot { it.stationId == stationId } }

    suspend fun setRecents(trips: List<StoredTrip>) {
        context.dataStore.edit { it[recentsKey] = json.encodeToString(tripsSer, trips) }
    }

    // Newest first.
    val rides: Flow<List<Ride>> = context.dataStore.data.map { p ->
        p[ridesKey]?.let { runCatching { json.decodeFromString(ridesSer, it) }.getOrNull() } ?: emptyList()
    }

    /** Keeps the latest 200 rides. */
    suspend fun addRide(ride: Ride) {
        context.dataStore.edit { p ->
            val cur = p[ridesKey]?.let { runCatching { json.decodeFromString(ridesSer, it) }.getOrNull() } ?: emptyList()
            p[ridesKey] = json.encodeToString(ridesSer, (listOf(ride) + cur).take(200))
        }
    }

    suspend fun clearRides() { context.dataStore.edit { it.remove(ridesKey) } }
}
