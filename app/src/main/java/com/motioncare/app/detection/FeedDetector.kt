package com.motioncare.app.detection

import com.motioncare.app.domain.model.DetectionResult

/** Privacy-minimal, in-memory view of a screen: only view IDs and labels of selected nodes. */
data class NodeSnapshot(
    val packageName: String,
    val viewIds: Set<String>,
    val selectedLabels: Set<String>,
)

interface FeedDetector {
    val packageName: String
    val version: String
    fun detect(snapshot: NodeSnapshot): DetectionResult
}
