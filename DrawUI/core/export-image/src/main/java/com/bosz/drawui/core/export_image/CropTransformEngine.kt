package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.ScreenGeometry
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CropConfig(
    val paddingRatio: Double = 0.35,
    val minPaddingPx: Int = 48,
    val minCropWidthPx: Int = 160,
    val minCropHeightPx: Int = 160
)

/**
 * Implements Anchor §10.5 (7-step Crop Engine & Coordinate Transform) and D-19:
 * 1. Read beforeBounds & afterBounds.
 * 2. Read overlayGeometry bounding box.
 * 3. Compute union coverage accounting for moved nodes.
 * 4. Add contextual padding.
 * 5. Clamp strictly inside source image bounds.
 * 6. Build deterministic source -> crop output coordinate transform.
 * 7. Transform Before, Overlay and After using the exact same transform.
 */
object CropTransformEngine {

    fun computeTransform(
        screenGeometry: ScreenGeometry,
        beforeBounds: NodeBounds?,
        afterBounds: NodeBounds?,
        overlayGeometry: OverlayGeometry,
        targetMaxWidth: Int,
        targetMaxHeight: Int,
        config: CropConfig = CropConfig()
    ): AppResult<CropCoordinateTransform> {
        if (!screenGeometry.isValid) {
            return AppResult.Failure(
                AppError.Validation("Invalid screenGeometry for crop: $screenGeometry")
            )
        }
        if (targetMaxWidth <= 0 || targetMaxHeight <= 0) {
            return AppResult.Failure(
                AppError.Validation("Target crop output size must be positive: ${targetMaxWidth}x${targetMaxHeight}")
            )
        }

        val srcW = screenGeometry.widthPx
        val srcH = screenGeometry.heightPx

        val boxes = ArrayList<NodeBounds>(3)
        if (beforeBounds != null && beforeBounds.isValid && beforeBounds.width > 0 && beforeBounds.height > 0) {
            boxes.add(clampBounds(beforeBounds, srcW, srcH))
        }
        if (afterBounds != null && afterBounds.isValid && afterBounds.width > 0 && afterBounds.height > 0) {
            boxes.add(clampBounds(afterBounds, srcW, srcH))
        }
        val overlayBox = overlayGeometry.boundingBox()
        if (overlayBox != null && overlayBox.isValid) {
            boxes.add(clampBounds(overlayBox, srcW, srcH))
        }

        if (boxes.isEmpty()) {
            return AppResult.Failure(
                AppError.Validation("Insufficient geometry (beforeBounds, afterBounds, overlay) to compute crop")
            )
        }

        var unionL = boxes[0].left
        var unionT = boxes[0].top
        var unionR = boxes[0].right
        var unionB = boxes[0].bottom
        for (i in 1 until boxes.size) {
            val b = boxes[i]
            unionL = min(unionL, b.left)
            unionT = min(unionT, b.top)
            unionR = max(unionR, b.right)
            unionB = max(unionB, b.bottom)
        }

        val unionW = max(1, unionR - unionL)
        val unionH = max(1, unionB - unionT)
        val padX = max(config.minPaddingPx, (unionW * config.paddingRatio).roundToInt())
        val padY = max(config.minPaddingPx, (unionH * config.paddingRatio).roundToInt())

        val desiredMinW = min(srcW, max(1, config.minCropWidthPx))
        val desiredMinH = min(srcH, max(1, config.minCropHeightPx))

        val (cropL, cropR) = expandAndClampSpan(
            start = unionL - padX,
            end = unionR + padX,
            minLength = desiredMinW,
            maxBound = srcW
        )
        val (cropT, cropB) = expandAndClampSpan(
            start = unionT - padY,
            end = unionB + padY,
            minLength = desiredMinH,
            maxBound = srcH
        )

        val cropRegion = CropRegion(
            left = cropL,
            top = cropT,
            right = cropR,
            bottom = cropB
        )
        if (!cropRegion.isValid) {
            return AppResult.Failure(
                AppError.Validation("Computed crop region is empty: $cropRegion")
            )
        }

        // Uniform aspect-preserving scale fitting inside targetMaxWidth x targetMaxHeight
        val fitScale = min(
            targetMaxWidth.toDouble() / cropRegion.width.toDouble(),
            targetMaxHeight.toDouble() / cropRegion.height.toDouble()
        )
        val outW = max(1, (cropRegion.width * fitScale).roundToInt()).coerceAtMost(targetMaxWidth)
        val outH = max(1, (cropRegion.height * fitScale).roundToInt()).coerceAtMost(targetMaxHeight)

        return AppResult.Success(
            CropCoordinateTransform(
                sourceWidth = srcW,
                sourceHeight = srcH,
                cropRegion = cropRegion,
                outputWidth = outW,
                outputHeight = outH
            )
        )
    }

    private fun clampBounds(b: NodeBounds, maxW: Int, maxH: Int): NodeBounds {
        val l = b.left.coerceIn(0, maxW)
        val t = b.top.coerceIn(0, maxH)
        val r = b.right.coerceIn(l, maxW)
        val bt = b.bottom.coerceIn(t, maxH)
        return NodeBounds(l, t, r, bt)
    }

    private fun expandAndClampSpan(
        start: Int,
        end: Int,
        minLength: Int,
        maxBound: Int
    ): Pair<Int, Int> {
        var s = start
        var e = end
        val currentLen = e - s
        if (currentLen < minLength) {
            val extra = minLength - currentLen
            val addLeft = extra / 2
            val addRight = extra - addLeft
            s -= addLeft
            e += addRight
        }
        if (s < 0) {
            e = min(maxBound, e - s)
            s = 0
        }
        if (e > maxBound) {
            val overshoot = e - maxBound
            s = max(0, s - overshoot)
            e = maxBound
        }
        if (e <= s) {
            s = max(0, min(s, maxBound - 1))
            e = min(maxBound, s + 1)
        }
        return s to e
    }
}
