package com.bosz.drawui.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildGeometryUtilsTest {

    private val portrait = ScreenGeometry(
        widthPx = 1000,
        heightPx = 2000,
        densityDpi = 440,
        orientation = "PORTRAIT"
    )

    @Test
    fun computeFitViewportCentersLetterboxedSnapshotAndRoundTripsCoords() {
        val viewport = BuildGeometryUtils.computeFitViewport(
            geometry = portrait,
            containerWidthPx = 800f,
            containerHeightPx = 1000f
        )
        assertTrue(viewport.isValid)
        assertEquals(0.5f, viewport.scale, 0.0001f)
        assertEquals(500f, viewport.width, 0.0001f)
        assertEquals(1000f, viewport.height, 0.0001f)
        assertEquals(150f, viewport.offsetX, 0.0001f)
        assertEquals(0f, viewport.offsetY, 0.0001f)

        val vx = BuildGeometryUtils.screenToViewportX(400, viewport)
        val vy = BuildGeometryUtils.screenToViewportY(1200, viewport)
        assertEquals(350f, vx, 0.001f)
        assertEquals(600f, vy, 0.001f)

        assertEquals(400, BuildGeometryUtils.viewportToScreenX(vx, portrait, viewport))
        assertEquals(1200, BuildGeometryUtils.viewportToScreenY(vy, portrait, viewport))
    }

    @Test
    fun clampBoundsNormalizesReversedAndOutOfRangeCoordinates() {
        val clamped = BuildGeometryUtils.clampBoundsToGeometry(
            left = 1200,
            top = -50,
            right = 900,
            bottom = 4,
            geometry = portrait
        )
        assertEquals(900, clamped.left)
        assertEquals(1000, clamped.right)
        assertEquals(0, clamped.top)
        assertEquals(BuildGeometryUtils.MIN_NODE_SIZE_PX, clamped.bottom)
        assertTrue(BuildGeometryUtils.isBoundsInsideGeometry(clamped, portrait))

        assertFalse(BuildGeometryUtils.isBoundsInsideGeometry(NodeBounds(-1, 0, 100, 100), portrait))
        assertFalse(BuildGeometryUtils.isBoundsInsideGeometry(NodeBounds(0, 0, 1001, 100), portrait))
        assertFalse(BuildGeometryUtils.isBoundsInsideGeometry(NodeBounds(50, 50, 50, 100), portrait))
    }

    @Test
    fun hitTestPrefersSmallestContainingNodeForNestedLayouts() {
        val container = UiNode(
            nodeId = "n_container",
            screenRevisionId = "rev_1",
            bounds = NodeBounds(0, 0, 1000, 1000),
            label = "Card",
            role = NodeRole.CONTAINER,
            source = NodeSource.MANUAL
        )
        val button = UiNode(
            nodeId = "n_btn",
            screenRevisionId = "rev_1",
            bounds = NodeBounds(200, 300, 500, 420),
            label = "Submit",
            role = NodeRole.BUTTON,
            source = NodeSource.MANUAL
        )

        val hitInner = BuildGeometryUtils.hitTestUiNode(listOf(container, button), 320, 350)
        assertEquals("n_btn", hitInner?.nodeId)

        val hitOuter = BuildGeometryUtils.hitTestUiNode(listOf(container, button), 50, 50)
        assertEquals("n_container", hitOuter?.nodeId)

        val miss = BuildGeometryUtils.hitTestUiNode(listOf(container, button), 500, 1500)
        assertNull(miss)
    }
}
