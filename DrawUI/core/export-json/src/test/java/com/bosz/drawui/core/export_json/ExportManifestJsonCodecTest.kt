package com.bosz.drawui.core.export_json

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.filesystem.LocalAssetFileStore
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportManifestJsonCodecTest {

    @Test
    fun roundTripManifestPreservesAllFieldsAndEscaping() {
        val original = ExportManifest(
            exportJobId = "job_20261215_01",
            createdAtEpochMillis = 1797300000123L,
            overallStatus = ExportPartStatus.PARTIAL,
            source = ExportSourceReference(
                kind = ExportSourceKind.BUILD,
                workspaceId = "ws_default",
                documentId = "build_001",
                revisionId = "rev_003",
                revisionNumber = 3,
                sessionId = null
            ),
            actionIds = listOf("act_1", "act_2", "act_3", "act_4"),
            fullImages = listOf(
                ExportArtifactFileEntry(
                    variant = ExportVariantKind.FULL,
                    batchIndex = 1,
                    fileName = "build_001_job1_FULL_001.png",
                    relativePath = "workspaces/ws_default/exports/build_001_job1_FULL_001.png",
                    widthPx = 1600,
                    heightPx = 1200,
                    sizeBytes = 123456L,
                    sha256 = "a".repeat(64),
                    actionIds = listOf("act_1", "act_2", "act_3"),
                    status = ExportPartStatus.SUCCEEDED
                ),
                ExportArtifactFileEntry(
                    variant = ExportVariantKind.FULL,
                    batchIndex = 2,
                    fileName = "build_001_job1_FULL_002.png",
                    relativePath = "workspaces/ws_default/exports/build_001_job1_FULL_002.png",
                    widthPx = 1600,
                    heightPx = 420,
                    sizeBytes = 54321L,
                    sha256 = "b".repeat(64),
                    actionIds = listOf("act_4"),
                    status = ExportPartStatus.SUCCEEDED
                )
            ),
            cropImages = listOf(
                ExportArtifactFileEntry(
                    variant = ExportVariantKind.CROP,
                    batchIndex = 1,
                    fileName = "build_001_job1_CROP_001.png",
                    relativePath = "workspaces/ws_default/exports/build_001_job1_CROP_001.png",
                    widthPx = 1400,
                    heightPx = 1600,
                    sizeBytes = 99887L,
                    sha256 = "c".repeat(64),
                    actionIds = listOf("act_1", "act_2", "act_3", "act_4"),
                    status = ExportPartStatus.SUCCEEDED
                )
            ),
            rejectedActions = listOf(
                ExportRejectedActionEntry(
                    actionId = "act_bad_5",
                    sequence = 5,
                    reasonCode = "MISSING_AFTER_SNAPSHOT",
                    message = "Thiếu ảnh \"After\"\\nkhông được thay bằng ảnh khác"
                )
            )
        )

        val json = ExportManifestJsonCodec.encode(original)
        val decoded = ExportManifestJsonCodec.decode(json)

        assertTrue("Expected decode Success, got $decoded", decoded is AppResult.Success)
        assertEquals(original, (decoded as AppResult.Success).value)
    }

    @Test
    fun fileNamingFollowsAnchorConventionAndSanitizesTraversal() {
        assertEquals(
            "build_01_FULL_001.png",
            ExportFileNaming.imageFileName("build_01", ExportVariantKind.FULL, 1)
        )
        assertEquals(
            "build_01_job42_CROP_002.png",
            ExportFileNaming.imageFileName("build_01", ExportVariantKind.CROP, 2, uniquenessTag = "job42")
        )
        assertEquals(
            "doc_safe_ts99_manifest.json",
            ExportFileNaming.manifestFileName("../doc/safe", uniquenessTag = "ts99")
        )
    }

    @Test
    fun manifestWriterPersistsAtomicallyAndDetectsTampering() = runBlocking {
        val tempRoot = Files.createTempDirectory("drawui_manifest_test_").toFile()
        try {
            val store = LocalAssetFileStore(tempRoot)
            val writer = ExportManifestWriter(store)
            val manifest = ExportManifest(
                exportJobId = "job_atomic_1",
                createdAtEpochMillis = 1797300001000L,
                overallStatus = ExportPartStatus.SUCCEEDED,
                source = ExportSourceReference(
                    kind = ExportSourceKind.BUILD,
                    workspaceId = "ws_test",
                    documentId = "build_alpha",
                    revisionId = "rev_2",
                    revisionNumber = 2
                ),
                actionIds = listOf("a1"),
                fullImages = emptyList(),
                cropImages = emptyList()
            )
            val name = ExportFileNaming.manifestFileName("build_alpha", uniquenessTag = "job_atomic_1")
            val writeRes = writer.writeManifest(manifest, name, immutable = true)
            assertTrue("Expected write Success, got $writeRes", writeRes is AppResult.Success)
            val receipt = (writeRes as AppResult.Success).value
            assertEquals("workspaces/ws_test/manifests/$name", receipt.relativePath)

            val readBack = writer.readVerifiedManifest(receipt.relativePath, receipt.sha256)
            assertTrue("Expected readVerified Success", readBack is AppResult.Success)
            assertEquals(manifest, (readBack as AppResult.Success).value)

            // Tampering detection
            val fileOnDisk = File(tempRoot, receipt.relativePath)
            fileOnDisk.appendText("\n")
            val tampered = writer.readVerifiedManifest(receipt.relativePath, receipt.sha256)
            assertTrue("Expected ChecksumMismatch", tampered is AppResult.Failure && tampered.error is AppError.ChecksumMismatch)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun decodeRejectsMalformedJson() {
        val res = ExportManifestJsonCodec.decode("{not-valid-json")
        assertTrue(res is AppResult.Failure && res.error is AppError.Validation)
    }
}
