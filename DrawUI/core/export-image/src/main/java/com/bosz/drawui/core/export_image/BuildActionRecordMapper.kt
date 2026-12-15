package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.ActionStatus
import com.bosz.drawui.core.model.BuildRevision
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeTransition
import com.bosz.drawui.core.model.ScreenSnapshot
import com.bosz.drawui.core.model.UiNode
import kotlin.math.max
import kotlin.math.min

data class BuildRevisionExportInput(
    val workspaceId: String,
    val buildId: String,
    val buildName: String,
    val revision: BuildRevision,
    val beforeSnapshot: ScreenSnapshot,
    val nodes: List<UiNode>,
    val transitions: List<NodeTransition>,
    val afterSnapshotId: String?,
    val afterScreenLabel: String?,
    val createdAtEpochMillis: Long
)

/**
 * Maps recorded immutable [BuildRevision] transitions into shared [ActionRecord] + [ActionExportCandidate]
 * contracts per Anchor §3.7, §10.1, §10.6 and D-15:
 * - Never substitutes a missing After snapshot with Before.
 * - Derives stable actionId from immutable transitionId.
 * - Builds overlay primitives strictly from recorded actionType and source node geometry.
 */
object BuildActionRecordMapper {

    fun stableActionId(transition: NodeTransition): String {
        val raw = transition.transitionId.trim()
        return if (raw.startsWith("act_")) raw else "act_$raw"
    }

    fun buildCandidates(input: BuildRevisionExportInput): List<ActionExportCandidate> {
        if (input.transitions.isEmpty()) return emptyList()
        val nodesById: Map<String, UiNode> = input.nodes.associateBy { it.nodeId }
        val result = ArrayList<ActionExportCandidate>(input.transitions.size)

        for ((index, transition) in input.transitions.withIndex()) {
            val sequence = index + 1
            val sourceNode = nodesById[transition.sourceNodeId]
            val beforeBounds = sourceNode?.bounds
            val overlay = buildOverlayForTransition(
                actionType = transition.actionType,
                bounds = beforeBounds,
                nodeLabel = sourceNode?.label
            )

            val cleanAfterId = input.afterSnapshotId?.trim()?.takeIf { it.isNotEmpty() }
            val action = ActionRecord(
                actionId = stableActionId(transition),
                sequence = sequence,
                workspaceId = input.workspaceId,
                buildId = input.buildId,
                flowId = null,
                sessionId = null,
                nodeId = sourceNode?.nodeId ?: transition.sourceNodeId,
                actionType = transition.actionType.trim().uppercase(),
                actionSpecJson = transition.actionSpecJson.ifBlank { "{}" },
                beforeSnapshotId = input.beforeSnapshot.snapshotId,
                afterSnapshotId = cleanAfterId,
                beforeBounds = beforeBounds,
                afterBounds = null,
                overlayGeometryJson = null,
                analysisMethod = sourceNode?.source?.name ?: "MANUAL",
                metadataJson = buildMetadataJson(
                    buildName = input.buildName,
                    revisionNumber = input.revision.revisionNumber,
                    targetHint = transition.targetHint
                ),
                resultSummary = if (cleanAfterId != null) "BUILD_REVISION_EXPORT" else "MISSING_AFTER_SNAPSHOT",
                status = ActionStatus.COMPLETED,
                timestampEpochMillis = input.createdAtEpochMillis + index
            )

            result.add(
                ActionExportCandidate(
                    action = action,
                    screenGeometry = input.beforeSnapshot.geometry,
                    nodeLabel = sourceNode?.label,
                    sourceScreenLabel = "${input.buildName}#${input.revision.revisionNumber}",
                    targetScreenLabel = input.afterScreenLabel ?: transition.targetHint,
                    beforeAssetAvailable = true,
                    afterAssetAvailable = cleanAfterId != null,
                    explicitOverlay = overlay
                )
            )
        }
        return result
    }

    private fun buildOverlayForTransition(
        actionType: String,
        bounds: NodeBounds?,
        nodeLabel: String?
    ): OverlayGeometry {
        if (bounds == null || !bounds.isValid || bounds.width == 0 || bounds.height == 0) {
            return OverlayGeometry(emptyList())
        }
        val cx = (bounds.left + bounds.right) / 2
        val cy = (bounds.top + bounds.bottom) / 2
        val tapRadius = max(12, min(28, min(bounds.width, bounds.height) / 3))
        val primitives = ArrayList<OverlayPrimitive>(3)
        primitives.add(OverlayPrimitive.NodeHighlight(bounds = bounds, label = nodeLabel))

        when (actionType.trim().uppercase()) {
            "CLICK", "LONG_CLICK" -> {
                primitives.add(OverlayPrimitive.TapPoint(x = cx, y = cy, radiusPx = tapRadius))
            }
            "INPUT_TEXT" -> {
                primitives.add(OverlayPrimitive.EmphasisRegion(bounds = bounds))
                primitives.add(OverlayPrimitive.TapPoint(x = cx, y = cy, radiusPx = max(10, tapRadius - 4)))
            }
            "SWIPE" -> {
                val insetX = max(4, bounds.width / 5)
                val startX = min(bounds.right - 1, bounds.left + insetX)
                val endX = max(bounds.left + 1, bounds.right - insetX)
                primitives.add(
                    OverlayPrimitive.Arrow(
                        startX = startX,
                        startY = cy,
                        endX = endX,
                        endY = cy
                    )
                )
            }
            else -> Unit
        }
        return OverlayGeometry(primitives)
    }

    private fun buildMetadataJson(
        buildName: String,
        revisionNumber: Int,
        targetHint: String?
    ): String {
        val safeBuild = escapeJson(buildName)
        val hintPart = targetHint?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { ",\"targetHint\":\"${escapeJson(it)}\"" }
            .orEmpty()
        return "{\"build\":\"$safeBuild\",\"rev\":$revisionNumber$hintPart}"
    }

    private fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
