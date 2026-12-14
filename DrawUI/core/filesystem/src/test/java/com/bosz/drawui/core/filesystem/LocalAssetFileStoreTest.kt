package com.bosz.drawui.core.filesystem

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.common.DispatcherProvider
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalAssetFileStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatchers = object : DispatcherProvider {
        override val io: CoroutineDispatcher = Dispatchers.IO
        override val default: CoroutineDispatcher = Dispatchers.Default
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private fun newStore(): LocalAssetFileStore =
        LocalAssetFileStore(tempFolder.root, testDispatchers)

    @Test
    fun ensureWorkspaceLayoutCreatesAllSevenAnchorSubdirsAndCache() = runBlocking {
        val store = newStore()
        val result = store.ensureWorkspaceLayout("ws_alpha")
        assertTrue(result is AppResult.Success)

        val wsDir = File(tempFolder.root, "workspaces/ws_alpha")
        assertTrue(wsDir.isDirectory)
        for (sub in LocalAssetFileStore.WORKSPACE_SUBDIRS) {
            assertTrue("Missing subdir: $sub", File(wsDir, sub).isDirectory)
        }
        assertTrue(File(tempFolder.root, "cache").isDirectory)
    }

    @Test
    fun writeAtomicAndReadVerifiedRoundTripWithSha256() = runBlocking {
        val store = newStore()
        val payload = "drawui-snapshot-payload-v1".toByteArray(Charsets.UTF_8)

        val writeRes = store.writeAtomic(
            workspaceId = "ws_1",
            categoryDir = "snapshots",
            fileName = "screen_01.png",
            bytes = payload,
            immutable = true
        )
        assertTrue(writeRes is AppResult.Success)
        val receipt = (writeRes as AppResult.Success).value
        assertEquals("workspaces/ws_1/snapshots/screen_01.png", receipt.relativePath)
        assertEquals(payload.size.toLong(), receipt.sizeBytes)
        assertEquals(LocalAssetFileStore.sha256Hex(payload), receipt.sha256)

        val readRes = store.readVerified(receipt.relativePath, receipt.sha256)
        assertTrue(readRes is AppResult.Success)
        assertArrayEquals(payload, (readRes as AppResult.Success).value)
        assertEquals(IntegrityStatus.OK, store.verifyIntegrity(receipt.relativePath, receipt.sha256))
    }

    @Test
    fun writeAtomicImmutableAllowsIdempotentRewriteAndRejectsDifferentContent() = runBlocking {
        val store = newStore()
        val original = byteArrayOf(1, 2, 3, 4, 5)
        val modified = byteArrayOf(1, 2, 3, 4, 9)

        val first = store.writeAtomic("ws_1", "snapshots", "orig.png", original, immutable = true)
        assertTrue(first is AppResult.Success)

        val sameAgain = store.writeAtomic("ws_1", "snapshots", "orig.png", original, immutable = true)
        assertTrue(sameAgain is AppResult.Success)

        val conflict = store.writeAtomic("ws_1", "snapshots", "orig.png", modified, immutable = true)
        assertTrue(conflict is AppResult.Failure)
        assertTrue((conflict as AppResult.Failure).error is AppError.Conflict)

        val readBack = store.readVerified(
            "workspaces/ws_1/snapshots/orig.png",
            LocalAssetFileStore.sha256Hex(original)
        )
        assertTrue(readBack is AppResult.Success)
        assertArrayEquals(original, (readBack as AppResult.Success).value)
    }

    @Test
    fun readVerifiedAndVerifyIntegrityDetectTamperedOrMissingFile() = runBlocking {
        val store = newStore()
        val original = "clean-bytes".toByteArray(Charsets.UTF_8)
        val receipt = (store.writeAtomic("ws_1", "exports", "out.png", original, immutable = false) as AppResult.Success).value

        val target = File(tempFolder.root, receipt.relativePath)
        target.writeBytes("tampered-bytes".toByteArray(Charsets.UTF_8))

        assertEquals(IntegrityStatus.CHECKSUM_MISMATCH, store.verifyIntegrity(receipt.relativePath, receipt.sha256))
        val readTampered = store.readVerified(receipt.relativePath, receipt.sha256)
        assertTrue(readTampered is AppResult.Failure)
        assertTrue((readTampered as AppResult.Failure).error is AppError.ChecksumMismatch)

        assertTrue(target.delete())
        assertEquals(IntegrityStatus.MISSING, store.verifyIntegrity(receipt.relativePath, receipt.sha256))
        val readMissing = store.readVerified(receipt.relativePath, receipt.sha256)
        assertTrue(readMissing is AppResult.Failure)
        assertTrue((readMissing as AppResult.Failure).error is AppError.NotFound)
    }

    @Test
    fun writeAtomicRejectsPathTraversalAndUnsupportedCategory() = runBlocking {
        val store = newStore()
        val bytes = byteArrayOf(42)

        val badWs = store.writeAtomic("../escape", "snapshots", "a.png", bytes)
        assertTrue(badWs is AppResult.Failure && badWs.error is AppError.Validation)

        val badFile = store.writeAtomic("ws_1", "snapshots", "../../evil.png", bytes)
        assertTrue(badFile is AppResult.Failure && badFile.error is AppError.Validation)

        val badCat = store.writeAtomic("ws_1", "unknown_dir", "a.png", bytes)
        assertTrue(badCat is AppResult.Failure && badCat.error is AppError.Validation)
    }

    @Test
    fun listRelativeFilesReportsWorkspaceFilesWithoutDeletingOrphans() = runBlocking {
        val store = newStore()
        store.ensureWorkspaceLayout("ws_audit")
        val orphan = File(tempFolder.root, "workspaces/ws_audit/snapshots/orphan.png")
        orphan.writeBytes(byteArrayOf(7, 8, 9))

        val listed = store.listRelativeFilesInWorkspace("ws_audit")
        assertTrue(listed is AppResult.Success)
        assertEquals(listOf("workspaces/ws_audit/snapshots/orphan.png"), (listed as AppResult.Success).value)
        assertTrue("Orphan file must NOT be auto-deleted", orphan.exists())
    }
}
