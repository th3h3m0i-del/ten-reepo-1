package com.bosz.drawui.service

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.graphics.Path
import android.accessibilityservice.GestureDescription
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DrawUiAccessibilityService : AccessibilityService() {

    companion object {
        const val ACTION_CAPTURE = "com.bosz.drawui.ACTION_CAPTURE"
        const val CHANNEL_ID = "drawui_capture"
        var instance: DrawUiAccessibilityService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        showNotification()
        Log.i("DrawUI", "Service connected")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CAPTURE) {
            captureAndDraw()
        }
        return START_STICKY
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        removeOverlay()
        super.onDestroy()
    }

    private fun showNotification() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "DrawUI Capture", NotificationManager.IMPORTANCE_LOW))
        }
        val pi = PendingIntent.getService(
            this, 0,
            Intent(this, DrawUiAccessibilityService::class.java).setAction(ACTION_CAPTURE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("DrawUI")
            .setContentText("Cham 'Capture & Draw' de quet UI app dang mo")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Capture & Draw", pi).build())
            .build()
        nm.notify(1001, notif)
    }

    fun captureOnly() {
        val root = rootInActiveWindow ?: run {
            Log.w("DrawUI", "No active window root")
            return
        }
        val nodes = mutableListOf<CapturedNode>()
        collectNodes(root, nodes, 0)
        val json = buildJson(nodes)
        val file = File(filesDir, "drawui_capture.json")
        file.writeText(json)
        Log.i("DrawUI", "Captured ${nodes.size} nodes (${root.packageName}) -> ${file.absolutePath}")
        try {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, "drawui_capture.json")
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/json")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/DrawUI")
            }
            // Xoa ban cu (neu co) truoc khi insert, tranh sinh (1)(2)...
            val queryUri = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val selection = "${android.provider.MediaStore.Downloads.DISPLAY_NAME} = ? AND ${android.provider.MediaStore.Downloads.RELATIVE_PATH} = ?"
            val selArgs = arrayOf("drawui_capture.json", android.os.Environment.DIRECTORY_DOWNLOADS + "/DrawUI/")
            contentResolver.query(queryUri, arrayOf(android.provider.MediaStore.Downloads._ID), selection, selArgs, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    contentResolver.delete(android.content.ContentUris.withAppendedId(queryUri, id), null, null)
                }
            }
            val uri = contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                Log.i("DrawUI", "Exported JSON via MediaStore -> $uri")
            }
        } catch (e: Exception) {
            Log.w("DrawUI", "MediaStore export failed: ${e.message}")
        }
    }

    fun redrawFromJson() {
        val file = File(filesDir, "drawui_capture.json")
        if (!file.exists()) {
            Log.w("DrawUI", "No capture JSON to redraw")
            return
        }

        try {
            val root = JSONObject(file.readText())
            val arr = root.getJSONArray("nodes")
            val nodes = mutableListOf<CapturedNode>()

            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val boundsArr = o.optJSONArray("bounds") ?: continue
                if (boundsArr.length() < 4) continue

                nodes.add(
                    CapturedNode(
                        id = o.optString("id"),
                        text = o.optString("text"),
                        resourceId = o.optString("resource_id"),
                        className = o.optString("class"),
                        bounds = Rect(
                            boundsArr.getInt(0),
                            boundsArr.getInt(1),
                            boundsArr.getInt(2),
                            boundsArr.getInt(3)
                        ),
                        clickable = o.optString("action") == "click"
                    )
                )
            }

            showOverlay(nodes)
        } catch (e: Exception) {
            Log.w("DrawUI", "Redraw failed: ${e.message}")
        }
    }

    fun captureAndDraw() {
        captureOnly()
        val root = rootInActiveWindow ?: return
        val nodes = mutableListOf<CapturedNode>()
        collectNodes(root, nodes, 0)
        showOverlay(nodes)
    }

    
    fun performTap(x: Int, y: Int) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
    }

    fun performInput(text: String) {
        val root = rootInActiveWindow ?: return
        val focus = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        focus.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun performSwipe(x1: Int, y1: Int, x2: Int, y2: Int) {
        val path = Path().apply {
            moveTo(x1.toFloat(), y1.toFloat())
            lineTo(x2.toFloat(), y2.toFloat())
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        dispatchGesture(gesture, null, null)
    }

private fun collectNodes(node: AccessibilityNodeInfo?, out: MutableList<CapturedNode>, depth: Int) {
        if (node == null || depth > 8 || out.size > 300) return
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        if (bounds.width() > 0 && bounds.height() > 0) {
            out.add(CapturedNode(
                id = "n${out.size}",
                text = node.text?.toString() ?: "",
                resourceId = node.viewIdResourceName ?: "",
                className = node.className?.toString() ?: "",
                bounds = bounds,
                clickable = node.isClickable
            ))
        }
        for (i in 0 until node.childCount) {
            collectNodes(node.getChild(i), out, depth + 1)
        }
    }

    private fun buildJson(nodes: List<CapturedNode>): String {
        val arr = JSONArray()
        nodes.forEach { n ->
            val o = JSONObject()
            o.put("id", n.id)
            o.put("text", n.text)
            o.put("resource_id", n.resourceId)
            o.put("class", n.className)
            o.put("bounds", JSONArray().put(n.bounds.left).put(n.bounds.top).put(n.bounds.right).put(n.bounds.bottom))
            o.put("center", JSONArray().put(n.bounds.centerX()).put(n.bounds.centerY()))
            o.put("confidence", 1.0)
            o.put("action", if (n.clickable) "click" else "none")
            arr.put(o)
        }
        val root = JSONObject()
        root.put("nodes", arr)
        return root.toString(2)
    }

    private fun showOverlay(nodes: List<CapturedNode>) {
        removeOverlay()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = android.view.Gravity.TOP or android.view.Gravity.START
        val view = OverlayView(this, nodes)
        wm.addView(view, params)
        overlayView = view
        handler.postDelayed({ removeOverlay() }, 8000)
    }

    private fun removeOverlay() {
        overlayView?.let {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (_: Exception) {}
            overlayView = null
        }
    }
}

data class CapturedNode(
    val id: String,
    val text: String,
    val resourceId: String,
    val className: String,
    val bounds: Rect,
    val clickable: Boolean
)

class OverlayView(context: android.content.Context, val nodes: List<CapturedNode>) : View(context) {
    private val paint = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 4f }
    private val textPaint = Paint().apply { color = Color.YELLOW; textSize = 32f; isAntiAlias = true }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        val offsetY = loc[1]
        val offsetX = loc[0]
        Log.i("DrawUI", "Overlay offset x=$offsetX y=$offsetY")
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels
        nodes.forEach { n ->
            val w = n.bounds.width(); val h = n.bounds.height()
            if (w > screenW * 0.9 && h > screenH * 0.9) return@forEach
            val r = Rect(n.bounds)
            r.offset(-offsetX, -offsetY)
            canvas.drawRect(r, paint)
            canvas.drawText("${n.id}:${n.text.take(12)}", r.left.toFloat() + 4, (r.top - 6).coerceAtLeast(30).toFloat(), textPaint)
        }
    }
}
