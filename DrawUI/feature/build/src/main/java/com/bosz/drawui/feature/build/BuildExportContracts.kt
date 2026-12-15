package com.bosz.drawui.feature.build

import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.export_json.ExportPartStatus
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.UiNode

data class AfterSnapshotOption(
    val buildId: String,
    val buildName: String,
    val revisionNumber: Int,
    val snapshotId: String,
    val widthPx: Int,
    val heightPx: Int
)

data class BuildRevisionExportRequest(
    val workspaceId: String,
    val buildId: String,
    val buildName: String,
    val revision: BuildRevision,
    val beforeSnapshot: ScreenSnapshot,
    val nodes: List<UiNode>,
    val transitions: List<NodeTransition>,
    val afterSnapshotId: String?,
    val afterScreenLabel: String?,
    val includeCropVariant: Boolean,
    val createdAtEpochMillis: Long
)

data class BuildRevisionExportReceipt(
    val exportJobId: String,
    val manifestFileName: String,
    val manifestRelativePath: String,
    val manifestSha256: String,
    val overallStatus: ExportPartStatus,
    val exportedActionCount: Int,
    val fullImageCount: Int,
    val cropImageCount: Int,
    val rejectedCount: Int,
    val rejectedSummary: String?,
    val storageAuditHealthy: Boolean,
    val storageAuditDetail: String
)

interface BuildPngExporter {
    suspend fun listAvailableAfterSnapshots(workspaceId: String): List<AfterSnapshotOption>

    suspend fun exportBuildRevision(
        request: BuildRevisionExportRequest
    ): AppResult<BuildRevisionExportReceipt>
}
