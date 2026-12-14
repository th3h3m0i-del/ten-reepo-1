package com.bosz.drawui.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawUiDestinationTest {

    private val allDestinations: List<DrawUiDestination> = listOf(
        DrawUiDestination.Home,
        DrawUiDestination.TargetAppPicker,
        DrawUiDestination.BuildVault,
        DrawUiDestination.Flow,
        DrawUiDestination.Template,
        DrawUiDestination.AndroidPermissions
    )

    @Test
    fun allDestinationsHaveUniqueNonBlankStorageKeys() {
        val keys = allDestinations.map { it.storageKey }
        assertTrue(keys.all { it.isNotBlank() })
        assertEquals(allDestinations.size, keys.toSet().size)
    }

    @Test
    fun fromStorageKeyRoundTripsAllDestinations() {
        for (dest in allDestinations) {
            assertSame(dest, DrawUiDestination.fromStorageKey(dest.storageKey))
        }
    }

    @Test
    fun fromStorageKeyFallsBackToHomeForUnknownOrBlankKeys() {
        assertSame(DrawUiDestination.Home, DrawUiDestination.fromStorageKey(""))
        assertSame(DrawUiDestination.Home, DrawUiDestination.fromStorageKey("   "))
        assertSame(DrawUiDestination.Home, DrawUiDestination.fromStorageKey("unknown-route"))
        assertSame(DrawUiDestination.Home, DrawUiDestination.fromStorageKey("HOME"))
    }
}
