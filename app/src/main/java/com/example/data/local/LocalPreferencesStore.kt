package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SavedPlace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hereiam_prefs")

class LocalPreferencesStore(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("hereiam_dark")
    private val arrivalAlertsKey = booleanPreferencesKey("hereiam_arrivals")
    private val placesJsonKey = stringPreferencesKey("hereiam_places")

    val darkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val arrivalAlerts: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[arrivalAlertsKey] ?: false
    }

    val savedPlaces: Flow<List<SavedPlace>> = context.dataStore.data.map { prefs ->
        parsePlaces(prefs[placesJsonKey])
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[darkModeKey] = enabled }
    }

    suspend fun setArrivalAlerts(enabled: Boolean) {
        context.dataStore.edit { it[arrivalAlertsKey] = enabled }
    }

    suspend fun savePlaces(places: List<SavedPlace>) {
        val array = JSONArray()
        places.forEach { place ->
            array.put(
                JSONObject().apply {
                    put("id", place.id)
                    put("name", place.name)
                    put("lat", place.lat)
                    put("lng", place.lng)
                    put("radius", place.radius)
                }
            )
        }
        context.dataStore.edit { it[placesJsonKey] = array.toString() }
    }

    private fun parsePlaces(raw: String?): List<SavedPlace> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val lat = obj.optDouble("lat", Double.NaN)
                    val lng = obj.optDouble("lng", Double.NaN)
                    val radius = obj.optDouble("radius", 100.0)
                    if (!lat.isNaN() && !lng.isNaN()) {
                        add(SavedPlace(id = id, name = name, lat = lat, lng = lng, radius = radius))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
