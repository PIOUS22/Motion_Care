package com.motioncare.app.detection

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DetectorRegistry @Inject constructor(youtube: YouTubeShortsDetector) {
    private val detectors: List<FeedDetector> = listOf(youtube)

    fun forPackage(pkg: String): FeedDetector? = detectors.firstOrNull { it.packageName == pkg }
}
