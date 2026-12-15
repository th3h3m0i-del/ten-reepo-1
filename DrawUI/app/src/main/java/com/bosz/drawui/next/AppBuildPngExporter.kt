package com.bosz.drawui.next

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.data.DrawUiStorageContainer
import com.bosz.drawui.core.export_image.AndroidBitmapRgbaDecoder
import com.bosz.drawui.core.export_image.BuildActionRecordMapper
import com.bosz.drawui.core.export_image.BuildRevisionExportInput
import com.bosz.drawui.core.export_image.PngExportEngine
import com.bosz.drawui.core.export_image.PngExportRequest
import com.bosz.drawui.core.export_image.SnapshotImageLoader
import com.bosz.drawui.core.export_json.ExportSourceKind
import com.bosz.drawui.core.export_json.ExportSourceReference
import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.AssetCategory
import com.bosz.drawui.feature.build.AfterSnapshotOption
import com.bosz.drawui.feature.build.BuildPngExporter
import com.bosz.drawui.feature.build.BuildRevisionExportReceipt
import com.bosz.drawui.feature.build.BuildRevisionExportRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Composition-root adapter connecting [PngExportEngine] to Android Bitmap decoding,
 * Room 3 [ActionRecord] persistence (D-15), Room 3 [AssetMetadata] registration (Anchor §11.3),
 * and post-export storage integrity audit (Anchor §11.4).
 */
class AppBuildPngExporter(
    private val storageContainer: DrawUiStorageContainer
) : BuildPngExporter {

    private val engine = PngExportEngine(fileStore = storageContainer.fileStore)

    override suspend fun listAvailableAfterSnapshots(workspaceId: String): List<AfterSnapshotOption> =
        withContext(storageContainer.dispatchers.io) {
            val builds = storageContainer.buildRepository.observeBuilds(workspaceId).first()
            val out = ArrayList<AfterSnapshotOption>(builds.size)
            for (build in builds) {
                val latestRev = storageContainer.buildRepository.getLatestRevision(build.buildId)
                val snapId = latestRev?.snapshotId ?: build.latestSnapshotId ?: continue
                val snapshot = storageContainer.assetRepository.getSnapshot(snapId) ?: continue
                out.add(
                    AfterSnapshotOption(
                        buildId = build.buildId,
                        buildName = build.name,
                        revisionNumber = latestRev?.revisionNumber ?: 1,
                        snapshotId = snapshot.snapshotId,
                        widthPx = snapshot.geometry.widthPx,
                        heightPx = snapshot.geometry.heightPx
                    )
                )
            }
            out
        }

    override suspend fun exportBuildRevision(
        request: BuildRevisionExportRequest
    ): AppResult<BuildRevisionExportReceipt> =
        withContext(storageContainer.dispatchers.default) {
            val exportJobId = storageContainer.idGenerator.newId("exp")
            val shortSuffix = exportJobId.takeLast(6)
            val uniquenessTag = "${request.createdAtEpochMillis}_$shortSuffix"

            val candidates = BuildActionRecordMapper.buildCandidates(
                BuildRevisionExportInput(
                    workspaceId = request.workspaceId,
                    buildId = request.buildId,
                    buildName = request.buildName,
                    revision = request.revision,
                    beforeSnapshot = request.beforeSnapshot,
                    nodes = request.nodes,
                    transitions = request.transitions,
                    afterSnapshotId = request.afterSnapshotId,
                    afterScreenLabel = request.afterScreenLabel,
                    createdAtEpochMillis = request.createdAtEpochMillis
                )
            )
            val actionById = HashMap<String, ActionRecord>(candidates.size)
            for (cand in candidates) {
                actionById[cand.action.actionId] = cand.action
            }

            val loader = SnapshotImageLoader { snapshotId ->
                val snapshot = storageContainer.assetRepository.getSnapshot(snapshotId)
                    ?: return@SnapshotImageLoader AppResult.Failure(
                        AppError.NotFound("Snapshot not found: $snapshotId")
                    )
                when (val bytesRes = storageContainer.assetRepository.readAssetBytes(snapshot.assetId)) {
                    is AppResult.Failure -> bytesRes
                    is AppResult.Success -> AndroidBitmapRgbaDecoder.decode(bytesRes.value)
                }
            }

            val exportRes = engine.export(
                request = PngExportRequest(
                    exportJobId = exportJobId,
                    source = ExportSourceReference(
                        kind = ExportSourceKind.BUILD,
                        workspaceId = request.workspaceId,
                        documentId = request.buildId,
                        revisionId = request.revision.revisionId,
                        revisionNumber = request.revision.revisionNumber
                    ),
                    candidates = candidates,
                    createdAtEpochMillis = request.createdAtEpochMillis,
                    uniquenessTag = uniquenessTag,
                    includeCropVariant = request.includeCropVariant,
                    immutableFiles = true
                ),
                imageLoader = loader
            )

            val result = when (exportRes) {
                is AppResult.Failure -> return@withContext exportRes
                is AppResult.Success -> exportRes.value
            }

            // Persist exported ActionRecords in Room 3 with identical actionId (D-15)
            for (exportedActionId in result.manifest.actionIds) {
                val record = actionById[exportedActionId] ?: continue
                when (val saved = storageContainer.sessionRepository.recordAction(record)) {
                    is AppResult.Failure -> return@withContext saved
                    is AppResult.Success -> Unit
                }
            }

            // Register emitted PNGs and Manifest in Room 3 AssetMetadata (idempotent atomic write, 0 orphans)
            for (entry in result.manifest.fullImages + result.manifest.cropImages) {
                val verifiedBytes = when (
                    val readRes = storageContainer.fileStore.readVerified(entry.relativePath, entry.sha256)
                ) {
                    is AppResult.Failure -> return@withContext readRes
                    is AppResult.Success -> readRes.value
                }
                when (
                    val regRes = storageContainer.assetRepository.saveAssetBytes(
                        workspaceId = request.workspaceId,
                        category = AssetCategory.EXPORTS,
                        fileName = entry.fileName,
                        mimeType = "image/png",
                        bytes = verifiedBytes,
                        immutable = true
                    )
                ) {
                    is AppResult.Failure -> return@withContext regRes
                    is AppResult.Success -> Unit
                }
            }

            val manifestBytes = when (
                val readRes = storageContainer.fileStore.readVerified(
                    result.manifestRelativePath,
                    result.manifestSha256
                )
            ) {
                is AppResult.Failure -> return@withContext readRes
                is AppResult.Success -> readRes.value
            }
            when (
                val regManifest = storageContainer.assetRepository.saveAssetBytes(
                    workspaceId = request.workspaceId,
                    category = AssetCategory.MANIFESTS,
                    fileName = result.manifestFileName,
                    mimeType = "application/json",
                    bytes = manifestBytes,
                    immutable = true
                )
            ) {
                is AppResult.Failure -> return@withContext regManifest
                is AppResult.Success -> Unit
            }

            val auditRes = storageContainer.assetRepository.auditIntegrity(request.workspaceId)
            val auditHealthy: Boolean
            val auditDetail: String
            when (auditRes) {
                is AppResult.Success -> {
                    val report = auditRes.value
                    auditHealthy = report.isHealthy
                    auditDetail = "checked=${report.checkedAssets}, missing=${report.missingAssetIds.size}, " +
                        "mismatch=${report.checksumMismatchAssetIds.size}, orphans=${report.orphanRelativePaths.size}"
                }
                is AppResult.Failure -> {
                    auditHealthy = false
                    auditDetail = auditRes.error.message
                }
            }

            val rejectedSummary = if (result.manifest.rejectedActions.isEmpty()) {
                null
            } else {
                result.manifest.rejectedActions.joinToString("; ") { rej ->
                    "${rej.actionId}: ${rej.reasonCode}"
                }
            }

            AppResult.Success(
                BuildRevisionExportReceipt(
                    exportJobId = exportJobId,
                    manifestFileName = result.manifestFileName,
                    manifestRelativePath = result.manifestRelativePath,
                    manifestSha256 = result.manifestSha256,
                    overallStatus = result.manifest.overallStatus,
                    exportedActionCount = result.manifest.actionIds.size,
                    fullImageCount = result.manifest.fullImages.size,
                    cropImageCount = result.manifest.cropImages.size,
                    rejectedCount = result.manifest.rejectedActions.size,
                    rejectedSummary = rejectedSummary,
                    storageAuditHealthy = auditHealthy,
                    storageAuditDetail = auditDetail
                )
            )
        }
}
