package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.export_json.ExportVariantKind
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.ScreenGeometry
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PngRenderConfig(
    val fullPanelWidth: Int = 240,
    val fullPanelHeight: Int = 360,
    val cropPanelWidth: Int = 240,
    val cropPanelHeight: Int = 240,
    val metadataPanelWidth: Int = 300,
    val headerHeight: Int = 34,
    val panelLabelHeight: Int = 22,
    val outerPadding: Int = 12,
    val panelGap: Int = 10,
    val rowGap: Int = 12,
    val cropConfig: CropConfig = CropConfig()
) {
    init {
        require(fullPanelWidth >= 64 && fullPanelHeight >= 64) { "Full panel size must be >= 64" }
        require(cropPanelWidth >= 64 && cropPanelHeight >= 64) { "Crop panel size must be >= 64" }
        require(metadataPanelWidth >= 120) { "Metadata panel width must be >= 120" }
    }
}

data class PanelRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
) {
    val right: Int get() = left + width
    val bottom: Int get() = top + height
}

data class FourPanelRowLayout(
    val rowIndex: Int,
    val rowTop: Int,
    val rowHeight: Int,
    val beforeRect: PanelRect,
    val overlayRect: PanelRect,
    val afterRect: PanelRect,
    val metadataRect: PanelRect
)

data class FourPanelBatchLayout(
    val variant: ExportVariantKind,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val rows: List<FourPanelRowLayout>
)

data class RenderedRowTrace(
    val actionId: String,
    val sequence: Int,
    val variant: ExportVariantKind,
    val rowIndex: Int,
    val transform: CropCoordinateTransform,
    val imageOffsetX: Int,
    val imageOffsetY: Int,
    val mappedOverlay: OverlayGeometry,
    val layout: FourPanelRowLayout
)

data class RenderedBatchImage(
    val variant: ExportVariantKind,
    val batchIndexOneBased: Int,
    val image: RgbaImage,
    val actionIds: List<String>,
    val rowTraces: List<RenderedRowTrace>
)

/**
 * Deterministic 4-panel horizontal renderer (Anchor §10.2–§10.7, D-16..D-19):
 * Panel 0: Before | Panel 1: Action Overlay | Panel 2: After | Panel 3: Metadata (bound by actionId).
 */
object FourPanelPngRenderer {
    // Palette constants exposed for deterministic pixel verification in Golden Tests
    const val COLOR_CANVAS_BG: Int = 0xFF0F172A.toInt()
    const val COLOR_HEADER_BG: Int = 0xFF1E293B.toInt()
    const val COLOR_PANEL_BG: Int = 0xFF111827.toInt()
    const val COLOR_PANEL_BORDER: Int = 0xFF334155.toInt()
    const val COLOR_LABEL_BG: Int = 0xFF1F2937.toInt()
    const val COLOR_TEXT_PRIMARY: Int = 0xFFF8FAFC.toInt()
    const val COLOR_TEXT_MUTED: Int = 0xFF94A3B8.toInt()
    const val COLOR_TEXT_ACCENT: Int = 0xFF38BDF8.toInt()

    const val OVERLAY_NODE_COLOR: Int = 0xFF00E5FF.toInt()
    const val OVERLAY_TAP_COLOR: Int = 0xFFFF2D55.toInt()
    const val OVERLAY_ARROW_COLOR: Int = 0xFFFFD60A.toInt()
    const val OVERLAY_GESTURE_COLOR: Int = 0xFF30D158.toInt()
    const val OVERLAY_EMPHASIS_COLOR: Int = 0xFFFF9F0A.toInt()

    fun computeLayout(
        config: PngRenderConfig,
        variant: ExportVariantKind,
        rowCount: Int
    ): FourPanelBatchLayout {
        require(rowCount > 0) { "rowCount must be > 0" }
        val imgW = if (variant == ExportVariantKind.FULL) config.fullPanelWidth else config.cropPanelWidth
        val imgH = if (variant == ExportVariantKind.FULL) config.fullPanelHeight else config.cropPanelHeight
        val pad = config.outerPadding
        val gap = config.panelGap
        val rowHeight = config.panelLabelHeight + imgH

        val xBefore = pad
        val xOverlay = xBefore + imgW + gap
        val xAfter = xOverlay + imgW + gap
        val xMeta = xAfter + imgW + gap
        val canvasWidth = xMeta + config.metadataPanelWidth + pad

        val rows = ArrayList<FourPanelRowLayout>(rowCount)
        var cursorY = pad + config.headerHeight + config.rowGap
        for (i in 0 until rowCount) {
            val contentTop = cursorY + config.panelLabelHeight
            rows.add(
                FourPanelRowLayout(
                    rowIndex = i,
                    rowTop = cursorY,
                    rowHeight = rowHeight,
                    beforeRect = PanelRect(xBefore, contentTop, imgW, imgH),
                    overlayRect = PanelRect(xOverlay, contentTop, imgW, imgH),
                    afterRect = PanelRect(xAfter, contentTop, imgW, imgH),
                    metadataRect = PanelRect(xMeta, contentTop, config.metadataPanelWidth, imgH)
                )
            )
            cursorY += rowHeight + config.rowGap
        }
        val canvasHeight = cursorY - config.rowGap + pad
        return FourPanelBatchLayout(
            variant = variant,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            rows = rows
        )
    }

    fun renderBatch(
        variant: ExportVariantKind,
        batch: ExportBatch,
        imagesBySnapshotId: Map<String, RgbaImage>,
        documentId: String,
        config: PngRenderConfig = PngRenderConfig()
    ): AppResult<RenderedBatchImage> {
        if (batch.actions.isEmpty()) {
            return AppResult.Failure(AppError.Validation("Cannot render an empty export batch"))
        }

        val layout = computeLayout(config, variant, batch.actions.size)
        val canvas = RgbaImage.solid(layout.canvasWidth, layout.canvasHeight, COLOR_CANVAS_BG)

        // Top sheet header
        val pad = config.outerPadding
        canvas.fillRect(pad, pad, layout.canvasWidth - pad, pad + config.headerHeight, COLOR_HEADER_BG)
        canvas.drawRectOutline(pad, pad, layout.canvasWidth - pad, pad + config.headerHeight, COLOR_PANEL_BORDER, 1)
        val headerTitle = "DRAWUI EXPORT | ${variant.name} BATCH #${batch.batchIndexOneBased} | DOC: $documentId | ACTIONS: ${batch.actions.size}"
        BitmapFont5x7.drawText(
            image = canvas,
            startX = pad + 10,
            startY = pad + (config.headerHeight - BitmapFont5x7.GLYPH_HEIGHT) / 2,
            text = headerTitle,
            argb = COLOR_TEXT_ACCENT,
            scale = 1,
            maxWidthPx = layout.canvasWidth - pad * 2 - 20
        )

        val traces = ArrayList<RenderedRowTrace>(batch.actions.size)
        for (rowIdx in batch.actions.indices) {
            val validated = batch.actions[rowIdx]
            val candidate = validated.candidate
            val action = candidate.action
            val rowLayout = layout.rows[rowIdx]

            val beforeId = action.beforeSnapshotId
                ?: return AppResult.Failure(AppError.Validation("Missing beforeSnapshotId for ${action.actionId}"))
            val afterId = action.afterSnapshotId
                ?: return AppResult.Failure(AppError.Validation("Missing afterSnapshotId for ${action.actionId}"))

            val beforeSrc = imagesBySnapshotId[beforeId]
                ?: return AppResult.Failure(AppError.NotFound("Before snapshot image not loaded: $beforeId"))
            val afterSrc = imagesBySnapshotId[afterId]
                ?: return AppResult.Failure(AppError.NotFound("After snapshot image not loaded: $afterId"))

            drawRowChrome(canvas, rowLayout, config.panelLabelHeight, action.sequence, action.actionId)

            val slotW = rowLayout.beforeRect.width
            val slotH = rowLayout.beforeRect.height

            val effectiveOverlay = buildEffectiveOverlay(validated)

            val transform = when (variant) {
                ExportVariantKind.FULL -> {
                    val fitScale = min(
                        slotW.toDouble() / beforeSrc.width.toDouble(),
                        slotH.toDouble() / beforeSrc.height.toDouble()
                    )
                    val outW = max(1, (beforeSrc.width * fitScale).roundToInt()).coerceAtMost(slotW)
                    val outH = max(1, (beforeSrc.height * fitScale).roundToInt()).coerceAtMost(slotH)
                    CropCoordinateTransform(
                        sourceWidth = beforeSrc.width,
                        sourceHeight = beforeSrc.height,
                        cropRegion = CropRegion(0, 0, beforeSrc.width, beforeSrc.height),
                        outputWidth = outW,
                        outputHeight = outH
                    )
                }
                ExportVariantKind.CROP -> {
                    val actualGeom = ScreenGeometry(
                        widthPx = beforeSrc.width,
                        heightPx = beforeSrc.height,
                        densityDpi = candidate.screenGeometry.densityDpi,
                        orientation = candidate.screenGeometry.orientation,
                        coordinateSpace = candidate.screenGeometry.coordinateSpace
                    )
                    when (
                        val txRes = CropTransformEngine.computeTransform(
                            screenGeometry = actualGeom,
                            beforeBounds = action.beforeBounds,
                            afterBounds = action.afterBounds,
                            overlayGeometry = effectiveOverlay,
                            targetMaxWidth = slotW,
                            targetMaxHeight = slotH,
                            config = config.cropConfig
                        )
                    ) {
                        is AppResult.Failure -> return txRes
                        is AppResult.Success -> txRes.value
                    }
                }
            }

            val offX = (slotW - transform.outputWidth) / 2
            val offY = (slotH - transform.outputHeight) / 2

            val beforeRendered = beforeSrc.cropAndScale(transform.cropRegion, transform.outputWidth, transform.outputHeight)
            val afterCropRegion = clampCropToImage(transform.cropRegion, afterSrc.width, afterSrc.height)
            val afterRendered = afterSrc.cropAndScale(afterCropRegion, transform.outputWidth, transform.outputHeight)

            // Panel 0: Before
            canvas.blit(beforeRendered, rowLayout.beforeRect.left + offX, rowLayout.beforeRect.top + offY)

            // Panel 1: Action Overlay (Before + transformed OverlayGeometry — D-19)
            val overlayPanelBuffer = beforeRendered.copy()
            val mappedOverlay = transform.mapOverlay(effectiveOverlay)
            drawOverlayPrimitives(overlayPanelBuffer, mappedOverlay)
            canvas.blit(overlayPanelBuffer, rowLayout.overlayRect.left + offX, rowLayout.overlayRect.top + offY)

            // Panel 2: After
            canvas.blit(afterRendered, rowLayout.afterRect.left + offX, rowLayout.afterRect.top + offY)

            // Panel 3: Metadata bound strictly by actionId (Anchor §10.7)
            drawMetadataPanel(canvas, rowLayout.metadataRect, validated)

            traces.add(
                RenderedRowTrace(
                    actionId = action.actionId,
                    sequence = action.sequence,
                    variant = variant,
                    rowIndex = rowIdx,
                    transform = transform,
                    imageOffsetX = offX,
                    imageOffsetY = offY,
                    mappedOverlay = mappedOverlay,
                    layout = rowLayout
                )
            )
        }

        return AppResult.Success(
            RenderedBatchImage(
                variant = variant,
                batchIndexOneBased = batch.batchIndexOneBased,
                image = canvas,
                actionIds = batch.actionIds,
                rowTraces = traces
            )
        )
    }

    private fun buildEffectiveOverlay(validated: ValidatedActionForExport): OverlayGeometry {
        val base = validated.resolvedOverlay.primitives
        val bounds = validated.candidate.action.beforeBounds
        val hasHighlight = base.any { it is OverlayPrimitive.NodeHighlight }
        return if (bounds != null && !hasHighlight) {
            val combined = ArrayList<OverlayPrimitive>(base.size + 1)
            combined.add(OverlayPrimitive.NodeHighlight(bounds = bounds, label = validated.candidate.nodeLabel))
            combined.addAll(base)
            OverlayGeometry(combined)
        } else {
            validated.resolvedOverlay
        }
    }

    private fun drawRowChrome(
        canvas: RgbaImage,
        row: FourPanelRowLayout,
        labelHeight: Int,
        sequence: Int,
        actionId: String
    ) {
        val titles = arrayOf(
            "1.BEFORE (#$sequence)",
            "2.ACTION OVERLAY",
            "3.AFTER",
            "4.METADATA [$actionId]"
        )
        val rects = arrayOf(row.beforeRect, row.overlayRect, row.afterRect, row.metadataRect)
        for (idx in 0 until 4) {
            val r = rects[idx]
            val labelTop = r.top - labelHeight
            canvas.fillRect(r.left, labelTop, r.right, r.top, COLOR_LABEL_BG)
            canvas.fillRect(r.left, r.top, r.right, r.bottom, COLOR_PANEL_BG)
            canvas.drawRectOutline(r.left, labelTop, r.right, r.bottom, COLOR_PANEL_BORDER, 1)
            BitmapFont5x7.drawText(
                image = canvas,
                startX = r.left + 6,
                startY = labelTop + (labelHeight - BitmapFont5x7.GLYPH_HEIGHT) / 2,
                text = titles[idx],
                argb = COLOR_TEXT_PRIMARY,
                scale = 1,
                maxWidthPx = r.width - 12
            )
        }
    }

    private fun drawOverlayPrimitives(target: RgbaImage, overlay: OverlayGeometry) {
        // First pass: regions and highlights (underneath tap/arrow markers)
        for (primitive in overlay.primitives) {
            when (primitive) {
                is OverlayPrimitive.EmphasisRegion -> {
                    val b = primitive.bounds
                    target.fillRect(b.left, b.top, b.right, b.bottom, 0x44FF9F0A)
                    target.drawRectOutline(b.left, b.top, b.right, b.bottom, OVERLAY_EMPHASIS_COLOR, 3)
                }
                is OverlayPrimitive.NodeHighlight -> {
                    val b = primitive.bounds
                    target.drawRectOutline(b.left, b.top, b.right, b.bottom, OVERLAY_NODE_COLOR, 2)
                }
                else -> Unit
            }
        }
        // Second pass: gestures and arrows above highlights
        for (primitive in overlay.primitives) {
            when (primitive) {
                is OverlayPrimitive.GesturePath -> {
                    val pts = primitive.points
                    for (i in 0 until pts.size - 1) {
                        target.drawLine(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, OVERLAY_GESTURE_COLOR, 2)
                    }
                    if (pts.isNotEmpty()) {
                        target.fillCircle(pts.first().x, pts.first().y, 4, OVERLAY_GESTURE_COLOR)
                        target.fillCircle(pts.last().x, pts.last().y, 4, OVERLAY_GESTURE_COLOR)
                    }
                }
                is OverlayPrimitive.Arrow -> {
                    target.drawArrow(
                        startX = primitive.startX,
                        startY = primitive.startY,
                        endX = primitive.endX,
                        endY = primitive.endY,
                        argb = OVERLAY_ARROW_COLOR,
                        thickness = 2,
                        headLength = 9
                    )
                }
                else -> Unit
            }
        }
        // Third pass: tap points on topmost layer so arrow/gesture strokes never obscure tap centers
        for (primitive in overlay.primitives) {
            if (primitive is OverlayPrimitive.TapPoint) {
                val r = primitive.radiusPx.coerceIn(4, 24)
                target.drawCircleOutline(primitive.x, primitive.y, r, OVERLAY_TAP_COLOR, 2)
                target.fillCircle(primitive.x, primitive.y, 3, OVERLAY_TAP_COLOR)
                target.setPixel(primitive.x, primitive.y, OVERLAY_TAP_COLOR)
            }
        }
    }

    private fun drawMetadataPanel(
        canvas: RgbaImage,
        rect: PanelRect,
        validated: ValidatedActionForExport
    ) {
        val candidate = validated.candidate
        val action = candidate.action
        val lines = ArrayList<String>(12)
        lines.add("ACTION ID: ${action.actionId}")
        lines.add("SEQUENCE: ${action.sequence}")
        lines.add("TYPE: ${action.actionType}")
        val nodeDesc = buildString {
            append(action.nodeId ?: "NONE")
            if (!candidate.nodeLabel.isNullOrBlank()) {
                append(" (${candidate.nodeLabel})")
            }
        }
        lines.add("NODE: $nodeDesc")
        if (!candidate.sourceScreenLabel.isNullOrBlank() || !candidate.targetScreenLabel.isNullOrBlank()) {
            lines.add("SCREEN: ${candidate.sourceScreenLabel ?: "?"} -> ${candidate.targetScreenLabel ?: "?"}")
        }
        lines.add("METHOD: ${action.analysisMethod ?: "UNSPECIFIED"}")
        lines.add("TIME: ${action.timestampEpochMillis}")
        lines.add("STATUS: ${action.status.name}")
        if (!action.resultSummary.isNullOrBlank()) {
            lines.add("RESULT: ${action.resultSummary}")
        }
        action.beforeBounds?.let { b ->
            lines.add("BEFORE BOX: ${b.left},${b.top},${b.right},${b.bottom}")
        }
        action.afterBounds?.let { b ->
            lines.add("AFTER BOX: ${b.left},${b.top},${b.right},${b.bottom}")
        }
        if (!action.metadataJson.isNullOrBlank()) {
            lines.add("META: ${action.metadataJson}")
        }

        val innerPad = 8
        val maxTextW = rect.width - innerPad * 2
        val lineStep = 13
        var y = rect.top + innerPad
        for ((idx, line) in lines.withIndex()) {
            if (y + BitmapFont5x7.GLYPH_HEIGHT > rect.bottom - innerPad) break
            val color = if (idx == 0) COLOR_TEXT_ACCENT else if (idx % 2 == 1) COLOR_TEXT_PRIMARY else COLOR_TEXT_MUTED
            BitmapFont5x7.drawText(
                image = canvas,
                startX = rect.left + innerPad,
                startY = y,
                text = line,
                argb = color,
                scale = 1,
                maxWidthPx = maxTextW
            )
            y += lineStep
        }
    }

    private fun clampCropToImage(region: CropRegion, imgW: Int, imgH: Int): CropRegion {
        val l = region.left.coerceIn(0, max(0, imgW - 1))
        val t = region.top.coerceIn(0, max(0, imgH - 1))
        val r = region.right.coerceIn(l + 1, imgW)
        val b = region.bottom.coerceIn(t + 1, imgH)
        return CropRegion(l, t, r, b)
    }
}
