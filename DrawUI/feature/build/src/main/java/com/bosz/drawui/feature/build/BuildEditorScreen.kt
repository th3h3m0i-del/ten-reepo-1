package com.bosz.drawui.feature.build

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bosz.drawui.core.analysis_api.AnalysisMethod
import com.bosz.drawui.core.designsystem.DrawUiPalette
import com.bosz.drawui.core.designsystem.DrawUiPrimaryButton
import com.bosz.drawui.core.designsystem.DrawUiStatusPill
import com.bosz.drawui.core.domain.SaveBuildRevisionUseCase
import com.bosz.drawui.core.export_json.ExportPartStatus
import com.bosz.drawui.core.model.BuildGeometryUtils
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenGeometry
import com.bosz.drawui.core.model.UiNode
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private val TRANSITION_ACTIONS: List<String> = listOf(
    "CLICK",
    "LONG_CLICK",
    "INPUT_TEXT",
    "SWIPE"
)

private val OFFLINE_ANALYSIS_METHODS: List<AnalysisMethod> = listOf(
    AnalysisMethod.VISION,
    AnalysisMethod.OCR,
    AnalysisMethod.HYBRID
)

@Composable
fun BuildEditorScreen(
    buildId: String,
    viewModelFactory: ViewModelProvider.Factory,
    onBack: () -> Unit
) {
    val editorViewModel: BuildEditorViewModel = viewModel(
        key = "build_editor_$buildId",
        factory = viewModelFactory
    )
    val state by editorViewModel.uiState.collectAsState()

    var imageBitmap by remember(buildId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(state.snapshotBytes) {
        val raw = state.snapshotBytes
        imageBitmap = if (raw != null) decodeSnapshotImageBitmap(raw) else null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DrawUiPalette.Canvas,
        contentColor = DrawUiPalette.PrimaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DrawUiPalette.Canvas)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "← BACK",
                        color = DrawUiPalette.SecondaryText
                    )
                }

                val revNumber = state.activeRevision?.revisionNumber ?: 0
                val revPill = if (state.hasUnsavedChanges) {
                    "REV #$revNumber · UNSAVED"
                } else {
                    "REV #$revNumber"
                }
                DrawUiStatusPill(
                    label = revPill,
                    accent = if (state.hasUnsavedChanges) DrawUiPalette.Build else DrawUiPalette.Template
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = state.buildName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = DrawUiPalette.PrimaryText
                    )
                    val snap = state.snapshot
                    val asset = state.asset
                    if (snap != null) {
                        val shaShort = asset?.sha256?.take(12) ?: "unverified"
                        Text(
                            text = "${snap.geometry.widthPx}x${snap.geometry.heightPx} · ${snap.geometry.orientation} · SHA-256 $shaShort…",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrawUiPalette.SecondaryText
                        )
                    }
                }
            }

            // Revision history strip (D-09 immutable revisions)
            if (state.revisions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "REVISIONS:",
                        style = MaterialTheme.typography.labelSmall,
                        color = DrawUiPalette.SecondaryText
                    )
                    for (rev in state.revisions) {
                        val selected = rev.revisionId == state.activeRevision?.revisionId
                        EditorChip(
                            label = "#${rev.revisionNumber}",
                            selected = selected,
                            accent = DrawUiPalette.Build,
                            onClick = {
                                if (!selected) {
                                    editorViewModel.loadBuild(revisionId = rev.revisionId)
                                }
                            }
                        )
                    }
                }
            }

            if (state.isViewingHistoricalRevision) {
                Text(
                    text = "Viewing historical Revision #${state.activeRevision?.revisionNumber}. Saving creates a new immutable Revision #${state.latestRevisionNumber + 1}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DrawUiPalette.Build
                )
            }

            state.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            state.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = DrawUiPalette.Template
                )
            }

            // Action bar: mode switch + add node + save immutable revision
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorChip(
                    label = if (state.isDrawMode) "DRAW MODE" else "SELECT MODE",
                    selected = state.isDrawMode,
                    accent = DrawUiPalette.Build,
                    onClick = { editorViewModel.setDrawMode(!state.isDrawMode) }
                )

                EditorChip(
                    label = "+ ADD NODE",
                    selected = false,
                    accent = DrawUiPalette.Template,
                    onClick = { editorViewModel.addDefaultCenterNode() }
                )

                Button(
                    onClick = { editorViewModel.saveNewRevision() },
                    enabled = !state.isSaving && !state.isAnalyzing && !state.isLoading && state.snapshot != null,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DrawUiPalette.Build,
                        contentColor = DrawUiPalette.Canvas
                    )
                ) {
                    Text(
                        text = if (state.isSaving) "SAVING..." else "SAVE REVISION",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Offline Analysis Bar (Anchor §6: Vision OpenCV 5 + ML Kit OCR + Hybrid)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = DrawUiPalette.Elevated,
                border = BorderStroke(1.dp, DrawUiPalette.Flow.copy(alpha = 0.22f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OFFLINE ANALYSIS",
                            style = MaterialTheme.typography.labelLarge,
                            color = DrawUiPalette.Flow,
                            fontWeight = FontWeight.SemiBold
                        )
                        DrawUiStatusPill(
                            label = state.latestAnalysisOutcome?.status?.name ?: "READY",
                            accent = DrawUiPalette.Template
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (method in OFFLINE_ANALYSIS_METHODS) {
                            EditorChip(
                                label = method.name,
                                selected = state.selectedAnalysisMethod == method,
                                accent = DrawUiPalette.Template,
                                onClick = { editorViewModel.selectAnalysisMethod(method) }
                            )
                        }

                        OutlinedButton(
                            onClick = { editorViewModel.runOfflineAnalysis() },
                            enabled = !state.isAnalyzing && !state.isSaving && !state.isLoading && state.snapshotBytes != null,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (state.isAnalyzing) "ANALYZING..." else "ANALYZE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    state.latestAnalysisOutcome?.let { outcome ->
                        for (rep in outcome.providerReports) {
                            val diagSuffix = rep.diagnosticMessage?.let { " · $it" } ?: ""
                            Text(
                                text = "${rep.method.name} (${rep.providerId} ${rep.providerVersion}): ${rep.status.name} · ${rep.candidateCount} nodes · ${rep.durationMillis}ms$diagSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = DrawUiPalette.SecondaryText
                            )
                        }
                    }
                }
            }

            // PNG Export Bar (Anchor §10: 4-panel Full/Crop + Manifest JSON)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = DrawUiPalette.Elevated,
                border = BorderStroke(1.dp, DrawUiPalette.Build.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PNG EXPORT (FULL / CROP)",
                            style = MaterialTheme.typography.labelLarge,
                            color = DrawUiPalette.Build,
                            fontWeight = FontWeight.SemiBold
                        )
                        val exportPillLabel = when {
                            state.isExporting -> "EXPORTING"
                            state.lastExportReceipt != null -> state.lastExportReceipt!!.overallStatus.name
                            else -> "READY"
                        }
                        val exportPillAccent = when (state.lastExportReceipt?.overallStatus) {
                            ExportPartStatus.SUCCEEDED -> DrawUiPalette.Template
                            ExportPartStatus.PARTIAL -> DrawUiPalette.Build
                            ExportPartStatus.FAILED -> MaterialTheme.colorScheme.error
                            else -> DrawUiPalette.Flow
                        }
                        DrawUiStatusPill(
                            label = exportPillLabel,
                            accent = exportPillAccent
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AFTER:",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrawUiPalette.SecondaryText
                        )
                        EditorChip(
                            label = "NONE (NO AFTER)",
                            selected = state.selectedAfterSnapshotId == null,
                            accent = DrawUiPalette.Flow,
                            onClick = { editorViewModel.selectAfterSnapshot(null) }
                        )
                        for (opt in state.availableAfterSnapshots) {
                            val sameTag = if (opt.buildId == state.buildId) " · SAME" else ""
                            EditorChip(
                                label = "${opt.buildName} #${opt.revisionNumber}$sameTag",
                                selected = state.selectedAfterSnapshotId == opt.snapshotId,
                                accent = DrawUiPalette.Template,
                                onClick = { editorViewModel.selectAfterSnapshot(opt.snapshotId) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorChip(
                            label = if (state.includeCropVariant) "FULL + CROP" else "FULL ONLY",
                            selected = state.includeCropVariant,
                            accent = DrawUiPalette.Template,
                            onClick = { editorViewModel.setIncludeCropVariant(!state.includeCropVariant) }
                        )

                        OutlinedButton(
                            onClick = { editorViewModel.exportCurrentRevisionToPng() },
                            enabled = !state.isExporting && !state.isSaving && !state.isAnalyzing && !state.isLoading && state.snapshot != null,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (state.isExporting) "EXPORTING..." else "EXPORT PNG",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    state.lastExportReceipt?.let { receipt ->
                        Text(
                            text = "STATUS: ${receipt.overallStatus.name} · ACTIONS: ${receipt.exportedActionCount} · " +
                                "FULL: ${receipt.fullImageCount} · CROP: ${receipt.cropImageCount} · REJECTED: ${receipt.rejectedCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrawUiPalette.PrimaryText
                        )
                        Text(
                            text = "MANIFEST: ${receipt.manifestFileName} · SHA ${receipt.manifestSha256.take(12)}…",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrawUiPalette.SecondaryText
                        )
                        Text(
                            text = "AUDIT: ${if (receipt.storageAuditHealthy) "HEALTHY" else "ISSUES"} (${receipt.storageAuditDetail})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (receipt.storageAuditHealthy) DrawUiPalette.Template else MaterialTheme.colorScheme.error
                        )
                        receipt.rejectedSummary?.let { rej ->
                            Text(
                                text = "REJECTED: $rej",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // Interactive Snapshot Canvas
            val geometry = state.snapshot?.geometry
            if (geometry != null) {
                SnapshotNodeCanvas(
                    imageBitmap = imageBitmap,
                    geometry = geometry,
                    nodes = state.nodes,
                    selectedNodeId = state.selectedNodeId,
                    isDrawMode = state.isDrawMode,
                    onSelectNode = editorViewModel::selectNode,
                    onCreateNodeFromDrag = { bounds ->
                        editorViewModel.addManualNode(bounds = bounds)
                    }
                )
            } else if (state.isLoading) {
                Text(
                    text = "Loading snapshot and nodes...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DrawUiPalette.SecondaryText
                )
            }

            // Selected Node Inspector & Transitions
            val selectedNode = state.selectedNode
            if (selectedNode != null && geometry != null) {
                SelectedNodeInspectorCard(
                    node = selectedNode,
                    transitions = state.selectedNodeTransitions,
                    geometry = geometry,
                    onApplyNode = editorViewModel::updateSelectedNode,
                    onDeleteNode = editorViewModel::deleteSelectedNode,
                    onAddTransition = { actionType, hint ->
                        editorViewModel.addTransitionForSelectedNode(
                            actionType = actionType,
                            targetHint = hint
                        )
                    },
                    onDeleteTransition = editorViewModel::deleteTransition
                )
            }

            // Node inventory list
            Text(
                text = "UI NODES (${state.nodes.size})",
                style = MaterialTheme.typography.labelLarge,
                color = DrawUiPalette.SecondaryText
            )

            if (state.nodes.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DrawUiPalette.Elevated,
                    border = BorderStroke(1.dp, DrawUiPalette.Flow.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = "No UI nodes yet. Tap 'ANALYZE' for Vision/OCR/Hybrid detection, or tap '+ ADD NODE' / DRAW MODE.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DrawUiPalette.SecondaryText
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (node in state.nodes) {
                        val isSelected = node.nodeId == state.selectedNodeId
                        val trCount = state.transitions.count { it.sourceNodeId == node.nodeId }
                        val confPct = node.confidence?.let { " · ${(it * 100f).roundToInt()}%" } ?: ""
                        Surface(
                            onClick = { editorViewModel.selectNode(node.nodeId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = DrawUiPalette.Elevated,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) DrawUiPalette.Build else DrawUiPalette.Flow.copy(alpha = 0.18f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = node.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DrawUiPalette.PrimaryText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${node.role.name} · [${node.bounds.left},${node.bounds.top}][${node.bounds.right},${node.bounds.bottom}] · ${node.source.name}$confPct",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DrawUiPalette.SecondaryText
                                    )
                                }
                                DrawUiStatusPill(
                                    label = "$trCount TR",
                                    accent = if (isSelected) DrawUiPalette.Build else DrawUiPalette.Flow
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "OFFLINE ANALYSIS READY · VISION (OPENCV 5) · OCR (ML KIT) · HYBRID",
                style = MaterialTheme.typography.labelSmall,
                color = DrawUiPalette.SecondaryText
            )
        }
    }
}

@Composable
private fun SnapshotNodeCanvas(
    imageBitmap: ImageBitmap?,
    geometry: ScreenGeometry,
    nodes: List<UiNode>,
    selectedNodeId: String?,
    isDrawMode: Boolean,
    onSelectNode: (String?) -> Unit,
    onCreateNodeFromDrag: (NodeBounds) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStart by remember(isDrawMode) { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember(isDrawMode) { mutableStateOf<Offset?>(null) }

    val viewport = remember(geometry, boxSize) {
        BuildGeometryUtils.computeFitViewport(
            geometry = geometry,
            containerWidthPx = boxSize.width.toFloat(),
            containerHeightPx = boxSize.height.toFloat()
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
        shape = RoundedCornerShape(18.dp),
        color = DrawUiPalette.Surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDrawMode) DrawUiPalette.Build else DrawUiPalette.Flow.copy(alpha = 0.25f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { boxSize = it }
                .pointerInput(isDrawMode, geometry, viewport, nodes) {
                    if (isDrawMode) {
                        detectDragGestures(
                            onDragStart = { start ->
                                dragStart = start
                                dragCurrent = start
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragCurrent = change.position
                            },
                            onDragEnd = {
                                val s = dragStart
                                val e = dragCurrent
                                dragStart = null
                                dragCurrent = null
                                if (s != null && e != null && viewport.isValid) {
                                    val l = BuildGeometryUtils.viewportToScreenX(s.x, geometry, viewport)
                                    val t = BuildGeometryUtils.viewportToScreenY(s.y, geometry, viewport)
                                    val r = BuildGeometryUtils.viewportToScreenX(e.x, geometry, viewport)
                                    val b = BuildGeometryUtils.viewportToScreenY(e.y, geometry, viewport)
                                    onCreateNodeFromDrag(NodeBounds(l, t, r, b))
                                }
                            },
                            onDragCancel = {
                                dragStart = null
                                dragCurrent = null
                            }
                        )
                    } else {
                        detectTapGestures { tap ->
                            if (viewport.isValid) {
                                val sx = BuildGeometryUtils.viewportToScreenX(tap.x, geometry, viewport)
                                val sy = BuildGeometryUtils.viewportToScreenY(tap.y, geometry, viewport)
                                val hit = BuildGeometryUtils.hitTestUiNode(nodes, sx, sy)
                                onSelectNode(hit?.nodeId)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Build snapshot image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    text = "Snapshot preview unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = DrawUiPalette.SecondaryText
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                if (!viewport.isValid) return@Canvas
                for (node in nodes) {
                    val isSel = node.nodeId == selectedNodeId
                    val x1 = BuildGeometryUtils.screenToViewportX(node.bounds.left, viewport)
                    val y1 = BuildGeometryUtils.screenToViewportY(node.bounds.top, viewport)
                    val x2 = BuildGeometryUtils.screenToViewportX(node.bounds.right, viewport)
                    val y2 = BuildGeometryUtils.screenToViewportY(node.bounds.bottom, viewport)
                    val w = (x2 - x1).coerceAtLeast(2f)
                    val h = (y2 - y1).coerceAtLeast(2f)
                    val accent = when {
                        isSel -> DrawUiPalette.Build
                        node.source == NodeSource.HYBRID -> DrawUiPalette.Template
                        node.source == NodeSource.OCR -> DrawUiPalette.Flow
                        node.source == NodeSource.VISION -> DrawUiPalette.Build.copy(alpha = 0.78f)
                        else -> DrawUiPalette.Template
                    }
                    drawRect(
                        color = accent.copy(alpha = if (isSel) 0.24f else 0.12f),
                        topLeft = Offset(x1, y1),
                        size = Size(w, h)
                    )
                    drawRect(
                        color = accent,
                        topLeft = Offset(x1, y1),
                        size = Size(w, h),
                        style = Stroke(width = if (isSel) 4f else 2f)
                    )
                }

                val ds = dragStart
                val dc = dragCurrent
                if (ds != null && dc != null) {
                    drawRect(
                        color = DrawUiPalette.Build.copy(alpha = 0.20f),
                        topLeft = Offset(min(ds.x, dc.x), min(ds.y, dc.y)),
                        size = Size(abs(dc.x - ds.x), abs(dc.y - ds.y))
                    )
                    drawRect(
                        color = DrawUiPalette.Build,
                        topLeft = Offset(min(ds.x, dc.x), min(ds.y, dc.y)),
                        size = Size(abs(dc.x - ds.x), abs(dc.y - ds.y)),
                        style = Stroke(width = 3f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedNodeInspectorCard(
    node: UiNode,
    transitions: List<NodeTransition>,
    geometry: ScreenGeometry,
    onApplyNode: (String, NodeRole, Int, Int, Int, Int) -> Unit,
    onDeleteNode: () -> Unit,
    onAddTransition: (String, String?) -> Unit,
    onDeleteTransition: (String) -> Unit
) {
    var labelText by remember(node.nodeId, node.label) { mutableStateOf(node.label) }
    var selectedRole by remember(node.nodeId, node.role) { mutableStateOf(node.role) }
    var leftText by remember(node.nodeId, node.bounds) { mutableStateOf(node.bounds.left.toString()) }
    var topText by remember(node.nodeId, node.bounds) { mutableStateOf(node.bounds.top.toString()) }
    var rightText by remember(node.nodeId, node.bounds) { mutableStateOf(node.bounds.right.toString()) }
    var bottomText by remember(node.nodeId, node.bounds) { mutableStateOf(node.bounds.bottom.toString()) }

    var actionType by remember(node.nodeId) { mutableStateOf("CLICK") }
    var targetHint by remember(node.nodeId) { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = DrawUiPalette.Elevated,
        border = BorderStroke(1.dp, DrawUiPalette.Build.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NODE INSPECTOR (${node.source.name})",
                    style = MaterialTheme.typography.labelLarge,
                    color = DrawUiPalette.Build,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedButton(onClick = onDeleteNode) {
                    Text("DELETE NODE")
                }
            }

            OutlinedTextField(
                value = labelText,
                onValueChange = { labelText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Node label") }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (role in NodeRole.entries) {
                    EditorChip(
                        label = role.name,
                        selected = role == selectedRole,
                        accent = DrawUiPalette.Build,
                        onClick = { selectedRole = role }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = leftText,
                    onValueChange = { leftText = it.filter(Char::isDigit) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("L") }
                )
                OutlinedTextField(
                    value = topText,
                    onValueChange = { topText = it.filter(Char::isDigit) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("T") }
                )
                OutlinedTextField(
                    value = rightText,
                    onValueChange = { rightText = it.filter(Char::isDigit) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("R") }
                )
                OutlinedTextField(
                    value = bottomText,
                    onValueChange = { bottomText = it.filter(Char::isDigit) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("B") }
                )
            }

            DrawUiPrimaryButton(
                label = "APPLY NODE (${geometry.widthPx}x${geometry.heightPx})",
                onClick = {
                    val l = leftText.toIntOrNull() ?: node.bounds.left
                    val t = topText.toIntOrNull() ?: node.bounds.top
                    val r = rightText.toIntOrNull() ?: node.bounds.right
                    val b = bottomText.toIntOrNull() ?: node.bounds.bottom
                    onApplyNode(labelText, selectedRole, l, t, r, b)
                }
            )

            Text(
                text = "NODE TRANSITIONS (${transitions.size})",
                style = MaterialTheme.typography.labelMedium,
                color = DrawUiPalette.SecondaryText
            )

            for (tr in transitions) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tr.actionType} → ${tr.targetHint ?: "(unspecified target)"}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = DrawUiPalette.PrimaryText
                    )
                    TextButton(onClick = { onDeleteTransition(tr.transitionId) }) {
                        Text("REMOVE", color = DrawUiPalette.SecondaryText)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (act in TRANSITION_ACTIONS) {
                    if (act in SaveBuildRevisionUseCase.ALLOWED_ACTION_TYPES) {
                        EditorChip(
                            label = act,
                            selected = act == actionType,
                            accent = DrawUiPalette.Template,
                            onClick = { actionType = act }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = targetHint,
                    onValueChange = { targetHint = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Target screen hint") }
                )
                OutlinedButton(
                    onClick = {
                        onAddTransition(actionType, targetHint)
                        targetHint = ""
                    }
                ) {
                    Text("+ ADD")
                }
            }
        }
    }
}

@Composable
private fun EditorChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) accent.copy(alpha = 0.22f) else DrawUiPalette.Surface,
        contentColor = if (selected) accent else DrawUiPalette.SecondaryText,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent else DrawUiPalette.Flow.copy(alpha = 0.22f)
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
