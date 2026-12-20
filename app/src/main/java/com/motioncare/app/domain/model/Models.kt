package com.motioncare.app.domain.model

enum class FeedType { SHORTS, REELS, TIKTOK_FEED, NONE, UNKNOWN }

data class DetectionResult(
    val isFeed: Boolean,
    val confidence: Float,
    val feedType: FeedType,
    val reason: String,
    val detectorVersion: String,
)

data class PolicyConfig(
    val dailyAllowanceMin: Int = 15,
    val graceSec: Int = 5,
    val bypassMin: Int = 5,
    val maxBypassesPerDay: Int = 3,
    val cooldownSec: Int = 30,
    val strictMode: Boolean = false,
    val minConfidence: Float = 0.7f,
)

enum class Action { ALLOW, WARN, BLOCK }

enum class Reason { NOT_FEED, UNCERTAIN, STRICT, FOCUS, SCHEDULE, ALLOWANCE, WARNING, BYPASS, COOLDOWN }

data class PolicyDecision(
    val action: Action,
    val reason: Reason,
    val canBypass: Boolean = false,
)

data class PolicyInput(
    val detection: DetectionResult,
    val config: PolicyConfig,
    val usedTodaySec: Long,
    val bypassesToday: Int,
    val bypassUntilMs: Long,
    val focusActive: Boolean,
    val scheduleActive: Boolean,
    val nowMs: Long,
    val lastWarningMs: Long,
)
