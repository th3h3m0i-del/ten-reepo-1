package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.export_json.DRAWUI_EXPORT_MANIFEST_SCHEMA_VERSION
import com.bosz.drawui.core.export_json.DRAWUI_EXPORT_RENDER_ENGINE_VERSION
import com.bosz.drawui.core.export_json.ExportArtifactFileEntry
import com.bosz.drawui.core.export_json.ExportFileNaming
import com.bosz.drawui.core.export_json.ExportManifest
import com.bosz.drawui.core.export_json.ExportManifestWriter
import com.bosz.drawui.core.export_json.ExportPartStatus
import com.bosz.drawui.core.export_json.ExportRejectedActionEntry
import com.bosz.drawui.core.export_json.ExportSourceReference
import com.bosz.drawui.core.export_json.ExportVariantKind
import com.bosz.drawui.core.filesystem.LocalAssetFileStore
import com.bosz.drawui.core.model.AssetCategory

fun interface SnapshotImageLoader {
    suspend fun loadSnapshotImage(snapshotId: String): AppResult<RgbaImage>
}

data class PngExportRequest(
    val exportJobId: String,
    val source: ExportSourceReference,
    val candidates: List<ActionExportCandidate>,
    val createdAtEpochMillis: Long,
    val uniquenessTag: String? = null,
    val includeCropVariant: Boolean = true,
    val renderConfig: PngRenderConfig = PngRenderConfig(),
    val immutableFiles: Boolean = true
)

data class RenderedBatchTrace(
    val variant: ExportVariantKind,
    val batchIndexOneBased: Int,
    val fileName: String,
    val relativePath: String,
    val sha256: String,
    val widthPx: Int,
    val heightPx: Int,
    val rowTraces: List<RenderedRowTrace>
)

data class PngExportResult(
    val manifest: ExportManifest,
    val manifestFileName: String,
    val manifestRelativePath: String,
    val manifestSha256: String,
    val fullTraces: List<RenderedBatchTrace>,
    val cropTraces: List<RenderedBatchTrace>
)

/**
 * Independent PNG Export Engine orchestrator (Anchor §10 & §15.3):
 * - Validates Action Records without fabricating missing Before/After images.
 * - Splits Full (<=3) and Crop (<=5) preserving original order and actionIds.
 * - Renders 4-panel PNGs, writes atomically with SHA-256 verification via LocalAssetFileStore.
 * - Emits matching ExportManifest JSON atomically into workspaces/<ws>/manifests/.
 */
class PngExportEngine(
    private val fileStore: LocalAssetFileStore,
    private val manifestWriter: ExportManifestWriter = ExportManifestWriter(fileStore)
) {
    suspend fun export(
        request: PngExportRequest,
        imageLoader: SnapshotImageLoader
    ): AppResult<PngExportResult> {
        val layoutRes = fileStore.ensureWorkspaceLayout(request.source.workspaceId)
        if (layoutRes is AppResult.Failure) return layoutRes

        val validation = ActionExportValidator.validate(request.candidates)
        val rejectedEntries = ArrayList<ExportRejectedActionEntry>(validation.rejectedActions.size)
        for (rej in validation.rejectedActions) {
            rejectedEntries.add(rej.toManifestEntry())
        }

        // Load & cache snapshot images; reject actions whose Before or After cannot be read
        val loadedImages = HashMap<String, RgbaImage>()
        val failedLoads = HashMap<String, String>()
        val loadableActions = ArrayList<ValidatedActionForExport>(validation.eligibleActions.size)

        suspend fun loadCached(snapshotId: String): RgbaImage? {
            loadedImages[snapshotId]?.let { return it }
            if (failedLoads.containsKey(snapshotId)) return null
            return when (val res = imageLoader.loadSnapshotImage(snapshotId)) {
                is AppResult.Success -> {
                    loadedImages[snapshotId] = res.value
                    res.value
                }
                is AppResult.Failure -> {
                    failedLoads[snapshotId] = res.error.message
                    null
                }
            }
        }

        for (item in validation.eligibleActions) {
            val action = item.candidate.action
            val beforeId = action.beforeSnapshotId ?: continue
            val afterId = action.afterSnapshotId ?: continue

            val beforeImg = loadCached(beforeId)
            if (beforeImg == null) {
                rejectedEntries.add(
                    ExportRejectedActionEntry(
                        actionId = action.actionId,
                        sequence = action.sequence,
                        reasonCode = ActionRejectionReason.MISSING_BEFORE_ASSET.name,
                        message = failedLoads[beforeId] ?: "Unable to load Before snapshot '$beforeId'"
                    )
                )
                continue
            }
            val afterImg = loadCached(afterId)
            if (afterImg == null) {
                rejectedEntries.add(
                    ExportRejectedActionEntry(
                        actionId = action.actionId,
                        sequence = action.sequence,
                        reasonCode = ActionRejectionReason.MISSING_AFTER_ASSET.name,
                        message = failedLoads[afterId] ?: "Unable to load After snapshot '$afterId'"
                    )
                )
                continue
            }
            loadableActions.add(item)
        }

        val batchPlan = ExportBatchSplitter.planBatches(loadableActions)
        for (cropSkip in batchPlan.cropSkippedActions) {
            rejectedEntries.add(cropSkip.toManifestEntry())
        }

        val fullEntries = ArrayList<ExportArtifactFileEntry>(batchPlan.fullBatches.size)
        val fullTraces = ArrayList<RenderedBatchTrace>(batchPlan.fullBatches.size)
        for (batch in batchPlan.fullBatches) {
            val renderedRes = FourPanelPngRenderer.renderBatch(
                variant = ExportVariantKind.FULL,
                batch = batch,
                imagesBySnapshotId = loadedImages,
                documentId = request.source.documentId,
                config = request.renderConfig
            )
            val rendered = when (renderedRes) {
                is AppResult.Failure -> return renderedRes
                is AppResult.Success -> renderedRes.value
            }
            val pngBytes = PurePngCodec.encode(rendered.image)
            val fileName = ExportFileNaming.imageFileName(
                documentId = request.source.documentId,
                variant = ExportVariantKind.FULL,
                batchNumberOneBased = batch.batchIndexOneBased,
                uniquenessTag = request.uniquenessTag
            )
            val writeRes = fileStore.writeAtomic(
                workspaceId = request.source.workspaceId,
                categoryDir = AssetCategory.EXPORTS.dirName,
                fileName = fileName,
                bytes = pngBytes,
                immutable = request.immutableFiles
            )
            val receipt = when (writeRes) {
                is AppResult.Failure -> return writeRes
                is AppResult.Success -> writeRes.value
            }
            fullEntries.add(
                ExportArtifactFileEntry(
                    variant = ExportVariantKind.FULL,
                    batchIndex = batch.batchIndexOneBased,
                    fileName = fileName,
                    relativePath = receipt.relativePath,
                    widthPx = rendered.image.width,
                    heightPx = rendered.image.height,
                    sizeBytes = receipt.sizeBytes,
                    sha256 = receipt.sha256,
                    actionIds = rendered.actionIds,
                    status = ExportPartStatus.SUCCEEDED
                )
            )
            fullTraces.add(
                RenderedBatchTrace(
                    variant = ExportVariantKind.FULL,
                    batchIndexOneBased = batch.batchIndexOneBased,
                    fileName = fileName,
                    relativePath = receipt.relativePath,
                    sha256 = receipt.sha256,
                    widthPx = rendered.image.width,
                    heightPx = rendered.image.height,
                    rowTraces = rendered.rowTraces
                )
            )
        }

        val cropEntries = ArrayList<ExportArtifactFileEntry>()
        val cropTraces = ArrayList<RenderedBatchTrace>()
        if (request.includeCropVariant) {
            for (batch in batchPlan.cropBatches) {
                val renderedRes = FourPanelPngRenderer.renderBatch(
                    variant = ExportVariantKind.CROP,
                    batch = batch,
                    imagesBySnapshotId = loadedImages,
                    documentId = request.source.documentId,
                    config = request.renderConfig
                )
                val rendered = when (renderedRes) {
                    is AppResult.Failure -> return renderedRes
                    is AppResult.Success -> renderedRes.value
                }
                val pngBytes = PurePngCodec.encode(rendered.image)
                val fileName = ExportFileNaming.imageFileName(
                    documentId = request.source.documentId,
                    variant = ExportVariantKind.CROP,
                    batchNumberOneBased = batch.batchIndexOneBased,
                    uniquenessTag = request.uniquenessTag
                )
                val writeRes = fileStore.writeAtomic(
                    workspaceId = request.source.workspaceId,
                    categoryDir = AssetCategory.EXPORTS.dirName,
                    fileName = fileName,
                    bytes = pngBytes,
                    immutable = request.immutableFiles
                )
                val receipt = when (writeRes) {
                    is AppResult.Failure -> return writeRes
                    is AppResult.Success -> writeRes.value
                }
                cropEntries.add(
                    ExportArtifactFileEntry(
                        variant = ExportVariantKind.CROP,
                        batchIndex = batch.batchIndexOneBased,
                        fileName = fileName,
                        relativePath = receipt.relativePath,
                        widthPx = rendered.image.width,
                        heightPx = rendered.image.height,
                        sizeBytes = receipt.sizeBytes,
                        sha256 = receipt.sha256,
                        actionIds = rendered.actionIds,
                        status = ExportPartStatus.SUCCEEDED
                    )
                )
                cropTraces.add(
                    RenderedBatchTrace(
                        variant = ExportVariantKind.CROP,
                        batchIndexOneBased = batch.batchIndexOneBased,
                        fileName = fileName,
                        relativePath = receipt.relativePath,
                        sha256 = receipt.sha256,
                        widthPx = rendered.image.width,
                        heightPx = rendered.image.height,
                        rowTraces = rendered.rowTraces
                    )
                )
            }
        }

        val overallStatus = when {
            batchPlan.orderedActionIds.isEmpty() && rejectedEntries.isEmpty() -> ExportPartStatus.SUCCEEDED
            batchPlan.orderedActionIds.isEmpty() && rejectedEntries.isNotEmpty() -> ExportPartStatus.FAILED
            rejectedEntries.isNotEmpty() -> ExportPartStatus.PARTIAL
            else -> ExportPartStatus.SUCCEEDED
        }

        val manifest = ExportManifest(
            schemaVersion = DRAWUI_EXPORT_MANIFEST_SCHEMA_VERSION,
            exportJobId = request.exportJobId,
            renderEngineVersion = DRAWUI_EXPORT_RENDER_ENGINE_VERSION,
            createdAtEpochMillis = request.createdAtEpochMillis,
            overallStatus = overallStatus,
            source = request.source,
            actionIds = batchPlan.orderedActionIds,
            fullImages = fullEntries,
            cropImages = cropEntries,
            rejectedActions = rejectedEntries
        )

        val manifestFileName = ExportFileNaming.manifestFileName(
            documentId = request.source.documentId,
            uniquenessTag = request.uniquenessTag
        )
        val manifestWriteRes = manifestWriter.writeManifest(
            manifest = manifest,
            fileName = manifestFileName,
            immutable = request.immutableFiles
        )
        val manifestReceipt = when (manifestWriteRes) {
            is AppResult.Failure -> return manifestWriteRes
            is AppResult.Success -> manifestWriteRes.value
        }

        return AppResult.Success(
            PngExportResult(
                manifest = manifest,
                manifestFileName = manifestFileName,
                manifestRelativePath = manifestReceipt.relativePath,
                manifestSha256 = manifestReceipt.sha256,
                fullTraces = fullTraces,
                cropTraces = cropTraces
            )
        )
    }

    private fun ActionValidationRejection.toManifestEntry(): ExportRejectedActionEntry =
        ExportRejectedActionEntry(
            actionId = actionId,
            sequence = sequence,
            reasonCode = reason.name,
            message = detail
        )
}
