package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.ScreenGeometry
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropTransformEngineTest {

    private val screen = ScreenGeometry(
        widthPx = 1080,
        heightPx = 2400,
        densityDpi = 440,
        orientation = "PORTRAIT"
    )

    @Test
    fun stationaryNodeCropPreservesContextAndAlignsOverlayCoordinates() {
        val node = NodeBounds(left = 300, top = 900, right = 700, bottom = 1060)
        val overlay = OverlayGeometry(
            primitives = listOf(
                OverlayPrimitive.NodeHighlight(bounds = node, label = "LOGIN"),
                OverlayPrimitive.TapPoint(x = 500, y = 980, radiusPx = 24)
            )
        )

        val res = CropTransformEngine.computeTransform(
            screenGeometry = screen,
            beforeBounds = node,
            afterBounds = node,
            overlayGeometry = overlay,
            targetMaxWidth = 360,
            targetMaxHeight = 360
        )
        assertTrue("Expected Success, got $res", res is AppResult.Success)
        val tx = (res as AppResult.Success).value

        // Crop region stays inside source and wraps node with context padding
        assertTrue(tx.cropRegion.left in 0 until node.left)
        assertTrue(tx.cropRegion.top in 0 until node.top)
        assertTrue(tx.cropRegion.right in (node.right + 1)..screen.widthPx)
        assertTrue(tx.cropRegion.bottom in (node.bottom + 1)..screen.heightPx)

        // Mapped overlay TapPoint must remain centered inside mapped node bounds (D-19)
        val mappedNode = tx.mapBounds(node)
        val mappedOverlay = tx.mapOverlay(overlay)
        val mappedHighlight = mappedOverlay.primitives[0] as OverlayPrimitive.NodeHighlight
        val mappedTap = mappedOverlay.primitives[1] as OverlayPrimitive.TapPoint

        assertEquals(mappedNode, mappedHighlight.bounds)
        val expectedCenterX = (mappedNode.left + mappedNode.right) / 2
        val expectedCenterY = (mappedNode.top + mappedNode.bottom) / 2
        assertTrue("Tap X misaligned: ${mappedTap.x} vs $expectedCenterX", abs(mappedTap.x - expectedCenterX) <= 1)
        assertTrue("Tap Y misaligned: ${mappedTap.y} vs $expectedCenterY", abs(mappedTap.y - expectedCenterY) <= 1)
    }

    @Test
    fun movedNodeUnionCoversBothBeforeAndAfterPositionsAndArrow() {
        val before = NodeBounds(left = 100, top = 500, right = 300, bottom = 620)
        val after = NodeBounds(left = 500, top = 700, right = 720, bottom = 820)
        val overlay = OverlayGeometry(
            primitives = listOf(
                OverlayPrimitive.Arrow(startX = 200, startY = 560, endX = 610, endY = 760)
            )
        )

        val res = CropTransformEngine.computeTransform(
            screenGeometry = screen,
            beforeBounds = before,
            afterBounds = after,
            overlayGeometry = overlay,
            targetMaxWidth = 400,
            targetMaxHeight = 400
        )
        assertTrue(res is AppResult.Success)
        val tx = (res as AppResult.Success).value

        assertTrue(tx.cropRegion.left <= before.left)
        assertTrue(tx.cropRegion.top <= before.top)
        assertTrue(tx.cropRegion.right >= after.right)
        assertTrue(tx.cropRegion.bottom >= after.bottom)

        val mappedBefore = tx.mapBounds(before)
        val mappedAfter = tx.mapBounds(after)
        val mappedArrow = tx.mapOverlay(overlay).primitives.single() as OverlayPrimitive.Arrow

        // Arrow endpoints stay inside mapped before/after centers
        assertTrue(mappedArrow.startX in mappedBefore.left..mappedBefore.right)
        assertTrue(mappedArrow.startY in mappedBefore.top..mappedBefore.bottom)
        assertTrue(mappedArrow.endX in mappedAfter.left..mappedAfter.right)
        assertTrue(mappedArrow.endY in mappedAfter.top..mappedAfter.bottom)
    }

    @Test
    fun edgeNodesClampStrictlyInsideSourceBounds() {
        val topLeftNode = NodeBounds(left = 0, top = 0, right = 80, bottom = 60)
        val res1 = CropTransformEngine.computeTransform(
            screenGeometry = screen,
            beforeBounds = topLeftNode,
            afterBounds = null,
            overlayGeometry = OverlayGeometry(),
            targetMaxWidth = 300,
            targetMaxHeight = 300
        )
        assertTrue(res1 is AppResult.Success)
        val tx1 = (res1 as AppResult.Success).value
        assertEquals(0, tx1.cropRegion.left)
        assertEquals(0, tx1.cropRegion.top)
        assertTrue(tx1.cropRegion.right <= screen.widthPx)
        assertTrue(tx1.cropRegion.bottom <= screen.heightPx)

        val bottomRightNode = NodeBounds(left = 1020, top = 2340, right = 1080, bottom = 2400)
        val res2 = CropTransformEngine.computeTransform(
            screenGeometry = screen,
            beforeBounds = bottomRightNode,
            afterBounds = null,
            overlayGeometry = OverlayGeometry(),
            targetMaxWidth = 300,
            targetMaxHeight = 300
        )
        assertTrue(res2 is AppResult.Success)
        val tx2 = (res2 as AppResult.Success).value
        assertEquals(screen.widthPx, tx2.cropRegion.right)
        assertEquals(screen.heightPx, tx2.cropRegion.bottom)
        assertTrue(tx2.cropRegion.left >= 0)
        assertTrue(tx2.cropRegion.top >= 0)
    }

    @Test
    fun overlayJsonParserHandlesMultiplePrimitivesAndMissingGeometryFailsCrop() {
        val json = """
            {
              "primitives": [
                {"type": "NODE_HIGHLIGHT", "left": 10, "top": 20, "right": 110, "bottom": 80, "label": "OK"},
                {"type": "GESTURE_PATH", "points": [{"x": 20, "y": 40}, {"x": 80, "y": 40}, {"x": 95, "y": 60}]}
              ]
            }
        """.trimIndent()
        val parsed = OverlayGeometryJsonParser.parse(json)
        assertTrue("Expected parse Success, got $parsed", parsed is AppResult.Success)
        val geom = (parsed as AppResult.Success).value
        assertEquals(2, geom.primitives.size)

        val missingCrop = CropTransformEngine.computeTransform(
            screenGeometry = screen,
            beforeBounds = null,
            afterBounds = null,
            overlayGeometry = OverlayGeometry(),
            targetMaxWidth = 300,
            targetMaxHeight = 300
        )
        assertTrue(missingCrop is AppResult.Failure && missingCrop.error is AppError.Validation)
    }
}
