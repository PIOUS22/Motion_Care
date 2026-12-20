package com.motioncare.app

import com.motioncare.app.detection.NodeSnapshot
import com.motioncare.app.detection.YouTubeShortsDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeShortsDetectorTest {
    private val d = YouTubeShortsDetector()
    private val pkg = YouTubeShortsDetector.PACKAGE

    @Test fun playerIdIsDetected() {
        val r = d.detect(NodeSnapshot(pkg, setOf("$pkg:id/reel_recycler"), emptySet()))
        assertTrue(r.isFeed); assertTrue(r.confidence >= 0.7f)
    }

    @Test fun twoIdsRaiseConfidence() {
        val one = d.detect(NodeSnapshot(pkg, setOf("$pkg:id/reel_recycler"), emptySet()))
        val two = d.detect(NodeSnapshot(pkg, setOf("$pkg:id/reel_recycler", "$pkg:id/reel_player_page_container"), emptySet()))
        assertTrue(two.confidence > one.confidence)
    }

    @Test fun tabAloneIsNotEnough() {
        val r = d.detect(NodeSnapshot(pkg, emptySet(), setOf("Shorts")))
        assertFalse(r.isFeed)
    }

    @Test fun unrelatedScreenIsNotFeed() {
        val r = d.detect(NodeSnapshot(pkg, setOf("$pkg:id/search_bar", "$pkg:id/watch_list"), setOf("Home")))
        assertFalse(r.isFeed); assertEquals(0f, r.confidence, 0f)
    }
}
