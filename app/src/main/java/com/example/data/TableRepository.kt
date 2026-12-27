package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class TableRepository(
    private val dao: TableDao,
    private val prefs: TablePreferences
) {
    constructor(context: Context) : this(
        dao = TableCraftDatabase.getInstance(context).tableDao(),
        prefs = TablePreferences(context.applicationContext)
    )

    val allFactsFlow: Flow<List<FactMasteryEntity>> = dao.observeAllFacts()
    val recentSessionsFlow: Flow<List<SessionLogEntity>> = dao.observeRecentSessions()
    val gameRecordsFlow: Flow<List<GameRecordEntity>> = dao.observeGameRecords()
    val statsFlow: Flow<UserProgressStats> = prefs.statsFlow
    val dodgingTablesFlow: Flow<Set<Int>> = prefs.dodgingTablesFlow

    fun observeDueFacts(nowMillis: Long = System.currentTimeMillis()): Flow<List<FactMasteryEntity>> =
        dao.observeDueFacts(nowMillis)

    suspend fun ensureSeeded() {
        if (dao.countFacts() >= 80) return
        val initialFacts = buildList {
            for (t in MathTricks.tablesRange) {
                for (m in MathTricks.multipliersRange) {
                    add(
                        FactMasteryEntity(
                            factKey = MathTricks.factKey(t, m),
                            tableNum = t,
                            multiplier = m
                        )
                    )
                }
            }
        }
        dao.insertAllIfMissing(initialFacts)
    }

    suspend fun setSelectedTable(tableNum: Int) = prefs.setSelectedTable(tableNum)

    suspend fun setDodgingTables(tables: Set<Int>) = prefs.setDodgingTables(tables)

    suspend fun setSoundChimesEnabled(enabled: Boolean) = prefs.setSoundChimesEnabled(enabled)

    suspend fun recordFactAttempt(
        tableNum: Int,
        multiplier: Int,
        isCorrect: Boolean,
        responseMs: Long
    ) {
        if (tableNum !in MathTricks.tablesRange || multiplier !in MathTricks.multipliersRange) return
        ensureSeeded()
        val key = MathTricks.factKey(tableNum, multiplier)
        val now = System.currentTimeMillis()
        val current = dao.getFact(key) ?: FactMasteryEntity(
            factKey = key,
            tableNum = tableNum,
            multiplier = multiplier
        )
        val updated = MathTricks.applySpacedRepetition(current, isCorrect, responseMs, now)
        dao.upsertFact(updated)
    }

    suspend fun recordSession(
        mode: String,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        bestStreak: Int,
        durationSec: Int
    ): Int {
        val xp = (correctCount * 10) + (bestStreak * 4) + (score / 15)
        val now = System.currentTimeMillis()
        dao.insertSession(
            SessionLogEntity(
                mode = mode,
                score = score,
                correctCount = correctCount,
                totalQuestions = totalQuestions,
                bestStreak = bestStreak,
                durationSec = durationSec,
                xpEarned = xp,
                timestampMillis = now
            )
        )
        val epochDay = TimeUnit.MILLISECONDS.toDays(now)
        prefs.awardXpAndTouchStreak(xp, epochDay)
        return xp
    }

    suspend fun updateGameRecord(gameId: String, score: Int, timeSec: Int = 0) {
        val existing = dao.getGameRecord(gameId)
        val newBestTime = when {
            timeSec <= 0 -> existing?.bestTimeSec ?: 0
            existing == null || existing.bestTimeSec == 0 -> timeSec
            else -> minOf(existing.bestTimeSec, timeSec)
        }
        val updated = GameRecordEntity(
            gameId = gameId,
            highScore = maxOf(existing?.highScore ?: 0, score),
            bestTimeSec = newBestTime,
            gamesPlayed = (existing?.gamesPlayed ?: 0) + 1,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertGameRecord(updated)
    }

    suspend fun resetAllProgress() {
        dao.clearFacts()
        dao.clearSessions()
        dao.clearGameRecords()
        prefs.resetStats()
        ensureSeeded()
    }
}
