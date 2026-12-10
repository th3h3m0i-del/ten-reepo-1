package com.bosz.drawui.ui

import com.bosz.drawui.ui.common.UiNode
import com.bosz.drawui.service.DrawUiAccessibilityService
import com.bosz.drawui.ui.common.NodePanel

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

object TempUiRequest {
    var requestLoad by mutableStateOf(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleTabLayout(twoPane: Boolean) {
    val context = LocalContext.current
    val svc = DrawUiAccessibilityService.instance
    var nodes by remember { mutableStateOf(listOf<UiNode>()) }
    var selectedPackage by remember { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }
    val appPairs = context.packageManager.getInstalledPackages(0).map { it.applicationInfo?.loadLabel(context.packageManager).toString() to it.packageName }.sortedBy { it.first }
    val packages = appPairs.map { it.first }
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(TempUiRequest.requestLoad) {
        if (!TempUiRequest.requestLoad) {
            nodes = emptyList()
            return@LaunchedEffect
        }

        val file = File(context.filesDir, "drawui_capture.json")
        if (!file.exists()) {
            nodes = emptyList()
            TempUiRequest.requestLoad = false
            return@LaunchedEffect
        }

        try {
            val root = JSONObject(file.readText())
            val arr = root.getJSONArray("nodes")
            nodes = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val bounds = o.optJSONArray("bounds")
                val center = o.optJSONArray("center")
                UiNode(
                    id = o.optString("id"),
                    text = o.optString("text"),
                    resourceId = o.optString("resource_id"),
                    className = o.optString("class"),
                    bounds = (0 until (bounds?.length() ?: 0)).map { bounds!!.getInt(it) },
                    center = (0 until (center?.length() ?: 0)).map { center!!.getInt(it) },
                    confidence = o.optDouble("confidence", 1.0),
                    action = o.optString("action")
                )
            }
        } catch (e: Exception) {
            nodes = emptyList()
        } finally {
            TempUiRequest.requestLoad = false
        }
    }
    val onCapture: () -> Unit = {
        if (svc == null) Toast.makeText(context, "Service chưa chạy", Toast.LENGTH_SHORT).show()
        else svc.captureAndDraw()
    }
    val onRun: () -> Unit = {
        if (selectedPackage == null) Toast.makeText(context, "Chưa chọn app đích", Toast.LENGTH_SHORT).show()
        else {
            launchApp(context, appPairs.first { it.first == selectedPackage!! }.second)
            // Dump UI sau khi app đích front (dùng coroutine, không chặn main thread)
            scope.launch {
                delay(2000)
                svc?.captureOnly()
                // Tự kéo app DrawUI lên lại để hiện panel chỉnh sửa (nạp JSON tạm)
                delay(2000)
                TempUiRequest.requestLoad = true
                context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
            }
        }
    }
    val onSaveTemp: () -> Unit = {
        // TODO: lưu JSON tạm
    }
    val onCommit: () -> Unit = {
        // TODO: xuất JSON vào kho chính
    }
    val onRedrawOverlay: () -> Unit = {
        if (svc == null) {
            Toast.makeText(context, "Service chưa chạy", Toast.LENGTH_SHORT).show()
        } else {
            svc.redrawFromJson()
        }
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = selectedPackage ?: searchText,
                    onValueChange = { searchText = it; selectedPackage = null; expanded = true },
                    label = { Text("App đích") },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable).weight(1f)
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    packages.filter { it.contains(searchText, ignoreCase = true) }.forEach { pkg ->
                        DropdownMenuItem(text = { Text(pkg) }, onClick = { selectedPackage = pkg; expanded = false })
                    }
                }
            }
            Button(onClick = onRun) { Text("Chạy") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = appPairs.firstOrNull { it.first == selectedPackage }?.second ?: "",
            onValueChange = { },
            label = { Text("Package") },
            readOnly = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onSaveTemp) { Text("Lưu JSON tạm") }
        Spacer(modifier = Modifier.height(8.dp))
        if (twoPane) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Text("Chế độ Đơn", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onCapture) { Text("Capture & Draw") }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NodePanel(
                        nodes = nodes,
                        onNodeActionChange = { _, _ -> },
                        onNodeDelete = { },
                        onCommitJson = onCommit,
                        onRedrawOverlay = onRedrawOverlay
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Text("Chế độ Đơn", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onCapture) { Text("Capture & Draw") }
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    NodePanel(
                        nodes = nodes,
                        onNodeActionChange = { _, _ -> },
                        onNodeDelete = { },
                        onCommitJson = onCommit,
                        onRedrawOverlay = onRedrawOverlay
                    )
                }
            }
        }
    }
}
