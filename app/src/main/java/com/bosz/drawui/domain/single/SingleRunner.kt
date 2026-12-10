package com.bosz.drawui.domain.single

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.bosz.drawui.data.opencv.TemplateMatcher
import com.bosz.drawui.ui.common.UiNode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SingleRunner(
    private val context: Context,
    private val templateMatcher: TemplateMatcher
) {
    private var overlayView: View? = null

    /**
     * Chạy chế độ đơn: nhận ảnh tĩnh hoặc UI tree động,
     * phân tích node, trả về danh sách node để panel chỉnh sửa.
     */
    fun analyze(bitmap: Bitmap?, nodes: List<UiNode>?): List<UiNode> {
        // Ưu tiên UI tree động nếu có
        if (nodes != null && nodes.isNotEmpty()) return nodes
        // TODO: implement phân tích ảnh tĩnh bằng OpenCV (cần template image)
        return emptyList()
    }

    /**
     * Vẽ overlay theo JSON đã chốt (danh sách node).
     */
    fun drawOverlay(nodes: List<UiNode>): Boolean {
        removeOverlay()
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0x88000000.toInt())
            setPadding(16, 16, 16, 16)
        }
        nodes.forEach { node ->
            val tv = TextView(context).apply {
                text = "${node.id}: ${node.text} @ (${node.center[0]},${node.center[1]})"
            }
            layout.addView(tv)
        }
        overlayView = layout
        wm.addView(layout, params)
        return true
    }

    fun removeOverlay() {
        overlayView?.let {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.removeView(it)
            overlayView = null
        }
    }

    /**
     * Xuất JSON (danh sách node) vào cacheDir tạm.
     * TODO: nâng cấp lên MediaStore + PNG full 2K (before | after | panel meta).
     */
    fun export(nodes: List<UiNode>): Boolean {
        val arr = JSONArray()
        nodes.forEach { n ->
            val obj = JSONObject()
            obj.put("id", n.id)
            obj.put("text", n.text)
            obj.put("resource_id", n.resourceId)
            obj.put("class", n.className)
            obj.put("bounds", n.bounds)
            obj.put("center", n.center)
            obj.put("confidence", n.confidence)
            obj.put("action", n.action)
            arr.put(obj)
        }
        val json = JSONObject().put("nodes", arr).toString()
        val dir = File(context.cacheDir, "drawui_export").apply { mkdirs() }
        File(dir, "single_export.json").writeText(json)
        return true
    }
}
