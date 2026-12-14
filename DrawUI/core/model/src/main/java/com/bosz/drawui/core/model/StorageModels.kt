package com.bosz.drawui.core.model

const val DRAWUI_ACTION_SCHEMA_VERSION: Int = 1

data class Workspace(
    val workspaceId: String,
    val name: String,
    val targetPackageName: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

data class ScreenGeometry(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val orientation: String,
    val coordinateSpace: String = "SCREEN_PX"
) {
    val isValid: Boolean
        get() = widthPx > 0 && heightPx > 0 && densityDpi > 0 && orientation.isNotBlank()
}

data class NodeBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int
        get() = (right - left).coerceAtLeast(0)

    val height: Int
        get() = (bottom - top).coerceAtLeast(0)

    val isValid: Boolean
        get() = right >= left && bottom >= top
}

enum class NodeRole {
    BUTTON,
    TEXT,
    INPUT,
    IMAGE,
    CONTAINER,
    UNKNOWN
}

enum class NodeSource {
    ACCESSIBILITY,
    VISION,
    OCR,
    HYBRID,
    MANUAL
}

enum class AssetCategory(val dirName: String) {
    BUILDS("builds"),
    FLOWS("flows"),
    TEMPLATES("templates"),
    SNAPSHOTS("snapshots"),
    OVERLAYS("overlays"),
    EXPORTS("exports"),
    MANIFESTS("manifests")
}

enum class SessionMode {
    OFFLINE,
    LIVE
}

enum class SessionStatus {
    IDLE,
    RUNNING,
    PAUSED,
    STOPPED,
    INTERRUPTED,
    COMPLETED,
    FAILED
}

enum class ActionStatus {
    PENDING,
    COMPLETED,
    FAILED,
    INTERRUPTED
}

data class AssetMetadata(
    val assetId: String,
    val workspaceId: String,
    val category: AssetCategory,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val immutable: Boolean,
    val createdAtEpochMillis: Long
)

data class ScreenSnapshot(
    val snapshotId: String,
    val workspaceId: String,
    val assetId: String,
    val geometry: ScreenGeometry,
    val packageName: String? = null,
    val capturedAtEpochMillis: Long
)

data class BuildDocument(
    val buildId: String,
    val workspaceId: String,
    val name: String,
    val currentRevisionId: String? = null,
    val latestSnapshotId: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

data class BuildRevision(
    val revisionId: String,
    val buildId: String,
    val workspaceId: String,
    val revisionNumber: Int,
    val snapshotId: String,
    val analysisSummaryJson: String? = null,
    val annotationsJson: String? = null,
    val createdAtEpochMillis: Long
)

data class UiNode(
    val nodeId: String,
    val screenRevisionId: String,
    val bounds: NodeBounds,
    val label: String,
    val role: NodeRole,
    val className: String? = null,
    val packageName: String? = null,
    val source: NodeSource,
    val confidence: Float? = null,
    val isEditable: Boolean = true
)

data class NodeTransition(
    val transitionId: String,
    val buildRevisionId: String,
    val sourceNodeId: String,
    val actionType: String,
    val actionSpecJson: String,
    val targetHint: String? = null,
    val createdAtEpochMillis: Long
)

data class FlowDocument(
    val flowId: String,
    val workspaceId: String,
    val name: String,
    val revisionNumber: Int,
    val startScreenId: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

data class FlowScreen(
    val flowScreenId: String,
    val flowId: String,
    val buildRevisionId: String,
    val label: String,
    val positionX: Float = 0f,
    val positionY: Float = 0f
)

data class FlowEdge(
    val flowEdgeId: String,
    val flowId: String,
    val sourceFlowScreenId: String,
    val targetFlowScreenId: String,
    val nodeTransitionId: String? = null,
    val label: String
)

data class TemplateDocument(
    val templateId: String,
    val workspaceId: String,
    val name: String,
    val description: String = "",
    val revisionNumber: Int,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

data class TemplateStep(
    val stepId: String,
    val templateId: String,
    val sequenceOrder: Int,
    val stepType: String,
    val analysisMethod: String,
    val targetSelectorJson: String,
    val actionSpecJson: String,
    val expectedResultJson: String? = null,
    val timeoutMillis: Long,
    val retryPolicyJson: String? = null,
    val onFailureAction: String = "STOP"
)

data class ExecutionSession(
    val sessionId: String,
    val workspaceId: String,
    val mode: SessionMode,
    val status: SessionStatus,
    val flowId: String? = null,
    val templateId: String? = null,
    val targetPackageName: String? = null,
    val checkpointJson: String? = null,
    val startedAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val finishedAtEpochMillis: Long? = null
)

data class ActionRecord(
    val actionId: String,
    val sequence: Int,
    val workspaceId: String,
    val buildId: String? = null,
    val flowId: String? = null,
    val sessionId: String? = null,
    val nodeId: String? = null,
    val actionType: String,
    val actionSpecJson: String,
    val beforeSnapshotId: String? = null,
    val afterSnapshotId: String? = null,
    val beforeBounds: NodeBounds? = null,
    val afterBounds: NodeBounds? = null,
    val overlayGeometryJson: String? = null,
    val analysisMethod: String? = null,
    val metadataJson: String? = null,
    val resultSummary: String? = null,
    val status: ActionStatus,
    val schemaVersion: Int = DRAWUI_ACTION_SCHEMA_VERSION,
    val timestampEpochMillis: Long
)

data class AppSettings(
    val activeWorkspaceId: String? = null,
    val selectedTargetPackage: String? = null,
    val defaultAnalysisMethod: String = "ACCESSIBILITY",
    val preserveImmutableSnapshots: Boolean = true
)

data class WorkspaceCounts(
    val buildCount: Int = 0,
    val flowCount: Int = 0,
    val templateCount: Int = 0
)

data class WorkspaceOverview(
    val workspace: Workspace,
    val counts: WorkspaceCounts,
    val settings: AppSettings
)

data class StorageIntegrityReport(
    val workspaceId: String,
    val checkedAssets: Int,
    val missingAssetIds: List<String>,
    val checksumMismatchAssetIds: List<String>,
    val orphanRelativePaths: List<String>
) {
    val isHealthy: Boolean
        get() = missingAssetIds.isEmpty() &&
            checksumMismatchAssetIds.isEmpty() &&
            orphanRelativePaths.isEmpty()
}
