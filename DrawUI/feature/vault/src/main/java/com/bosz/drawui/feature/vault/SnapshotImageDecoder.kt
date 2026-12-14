package com.bosz.drawui.feature.vault

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.model.ScreenGeometry
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_IMPORT_BYTES: Int = 25 * 1024 * 1024

data class DecodedSnapshotImport(
    val suggestedBuildName: String,
    val sanitizedFileName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val geometry: ScreenGeometry
)

suspend fun decodeSnapshotFromUri(
    context: Context,
    uri: Uri
): AppResult<DecodedSnapshotImport> =
    withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.trim().takeUnless { it.isNullOrEmpty() } ?: "image/png"
            val rawDisplayName = queryDisplayName(context, uri)
            val bytes = readBoundedBytes(context, uri)
                ?: return@withContext AppResult.Failure(
                    AppError.Validation("Selected image is empty or exceeds 25 MB limit")
                )

            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)
            val widthPx = boundsOptions.outWidth
            val heightPx = boundsOptions.outHeight
            if (widthPx <= 0 || heightPx <= 0) {
                return@withContext AppResult.Failure(
                    AppError.Validation("Selected file is not a valid decodable image")
                )
            }

            val densityDpi = context.resources.displayMetrics.densityDpi.coerceAtLeast(160)
            val orientation = if (widthPx > heightPx) "LANDSCAPE" else "PORTRAIT"
            val ext = extensionForMime(mimeType)
            val baseName = sanitizeBaseName(rawDisplayName)
            val buildName = baseName.replace('_', ' ').trim().ifBlank { "Imported Screen" }
            val fileName = "${baseName.take(40)}.$ext"

            AppResult.Success(
                DecodedSnapshotImport(
                    suggestedBuildName = buildName,
                    sanitizedFileName = fileName,
                    mimeType = mimeType,
                    bytes = bytes,
                    geometry = ScreenGeometry(
                        widthPx = widthPx,
                        heightPx = heightPx,
                        densityDpi = densityDpi,
                        orientation = orientation
                    )
                )
            )
        } catch (t: Throwable) {
            AppResult.Failure(
                AppError.StorageIo("Failed to read selected image: ${t.message ?: "unknown error"}", cause = t)
            )
        }
    }

private fun queryDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) {
                val value = cursor.getString(idx)
                if (!value.isNullOrBlank()) return value
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "screenshot" } ?: "screenshot"
}

private fun readBoundedBytes(context: Context, uri: Uri): ByteArray? {
    val input = context.contentResolver.openInputStream(uri) ?: return null
    input.use { stream ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read <= 0) break
            total += read
            if (total > MAX_IMPORT_BYTES) return null
            out.write(buf, 0, read)
        }
        val data = out.toByteArray()
        return if (data.isEmpty()) null else data
    }
}

private fun sanitizeBaseName(rawName: String): String {
    val withoutExt = rawName.substringBeforeLast('.', rawName)
    val cleaned = withoutExt.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_')
    return cleaned.ifBlank { "snapshot" }
}

private fun extensionForMime(mimeType: String): String =
    when (mimeType.lowercase()) {
        "image/jpeg", "image/jpg" -> "jpg"
        "image/webp" -> "webp"
        else -> "png"
    }
