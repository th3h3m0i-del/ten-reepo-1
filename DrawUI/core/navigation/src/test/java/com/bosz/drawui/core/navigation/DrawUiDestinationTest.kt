package com.bosz.drawui.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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

    @Test
    fun buildEditorDestinationRoundTripsAndDistinguishesIds() {
        val first = DrawUiDestination.BuildEditor("build_alpha_1")
        val second = DrawUiDestination.BuildEditor("build_beta_2")

        assertEquals("build-editor:build_alpha_1", first.storageKey)
        assertNotEquals(first.storageKey, second.storageKey)
        assertEquals(first, DrawUiDestination.fromStorageKey(first.storageKey))
        assertEquals(second, DrawUiDestination.fromStorageKey(second.storageKey))
    }

    @Test
    fun buildEditorWithBlankIdFallsBackToHome() {
        assertSame(DrawUiDestination.Home, DrawUiDestination.fromStorageKey("build-editor:"))
        assertSame(DrawUiDestination.Home, DrawUiDestination.fromStorageKey("build-editor:   "))
    }
}
