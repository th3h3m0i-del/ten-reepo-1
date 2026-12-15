package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenGeometry
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.UiNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildActionRecordMapperTest {

    private val rev = BuildRevision(
        revisionId = "rev_001",
        buildId = "build_001",
        workspaceId = "ws_1",
        revisionNumber = 2,
        snapshotId = "snap_before",
        createdAtEpochMillis = 1797300000000L
    )

    private val beforeSnap = ScreenSnapshot(
        snapshotId = "snap_before",
        workspaceId = "ws_1",
        assetId = "asset_before",
        geometry = ScreenGeometry(
            widthPx = 1080,
            heightPx = 2400,
            densityDpi = 440,
            orientation = "PORTRAIT"
        ),
        capturedAtEpochMillis = 1797300000000L
    )

    private val node1 = UiNode(
        nodeId = "node_1",
        screenRevisionId = "rev_001",
        bounds = NodeBounds(100, 300, 420, 420),
        label = "Submit",
        role = NodeRole.BUTTON,
        source = NodeSource.HYBRID
    )

    private val node2 = UiNode(
        nodeId = "node_2",
        screenRevisionId = "rev_001",
        bounds = NodeBounds(80, 600, 960, 740),
        label = "Carousel",
        role = NodeRole.CONTAINER,
        source = NodeSource.MANUAL
    )

    private fun sampleTransitions(): List<NodeTransition> = listOf(
        NodeTransition(
            transitionId = "tr_aaa",
            buildRevisionId = "rev_001",
            sourceNodeId = "node_1",
            actionType = "CLICK",
            actionSpecJson = """{"type":"CLICK"}""",
            targetHint = "ConfirmScreen",
            createdAtEpochMillis = 1797300000001L
        ),
        NodeTransition(
            transitionId = "tr_bbb",
            buildRevisionId = "rev_001",
            sourceNodeId = "node_2",
            actionType = "SWIPE",
            actionSpecJson = """{"type":"SWIPE"}""",
            targetHint = "NextCard",
            createdAtEpochMillis = 1797300000002L
        )
    )

    @Test
    fun missingAfterSnapshotIsNeverSubstitutedAndRejectedByValidator() {
        val input = BuildRevisionExportInput(
            workspaceId = "ws_1",
            buildId = "build_001",
            buildName = "Login",
            revision = rev,
            beforeSnapshot = beforeSnap,
            nodes = listOf(node1, node2),
            transitions = sampleTransitions(),
            afterSnapshotId = null,
            afterScreenLabel = null,
            createdAtEpochMillis = 1797300001000L
        )

        val candidates = BuildActionRecordMapper.buildCandidates(input)
        assertEquals(2, candidates.size)
        assertEquals("act_tr_aaa", candidates[0].action.actionId)
        assertEquals("act_tr_bbb", candidates[1].action.actionId)
        assertNull(candidates[0].action.afterSnapshotId)
        assertNull(candidates[1].action.afterSnapshotId)

        val validation = ActionExportValidator.validate(candidates)
        assertTrue(validation.eligibleActions.isEmpty())
        assertEquals(2, validation.rejectedActions.size)
        assertTrue(validation.rejectedActions.all { it.reason == ActionRejectionReason.MISSING_AFTER_SNAPSHOT })
    }

    @Test
    fun validAfterSnapshotProducesCropEligibleCandidatesWithExpectedOverlays() {
        val input = BuildRevisionExportInput(
            workspaceId = "ws_1",
            buildId = "build_001",
            buildName = "Login",
            revision = rev,
            beforeSnapshot = beforeSnap,
            nodes = listOf(node1, node2),
            transitions = sampleTransitions(),
            afterSnapshotId = "snap_after_real",
            afterScreenLabel = "Home#1",
            createdAtEpochMillis = 1797300002000L
        )

        val candidates = BuildActionRecordMapper.buildCandidates(input)
        val validation = ActionExportValidator.validate(candidates)
        assertTrue(validation.rejectedActions.isEmpty())
        assertEquals(2, validation.eligibleActions.size)
        assertTrue(validation.eligibleActions.all { it.cropEligible })

        val clickOverlay = validation.eligibleActions[0].resolvedOverlay.primitives
        assertTrue(clickOverlay.any { it is OverlayPrimitive.NodeHighlight })
        assertTrue(clickOverlay.any { it is OverlayPrimitive.TapPoint })

        val swipeOverlay = validation.eligibleActions[1].resolvedOverlay.primitives
        assertTrue(swipeOverlay.any { it is OverlayPrimitive.NodeHighlight })
        assertTrue(swipeOverlay.any { it is OverlayPrimitive.Arrow })
    }

    @Test
    fun inputTextBuildsEmphasisAndTapAndStableActionIdIsIdempotent() {
        val tr = NodeTransition(
            transitionId = "act_existing_99",
            buildRevisionId = "rev_001",
            sourceNodeId = "node_1",
            actionType = "INPUT_TEXT",
            actionSpecJson = """{"text":"abc"}""",
            createdAtEpochMillis = 1797300000005L
        )
        assertEquals("act_existing_99", BuildActionRecordMapper.stableActionId(tr))

        val candidates = BuildActionRecordMapper.buildCandidates(
            BuildRevisionExportInput(
                workspaceId = "ws_1",
                buildId = "build_001",
                buildName = "Form",
                revision = rev,
                beforeSnapshot = beforeSnap,
                nodes = listOf(node1),
                transitions = listOf(tr),
                afterSnapshotId = "snap_after",
                afterScreenLabel = "Done#1",
                createdAtEpochMillis = 1797300003000L
            )
        )
        val primitives = candidates.single().explicitOverlay?.primitives.orEmpty()
        assertTrue(primitives.any { it is OverlayPrimitive.EmphasisRegion })
        assertTrue(primitives.any { it is OverlayPrimitive.TapPoint })
    }

    @Test
    fun emptyTransitionsReturnsEmptyCandidateList() {
        val candidates = BuildActionRecordMapper.buildCandidates(
            BuildRevisionExportInput(
                workspaceId = "ws_1",
                buildId = "build_001",
                buildName = "Empty",
                revision = rev,
                beforeSnapshot = beforeSnap,
                nodes = listOf(node1),
                transitions = emptyList(),
                afterSnapshotId = "snap_after",
                afterScreenLabel = "Next#1",
                createdAtEpochMillis = 1797300004000L
            )
        )
        assertTrue(candidates.isEmpty())
    }
}
