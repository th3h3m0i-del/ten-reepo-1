package com.bosz.drawui.next

import android.app.Application
import android.util.Log
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.data.DrawUiStorageContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DrawUiApplication : Application() {
    val storageContainer: DrawUiStorageContainer by lazy {
        DrawUiStorageContainer.create(this)
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val container = storageContainer
        applicationScope.launch {
            when (val recovered = container.recoverInterruptedSessionsUseCase()) {
                is AppResult.Success -> {
                    Log.i(TAG, "Recovered interrupted sessions: count=${recovered.value}")
                }
                is AppResult.Failure -> {
                    Log.e(TAG, "Session recovery failed: ${recovered.error.code} ${recovered.error.message}")
                }
            }

            when (val workspace = container.ensureActiveWorkspaceUseCase()) {
                is AppResult.Success -> {
                    Log.i(
                        TAG,
                        "Active workspace ready: id=${workspace.value.workspaceId} name=${workspace.value.name}"
                    )
                }
                is AppResult.Failure -> {
                    Log.e(TAG, "Workspace bootstrap failed: ${workspace.error.code} ${workspace.error.message}")
                }
            }
        }
    }

    companion object {
        private const val TAG = "DrawUiBootstrap"
    }
}
