package ca.skrzypek.zndrflips.play.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.zndrflipsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zndrflips_prefs",
)

/**
 * Single source of truth for persisted Zndrflips state using DataStore Preferences
 * with structured Kotlinx Serialization JSON. Synchronizes changes to the Glance widget.
 */
class ZndrflipsRepository(
    private val dataStore: DataStore<Preferences>,
    private val onStatePersisted: suspend () -> Unit = {},
) {
    val stateFlow: Flow<ZndrflipsState> = dataStore.data
        .map { prefs ->
            ZndrflipsJson.decodeOrDefault(prefs[STATE_JSON_KEY])
        }

    val stateResultFlow: Flow<Result<ZndrflipsState>> = dataStore.data
        .map { prefs ->
            runCatching { ZndrflipsJson.decodeOrDefault(prefs[STATE_JSON_KEY]) }
        }

    suspend fun currentState(): ZndrflipsState = stateFlow.first()

    suspend fun updateState(transform: (ZndrflipsState) -> ZndrflipsState): ZndrflipsState {
        var updated = ZndrflipsState()
        dataStore.edit { prefs ->
            val current = ZndrflipsJson.decodeOrDefault(prefs[STATE_JSON_KEY])
            updated = transform(current)
            prefs[STATE_JSON_KEY] = ZndrflipsJson.encode(updated)
        }
        onStatePersisted()
        return updated
    }

    suspend fun resetCorruptedState(): ZndrflipsState {
        val fresh = ZndrflipsState()
        dataStore.edit { prefs ->
            prefs[STATE_JSON_KEY] = ZndrflipsJson.encode(fresh)
        }
        onStatePersisted()
        return fresh
    }

    companion object {
        val STATE_JSON_KEY = stringPreferencesKey("zndrflips_state_json")
    }
}
