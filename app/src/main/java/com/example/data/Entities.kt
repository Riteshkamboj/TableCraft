package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MasteryTier(val label: String) {
    NEW("New"),
    LEARNING("Learning"),
    FAMILIAR("Familiar"),
    MASTERED("Mastered")
}

@Entity(tableName = "fact_mastery")
data class FactMasteryEntity(
    @PrimaryKey val factKey: String,
    val tableNum: Int,
    val multiplier: Int,
    val attempts: Int = 0,
    val correctCount: Int = 0,
    val streak: Int = 0,
    val avgResponseMs: Long = 0L,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val nextReviewAtMillis: Long = 0L,
    val lastPracticedAtMillis: Long = 0L
) {
    val product: Int get() = tableNum * multiplier

    val accuracy: Float
        get() = if (attempts == 0) 0f else correctCount.toFloat() / attempts.toFloat()

    val tier: MasteryTier
        get() = when {
            attempts == 0 -> MasteryTier.NEW
            streak >= 4 && accuracy >= 0.85f -> MasteryTier.MASTERED
            streak >= 2 -> MasteryTier.FAMILIAR
            else -> MasteryTier.LEARNING
        }
}

@Entity(tableName = "session_logs")
data class SessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mode: String,
    val score: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val bestStreak: Int,
    val durationSec: Int,
    val xpEarned: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_records")
data class GameRecordEntity(
    @PrimaryKey val gameId: String,
    val highScore: Int = 0,
    val bestTimeSec: Int = 0,
    val gamesPlayed: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
