package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.export_json.ExportManifestWriter
import com.bosz.drawui.core.export_json.ExportPartStatus
import com.bosz.drawui.core.export_json.ExportSourceKind
import com.bosz.drawui.core.export_json.ExportSourceReference
import com.bosz.drawui.core.export_json.ExportVariantKind
import com.bosz.drawui.core.filesystem.LocalAssetFileStore
import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.ActionStatus
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.ScreenGeometry
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private data class GoldenMilestone(
    val actionCount: Int,
    val expectedFullImages: Int,
    val expectedCropImages: Int
)

/**
 * Mandatory PNG Golden Test suite verifying all 9 Anchor §15.3 milestones (0,1,3,4,5,6,8,10,11),
 * 4-panel horizontal layout, Overlay-after-Crop pixel alignment (D-19), Manifest SHA-256 mapping,
 * determinism, and partial-failure safety (§10.1 & §10.10).
 */
class PngExportGoldenTest {

    private val beforeNodeColor = 0xFF1D4ED8.toInt() // Distinct deep blue
    private val afterNodeColor = 0xFF15803D.toInt()  // Distinct deep green
    private val bgColor = 0xFFE2E8F0.toInt()         // Light neutral canvas

    private fun makeSyntheticScreen(
        width: Int,
        height: Int,
        highlightBounds: NodeBounds,
        highlightColor: Int
    ): RgbaImage {
        val img = RgbaImage.solid(width, height, bgColor)
        img.fillRect(
            highlightBounds.left,
            highlightBounds.top,
            highlightBounds.right,
            highlightBounds.bottom,
            highlightColor
        )
        return img
    }

    private fun buildCandidate(
        index: Int,
        width: Int,
        height: Int,
        beforeBounds: NodeBounds,
        afterBounds: NodeBounds
    ): ActionExportCandidate {
        val tapX = (beforeBounds.left + beforeBounds.right) / 2
        val tapY = (beforeBounds.top + beforeBounds.bottom) / 2
        val afterCx = (afterBounds.left + afterBounds.right) / 2
        val afterCy = (afterBounds.top + afterBounds.bottom) / 2
        val overlay = OverlayGeometry(
            primitives = listOf(
                OverlayPrimitive.NodeHighlight(bounds = beforeBounds, label = "BTN_$index"),
                OverlayPrimitive.TapPoint(x = tapX, y = tapY, radiusPx = 18),
                OverlayPrimitive.Arrow(startX = tapX, startY = tapY, endX = afterCx, endY = afterCy)
            )
        )
        return ActionExportCandidate(
            action = ActionRecord(
                actionId = "act_golden_$index",
                sequence = index,
                workspaceId = "ws_golden",
                buildId = "build_golden",
                nodeId = "node_$index",
                actionType = "CLICK",
                actionSpecJson = """{"type":"CLICK"}""",
                beforeSnapshotId = "snap_b_$index",
                afterSnapshotId = "snap_a_$index",
                beforeBounds = beforeBounds,
                afterBounds = afterBounds,
                analysisMethod = "HYBRID",
                metadataJson = """{"step":$index}""",
                resultSummary = "OK",
                status = ActionStatus.COMPLETED,
                timestampEpochMillis = 1797300000000L + index
            ),
            screenGeometry = ScreenGeometry(
                widthPx = width,
                heightPx = height,
                densityDpi = 440,
                orientation = "PORTRAIT"
            ),
            nodeLabel = "Button $index",
            sourceScreenLabel = "ScreenA",
            targetScreenLabel = "ScreenB",
            explicitOverlay = overlay
        )
    }

    @Test
    fun allNineAnchorSection15_3MilestonesPassEndToEndWithVerifiedPngAndManifest() = runBlocking {
        val milestones = listOf(
            GoldenMilestone(0, 0, 0),
            GoldenMilestone(1, 1, 1),
            GoldenMilestone(3, 1, 1),
            GoldenMilestone(4, 2, 1),
            GoldenMilestone(5, 2, 1),
            GoldenMilestone(6, 2, 2),
            GoldenMilestone(8, 3, 2),
            GoldenMilestone(10, 4, 2),
            GoldenMilestone(11, 4, 3)
        )

        val renderCfg = PngRenderConfig(
            fullPanelWidth = 140,
            fullPanelHeight = 200,
            cropPanelWidth = 140,
            cropPanelHeight = 140,
            metadataPanelWidth = 220
        )

        val srcW = 360
        val srcH = 640
        val images = HashMap<String, RgbaImage>()
        val allCandidates = ArrayList<ActionExportCandidate>(11)
        for (i in 1..11) {
            val yTop = 60 + (i - 1) * 42
            val beforeBox = NodeBounds(40, yTop, 160, yTop + 56)
            val afterBox = NodeBounds(180, yTop, 300, yTop + 56)
            images["snap_b_$i"] = makeSyntheticScreen(srcW, srcH, beforeBox, beforeNodeColor)
            images["snap_a_$i"] = makeSyntheticScreen(srcW, srcH, afterBox, afterNodeColor)
            allCandidates.add(buildCandidate(i, srcW, srcH, beforeBox, afterBox))
        }

        val loader = SnapshotImageLoader { snapshotId ->
            val found = images[snapshotId]
            if (found != null) AppResult.Success(found)
            else AppResult.Failure(AppError.NotFound("Missing $snapshotId"))
        }

        val tempRoot = Files.createTempDirectory("drawui_golden_matrix_").toFile()
        try {
            val store = LocalAssetFileStore(tempRoot)
            val writer = ExportManifestWriter(store)
            val engine = PngExportEngine(store, writer)

            for (m in milestones) {
                val subset = allCandidates.take(m.actionCount)
                val jobTag = "m${m.actionCount}"
                val exportRes = engine.export(
                    request = PngExportRequest(
                        exportJobId = "job_$jobTag",
                        source = ExportSourceReference(
                            kind = ExportSourceKind.BUILD,
                            workspaceId = "ws_golden",
                            documentId = "build_golden",
                            revisionId = "rev_3",
                            revisionNumber = 3
                        ),
                        candidates = subset,
                        createdAtEpochMillis = 1797300100000L + m.actionCount,
                        uniquenessTag = jobTag,
                        renderConfig = renderCfg
                    ),
                    imageLoader = loader
                )
                assertTrue("Milestone ${m.actionCount} export failed: $exportRes", exportRes is AppResult.Success)
                val result = (exportRes as AppResult.Success).value
                val manifest = result.manifest

                // 1. Exact image counts matching Anchor §15.3 table
                assertEquals("Full count for n=${m.actionCount}", m.expectedFullImages, manifest.fullImages.size)
                assertEquals("Crop count for n=${m.actionCount}", m.expectedCropImages, manifest.cropImages.size)
                assertEquals(ExportPartStatus.SUCCEEDED, manifest.overallStatus)
                assertTrue(manifest.rejectedActions.isEmpty())

                // 2. No missing/duplicate/reordered Action IDs across Full & Crop
                val expectedIds = subset.map { it.action.actionId }
                assertEquals(expectedIds, manifest.actionIds)
                assertEquals(expectedIds, manifest.fullImages.flatMap { it.actionIds })
                assertEquals(expectedIds, manifest.cropImages.flatMap { it.actionIds })
                assertTrue(manifest.fullImages.all { it.actionIds.size <= ExportBatchSplitter.FULL_MAX_ACTIONS_PER_IMAGE })
                assertTrue(manifest.cropImages.all { it.actionIds.size <= ExportBatchSplitter.CROP_MAX_ACTIONS_PER_IMAGE })

                // 3. Manifest round-trip on disk with SHA-256 verification
                val readManifestRes = writer.readVerifiedManifest(result.manifestRelativePath, result.manifestSha256)
                assertTrue("Manifest verify failed for n=${m.actionCount}", readManifestRes is AppResult.Success)
                assertEquals(manifest, (readManifestRes as AppResult.Success).value)

                // 4. Decode EVERY emitted PNG from disk, verify SHA-256 + exact 4-panel dimensions
                for (entry in manifest.fullImages + manifest.cropImages) {
                    val pngBytesRes = store.readVerified(entry.relativePath, entry.sha256)
                    assertTrue("PNG SHA-256 readVerified failed: ${entry.fileName}", pngBytesRes is AppResult.Success)
                    val pngBytes = (pngBytesRes as AppResult.Success).value
                    assertEquals(entry.sizeBytes, pngBytes.size.toLong())

                    val decodedRes = PurePngCodec.decode(pngBytes)
                    assertTrue("PNG decode failed: ${entry.fileName}", decodedRes is AppResult.Success)
                    val decoded = (decodedRes as AppResult.Success).value
                    val expectedLayout = FourPanelPngRenderer.computeLayout(
                        config = renderCfg,
                        variant = entry.variant,
                        rowCount = entry.actionIds.size
                    )
                    assertEquals(expectedLayout.canvasWidth, decoded.width)
                    assertEquals(expectedLayout.canvasHeight, decoded.height)
                    assertEquals(entry.widthPx, decoded.width)
                    assertEquals(entry.heightPx, decoded.height)
                }
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun cropAndFullOverlayPixelsAlignExactlyWithTransformedNodeCoordinatesAndMetadata() = runBlocking {
        val srcW = 720
        val srcH = 1280
        val beforeBox = NodeBounds(120, 480, 320, 580)
        val afterBox = NodeBounds(380, 540, 580, 640)
        val tapX = (beforeBox.left + beforeBox.right) / 2   // 220
        val tapY = (beforeBox.top + beforeBox.bottom) / 2   // 530
        val afterCx = (afterBox.left + afterBox.right) / 2  // 480
        val afterCy = (afterBox.top + afterBox.bottom) / 2  // 590

        val beforeImg = makeSyntheticScreen(srcW, srcH, beforeBox, beforeNodeColor)
        val afterImg = makeSyntheticScreen(srcW, srcH, afterBox, afterNodeColor)
        val candidate = buildCandidate(1, srcW, srcH, beforeBox, afterBox)

        val loader = SnapshotImageLoader { id ->
            when (id) {
                "snap_b_1" -> AppResult.Success(beforeImg)
                "snap_a_1" -> AppResult.Success(afterImg)
                else -> AppResult.Failure(AppError.NotFound("Missing $id"))
            }
        }

        val tempRoot = Files.createTempDirectory("drawui_golden_align_").toFile()
        try {
            val store = LocalAssetFileStore(tempRoot)
            val engine = PngExportEngine(store)
            val exportRes = engine.export(
                request = PngExportRequest(
                    exportJobId = "job_align",
                    source = ExportSourceReference(
                        kind = ExportSourceKind.BUILD,
                        workspaceId = "ws_golden",
                        documentId = "build_align",
                        revisionId = "rev_1",
                        revisionNumber = 1
                    ),
                    candidates = listOf(candidate),
                    createdAtEpochMillis = 1797300200000L,
                    uniquenessTag = "align1"
                ),
                imageLoader = loader
            )
            assertTrue("Expected Success, got $exportRes", exportRes is AppResult.Success)
            val result = (exportRes as AppResult.Success).value

            // Verify both FULL and CROP decoded PNGs pixel-by-pixel
            for (batchTrace in result.fullTraces + result.cropTraces) {
                val bytes = (store.readVerified(batchTrace.relativePath, batchTrace.sha256) as AppResult.Success).value
                val png = (PurePngCodec.decode(bytes) as AppResult.Success).value
                val row = batchTrace.rowTraces.single()
                val tx = row.transform

                // 1. Tap center pixel in Panel 1 (Action Overlay) MUST be OVERLAY_TAP_COLOR
                val mappedTapX = tx.mapX(tapX)
                val mappedTapY = tx.mapY(tapY)
                val overlayPxX = row.layout.overlayRect.left + row.imageOffsetX + mappedTapX
                val overlayPxY = row.layout.overlayRect.top + row.imageOffsetY + mappedTapY
                assertEquals(
                    "${batchTrace.variant}: Overlay TapPoint pixel drifted",
                    FourPanelPngRenderer.OVERLAY_TAP_COLOR,
                    png.getPixel(overlayPxX, overlayPxY)
                )

                // 2. Same relative pixel in Panel 0 (Before) MUST remain beforeNodeColor (not overwritten by overlay)
                val beforePxX = row.layout.beforeRect.left + row.imageOffsetX + mappedTapX
                val beforePxY = row.layout.beforeRect.top + row.imageOffsetY + mappedTapY
                assertEquals(
                    "${batchTrace.variant}: Before panel node pixel misaligned",
                    beforeNodeColor,
                    png.getPixel(beforePxX, beforePxY)
                )

                // 3. Mapped After-node center in Panel 2 (After) MUST be afterNodeColor
                val mappedAfterX = tx.mapX(afterCx)
                val mappedAfterY = tx.mapY(afterCy)
                val afterPxX = row.layout.afterRect.left + row.imageOffsetX + mappedAfterX
                val afterPxY = row.layout.afterRect.top + row.imageOffsetY + mappedAfterY
                assertEquals(
                    "${batchTrace.variant}: After panel node pixel misaligned",
                    afterNodeColor,
                    png.getPixel(afterPxX, afterPxY)
                )

                // 4. Panel 3 (Metadata) MUST contain rendered text pixels different from panel background
                val meta = row.layout.metadataRect
                var textPixels = 0
                for (y in meta.top + 4 until meta.bottom - 4) {
                    for (x in meta.left + 4 until meta.right - 4) {
                        if (png.getPixel(x, y) != FourPanelPngRenderer.COLOR_PANEL_BG) {
                            textPixels++
                        }
                    }
                }
                assertTrue("${batchTrace.variant}: Metadata panel has too few rendered text pixels ($textPixels)", textPixels > 120)
                assertNotEquals(FourPanelPngRenderer.OVERLAY_TAP_COLOR, beforeNodeColor)
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun exportIsByteDeterministicAndHandlesPartialMissingSnapshotsWithoutSubstitution() = runBlocking {
        val srcW = 320
        val srcH = 480
        val box = NodeBounds(60, 120, 220, 200)
        val beforeImg = makeSyntheticScreen(srcW, srcH, box, beforeNodeColor)
        val afterImg = makeSyntheticScreen(srcW, srcH, box, afterNodeColor)

        val valid1 = buildCandidate(1, srcW, srcH, box, box)
        val missingAfter = valid1.copy(
            action = valid1.action.copy(actionId = "act_missing_after", sequence = 2, afterSnapshotId = null)
        )
        val unreadableBefore = valid1.copy(
            action = valid1.action.copy(actionId = "act_unreadable_before", sequence = 3, beforeSnapshotId = "snap_nonexistent")
        )

        val loader = SnapshotImageLoader { id ->
            when (id) {
                "snap_b_1" -> AppResult.Success(beforeImg)
                "snap_a_1" -> AppResult.Success(afterImg)
                else -> AppResult.Failure(AppError.NotFound("Missing image $id"))
            }
        }

        val tempRoot = Files.createTempDirectory("drawui_golden_partial_").toFile()
        try {
            val store = LocalAssetFileStore(tempRoot)
            val engine = PngExportEngine(store)

            val run1 = (engine.export(
                request = PngExportRequest(
                    exportJobId = "job_det_1",
                    source = ExportSourceReference(ExportSourceKind.BUILD, "ws_golden", "doc_det", "rev_1", 1),
                    candidates = listOf(valid1, missingAfter, unreadableBefore),
                    createdAtEpochMillis = 1797300300000L,
                    uniquenessTag = "run1"
                ),
                imageLoader = loader
            ) as AppResult.Success).value

            val run2 = (engine.export(
                request = PngExportRequest(
                    exportJobId = "job_det_1",
                    source = ExportSourceReference(ExportSourceKind.BUILD, "ws_golden", "doc_det", "rev_1", 1),
                    candidates = listOf(valid1, missingAfter, unreadableBefore),
                    createdAtEpochMillis = 1797300300000L,
                    uniquenessTag = "run2"
                ),
                imageLoader = loader
            ) as AppResult.Success).value

            assertEquals(ExportPartStatus.PARTIAL, run1.manifest.overallStatus)
            assertEquals(listOf("act_golden_1"), run1.manifest.actionIds)
            assertEquals(1, run1.manifest.fullImages.size)
            assertEquals(1, run1.manifest.cropImages.size)
            assertEquals(2, run1.manifest.rejectedActions.size)
            assertEquals(
                listOf("act_missing_after", "act_unreadable_before"),
                run1.manifest.rejectedActions.map { it.actionId }
            )

            // Byte-for-byte determinism across separate runs
            assertEquals(run1.manifest.fullImages.single().sha256, run2.manifest.fullImages.single().sha256)
            assertEquals(run1.manifest.cropImages.single().sha256, run2.manifest.cropImages.single().sha256)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
