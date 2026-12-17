package com.example.spaceshooter.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.proceduralDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "space_shooter_procedural_telemetry"
)

data class PersistedProceduralState(
    val recentVictories: Int = 0,
    val recentFailures: Int = 0,
    val lastBossPerformance: Float = 0.5f,
    val patternMemorySerialized: String = ""
)

/**
 * Persists adaptive difficulty streaks and pattern-memory history safely,
 * ignoring missing or corrupted values without ever breaking saved progression.
 */
class ProceduralTelemetryRepository(private val context: Context) {

    private object Keys {
        val RECENT_VICTORIES = intPreferencesKey("recent_victories")
        val RECENT_FAILURES = intPreferencesKey("recent_failures")
        val LAST_BOSS_PERF = floatPreferencesKey("last_boss_performance")
        val PATTERN_MEMORY = stringPreferencesKey("pattern_memory_state")
    }

    suspend fun loadOnce(): PersistedProceduralState =
        runCatching {
            context.proceduralDataStore.data.map { prefs ->
                PersistedProceduralState(
                    recentVictories = (prefs[Keys.RECENT_VICTORIES] ?: 0).coerceIn(0, 12),
                    recentFailures = (prefs[Keys.RECENT_FAILURES] ?: 0).coerceIn(0, 12),
                    lastBossPerformance = (prefs[Keys.LAST_BOSS_PERF] ?: 0.5f).coerceIn(0.1f, 1.0f),
                    patternMemorySerialized = prefs[Keys.PATTERN_MEMORY].orEmpty()
                )
            }.first()
        }.getOrDefault(PersistedProceduralState())

    suspend fun save(state: PersistedProceduralState) {
        runCatching {
            context.proceduralDataStore.edit { prefs ->
                prefs[Keys.RECENT_VICTORIES] = state.recentVictories.coerceIn(0, 12)
                prefs[Keys.RECENT_FAILURES] = state.recentFailures.coerceIn(0, 12)
                prefs[Keys.LAST_BOSS_PERF] = state.lastBossPerformance.coerceIn(0.1f, 1.0f)
                prefs[Keys.PATTERN_MEMORY] = state.patternMemorySerialized.take(4096)
            }
        }
    }
}
