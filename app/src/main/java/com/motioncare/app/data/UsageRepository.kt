package com.motioncare.app.data

import com.motioncare.app.data.db.AppDatabase
import com.motioncare.app.data.db.BypassRecordEntity
import com.motioncare.app.data.db.DailyUsageEntity
import com.motioncare.app.data.db.DetectionEventEntity
import com.motioncare.app.data.db.FocusSessionEntity
import com.motioncare.app.domain.model.Action
import com.motioncare.app.domain.model.DetectionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageRepository @Inject constructor(private val db: AppDatabase) {
    private val usage = db.usageDao()
    private val events = db.eventDao()
    private val bypasses = db.bypassDao()
    private val focus = db.focusDao()

    /** Day boundaries use the device's local time zone. */
    fun todayKey(): String = LocalDate.now().toString()

    private fun dayKeys(): Flow<String> = flow {
        while (true) {
            emit(todayKey())
            delay(30_000)
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeToday(): Flow<DailyUsageEntity> =
        dayKeys().flatMapLatest { k -> usage.observeDay(k).map { it ?: DailyUsageEntity(k) } }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeBypassesToday(): Flow<Int> = dayKeys().flatMapLatest { bypasses.observeCount(it) }

    fun focusHistory(): Flow<List<FocusSessionEntity>> = focus.observeHistory(20)

    suspend fun addFeedSecond() = usage.addSeconds(todayKey(), 1)

    suspend fun addBlockedAttempt() = usage.addBlocked(todayKey())

    suspend fun recordEvent(pkg: String, d: DetectionResult, action: Action) {
        events.insert(
            DetectionEventEntity(
                timestamp = System.currentTimeMillis(),
                packageName = pkg,
                feedType = d.feedType.name,
                confidence = d.confidence,
                decision = action.name,
                detectorVersion = d.detectorVersion,
            )
        )
    }

    suspend fun recordBypass(minutes: Int) {
        bypasses.insert(BypassRecordEntity(timestamp = System.currentTimeMillis(), dateKey = todayKey(), minutes = minutes))
    }

    suspend fun startFocus(minutes: Int, startMs: Long) {
        focus.insert(FocusSessionEntity(startMs = startMs, plannedMinutes = minutes))
    }

    suspend fun endActiveFocus(nowMs: Long) = focus.endActive(nowMs)

    suspend fun purgeEventsOlderThan(days: Int) {
        events.deleteOlderThan(System.currentTimeMillis() - days * 86_400_000L)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) { db.clearAllTables() }
}
