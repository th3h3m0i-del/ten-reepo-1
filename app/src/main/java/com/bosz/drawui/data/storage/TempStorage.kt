package com.bosz.drawui.data.storage

import android.content.Context
import java.io.File

class TempStorage(private val context: Context) {
    private val tempDir: File by lazy {
        File(context.cacheDir, "drawui_flow_temp").apply { mkdirs() }
    }

    fun saveStep(stepId: String, data: String) {
        File(tempDir, "$stepId.json").writeText(data)
    }

    fun loadStep(stepId: String): String? {
        val f = File(tempDir, "$stepId.json")
        return if (f.exists()) f.readText() else null
    }

    fun clearAll() {
        tempDir.listFiles()?.forEach { it.delete() }
    }

    fun clearStep(stepId: String) {
        File(tempDir, "$stepId.json").delete()
    }

    fun listSteps(): List<String> {
        return tempDir.listFiles()?.map { it.nameWithoutExtension } ?: emptyList()
    }
}
