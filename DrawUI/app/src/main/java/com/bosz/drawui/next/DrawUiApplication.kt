package com.bosz.drawui.next

import android.app.Application
import android.util.Log
import com.bosz.drawui.core.analysis.HybridAnalysisEngine
import com.bosz.drawui.core.analysis_api.AnalysisMethod
import com.bosz.drawui.core.analysis_api.ScreenAnalysisEngine
import com.bosz.drawui.core.analysis_ocr.MlKitOcrAnalysisProvider
import com.bosz.drawui.core.analysis_vision.OpenCvVisionAnalysisProvider
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.data.DrawUiStorageContainer
import com.bosz.drawui.feature.build.BuildPngExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DrawUiApplication : Application() {
    val storageContainer: DrawUiStorageContainer by lazy {
        DrawUiStorageContainer.create(this)
    }

    val analysisEngine: ScreenAnalysisEngine by lazy {
        HybridAnalysisEngine(
            providers = mapOf(
                AnalysisMethod.VISION to OpenCvVisionAnalysisProvider(),
                AnalysisMethod.OCR to MlKitOcrAnalysisProvider()
            )
        )
    }

    val buildPngExporter: BuildPngExporter by lazy {
        AppBuildPngExporter(storageContainer = storageContainer)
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
