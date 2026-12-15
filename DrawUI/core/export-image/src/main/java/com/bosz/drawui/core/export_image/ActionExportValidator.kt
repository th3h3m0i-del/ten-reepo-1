package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppResult

/**
 * Validates Action Records before export per Anchor §10.1, §10.5 and §10.10:
 * - Never substitutes a missing Before/After snapshot with another image.
 * - Preserves input order and original actionId (never mutates or invents IDs).
 * - Rejects invalid/duplicate entries explicitly without deleting source documents.
 */
object ActionExportValidator {

    fun validate(candidates: List<ActionExportCandidate>): ActionExportValidationResult {
        val eligible = ArrayList<ValidatedActionForExport>(candidates.size)
        val rejected = ArrayList<ActionValidationRejection>()
        val seenIds = HashSet<String>(candidates.size)

        for (candidate in candidates) {
            val action = candidate.action
            val actionId = action.actionId.trim()

            if (actionId.isEmpty()) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = action.actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.BLANK_ACTION_ID,
                        detail = "actionId must not be blank"
                    )
                )
                continue
            }

            if (!seenIds.add(actionId)) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.DUPLICATE_ACTION_ID,
                        detail = "Duplicate actionId '$actionId' in export selection"
                    )
                )
                continue
            }

            if (action.beforeSnapshotId.isNullOrBlank()) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.MISSING_BEFORE_SNAPSHOT,
                        detail = "Action '$actionId' is missing beforeSnapshotId; cannot substitute another image"
                    )
                )
                continue
            }

            if (action.afterSnapshotId.isNullOrBlank()) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.MISSING_AFTER_SNAPSHOT,
                        detail = "Action '$actionId' is missing afterSnapshotId; cannot substitute another image"
                    )
                )
                continue
            }

            if (!candidate.beforeAssetAvailable) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.MISSING_BEFORE_ASSET,
                        detail = "Before snapshot asset '${action.beforeSnapshotId}' is missing or unreadable"
                    )
                )
                continue
            }

            if (!candidate.afterAssetAvailable) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.MISSING_AFTER_ASSET,
                        detail = "After snapshot asset '${action.afterSnapshotId}' is missing or unreadable"
                    )
                )
                continue
            }

            if (!candidate.screenGeometry.isValid) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.INVALID_SCREEN_GEOMETRY,
                        detail = "ScreenGeometry is invalid: ${candidate.screenGeometry}"
                    )
                )
                continue
            }

            val beforeBounds = action.beforeBounds
            if (beforeBounds != null && (!beforeBounds.isValid || beforeBounds.width == 0 || beforeBounds.height == 0)) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.INVALID_BEFORE_BOUNDS,
                        detail = "beforeBounds must have positive width and height: $beforeBounds"
                    )
                )
                continue
            }

            val afterBounds = action.afterBounds
            if (afterBounds != null && (!afterBounds.isValid || afterBounds.width == 0 || afterBounds.height == 0)) {
                rejected.add(
                    ActionValidationRejection(
                        actionId = actionId,
                        sequence = action.sequence,
                        reason = ActionRejectionReason.INVALID_AFTER_BOUNDS,
                        detail = "afterBounds must have positive width and height: $afterBounds"
                    )
                )
                continue
            }

            val overlay = when {
                candidate.explicitOverlay != null -> candidate.explicitOverlay
                !action.overlayGeometryJson.isNullOrBlank() -> {
                    when (val parsed = OverlayGeometryJsonParser.parse(action.overlayGeometryJson.orEmpty())) {
                        is AppResult.Success -> parsed.value
                        is AppResult.Failure -> {
                            rejected.add(
                                ActionValidationRejection(
                                    actionId = actionId,
                                    sequence = action.sequence,
                                    reason = ActionRejectionReason.INVALID_OVERLAY_JSON,
                                    detail = parsed.error.message
                                )
                            )
                            continue
                        }
                    }
                }
                else -> OverlayGeometry(emptyList())
            }

            val hasCropGeometry = beforeBounds != null || afterBounds != null || overlay.boundingBox() != null
            eligible.add(
                ValidatedActionForExport(
                    candidate = candidate,
                    resolvedOverlay = overlay,
                    cropEligible = hasCropGeometry,
                    cropIneligibleReason = if (hasCropGeometry) {
                        null
                    } else {
                        "Missing beforeBounds, afterBounds, and overlayGeometry for accurate crop"
                    }
                )
            )
        }

        return ActionExportValidationResult(
            eligibleActions = eligible,
            rejectedActions = rejected
        )
    }
}
