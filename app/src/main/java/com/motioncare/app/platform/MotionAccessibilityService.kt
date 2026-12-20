package com.motioncare.app.platform

import android.accessibilityservice.AccessibilityService
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.motioncare.app.BuildConfig
import com.motioncare.app.data.UsageRepository
import com.motioncare.app.data.settings.AppState
import com.motioncare.app.data.settings.SettingsRepository
import com.motioncare.app.detection.DetectorRegistry
import com.motioncare.app.detection.YouTubeShortsDetector
import com.motioncare.app.domain.model.Action
import com.motioncare.app.domain.model.DetectionResult
import com.motioncare.app.domain.model.FeedType
import com.motioncare.app.domain.model.PolicyDecision
import com.motioncare.app.domain.model.PolicyInput
import com.motioncare.app.domain.model.Reason
import com.motioncare.app.domain.policy.PolicyEngine
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MotionAccessibilityService : AccessibilityService() {

    @Inject lateinit var registry: DetectorRegistry
    @Inject lateinit var engine: PolicyEngine
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var usage: UsageRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var overlay: WarningOverlay

    private var appState = AppState()
    private var usedToday = 0L
    private var bypassesToday = 0
    private var lastDetection: DetectionResult? = null
    private var lastPkg: String? = null
    private var lastEvalAt = 0L
    private var shown: Pair<Action, Reason>? = null

    override fun onServiceConnected() {
        overlay = WarningOverlay(this)
        scope.launch { settings.state.collect { appState = it } }
        scope.launch { usage.observeToday().collect { usedToday = it.feedSeconds } }
        scope.launch { usage.observeBypassesToday().collect { bypassesToday = it } }
        scope.launch { usage.purgeEventsOlderThan(30) }
        scope.launch {
            while (true) {
                delay(1000)
                tick()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        val detector = registry.forPackage(pkg)
        if (detector == null || !isEnabled(pkg)) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && lastDetection != null) {
                lastDetection = null
                refresh()
            }
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastEvalAt < 300) return
        lastEvalAt = now

        val snap = NodeSnapshotBuilder.build(rootInActiveWindow, pkg) ?: return
        val result = detector.detect(snap)
        if (BuildConfig.DEBUG) {
            Log.d("MotionCare", "pkg=$pkg ids=${snap.viewIds.map { it.substringAfter(":id/") }.sorted()} " +
                "selected=${snap.selectedLabels} -> feed=${result.isFeed} conf=${result.confidence} (${result.reason})")
        }
        lastPkg = pkg
        lastDetection = result
        refresh()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        scope.cancel()
        if (::overlay.isInitialized) overlay.dismiss()
        super.onDestroy()
    }

    private fun isEnabled(pkg: String) = when (pkg) {
        YouTubeShortsDetector.PACKAGE -> appState.youtubeEnabled
        else -> false
    }

    private fun evaluateNow(): PolicyDecision? {
        val d = lastDetection ?: return null
        val now = System.currentTimeMillis()
        val s = appState
        return engine.evaluate(
            PolicyInput(
                detection = d,
                config = s.config,
                usedTodaySec = usedToday,
                bypassesToday = bypassesToday,
                bypassUntilMs = s.bypassUntilMs,
                focusActive = now < s.focusEndMs,
                scheduleActive = false, // schedules arrive in Stage 2
                nowMs = now,
                lastWarningMs = s.lastWarningMs,
            )
        )
    }

    private fun tick() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        val dec = evaluateNow() ?: return
        if (!pm.isInteractive) return
        if (dec.action == Action.ALLOW && dec.reason != Reason.NOT_FEED && dec.reason != Reason.UNCERTAIN && shown == null) {
            usedToday += 1
            scope.launch { usage.addFeedSecond() }
        }
        apply(dec)
    }

    private fun refresh() {
        val dec = evaluateNow()
        if (dec == null) clearOverlay() else apply(dec)
    }

    private fun apply(dec: PolicyDecision) {
        when (dec.action) {
            Action.ALLOW -> {
                // While a warning is on screen, the cooldown must not dismiss it.
                if (!(shown?.first == Action.WARN && dec.reason == Reason.COOLDOWN)) clearOverlay()
            }
            Action.WARN, Action.BLOCK -> present(dec)
        }
    }

    private fun present(dec: PolicyDecision) {
        val key = dec.action to dec.reason
        if (shown == key && overlay.isShowing) return
        overlay.dismiss()
        shown = key

        val d = lastDetection ?: return
        val pkg = lastPkg ?: return
        val cfg = appState.config
        scope.launch {
            usage.recordEvent(pkg, d, dec.action)
            if (dec.action == Action.BLOCK) usage.addBlockedAttempt()
            if (dec.action == Action.WARN) settings.setLastWarning(System.currentTimeMillis())
        }
        if (dec.action == Action.WARN) appState = appState.copy(lastWarningMs = System.currentTimeMillis())

        val leave = if (d.feedType == FeedType.REELS) "LEAVE REELS" else "LEAVE SHORTS"
        val canContinue = dec.canBypass && (dec.action == Action.WARN || dec.reason == Reason.ALLOWANCE)
        val model = if (dec.action == Action.WARN) {
            OverlayModel(
                title = "STOP SCROLLING!",
                message = "Is this really how you want to spend your time?",
                detail = "A short-video feed was detected. You have used ${usedToday / 60} of ${cfg.dailyAllowanceMin} minutes today.",
                leaveLabel = leave,
                continueLabel = if (canContinue) "CONTINUE FOR ${cfg.bypassMin} MINUTES" else null,
                graceSec = cfg.graceSec,
                showStrict = true,
            )
        } else {
            val (msg, detail) = when (dec.reason) {
                Reason.STRICT -> "Strict Mode is on." to "Turn it off in MOTION CARE settings if you need to."
                Reason.FOCUS -> "A focus session is active." to "You can end it from the Focus tab."
                Reason.SCHEDULE -> "Blocked by your schedule." to "Adjust schedules in MOTION CARE."
                else -> "Today's allowance is used up." to "You used ${usedToday / 60} of ${cfg.dailyAllowanceMin} minutes."
            }
            OverlayModel(
                title = "TAKE A BREAK",
                message = msg,
                detail = detail,
                leaveLabel = leave,
                continueLabel = if (canContinue) "CONTINUE FOR ${cfg.bypassMin} MINUTES" else null,
                graceSec = cfg.graceSec,
                showStrict = dec.reason != Reason.STRICT,
            )
        }
        overlay.show(model, onLeave = ::onLeave, onContinue = ::onContinue, onStrict = ::onStrict)
    }

    private fun clearOverlay() {
        shown = null
        if (::overlay.isInitialized) overlay.dismiss()
    }

    private fun onLeave() {
        scope.launch { settings.setLastWarning(0) }
        appState = appState.copy(lastWarningMs = 0)
        lastDetection = null
        clearOverlay()
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun onContinue() {
        val min = appState.config.bypassMin
        val until = System.currentTimeMillis() + min * 60_000L
        appState = appState.copy(bypassUntilMs = until)
        bypassesToday += 1
        scope.launch {
            usage.recordBypass(min)
            settings.setBypassUntil(until)
        }
        clearOverlay()
    }

    private fun onStrict() {
        appState = appState.copy(config = appState.config.copy(strictMode = true))
        scope.launch { settings.updateConfig { it.copy(strictMode = true) } }
        shown = null
        refresh()
    }
}
