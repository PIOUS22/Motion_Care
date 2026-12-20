package com.motioncare.app.domain.policy

import com.motioncare.app.domain.model.Action
import com.motioncare.app.domain.model.PolicyDecision
import com.motioncare.app.domain.model.PolicyInput
import com.motioncare.app.domain.model.Reason
import javax.inject.Inject

/**
 * Pure decision logic. Priority:
 * Strict Mode > Focus Session > Scheduled Blocking > Daily Allowance > Normal Warning > Uncertain.
 * A temporary bypass only overrides the daily allowance and the normal warning,
 * never Strict Mode, a focus session or a schedule.
 */
class PolicyEngine @Inject constructor() {

    fun evaluate(i: PolicyInput): PolicyDecision {
        val d = i.detection
        val c = i.config
        if (!d.isFeed) return allow(Reason.NOT_FEED)
        if (d.confidence < c.minConfidence) return allow(Reason.UNCERTAIN)

        if (c.strictMode) return PolicyDecision(Action.BLOCK, Reason.STRICT, false)
        if (i.focusActive) return PolicyDecision(Action.BLOCK, Reason.FOCUS, false)
        if (i.scheduleActive) return PolicyDecision(Action.BLOCK, Reason.SCHEDULE, false)

        if (i.nowMs < i.bypassUntilMs) return allow(Reason.BYPASS)

        val canBypass = i.bypassesToday < c.maxBypassesPerDay
        if (i.usedTodaySec >= c.dailyAllowanceMin * 60L) {
            return PolicyDecision(Action.BLOCK, Reason.ALLOWANCE, canBypass)
        }
        if (i.nowMs - i.lastWarningMs < c.cooldownSec * 1000L) return allow(Reason.COOLDOWN)
        return PolicyDecision(Action.WARN, Reason.WARNING, canBypass)
    }

    private fun allow(r: Reason) = PolicyDecision(Action.ALLOW, r)
}
