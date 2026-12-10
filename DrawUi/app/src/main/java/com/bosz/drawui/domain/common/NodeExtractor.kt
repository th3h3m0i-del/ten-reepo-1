package com.bosz.drawui.domain.common

import android.view.accessibility.AccessibilityNodeInfo
import org.json.JSONArray
import org.json.JSONObject

object NodeExtractor {

    fun extract(root: AccessibilityNodeInfo?): JSONArray {
        val arr = JSONArray()
        if (root == null) return arr
        walk(root, arr)
        return arr
    }

    private fun walk(node: AccessibilityNodeInfo, arr: JSONArray) {
        val rect = android.graphics.Rect()
        node.getBoundsInScreen(rect)

        val obj = JSONObject().apply {
            put("id", node.viewIdResourceName ?: "node_${arr.length()}")
            put("type", if (node.isClickable) "button" else "text")
            put("source", "accessibility")
            put("text", node.text?.toString())
            put("resource_id", node.viewIdResourceName)
            put("bounds", JSONObject().apply {
                put("x", rect.left)
                put("y", rect.top)
                put("w", rect.width())
                put("h", rect.height())
            })
            put("center", JSONObject().apply {
                put("x", rect.centerX())
                put("y", rect.centerY())
            })
            put("confidence", 1.0)
            put("action", if (node.isClickable) "tap" else "none")
        }
        arr.put(obj)

        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { walk(it, arr) }
        }
    }
}
