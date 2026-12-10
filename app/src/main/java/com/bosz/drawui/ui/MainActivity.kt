package com.bosz.drawui.ui

import com.bosz.drawui.service.DrawUiAccessibilityService
import com.bosz.drawui.ui.common.NodePanel
import com.bosz.drawui.ui.common.UiNode
import com.bosz.drawui.domain.flow.FlowRunner
import com.bosz.drawui.domain.graph.GraphRunner
import com.bosz.drawui.data.storage.TempStorage

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreen()
                }
            }
        }
    }
}


fun launchApp(context: android.content.Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (intent != null) {
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } else {
        android.widget.Toast.makeText(context, "Không tìm thấy app: $packageName", android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun MainScreen() {
    Log.d("DrawUI", "MainScreen composing")
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Đơn", "Flow", "Graph")
    BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        val compactHeight = maxHeight < 480.dp
        val twoPane = if (compactHeight) maxWidth >= 600.dp else maxWidth >= 840.dp
        if (compactHeight) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail {
                    tabs.forEachIndexed { i, t ->
                        NavigationRailItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Text(t.take(1)) },
                            label = { Text(t) }
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    TabContent(tab, twoPane)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(selectedTabIndex = tab) {
                    tabs.forEachIndexed { i, t ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TabContent(tab, twoPane)
                }
            }
        }
    }
}

@Composable
fun TabContent(tab: Int, twoPane: Boolean) {
    when (tab) {
        0 -> SingleTabLayout(twoPane)
        1 -> FlowTab()
        else -> GraphTab()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleTab(twoPane: Boolean) {
    val context = LocalContext.current
    val svc = DrawUiAccessibilityService.instance
    var nodes by remember { mutableStateOf(listOf<UiNode>()) }
    val onCapture: () -> Unit = {
        if (svc == null) Toast.makeText(context, "Service chưa chạy", Toast.LENGTH_SHORT).show()
        else svc.captureAndDraw()
    }
    val onCommit: () -> Unit = {
        val f = File(context.filesDir, "drawui_capture.json")
        if (f.exists()) Toast.makeText(context, "JSON đã sẵn sàng: ${f.absolutePath}", Toast.LENGTH_SHORT).show()
        else Toast.makeText(context, "Chưa có JSON", Toast.LENGTH_SHORT).show()
    }
    var selectedPackage by remember { mutableStateOf("com.bosz.drawui") }
    val packages = listOf("com.bosz.drawui", "dev.bosz.localfm", "org.godotengine.editor.v4")
    ExposedDropdownMenuBox(
        expanded = false,
        onExpandedChange = { }
    ) {
        OutlinedTextField(
            value = selectedPackage,
            onValueChange = { selectedPackage = it },
            label = { Text("Package đích") },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = false, onDismissRequest = { }) {
            packages.forEach { pkg ->
                DropdownMenuItem(text = { Text(pkg) }, onClick = { selectedPackage = pkg })
            }
        }
    }
    Button(onClick = { launchApp(context, selectedPackage) }) { Text("Mở app đích") }
    Spacer(modifier = Modifier.height(8.dp))
    if (twoPane) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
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
                    onRedrawOverlay = onCapture
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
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
                    onRedrawOverlay = onCapture
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowTab() {
    val context = LocalContext.current
    val svc = DrawUiAccessibilityService.instance
    val flowRunner = remember { FlowRunner(TempStorage(context)) }
    var inputText by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Chế độ Flow", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = {
                flowRunner.simulateFlow(emptyList())
                Toast.makeText(context, "Đã bắt đầu flow (dry run)", Toast.LENGTH_SHORT).show()
            }) { Text("Bắt đầu") }
            Button(onClick = {
                svc?.performTap(540, 1200)
                Toast.makeText(context, "Đã tap", Toast.LENGTH_SHORT).show()
            }) { Text("Tap") }
            Button(onClick = {
                svc?.performInput(inputText)
                Toast.makeText(context, "Đã input", Toast.LENGTH_SHORT).show()
            }) { Text("Input") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("Text để input") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = {
                flowRunner.endFlow()
                Toast.makeText(context, "Đã end flow", Toast.LENGTH_SHORT).show()
            }) { Text("End Flow") }
            Button(onClick = {
                flowRunner.cancelFlow()
                Toast.makeText(context, "Đã hủy flow", Toast.LENGTH_SHORT).show()
            }) { Text("Hủy") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphTab() {
    val context = LocalContext.current
    val graphRunner = remember { GraphRunner(context) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Chế độ Graph", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = {
                val ok = graphRunner.runGraphMap()
                Toast.makeText(context, if (ok) "Graph map OK" else "Graph map FAIL", Toast.LENGTH_SHORT).show()
            }) { Text("Chạy Graph Map") }
            Button(onClick = {
                val ok = graphRunner.export()
                Toast.makeText(context, if (ok) "Export OK" else "Export FAIL", Toast.LENGTH_SHORT).show()
            }) { Text("Export") }
        }
    }
}
