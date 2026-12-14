package com.bosz.drawui.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageModelsTest {

    @Test
    fun screenGeometryValidatesPositiveDimensionsAndOrientation() {
        val valid = ScreenGeometry(
            widthPx = 1280,
            heightPx = 2772,
            densityDpi = 520,
            orientation = "PORTRAIT"
        )
        assertTrue(valid.isValid)
        assertFalse(valid.copy(widthPx = 0).isValid)
        assertFalse(valid.copy(heightPx = -1).isValid)
        assertFalse(valid.copy(densityDpi = 0).isValid)
        assertFalse(valid.copy(orientation = "   ").isValid)
    }

    @Test
    fun nodeBoundsComputesDimensionsAndValidity() {
        val valid = NodeBounds(left = 10, top = 20, right = 110, bottom = 70)
        assertTrue(valid.isValid)
        assertEquals(100, valid.width)
        assertEquals(50, valid.height)

        val zeroPoint = NodeBounds(left = 50, top = 50, right = 50, bottom = 50)
        assertTrue(zeroPoint.isValid)
        assertEquals(0, zeroPoint.width)
        assertEquals(0, zeroPoint.height)

        val inverted = NodeBounds(left = 200, top = 10, right = 100, bottom = 5)
        assertFalse(inverted.isValid)
        assertEquals(0, inverted.width)
        assertEquals(0, inverted.height)
    }

    @Test
    fun storageIntegrityReportHealthyOnlyWhenAllIssueListsEmpty() {
        val healthy = StorageIntegrityReport(
            workspaceId = "ws_1",
            checkedAssets = 3,
            missingAssetIds = emptyList(),
            checksumMismatchAssetIds = emptyList(),
            orphanRelativePaths = emptyList()
        )
        assertTrue(healthy.isHealthy)
        assertFalse(healthy.copy(missingAssetIds = listOf("asset_1")).isHealthy)
        assertFalse(healthy.copy(checksumMismatchAssetIds = listOf("asset_2")).isHealthy)
        assertFalse(healthy.copy(orphanRelativePaths = listOf("workspaces/ws_1/snapshots/x.png")).isHealthy)
    }

    @Test
    fun assetCategoriesMatchAnchorSubdirectoriesAndSchemaVersion() {
        val dirs = AssetCategory.values().map { it.dirName }.toSet()
        assertEquals(
            setOf("builds", "flows", "templates", "snapshots", "overlays", "exports", "manifests"),
            dirs
        )
        assertEquals(1, DRAWUI_ACTION_SCHEMA_VERSION)
    }
}
