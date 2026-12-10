package com.bosz.drawui.domain.flow

import android.util.Log
import com.bosz.drawui.data.storage.TempStorage
import com.bosz.drawui.service.DrawUiAccessibilityService
import com.bosz.drawui.ui.common.UiNode

class FlowRunner(private val tempStorage: TempStorage) {
    /**
     * Chạy flow: dump → quyết định → tap/input → lưu kho tạm → end → xuất kho chính.
     */
    fun runFlow(steps: List<UiNode>, onEnd: () -> Unit): Boolean {
        steps.forEachIndexed { index, node ->
            tempStorage.saveStep("step_$index", node.toString())
            if (node.action == "click" || node.action == "tap") {
                val x = node.center[0]
                val y = node.center[1]
                Log.i("DrawUI", "Flow tap ($x,$y)")
                DrawUiAccessibilityService.instance?.performTap(x, y)
            } else if (node.action == "input") {
                Log.i("DrawUI", "Flow input: ${node.text}")
                DrawUiAccessibilityService.instance?.performInput(node.text)
            }
        }
        onEnd()
        return true
    }

    /**
     * Mô phỏng flow (dry run) trên ảnh tĩnh — không đụng UI thật.
     */
    fun simulateFlow(steps: List<UiNode>): Boolean {
        steps.forEachIndexed { index, node ->
            tempStorage.saveStep("sim_step_$index", node.toString())
        }
        return true
    }

    /**
     * Hủy flow, clear kho tạm.
     */
    fun cancelFlow() {
        tempStorage.clearAll()
    }

    /**
     * Kết thúc flow, xuất kho tạm vào kho chính.
     * TODO: implement xuất kho chính (hiện chỉ clear tạm).
     */
    fun endFlow(): Boolean {
        val steps = tempStorage.listSteps()
        Log.i("DrawUI", "Flow end, steps: $steps")
        tempStorage.clearAll()
        return true
    }
}
