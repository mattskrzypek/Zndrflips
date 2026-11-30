package ca.skrzypek.zndrflips.play.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object ZndrflipsJson {
    val codec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun encode(state: ZndrflipsState): String =
        codec.encodeToString(ZndrflipsState.serializer(), state)

    fun decodeOrDefault(raw: String?): ZndrflipsState {
        if (raw == null) return ZndrflipsState()
        val state = codec.decodeFromString(ZndrflipsState.serializer(), raw)
        return when (state.schemaVersion) {
            1 -> {
                // Older builds counted an entire batch or auto-chain as one toss.
                val extraRolls = state.history.sumOf { record ->
                    if (record.previousLongestStreak == null) (record.rolls.size - 1).toLong() else 0L
                }
                state.copy(schemaVersion = ZndrflipsState.CURRENT_SCHEMA_VERSION, flipSequence = state.flipSequence + extraRolls)
            }
            ZndrflipsState.CURRENT_SCHEMA_VERSION -> state
            else -> throw SerializationException("Unsupported saved game version ${state.schemaVersion}.")
        }
    }
}
