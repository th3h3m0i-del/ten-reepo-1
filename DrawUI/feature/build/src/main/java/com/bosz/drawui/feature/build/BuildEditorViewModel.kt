package com.bosz.drawui.feature.build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bosz.drawui.core.analysis_api.AnalysisInput
import com.bosz.drawui.core.analysis_api.AnalysisMethod
import com.bosz.drawui.core.analysis_api.AnalysisStatus
import com.bosz.drawui.core.analysis_api.ScreenAnalysisEngine
import com.bosz.drawui.core.analysis_api.ScreenAnalysisOutcome
import com.bosz.drawui.core.common.AppClock
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.domain.GetBuildDetailUseCase
import com.bosz.drawui.core.domain.LoadSnapshotImageUseCase
import com.bosz.drawui.core.domain.SaveBuildRevisionUseCase
import com.bosz.drawui.core.export_json.ExportPartStatus
import com.bosz.drawui.core.model.AssetMetadata
import com.bosz.drawui.core.model.BuildGeometryUtils
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.UiNode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuildEditorUiState(
    val buildId: String = "",
    val buildName: String = "Loading...",
    val activeRevision: BuildRevision? = null,
    val latestRevisionNumber: Int = 0,
    val revisions: List<BuildRevision> = emptyList(),
    val snapshot: ScreenSnapshot? = null,
    val asset: AssetMetadata? = null,
    val snapshotBytes: ByteArray? = null,
    val nodes: List<UiNode> = emptyList(),
    val transitions: List<NodeTransition> = emptyList(),
    val selectedNodeId: String? = null,
    val isDrawMode: Boolean = false,
    val selectedAnalysisMethod: AnalysisMethod = AnalysisMethod.HYBRID,
    val isAnalyzing: Boolean = false,
    val latestAnalysisOutcome: ScreenAnalysisOutcome? = null,
    val pendingAnalysisSummaryJson: String? = null,
    val hasUnsavedChanges: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val availableAfterSnapshots: List<AfterSnapshotOption> = emptyList(),
    val selectedAfterSnapshotId: String? = null,
    val includeCropVariant: Boolean = true,
    val isExporting: Boolean = false,
    val lastExportReceipt: BuildRevisionExportReceipt? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val selectedNode: UiNode?
        get() = nodes.firstOrNull { it.nodeId == selectedNodeId }

    val selectedNodeTransitions: List<NodeTransition>
        get() = selectedNodeId?.let { id ->
            transitions.filter { it.sourceNodeId == id }
        } ?: emptyList()

    val isViewingHistoricalRevision: Boolean
        get() {
            val activeNum = activeRevision?.revisionNumber ?: return false
            return latestRevisionNumber > 0 && activeNum < latestRevisionNumber
        }
}

class BuildEditorViewModel(
    private val buildId: String,
    private val getBuildDetail: GetBuildDetailUseCase,
    private val loadSnapshotImage: LoadSnapshotImageUseCase,
    private val saveBuildRevision: SaveBuildRevisionUseCase,
    private val analysisEngine: ScreenAnalysisEngine,
    private val clock: AppClock,
    private val buildPngExporter: BuildPngExporter? = null
) : ViewModel() {

    private var draftCounter: Int = 0
    private var loadedAssetId: String? = null

    private val _uiState = MutableStateFlow(BuildEditorUiState(buildId = buildId))
    val uiState: StateFlow<BuildEditorUiState> = _uiState.asStateFlow()

    init {
        loadBuild(revisionId = null)
    }

    fun loadBuild(revisionId: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val detailRes = getBuildDetail(buildId = buildId, revisionId = revisionId)) {
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = detailRes.error.message
                        )
                    }
                }
                is AppResult.Success -> {
                    val detail = detailRes.value
                    val assetId = detail.asset?.assetId
                    var bytes = _uiState.value.snapshotBytes
                    var imageError: String? = null
                    if (assetId != null && (assetId != loadedAssetId || bytes == null)) {
                        when (val imgRes = loadSnapshotImage(assetId)) {
                            is AppResult.Success -> {
                                bytes = imgRes.value
                                loadedAssetId = assetId
                            }
                            is AppResult.Failure -> {
                                bytes = null
                                loadedAssetId = null
                                imageError = imgRes.error.message
                            }
                        }
                    }

                    val afterOptions = buildPngExporter?.listAvailableAfterSnapshots(detail.build.workspaceId)
                        ?: emptyList()
                    val firstNodeId = detail.nodes.firstOrNull()?.nodeId
                    _uiState.update {
                        val keptAfterId = it.selectedAfterSnapshotId?.takeIf { sel ->
                            afterOptions.any { opt -> opt.snapshotId == sel }
                        }
                        it.copy(
                            buildId = detail.build.buildId,
                            buildName = detail.build.name,
                            activeRevision = detail.activeRevision,
                            latestRevisionNumber = detail.latestRevision?.revisionNumber ?: 0,
                            revisions = detail.revisions,
                            snapshot = detail.snapshot,
                            asset = detail.asset,
                            snapshotBytes = bytes,
                            nodes = detail.nodes,
                            transitions = detail.transitions,
                            selectedNodeId = firstNodeId,
                            pendingAnalysisSummaryJson = detail.activeRevision?.analysisSummaryJson,
                            availableAfterSnapshots = afterOptions,
                            selectedAfterSnapshotId = keptAfterId,
                            hasUnsavedChanges = false,
                            isLoading = false,
                            errorMessage = imageError
                        )
                    }
                }
            }
        }
    }

    fun setDrawMode(enabled: Boolean) {
        _uiState.update { it.copy(isDrawMode = enabled, errorMessage = null) }
    }

    fun selectAnalysisMethod(method: AnalysisMethod) {
        if (method == AnalysisMethod.VISION || method == AnalysisMethod.OCR || method == AnalysisMethod.HYBRID) {
            _uiState.update { it.copy(selectedAnalysisMethod = method, errorMessage = null) }
        }
    }

    fun runOfflineAnalysis() {
        val current = _uiState.value
        val snapshot = current.snapshot ?: return
        val bytes = current.snapshotBytes
        if (current.isAnalyzing || current.isSaving || current.isExporting || current.isLoading) return
        if (bytes == null || bytes.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Verified snapshot bytes are unavailable for analysis") }
            return
        }

        val method = current.selectedAnalysisMethod
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzing = true,
                    errorMessage = null,
                    statusMessage = "Running offline ${method.name} analysis..."
                )
            }

            val outcome = analysisEngine.analyze(
                input = AnalysisInput(
                    snapshotId = snapshot.snapshotId,
                    revisionId = current.activeRevision?.revisionId,
                    imageBytes = bytes,
                    geometry = snapshot.geometry,
                    packageName = snapshot.packageName
                ),
                requestedMethod = method
            )

            val revId = current.activeRevision?.revisionId ?: "draft"
            val now = clock.nowEpochMillis()
            val detectedNodes = outcome.candidates.map { candidate ->
                UiNode(
                    nodeId = "draft_auto_${now}_${++draftCounter}",
                    screenRevisionId = revId,
                    bounds = candidate.bounds,
                    label = candidate.label,
                    role = candidate.role,
                    packageName = snapshot.packageName,
                    source = candidate.primarySource,
                    confidence = candidate.confidence,
                    isEditable = true
                )
            }

            val providerSummary = outcome.providerReports.joinToString(" · ") { r ->
                "${r.method.name}: ${r.status.name} (${r.candidateCount}, ${r.durationMillis}ms)"
            }

            _uiState.update { state ->
                val manualNodes = state.nodes.filter { it.source == NodeSource.MANUAL }
                val shouldReplaceAuto = outcome.status == AnalysisStatus.SUCCESS || outcome.status == AnalysisStatus.PARTIAL
                val nextNodes = if (shouldReplaceAuto) {
                    manualNodes + detectedNodes
                } else {
                    state.nodes
                }
                val validNodeIds = nextNodes.map { it.nodeId }.toHashSet()
                val nextTransitions = state.transitions.filter { it.sourceNodeId in validNodeIds }
                val nextSelected = state.selectedNodeId?.takeIf { it in validNodeIds }
                    ?: nextNodes.firstOrNull()?.nodeId

                state.copy(
                    nodes = nextNodes,
                    transitions = nextTransitions,
                    selectedNodeId = nextSelected,
                    isAnalyzing = false,
                    latestAnalysisOutcome = outcome,
                    pendingAnalysisSummaryJson = outcome.summaryJson,
                    hasUnsavedChanges = state.hasUnsavedChanges || shouldReplaceAuto,
                    statusMessage = if (shouldReplaceAuto) {
                        "${method.name} ${outcome.status.name}: ${detectedNodes.size} detected (${manualNodes.size} manual kept) · $providerSummary"
                    } else {
                        null
                    },
                    errorMessage = if (!shouldReplaceAuto) {
                        "${method.name} ${outcome.status.name}: ${outcome.diagnosticMessage ?: providerSummary}"
                    } else if (outcome.status == AnalysisStatus.PARTIAL && outcome.diagnosticMessage != null) {
                        "Partial analysis warning: ${outcome.diagnosticMessage}"
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun selectNode(nodeId: String?) {
        _uiState.update { it.copy(selectedNodeId = nodeId, errorMessage = null) }
    }

    fun addManualNode(
        bounds: NodeBounds,
        label: String? = null,
        role: NodeRole = NodeRole.BUTTON
    ) {
        val snapshot = _uiState.value.snapshot ?: return
        val clamped = BuildGeometryUtils.clampBoundsToGeometry(
            left = bounds.left,
            top = bounds.top,
            right = bounds.right,
            bottom = bounds.bottom,
            geometry = snapshot.geometry
        )
        val nextIndex = _uiState.value.nodes.size + 1
        val draftNodeId = "draft_node_${clock.nowEpochMillis()}_${++draftCounter}"
        val cleanLabel = label?.trim()?.takeIf { it.isNotEmpty() } ?: "Node $nextIndex"
        val newNode = UiNode(
            nodeId = draftNodeId,
            screenRevisionId = _uiState.value.activeRevision?.revisionId ?: "draft",
            bounds = clamped,
            label = cleanLabel,
            role = role,
            packageName = snapshot.packageName,
            source = NodeSource.MANUAL,
            confidence = 1.0f,
            isEditable = true
        )
        _uiState.update { state ->
            state.copy(
                nodes = state.nodes + newNode,
                selectedNodeId = draftNodeId,
                isDrawMode = false,
                hasUnsavedChanges = true,
                statusMessage = "Added manual node '${newNode.label}' (unsaved)",
                errorMessage = null
            )
        }
    }

    fun addDefaultCenterNode() {
        val geom = _uiState.value.snapshot?.geometry ?: return
        val boxW = (geom.widthPx * 0.36f).toInt().coerceAtLeast(BuildGeometryUtils.MIN_NODE_SIZE_PX)
        val boxH = (geom.heightPx * 0.08f).toInt().coerceAtLeast(BuildGeometryUtils.MIN_NODE_SIZE_PX)
        val offsetStep = (_uiState.value.nodes.size % 4) * (boxH / 3)
        val left = (geom.widthPx - boxW) / 2
        val top = ((geom.heightPx - boxH) / 2 + offsetStep).coerceIn(0, (geom.heightPx - boxH).coerceAtLeast(0))
        addManualNode(
            bounds = NodeBounds(left = left, top = top, right = left + boxW, bottom = top + boxH)
        )
    }

    fun updateSelectedNode(
        label: String,
        role: NodeRole,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int
    ) {
        val state = _uiState.value
        val selectedId = state.selectedNodeId ?: return
        val snapshot = state.snapshot ?: return
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Node label cannot be blank") }
            return
        }
        val clamped = BuildGeometryUtils.clampBoundsToGeometry(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            geometry = snapshot.geometry
        )
        _uiState.update { current ->
            current.copy(
                nodes = current.nodes.map { node ->
                    if (node.nodeId == selectedId) {
                        node.copy(
                            label = cleanLabel,
                            role = role,
                            bounds = clamped
                        )
                    } else {
                        node
                    }
                },
                hasUnsavedChanges = true,
                statusMessage = "Updated '$cleanLabel' (unsaved)",
                errorMessage = null
            )
        }
    }

    fun deleteSelectedNode() {
        val selectedId = _uiState.value.selectedNodeId ?: return
        _uiState.update { state ->
            val remainingNodes = state.nodes.filterNot { it.nodeId == selectedId }
            val remainingTransitions = state.transitions.filterNot { it.sourceNodeId == selectedId }
            state.copy(
                nodes = remainingNodes,
                transitions = remainingTransitions,
                selectedNodeId = remainingNodes.firstOrNull()?.nodeId,
                hasUnsavedChanges = true,
                statusMessage = "Removed node and linked transitions (unsaved)",
                errorMessage = null
            )
        }
    }

    fun addTransitionForSelectedNode(
        actionType: String,
        targetHint: String?,
        actionSpecJson: String = "{}"
    ) {
        val state = _uiState.value
        val selectedId = state.selectedNodeId ?: return
        val normalizedAction = actionType.trim().uppercase()
        if (normalizedAction !in SaveBuildRevisionUseCase.ALLOWED_ACTION_TYPES) {
            _uiState.update { it.copy(errorMessage = "Unsupported action type: $actionType") }
            return
        }
        val draftTransition = NodeTransition(
            transitionId = "draft_tr_${clock.nowEpochMillis()}_${++draftCounter}",
            buildRevisionId = state.activeRevision?.revisionId ?: "draft",
            sourceNodeId = selectedId,
            actionType = normalizedAction,
            actionSpecJson = actionSpecJson.trim().ifEmpty { "{}" },
            targetHint = targetHint?.trim()?.takeIf { it.isNotEmpty() },
            createdAtEpochMillis = clock.nowEpochMillis()
        )
        _uiState.update { current ->
            current.copy(
                transitions = current.transitions + draftTransition,
                hasUnsavedChanges = true,
                statusMessage = "Attached $normalizedAction transition (unsaved)",
                errorMessage = null
            )
        }
    }

    fun deleteTransition(transitionId: String) {
        _uiState.update { current ->
            current.copy(
                transitions = current.transitions.filterNot { it.transitionId == transitionId },
                hasUnsavedChanges = true,
                statusMessage = "Removed transition (unsaved)",
                errorMessage = null
            )
        }
    }

    fun saveNewRevision() {
        val current = _uiState.value
        if (current.isSaving || current.isAnalyzing || current.isExporting || current.snapshot == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            val result = saveBuildRevision(
                buildId = current.buildId,
                nodes = current.nodes,
                transitions = current.transitions,
                snapshotIdOverride = current.snapshot.snapshotId,
                analysisSummaryJson = current.pendingAnalysisSummaryJson
            )
            when (result) {
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = result.error.message
                        )
                    }
                }
                is AppResult.Success -> {
                    val saved = result.value
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            hasUnsavedChanges = false,
                            statusMessage = "Saved immutable Revision #${saved.revision.revisionNumber} " +
                                "(${saved.nodes.size} nodes, ${saved.transitions.size} transitions)"
                        )
                    }
                    loadBuild(revisionId = saved.revision.revisionId)
                }
            }
        }
    }

    fun selectAfterSnapshot(snapshotId: String?) {
        _uiState.update {
            it.copy(
                selectedAfterSnapshotId = snapshotId?.trim()?.takeIf { s -> s.isNotEmpty() },
                errorMessage = null
            )
        }
    }

    fun setIncludeCropVariant(include: Boolean) {
        _uiState.update { it.copy(includeCropVariant = include, errorMessage = null) }
    }

    fun exportCurrentRevisionToPng() {
        val current = _uiState.value
        val exporter = buildPngExporter
        if (current.isExporting || current.isSaving || current.isAnalyzing || current.isLoading) return
        if (exporter == null) {
            _uiState.update { it.copy(errorMessage = "PNG export engine is not configured") }
            return
        }
        if (current.hasUnsavedChanges) {
            _uiState.update {
                it.copy(
                    errorMessage = "Save Revision first before exporting PNG so Action Records reference an immutable revision (D-09)."
                )
            }
            return
        }
        val revision = current.activeRevision
        val snapshot = current.snapshot
        if (revision == null || snapshot == null) {
            _uiState.update { it.copy(errorMessage = "No saved revision or Before snapshot available for export") }
            return
        }
        if (current.transitions.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Attach at least one Node Transition and save Revision before exporting PNG.")
            }
            return
        }

        val selectedAfter = current.availableAfterSnapshots.firstOrNull {
            it.snapshotId == current.selectedAfterSnapshotId
        }
        val afterLabel = selectedAfter?.let { "${it.buildName}#${it.revisionNumber}" }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    errorMessage = null,
                    statusMessage = "Exporting 4-panel PNG (Full${if (current.includeCropVariant) " + Crop" else ""})..."
                )
            }
            val result = exporter.exportBuildRevision(
                BuildRevisionExportRequest(
                    workspaceId = revision.workspaceId,
                    buildId = current.buildId,
                    buildName = current.buildName,
                    revision = revision,
                    beforeSnapshot = snapshot,
                    nodes = current.nodes,
                    transitions = current.transitions,
                    afterSnapshotId = current.selectedAfterSnapshotId,
                    afterScreenLabel = afterLabel,
                    includeCropVariant = current.includeCropVariant,
                    createdAtEpochMillis = clock.nowEpochMillis()
                )
            )
            when (result) {
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = "PNG export failed: ${result.error.message}"
                        )
                    }
                }
                is AppResult.Success -> {
                    val receipt = result.value
                    val isFailed = receipt.overallStatus == ExportPartStatus.FAILED
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            lastExportReceipt = receipt,
                            statusMessage = if (!isFailed) {
                                "Exported ${receipt.exportedActionCount} action(s): " +
                                    "FULL=${receipt.fullImageCount}, CROP=${receipt.cropImageCount} · " +
                                    "Manifest ${receipt.manifestFileName} · Audit=${if (receipt.storageAuditHealthy) "HEALTHY" else "ISSUES"}"
                            } else {
                                null
                            },
                            errorMessage = if (isFailed) {
                                "Export rejected (${receipt.rejectedCount}): ${receipt.rejectedSummary ?: "Missing required snapshot"} — Manifest recorded."
                            } else if (receipt.rejectedCount > 0) {
                                "Partial export (${receipt.rejectedCount} rejected): ${receipt.rejectedSummary}"
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun factory(
            buildId: String,
            getBuildDetail: GetBuildDetailUseCase,
            loadSnapshotImage: LoadSnapshotImageUseCase,
            saveBuildRevision: SaveBuildRevisionUseCase,
            analysisEngine: ScreenAnalysisEngine,
            clock: AppClock,
            buildPngExporter: BuildPngExporter? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(BuildEditorViewModel::class.java)) {
                    return BuildEditorViewModel(
                        buildId = buildId,
                        getBuildDetail = getBuildDetail,
                        loadSnapshotImage = loadSnapshotImage,
                        saveBuildRevision = saveBuildRevision,
                        analysisEngine = analysisEngine,
                        clock = clock,
                        buildPngExporter = buildPngExporter
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
