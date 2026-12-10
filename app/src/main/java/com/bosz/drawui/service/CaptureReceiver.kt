package com.bosz.drawui.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class CaptureReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.bosz.drawui.CAPTURE") {
            val svc = DrawUiAccessibilityService.instance
            if (svc == null) {
                Log.w("DrawUI", "Service not connected, cannot capture")
            } else {
                Log.i("DrawUI", "Capture triggered via broadcast")
                svc.captureAndDraw()
            }
        }
    }
}
