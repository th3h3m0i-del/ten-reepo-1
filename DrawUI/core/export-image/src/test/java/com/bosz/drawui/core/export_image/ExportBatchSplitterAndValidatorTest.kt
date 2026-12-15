package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.ActionStatus
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.ScreenGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportBatchSplitterAndValidatorTest {

    private val defaultGeom = ScreenGeometry(
        widthPx = 1080,
        heightPx = 2400,
        densityDpi = 440,
        orientation = "PORTRAIT"
    )

    private fun sampleCandidate(
        index: Int,
        beforeSnapshotId: String? = "snap_before_$index",
        afterSnapshotId: String? = "snap_after_$index",
        beforeBounds: NodeBounds? = NodeBounds(100, 200, 400, 320),
        afterBounds: NodeBounds? = NodeBounds(100, 200, 400, 320),
        overlayJson: String? = """{"type":"TAP_POINT","x":250,"y":260,"radiusPx":20}""",
        beforeAssetAvailable: Boolean = true,
        afterAssetAvailable: Boolean = true
    ): ActionExportCandidate {
        return ActionExportCandidate(
            action = ActionRecord(
                actionId = "act_$index",
                sequence = index,
                workspaceId = "ws_1",
                buildId = "build_1",
                nodeId = "node_$index",
                actionType = "CLICK",
                actionSpecJson = """{"type":"CLICK"}""",
                beforeSnapshotId = beforeSnapshotId,
                afterSnapshotId = afterSnapshotId,
                beforeBounds = beforeBounds,
                afterBounds = afterBounds,
                overlayGeometryJson = overlayJson,
                analysisMethod = "HYBRID",
                metadataJson = """{"screen":"Home"}""",
                resultSummary = "OK",
                status = ActionStatus.COMPLETED,
                timestampEpochMillis = 1797300000000L + index
            ),
            screenGeometry = defaultGeom,
            nodeLabel = "Button $index",
            beforeAssetAvailable = beforeAssetAvailable,
            afterAssetAvailable = afterAssetAvailable
        )
    }

    @Test
    fun anchorSection15_3AllNineActionCountMilestonesMatchExactBatchCountsAndOrder() {
        // Anchor §15.3 mandatory Golden Test matrix: (actionCount, expectedFull, expectedCrop)
        val matrix = listOf(
            Triple(0, 0, 0),
            Triple(1, 1, 1),
            Triple(3, 1, 1),
            Triple(4, 2, 1),
            Triple(5, 2, 1),
            Triple(6, 2, 2),
            Triple(8, 3, 2),
            Triple(10, 4, 2),
            Triple(11, 4, 3)
        )

        for ((count, expectedFull, expectedCrop) in matrix) {
            val inputs = (1..count).map { sampleCandidate(it) }
            val validation = ActionExportValidator.validate(inputs)
            assertTrue("No rejections expected for count=$count", validation.rejectedActions.isEmpty())

            val plan = ExportBatchSplitter.planBatches(validation.eligibleActions)
            assertEquals("Full image count mismatch for count=$count", expectedFull, plan.fullBatches.size)
            assertEquals("Crop image count mismatch for count=$count", expectedCrop, plan.cropBatches.size)

            // Verify max capacity invariants & exact Action ID order without loss or duplication
            val expectedIds = (1..count).map { "act_$it" }
            assertEquals(expectedIds, plan.orderedActionIds)
            assertEquals(expectedIds, plan.fullBatches.flatMap { it.actionIds })
            assertEquals(expectedIds, plan.cropBatches.flatMap { it.actionIds })
            assertTrue(plan.fullBatches.all { it.actions.size <= ExportBatchSplitter.FULL_MAX_ACTIONS_PER_IMAGE })
            assertTrue(plan.cropBatches.all { it.actions.size <= ExportBatchSplitter.CROP_MAX_ACTIONS_PER_IMAGE })
            assertEquals((1..expectedFull).toList(), plan.fullBatches.map { it.batchIndexOneBased })
            assertEquals((1..expectedCrop).toList(), plan.cropBatches.map { it.batchIndexOneBased })
        }
    }

    @Test
    fun eightActionsSplitMatchesAnchorExampleExactBatches() {
        val validation = ActionExportValidator.validate((1..8).map { sampleCandidate(it) })
        val plan = ExportBatchSplitter.planBatches(validation.eligibleActions)

        assertEquals(
            listOf(
                listOf("act_1", "act_2", "act_3"),
                listOf("act_4", "act_5", "act_6"),
                listOf("act_7", "act_8")
            ),
            plan.fullBatches.map { it.actionIds }
        )
        assertEquals(
            listOf(
                listOf("act_1", "act_2", "act_3", "act_4", "act_5"),
                listOf("act_6", "act_7", "act_8")
            ),
            plan.cropBatches.map { it.actionIds }
        )
    }

    @Test
    fun validatorRejectsMissingBeforeOrAfterWithoutSubstitutionAndFlagsCropIneligible() {
        val inputs = listOf(
            sampleCandidate(1),
            sampleCandidate(2, beforeSnapshotId = null),
            sampleCandidate(3, afterSnapshotId = " "),
            sampleCandidate(4, beforeAssetAvailable = false),
            sampleCandidate(5, afterAssetAvailable = false),
            sampleCandidate(1), // duplicate actionId
            sampleCandidate(6, overlayJson = "{bad-json"),
            // Valid Full (has Before & After), but lacks bounds & overlay -> crop ineligible
            sampleCandidate(7, beforeBounds = null, afterBounds = null, overlayJson = null)
        )

        val validation = ActionExportValidator.validate(inputs)
        assertEquals(listOf("act_1", "act_7"), validation.eligibleActions.map { it.candidate.action.actionId })
        assertTrue(validation.eligibleActions[0].cropEligible)
        assertFalse(validation.eligibleActions[1].cropEligible)

        val reasons = validation.rejectedActions.map { it.reason }
        assertEquals(
            listOf(
                ActionRejectionReason.MISSING_BEFORE_SNAPSHOT,
                ActionRejectionReason.MISSING_AFTER_SNAPSHOT,
                ActionRejectionReason.MISSING_BEFORE_ASSET,
                ActionRejectionReason.MISSING_AFTER_ASSET,
                ActionRejectionReason.DUPLICATE_ACTION_ID,
                ActionRejectionReason.INVALID_OVERLAY_JSON
            ),
            reasons
        )

        val plan = ExportBatchSplitter.planBatches(validation.eligibleActions)
        assertEquals(listOf("act_1", "act_7"), plan.fullBatches.single().actionIds)
        assertEquals(listOf("act_1"), plan.cropBatches.single().actionIds)
        assertEquals(1, plan.cropSkippedActions.size)
        assertEquals("act_7", plan.cropSkippedActions.single().actionId)
        assertEquals(ActionRejectionReason.INSUFFICIENT_CROP_GEOMETRY, plan.cropSkippedActions.single().reason)
    }
}
