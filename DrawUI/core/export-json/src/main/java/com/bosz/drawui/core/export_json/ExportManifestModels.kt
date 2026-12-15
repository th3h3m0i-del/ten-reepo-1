package com.bosz.drawui.core.export_json

const val DRAWUI_EXPORT_MANIFEST_SCHEMA_VERSION: Int = 1
const val DRAWUI_EXPORT_RENDER_ENGINE_VERSION: String = "drawui-png-pure-1.0.0"

enum class ExportSourceKind {
    BUILD,
    FLOW,
    TEMPLATE_RUN
}

enum class ExportVariantKind {
    FULL,
    CROP
}

enum class ExportPartStatus {
    SUCCEEDED,
    PARTIAL,
    FAILED,
    SKIPPED
}

data class ExportSourceReference(
    val kind: ExportSourceKind,
    val workspaceId: String,
    val documentId: String,
    val revisionId: String? = null,
    val revisionNumber: Int? = null,
    val sessionId: String? = null
)

data class ExportArtifactFileEntry(
    val variant: ExportVariantKind,
    val batchIndex: Int,
    val fileName: String,
    val relativePath: String,
    val widthPx: Int,
    val heightPx: Int,
    val sizeBytes: Long,
    val sha256: String,
    val actionIds: List<String>,
    val status: ExportPartStatus = ExportPartStatus.SUCCEEDED
)

data class ExportRejectedActionEntry(
    val actionId: String,
    val sequence: Int,
    val reasonCode: String,
    val message: String
)

data class ExportManifest(
    val schemaVersion: Int = DRAWUI_EXPORT_MANIFEST_SCHEMA_VERSION,
    val exportJobId: String,
    val renderEngineVersion: String = DRAWUI_EXPORT_RENDER_ENGINE_VERSION,
    val createdAtEpochMillis: Long,
    val overallStatus: ExportPartStatus,
    val source: ExportSourceReference,
    val actionIds: List<String>,
    val fullImages: List<ExportArtifactFileEntry>,
    val cropImages: List<ExportArtifactFileEntry>,
    val rejectedActions: List<ExportRejectedActionEntry> = emptyList()
)
