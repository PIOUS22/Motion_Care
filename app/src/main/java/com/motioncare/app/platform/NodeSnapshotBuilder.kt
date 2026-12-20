package com.motioncare.app.platform

import android.view.accessibility.AccessibilityNodeInfo
import com.motioncare.app.detection.NodeSnapshot

/**
 * Walks the active window and keeps ONLY view IDs and short labels of selected nodes (tabs).
 * No text content, no input fields, nothing is persisted. The snapshot lives in memory
 * for the duration of one detection call.
 */
object NodeSnapshotBuilder {
    private const val MAX_NODES = 600
    private const val MAX_LABEL = 30

    fun build(root: AccessibilityNodeInfo?, pkg: String): NodeSnapshot? {
        if (root == null || root.packageName?.toString() != pkg) return null
        val ids = HashSet<String>()
        val selected = HashSet<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val n = queue.removeFirst()
            visited++
            n.viewIdResourceName?.let { ids.add(it) }
            if (n.isSelected) {
                val label = (n.contentDescription ?: n.text)?.toString()
                if (!label.isNullOrBlank() && label.length <= MAX_LABEL && !n.isPassword) selected.add(label)
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { queue.add(it) }
        }
        return NodeSnapshot(pkg, ids, selected)
    }
}
