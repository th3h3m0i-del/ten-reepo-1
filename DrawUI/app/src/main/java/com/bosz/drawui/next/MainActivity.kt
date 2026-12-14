package com.bosz.drawui.next

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.bosz.drawui.core.designsystem.DrawUiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val storageContainer = (application as DrawUiApplication).storageContainer

        setContent {
            DrawUiTheme {
                DrawUiApp(storageContainer = storageContainer)
            }
        }
    }
}
