package com.motioncare.app

import com.motioncare.app.domain.model.Action
import com.motioncare.app.domain.model.DetectionResult
import com.motioncare.app.domain.model.FeedType
import com.motioncare.app.domain.model.PolicyConfig
import com.motioncare.app.domain.model.PolicyInput
import com.motioncare.app.domain.model.Reason
import com.motioncare.app.domain.policy.PolicyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PolicyEngineTest {
    private val engine = PolicyEngine()
    private val now = 1_000_000_000L
    private val feed = DetectionResult(true, 0.9f, FeedType.SHORTS, "t", "v")

    private fun input(
        d: DetectionResult = feed,
        cfg: PolicyConfig = PolicyConfig(),
        used: Long = 0,
        bypasses: Int = 0,
        bypassUntil: Long = 0,
        focus: Boolean = false,
        schedule: Boolean = false,
        lastWarning: Long = 0,
    ) = PolicyInput(d, cfg, used, bypasses, bypassUntil, focus, schedule, now, lastWarning)

    @Test fun nonFeedIsAllowed() {
        val r = engine.evaluate(input(d = feed.copy(isFeed = false)))
        assertEquals(Action.ALLOW, r.action); assertEquals(Reason.NOT_FEED, r.reason)
    }

    @Test fun lowConfidenceIsAllowed() {
        val r = engine.evaluate(input(d = feed.copy(confidence = 0.5f)))
        assertEquals(Action.ALLOW, r.action); assertEquals(Reason.UNCERTAIN, r.reason)
    }

    @Test fun warnsUnderAllowance() {
        val r = engine.evaluate(input(used = 60))
        assertEquals(Action.WARN, r.action); assertTrue(r.canBypass)
    }

    @Test fun blocksWhenAllowanceUsed() {
        val r = engine.evaluate(input(used = 15 * 60L))
        assertEquals(Action.BLOCK, r.action); assertEquals(Reason.ALLOWANCE, r.reason); assertTrue(r.canBypass)
    }

    @Test fun noBypassWhenLimitReached() {
        val r = engine.evaluate(input(used = 15 * 60L, bypasses = 3))
        assertEquals(Action.BLOCK, r.action); assertFalse(r.canBypass)
    }

    @Test fun activeBypassAllowsEvenOverAllowance() {
        val r = engine.evaluate(input(used = 20 * 60L, bypassUntil = now + 1000))
        assertEquals(Action.ALLOW, r.action); assertEquals(Reason.BYPASS, r.reason)
    }

    @Test fun expiredBypassNoLongerApplies() {
        val r = engine.evaluate(input(used = 20 * 60L, bypassUntil = now - 1))
        assertEquals(Action.BLOCK, r.action)
    }

    @Test fun strictModeBeatsBypass() {
        val r = engine.evaluate(input(cfg = PolicyConfig(strictMode = true), bypassUntil = now + 100_000))
        assertEquals(Action.BLOCK, r.action); assertEquals(Reason.STRICT, r.reason); assertFalse(r.canBypass)
    }

    @Test fun focusBeatsBypass() {
        val r = engine.evaluate(input(focus = true, bypassUntil = now + 100_000))
        assertEquals(Action.BLOCK, r.action); assertEquals(Reason.FOCUS, r.reason); assertFalse(r.canBypass)
    }

    @Test fun strictHasPriorityOverFocus() {
        val r = engine.evaluate(input(cfg = PolicyConfig(strictMode = true), focus = true))
        assertEquals(Reason.STRICT, r.reason)
    }

    @Test fun scheduleBlocks() {
        val r = engine.evaluate(input(schedule = true))
        assertEquals(Reason.SCHEDULE, r.reason)
    }

    @Test fun cooldownSuppressesRepeatWarning() {
        val r = engine.evaluate(input(lastWarning = now - 10_000))
        assertEquals(Action.ALLOW, r.action); assertEquals(Reason.COOLDOWN, r.reason)
    }

    @Test fun warnsAgainAfterCooldown() {
        val r = engine.evaluate(input(lastWarning = now - 31_000))
        assertEquals(Action.WARN, r.action)
    }
}
