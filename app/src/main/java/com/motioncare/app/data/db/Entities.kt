package com.motioncare.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "detection_events", indices = [Index("timestamp")])
data class DetectionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val packageName: String,
    val feedType: String,
    val confidence: Float,
    val decision: String,
    val detectorVersion: String,
)

@Entity(tableName = "daily_usage")
data class DailyUsageEntity(
    @PrimaryKey val dateKey: String,
    val feedSeconds: Long = 0,
    val blockedAttempts: Int = 0,
)

@Entity(tableName = "focus_sessions", indices = [Index("startMs")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startMs: Long,
    val plannedMinutes: Int,
    val endedEarlyAt: Long? = null,
)

@Entity(tableName = "bypass_records", indices = [Index("dateKey")])
data class BypassRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val dateKey: String,
    val minutes: Int,
)
