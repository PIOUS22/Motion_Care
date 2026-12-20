package com.motioncare.app.detection

import com.motioncare.app.domain.model.DetectionResult
import com.motioncare.app.domain.model.FeedType
import javax.inject.Inject

/**
 * Detects the YouTube Shorts player using view-ID signatures.
 *
 * IMPORTANT: the IDs below are UNVERIFIED starting points. YouTube changes its view IDs
 * between versions. Verify on your own device (see README "Verifying a detector") and update
 * STRONG_IDS before relying on this detector. When unsure it returns isFeed = false.
 */
class YouTubeShortsDetector @Inject constructor() : FeedDetector {
    override val packageName = PACKAGE
    override val version = "0.1.0-unverified"

    override fun detect(snapshot: NodeSnapshot): DetectionResult {
        val ids = snapshot.viewIds.map { it.substringAfter(":id/") }.toSet()
        val strong = ids.intersect(STRONG_IDS)
        var score = 0f
        val reasons = mutableListOf<String>()

        if (strong.isNotEmpty()) {
            score += 0.7f
            reasons += "player ids: ${strong.joinToString()}"
            if (strong.size >= 2) score += 0.15f
        }
        if (snapshot.selectedLabels.any { it.equals("Shorts", ignoreCase = true) }) {
            score += 0.3f
            reasons += "Shorts tab selected"
        }
        score = score.coerceAtMost(1f)
        val isFeed = score >= 0.7f
        return DetectionResult(
            isFeed = isFeed,
            confidence = score,
            feedType = if (isFeed) FeedType.SHORTS else FeedType.UNKNOWN,
            reason = if (reasons.isEmpty()) "no Shorts signature" else reasons.joinToString("; "),
            detectorVersion = version,
        )
    }

    companion object {
        const val PACKAGE = "com.google.android.youtube"
        val STRONG_IDS = setOf("reel_recycler", "reel_player_page_container", "reel_watch_fragment_root")
    }
}
