package com.motioncare.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DetectionEventEntity::class,
        DailyUsageEntity::class,
        FocusSessionEntity::class,
        BypassRecordEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usageDao(): UsageDao
    abstract fun eventDao(): EventDao
    abstract fun bypassDao(): BypassDao
    abstract fun focusDao(): FocusDao
}
