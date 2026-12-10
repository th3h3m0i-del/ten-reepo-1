package com.bosz.drawui.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.Log

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "com.bosz.drawui.ACTION") return
        val svc = DrawUiAccessibilityService.instance
        if (svc == null) {
            Log.w("DrawUI", "Service not connected, cannot perform action")
            return
        }
        val type = intent.getStringExtra("type") ?: return
        when (type) {
            "tap" -> {
                val x = intent.getIntExtra("x", 0)
                val y = intent.getIntExtra("y", 0)
                Log.i("DrawUI", "Action tap ($x,$y)")
                svc.performTap(x, y)
            }
            "swipe" -> {
                val x1 = intent.getIntExtra("x1", 0)
                val y1 = intent.getIntExtra("y1", 0)
                val x2 = intent.getIntExtra("x2", 0)
                val y2 = intent.getIntExtra("y2", 0)
                Log.i("DrawUI", "Action swipe ($x1,$y1)->($x2,$y2)")
                svc.performSwipe(x1, y1, x2, y2)
            }
            "input" -> {
            val text = intent.getStringExtra("text") ?: ""
            Log.i("DrawUI", "Action input $text")
            svc?.performInput(text)
        }
        else -> Log.w("DrawUI", "Unknown action type: $type")
        }
    }
}
