package com.bosz.drawui.core.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CanvasViewportRect(
    val offsetX: Float,
    val offsetY: Float,
    val width: Float,
    val height: Float,
    val scale: Float
) {
    val isValid: Boolean
        get() = width > 0f && height > 0f && scale > 0f
}

object BuildGeometryUtils {
    const val MIN_NODE_SIZE_PX: Int = 12

    fun computeFitViewport(
        geometry: ScreenGeometry,
        containerWidthPx: Float,
        containerHeightPx: Float
    ): CanvasViewportRect {
        if (!geometry.isValid || containerWidthPx <= 0f || containerHeightPx <= 0f) {
            return CanvasViewportRect(0f, 0f, 0f, 0f, 0f)
        }
        val scale = min(
            containerWidthPx / geometry.widthPx.toFloat(),
            containerHeightPx / geometry.heightPx.toFloat()
        )
        val drawW = geometry.widthPx * scale
        val drawH = geometry.heightPx * scale
        val offsetX = (containerWidthPx - drawW) / 2f
        val offsetY = (containerHeightPx - drawH) / 2f
        return CanvasViewportRect(
            offsetX = offsetX,
            offsetY = offsetY,
            width = drawW,
            height = drawH,
            scale = scale
        )
    }

    fun screenToViewportX(screenX: Int, viewport: CanvasViewportRect): Float =
        viewport.offsetX + screenX * viewport.scale

    fun screenToViewportY(screenY: Int, viewport: CanvasViewportRect): Float =
        viewport.offsetY + screenY * viewport.scale

    fun viewportToScreenX(viewportX: Float, geometry: ScreenGeometry, viewport: CanvasViewportRect): Int {
        if (!geometry.isValid || !viewport.isValid) return 0
        val raw = ((viewportX - viewport.offsetX) / viewport.scale).roundToInt()
        return raw.coerceIn(0, geometry.widthPx)
    }

    fun viewportToScreenY(viewportY: Float, geometry: ScreenGeometry, viewport: CanvasViewportRect): Int {
        if (!geometry.isValid || !viewport.isValid) return 0
        val raw = ((viewportY - viewport.offsetY) / viewport.scale).roundToInt()
        return raw.coerceIn(0, geometry.heightPx)
    }

    fun clampBoundsToGeometry(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        geometry: ScreenGeometry,
        minSizePx: Int = MIN_NODE_SIZE_PX
    ): NodeBounds {
        if (!geometry.isValid) {
            return NodeBounds(0, 0, 0, 0)
        }
        val minW = min(max(1, minSizePx), geometry.widthPx)
        val minH = min(max(1, minSizePx), geometry.heightPx)

        val normLeft = min(left, right).coerceIn(0, geometry.widthPx - minW)
        val normTop = min(top, bottom).coerceIn(0, geometry.heightPx - minH)
        val normRight = max(left, right).coerceIn(normLeft + minW, geometry.widthPx)
        val normBottom = max(top, bottom).coerceIn(normTop + minH, geometry.heightPx)

        return NodeBounds(
            left = normLeft,
            top = normTop,
            right = normRight,
            bottom = normBottom
        )
    }

    fun isBoundsInsideGeometry(bounds: NodeBounds, geometry: ScreenGeometry): Boolean =
        geometry.isValid &&
            bounds.isValid &&
            bounds.width > 0 &&
            bounds.height > 0 &&
            bounds.left >= 0 &&
            bounds.top >= 0 &&
            bounds.right <= geometry.widthPx &&
            bounds.bottom <= geometry.heightPx

    fun hitTestUiNode(nodes: List<UiNode>, screenX: Int, screenY: Int): UiNode? =
        nodes
            .filter { n ->
                screenX >= n.bounds.left &&
                    screenX <= n.bounds.right &&
                    screenY >= n.bounds.top &&
                    screenY <= n.bounds.bottom
            }
            .minByOrNull { n ->
                n.bounds.width.toLong() * n.bounds.height.toLong()
            }
}
