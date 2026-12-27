package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tablecraft_prefs")

data class UserProgressStats(
    val totalXp: Int = 0,
    val dailyStreak: Int = 0,
    val lastPracticeEpochDay: Long = -1L,
    val selectedTable: Int = 12,
    val soundChimesEnabled: Boolean = true
)

class TablePreferences(private val context: Context) {
    private object Keys {
        val TOTAL_XP = intPreferencesKey("total_xp")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val LAST_PRACTICE_DAY = longPreferencesKey("last_practice_day")
        val SELECTED_TABLE = intPreferencesKey("selected_table")
        val SOUND_CHIMES = booleanPreferencesKey("sound_chimes")
        val DODGING_TABLES = stringPreferencesKey("dodging_tables")
    }

    val statsFlow: Flow<UserProgressStats> = context.dataStore.data.map { prefs ->
        UserProgressStats(
            totalXp = prefs[Keys.TOTAL_XP] ?: 0,
            dailyStreak = prefs[Keys.DAILY_STREAK] ?: 0,
            lastPracticeEpochDay = prefs[Keys.LAST_PRACTICE_DAY] ?: -1L,
            selectedTable = prefs[Keys.SELECTED_TABLE] ?: 12,
            soundChimesEnabled = prefs[Keys.SOUND_CHIMES] ?: true
        )
    }

    val dodgingTablesFlow: Flow<Set<Int>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.DODGING_TABLES]
        if (raw.isNullOrBlank()) {
            (12..19).toSet()
        } else {
            raw.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 12..19 }.toSet()
                .ifEmpty { (12..19).toSet() }
        }
    }

    suspend fun setSelectedTable(tableNum: Int) {
        context.dataStore.edit { it[Keys.SELECTED_TABLE] = tableNum.coerceIn(12, 19) }
    }

    suspend fun setDodgingTables(tables: Set<Int>) {
        val clean = tables.filter { it in 12..19 }.sorted()
        context.dataStore.edit {
            it[Keys.DODGING_TABLES] = if (clean.isEmpty()) "12,13,14,15,16,17,18,19" else clean.joinToString(",")
        }
    }

    suspend fun setSoundChimesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_CHIMES] = enabled }
    }

    suspend fun awardXpAndTouchStreak(xpDelta: Int, epochDayToday: Long) {
        context.dataStore.edit { prefs ->
            val currentXp = prefs[Keys.TOTAL_XP] ?: 0
            prefs[Keys.TOTAL_XP] = (currentXp + xpDelta).coerceAtLeast(0)

            val lastDay = prefs[Keys.LAST_PRACTICE_DAY] ?: -1L
            val currentStreak = prefs[Keys.DAILY_STREAK] ?: 0
            val newStreak = when {
                lastDay == epochDayToday -> currentStreak.coerceAtLeast(1)
                lastDay == epochDayToday - 1L -> currentStreak + 1
                else -> 1
            }
            prefs[Keys.DAILY_STREAK] = newStreak
            prefs[Keys.LAST_PRACTICE_DAY] = epochDayToday
        }
    }

    suspend fun resetStats() {
        context.dataStore.edit {
            it[Keys.TOTAL_XP] = 0
            it[Keys.DAILY_STREAK] = 0
            it[Keys.LAST_PRACTICE_DAY] = -1L
        }
    }
}
