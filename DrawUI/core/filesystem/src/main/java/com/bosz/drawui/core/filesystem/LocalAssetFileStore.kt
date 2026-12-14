package com.bosz.drawui.core.filesystem

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.common.DefaultDispatcherProvider
import com.bosz.drawui.core.common.DispatcherProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.withContext

data class StoredFileReceipt(
    val relativePath: String,
    val sizeBytes: Long,
    val sha256: String
)

enum class IntegrityStatus {
    OK,
    MISSING,
    CHECKSUM_MISMATCH
}

class LocalAssetFileStore(
    private val rootFilesDir: File,
    private val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
) {
    private val canonicalRoot: File by lazy {
        rootFilesDir.mkdirs()
        rootFilesDir.canonicalFile
    }

    suspend fun ensureWorkspaceLayout(workspaceId: String): AppResult<File> =
        withContext(dispatchers.io) {
            val safeWorkspaceId = validateSegment(workspaceId, "workspaceId")
                ?: return@withContext AppResult.Failure(
                    AppError.Validation("Invalid workspaceId segment: $workspaceId")
                )
            try {
                val wsDir = resolveInsideRoot("workspaces/$safeWorkspaceId")
                WORKSPACE_SUBDIRS.forEach { sub ->
                    val dir = File(wsDir, sub)
                    if (!dir.exists() && !dir.mkdirs()) {
                        return@withContext AppResult.Failure(
                            AppError.StorageIo("Failed to create directory: ${dir.path}")
                        )
                    }
                }
                val cacheDir = resolveInsideRoot("cache")
                if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                    return@withContext AppResult.Failure(
                        AppError.StorageIo("Failed to create cache directory: ${cacheDir.path}")
                    )
                }
                AppResult.Success(wsDir)
            } catch (t: Throwable) {
                AppResult.Failure(AppError.StorageIo("Workspace layout setup failed: ${t.message}", cause = t))
            }
        }

    suspend fun writeAtomic(
        workspaceId: String,
        categoryDir: String,
        fileName: String,
        bytes: ByteArray,
        immutable: Boolean = true
    ): AppResult<StoredFileReceipt> =
        withContext(dispatchers.io) {
            val safeWs = validateSegment(workspaceId, "workspaceId")
                ?: return@withContext AppResult.Failure(AppError.Validation("Invalid workspaceId"))
            val safeCategory = validateSegment(categoryDir, "categoryDir")
                ?: return@withContext AppResult.Failure(AppError.Validation("Invalid categoryDir"))
            val safeFile = validateSegment(fileName, "fileName")
                ?: return@withContext AppResult.Failure(AppError.Validation("Invalid fileName"))
            if (safeCategory !in WORKSPACE_SUBDIRS) {
                return@withContext AppResult.Failure(
                    AppError.Validation("Unsupported workspace category directory: $safeCategory")
                )
            }

            val relativePath = "workspaces/$safeWs/$safeCategory/$safeFile"
            val stagingDir = resolveInsideRoot("cache/staging")
            val tempFile = File(stagingDir, "${UUID.randomUUID()}.tmp")

            try {
                val targetFile = resolveInsideRoot(relativePath)
                targetFile.parentFile?.mkdirs()
                stagingDir.mkdirs()

                val expectedSha = sha256Hex(bytes)

                if (immutable && targetFile.exists()) {
                    val existingSha = sha256File(targetFile)
                    if (existingSha == expectedSha && targetFile.length() == bytes.size.toLong()) {
                        return@withContext AppResult.Success(
                            StoredFileReceipt(
                                relativePath = relativePath,
                                sizeBytes = targetFile.length(),
                                sha256 = existingSha
                            )
                        )
                    }
                    return@withContext AppResult.Failure(
                        AppError.Conflict("Immutable asset already exists with different content: $relativePath")
                    )
                }

                // Phase 1: write to staging + fsync
                FileOutputStream(tempFile).use { fos ->
                    fos.write(bytes)
                    fos.flush()
                    fos.fd.sync()
                }

                // Phase 2: verify size & checksum on staged file
                val stagedLength = tempFile.length()
                if (stagedLength != bytes.size.toLong()) {
                    return@withContext AppResult.Failure(
                        AppError.StorageIo("Staged byte count mismatch: expected=${bytes.size}, actual=$stagedLength")
                    )
                }
                val stagedSha = sha256File(tempFile)
                if (stagedSha != expectedSha) {
                    return@withContext AppResult.Failure(
                        AppError.ChecksumMismatch(
                            message = "Staged file checksum mismatch",
                            expectedSha256 = expectedSha,
                            actualSha256 = stagedSha
                        )
                    )
                }

                // Phase 3: atomic move to final destination
                try {
                    Files.move(
                        tempFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(
                        tempFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    )
                }

                val finalSha = sha256File(targetFile)
                if (finalSha != expectedSha) {
                    return@withContext AppResult.Failure(
                        AppError.ChecksumMismatch(
                            message = "Post-move checksum mismatch for $relativePath",
                            expectedSha256 = expectedSha,
                            actualSha256 = finalSha
                        )
                    )
                }

                AppResult.Success(
                    StoredFileReceipt(
                        relativePath = relativePath,
                        sizeBytes = targetFile.length(),
                        sha256 = finalSha
                    )
                )
            } catch (t: Throwable) {
                AppResult.Failure(AppError.StorageIo("Atomic write failed for $relativePath: ${t.message}", cause = t))
            } finally {
                if (tempFile.exists()) {
                    tempFile.delete()
                }
            }
        }

    suspend fun readVerified(
        relativePath: String,
        expectedSha256: String
    ): AppResult<ByteArray> =
        withContext(dispatchers.io) {
            try {
                val file = resolveInsideRoot(relativePath)
                if (!file.exists() || !file.isFile) {
                    return@withContext AppResult.Failure(AppError.NotFound("Asset file missing: $relativePath"))
                }
                val bytes = file.readBytes()
                val actualSha = sha256Hex(bytes)
                if (!actualSha.equals(expectedSha256, ignoreCase = true)) {
                    return@withContext AppResult.Failure(
                        AppError.ChecksumMismatch(
                            message = "Checksum mismatch while reading $relativePath",
                            expectedSha256 = expectedSha256,
                            actualSha256 = actualSha
                        )
                    )
                }
                AppResult.Success(bytes)
            } catch (t: Throwable) {
                AppResult.Failure(AppError.StorageIo("Failed to read $relativePath: ${t.message}", cause = t))
            }
        }

    suspend fun verifyIntegrity(
        relativePath: String,
        expectedSha256: String
    ): IntegrityStatus =
        withContext(dispatchers.io) {
            try {
                val file = resolveInsideRoot(relativePath)
                if (!file.exists() || !file.isFile) {
                    IntegrityStatus.MISSING
                } else {
                    val actual = sha256File(file)
                    if (actual.equals(expectedSha256, ignoreCase = true)) {
                        IntegrityStatus.OK
                    } else {
                        IntegrityStatus.CHECKSUM_MISMATCH
                    }
                }
            } catch (_: Throwable) {
                IntegrityStatus.MISSING
            }
        }

    suspend fun listRelativeFilesInWorkspace(workspaceId: String): AppResult<List<String>> =
        withContext(dispatchers.io) {
            val safeWs = validateSegment(workspaceId, "workspaceId")
                ?: return@withContext AppResult.Failure(AppError.Validation("Invalid workspaceId"))
            try {
                val wsDir = resolveInsideRoot("workspaces/$safeWs")
                if (!wsDir.exists()) {
                    return@withContext AppResult.Success(emptyList())
                }
                val rootPath = canonicalRoot.toPath()
                val files = wsDir.walkTopDown()
                    .filter { it.isFile }
                    .map { rootPath.relativize(it.canonicalFile.toPath()).toString().replace(File.separatorChar, '/') }
                    .sorted()
                    .toList()
                AppResult.Success(files)
            } catch (t: Throwable) {
                AppResult.Failure(AppError.StorageIo("Failed to list workspace files: ${t.message}", cause = t))
            }
        }

    private fun resolveInsideRoot(relativePath: String): File {
        val candidate = File(canonicalRoot, relativePath).canonicalFile
        val rootPrefix = canonicalRoot.path.trimEnd(File.separatorChar) + File.separatorChar
        require(candidate.path == canonicalRoot.path || candidate.path.startsWith(rootPrefix)) {
            "Path escapes storage root: $relativePath"
        }
        return candidate
    }

    private fun validateSegment(value: String, fieldName: String): String? {
        val trimmed = value.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") return null
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains('\u0000')) return null
        if (trimmed.contains("..")) return null
        return if (fieldName.isNotEmpty()) trimmed else null
    }

    companion object {
        val WORKSPACE_SUBDIRS: Set<String> = setOf(
            "builds",
            "flows",
            "templates",
            "snapshots",
            "overlays",
            "exports",
            "manifests"
        )

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString(separator = "") { b -> "%02x".format(b) }
        }

        fun sha256File(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            FileInputStream(file).use { fis ->
                while (true) {
                    val read = fis.read(buffer)
                    if (read <= 0) break
                    md.update(buffer, 0, read)
                }
            }
            return md.digest().joinToString(separator = "") { b -> "%02x".format(b) }
        }
    }
}
