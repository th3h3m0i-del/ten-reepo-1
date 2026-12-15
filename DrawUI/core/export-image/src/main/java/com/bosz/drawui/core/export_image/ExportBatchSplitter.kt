package com.bosz.drawui.core.export_image

/**
 * Splits validated actions into sequential Full (max 3/image) and Crop (max 5/image) batches
 * per Anchor §10.3, §10.4, §10.8 and §15.3.
 */
object ExportBatchSplitter {
    const val FULL_MAX_ACTIONS_PER_IMAGE: Int = 3
    const val CROP_MAX_ACTIONS_PER_IMAGE: Int = 5

    fun planBatches(validatedActions: List<ValidatedActionForExport>): ExportBatchPlan {
        val fullBatches = chunkToBatches(validatedActions, FULL_MAX_ACTIONS_PER_IMAGE)

        val cropEligible = ArrayList<ValidatedActionForExport>(validatedActions.size)
        val cropSkipped = ArrayList<ActionValidationRejection>()
        for (item in validatedActions) {
            if (item.cropEligible) {
                cropEligible.add(item)
            } else {
                cropSkipped.add(
                    ActionValidationRejection(
                        actionId = item.candidate.action.actionId,
                        sequence = item.candidate.action.sequence,
                        reason = ActionRejectionReason.INSUFFICIENT_CROP_GEOMETRY,
                        detail = item.cropIneligibleReason
                            ?: "Action lacks geometry required for Crop variant"
                    )
                )
            }
        }
        val cropBatches = chunkToBatches(cropEligible, CROP_MAX_ACTIONS_PER_IMAGE)

        return ExportBatchPlan(
            fullBatches = fullBatches,
            cropBatches = cropBatches,
            orderedActionIds = validatedActions.map { it.candidate.action.actionId },
            cropEligibleActionIds = cropEligible.map { it.candidate.action.actionId },
            cropSkippedActions = cropSkipped
        )
    }

    private fun chunkToBatches(
        items: List<ValidatedActionForExport>,
        maxPerBatch: Int
    ): List<ExportBatch> {
        if (items.isEmpty()) return emptyList()
        return items.chunked(maxPerBatch).mapIndexed { index, chunk ->
            ExportBatch(
                batchIndexOneBased = index + 1,
                actions = chunk
            )
        }
    }
}
