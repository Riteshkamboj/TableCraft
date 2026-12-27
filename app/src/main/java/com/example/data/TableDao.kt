package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TableDao {
    @Query("SELECT * FROM fact_mastery ORDER BY tableNum ASC, multiplier ASC")
    fun observeAllFacts(): Flow<List<FactMasteryEntity>>

    @Query("SELECT * FROM fact_mastery WHERE tableNum = :tableNum ORDER BY multiplier ASC")
    fun observeTableFacts(tableNum: Int): Flow<List<FactMasteryEntity>>

    @Query("SELECT * FROM fact_mastery WHERE attempts > 0 AND nextReviewAtMillis <= :nowMillis ORDER BY nextReviewAtMillis ASC")
    fun observeDueFacts(nowMillis: Long): Flow<List<FactMasteryEntity>>

    @Query("SELECT * FROM fact_mastery WHERE factKey = :factKey LIMIT 1")
    suspend fun getFact(factKey: String): FactMasteryEntity?

    @Query("SELECT COUNT(*) FROM fact_mastery")
    suspend fun countFacts(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfMissing(facts: List<FactMasteryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFact(fact: FactMasteryEntity)

    @Insert
    suspend fun insertSession(session: SessionLogEntity)

    @Query("SELECT * FROM session_logs ORDER BY timestampMillis DESC LIMIT 20")
    fun observeRecentSessions(): Flow<List<SessionLogEntity>>

    @Query("SELECT * FROM game_records")
    fun observeGameRecords(): Flow<List<GameRecordEntity>>

    @Query("SELECT * FROM game_records WHERE gameId = :gameId LIMIT 1")
    suspend fun getGameRecord(gameId: String): GameRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGameRecord(record: GameRecordEntity)

    @Query("DELETE FROM fact_mastery")
    suspend fun clearFacts()

    @Query("DELETE FROM session_logs")
    suspend fun clearSessions()

    @Query("DELETE FROM game_records")
    suspend fun clearGameRecords()
}
