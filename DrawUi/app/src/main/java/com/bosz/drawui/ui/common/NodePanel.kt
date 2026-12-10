package com.bosz.drawui.ui.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class UiNode(
    val id: String,
    val text: String,
    val resourceId: String,
    val className: String,
    val bounds: List<Int>,
    val center: List<Int>,
    val confidence: Double,
    val action: String
)

@Composable
fun NodePanel(
    nodes: List<UiNode>,
    onNodeActionChange: (String, String) -> Unit,
    onNodeDelete: (String) -> Unit,
    onCommitJson: () -> Unit,
    onRedrawOverlay: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Node Panel", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(nodes) { node ->
                NodeItem(
                    node = node,
                    onActionChange = { onNodeActionChange(node.id, it) },
                    onDelete = { onNodeDelete(node.id) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row {
            Button(onClick = onCommitJson) {
                Text("Chốt JSON")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = onRedrawOverlay) {
                Text("Vẽ lại overlay")
            }
        }
    }
}

@Composable
fun NodeItem(
    node: UiNode,
    onActionChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    var action by remember { mutableStateOf(node.action) }
    Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text("ID: ${node.id}")
            Text("Text: ${node.text}")
            Text("Class: ${node.className}")
            Text("Bounds: ${node.bounds}")
            Text("Action: $action")
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedTextField(
            value = action,
            onValueChange = { action = it },
            label = { Text("Action") },
            modifier = Modifier.width(100.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(onClick = { onActionChange(action) }) {
            Text("Lưu")
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(onClick = onDelete) {
            Text("Xóa")
        }
    }
}
