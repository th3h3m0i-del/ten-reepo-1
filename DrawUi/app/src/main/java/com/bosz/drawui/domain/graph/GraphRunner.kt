package com.bosz.drawui.domain.graph

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class GraphRunner(private val context: Context) {
    /**
     * Tự chạy phân tích app, xây graph các file/hàm theo flow chạy.
     * Quét các file .kt trong source, extract tên hàm, xuất JSON.
     */
    fun runGraphMap(): Boolean {
        val srcDir = File(context.filesDir.parentFile?.parentFile, "DrawUI/app/src/main/java/com/bosz/drawui")
        if (!srcDir.exists()) {
            Log.w("DrawUI", "Source dir not found: ${srcDir.absolutePath}")
            return false
        }
        val graph = JSONObject()
        val filesArr = JSONArray()
        srcDir.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val fileObj = JSONObject()
            fileObj.put("path", file.relativeTo(srcDir).path)
            val funcsArr = JSONArray()
            file.readLines().forEach { line ->
                val regex = Regex("""\bfun\s+(\w+)\s*\(""")
                regex.find(line)?.let { m ->
                    funcsArr.put(m.groupValues[1])
                }
            }
            fileObj.put("functions", funcsArr)
            filesArr.put(fileObj)
        }
        graph.put("files", filesArr)
        val dir = File(context.cacheDir, "drawui_graph").apply { mkdirs() }
        File(dir, "graph_map.json").writeText(graph.toString(2))
        Log.i("DrawUI", "Graph map exported: ${dir.absolutePath}/graph_map.json")
        return true
    }

    /**
     * Xuất log + JSON (hiện chỉ JSON, TODO PNG).
     */
    fun export(): Boolean {
        val dir = File(context.cacheDir, "drawui_graph")
        val jsonFile = File(dir, "graph_map.json")
        return jsonFile.exists()
    }
}
