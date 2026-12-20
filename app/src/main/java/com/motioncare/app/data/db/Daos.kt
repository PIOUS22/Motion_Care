package com.motioncare.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UsageDao {
    @Query("SELECT * FROM daily_usage WHERE dateKey = :key")
    abstract fun observeDay(key: String): Flow<DailyUsageEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun ensureDay(e: DailyUsageEntity): Long

    @Query("UPDATE daily_usage SET feedSeconds = feedSeconds + :s WHERE dateKey = :key")
    abstract suspend fun incSeconds(key: String, s: Long)

    @Query("UPDATE daily_usage SET blockedAttempts = blockedAttempts + 1 WHERE dateKey = :key")
    abstract suspend fun incBlocked(key: String)

    @Transaction
    open suspend fun addSeconds(key: String, s: Long) {
        ensureDay(DailyUsageEntity(key))
        incSeconds(key, s)
    }

    @Transaction
    open suspend fun addBlocked(key: String) {
        ensureDay(DailyUsageEntity(key))
        incBlocked(key)
    }
}

@Dao
interface EventDao {
    @Insert
    suspend fun insert(e: DetectionEventEntity)

    @Query("DELETE FROM detection_events WHERE timestamp < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)
}

@Dao
interface BypassDao {
    @Insert
    suspend fun insert(e: BypassRecordEntity)

    @Query("SELECT COUNT(*) FROM bypass_records WHERE dateKey = :key")
    fun observeCount(key: String): Flow<Int>
}

@Dao
interface FocusDao {
    @Insert
    suspend fun insert(e: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions ORDER BY startMs DESC LIMIT :limit")
    fun observeHistory(limit: Int): Flow<List<FocusSessionEntity>>

    @Query(
        "UPDATE focus_sessions SET endedEarlyAt = :now " +
            "WHERE endedEarlyAt IS NULL AND startMs + plannedMinutes * 60000 > :now"
    )
    suspend fun endActive(now: Long)
}
