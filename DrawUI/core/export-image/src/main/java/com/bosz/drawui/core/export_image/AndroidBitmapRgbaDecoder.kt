package com.bosz.drawui.core.export_image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult

/**
 * Decodes snapshot image bytes into a 1:1 platform-independent ARGB8888 [RgbaImage]
 * on Android without downsampling so NodeBounds and OverlayGeometry coordinates stay exact (D-19).
 */
object AndroidBitmapRgbaDecoder {
    fun decode(bytes: ByteArray): AppResult<RgbaImage> {
        if (bytes.isEmpty()) {
            return AppResult.Failure(AppError.Validation("Snapshot image bytes are empty"))
        }
        var decoded: Bitmap? = null
        var argbBitmap: Bitmap? = null
        return try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inScaled = false
                inSampleSize = 1
            }
            decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                ?: return AppResult.Failure(AppError.Validation("BitmapFactory failed to decode snapshot bytes"))

            argbBitmap = if (decoded.config == Bitmap.Config.ARGB_8888) {
                decoded
            } else {
                decoded.copy(Bitmap.Config.ARGB_8888, false)
                    ?: return AppResult.Failure(AppError.StorageIo("Failed to convert snapshot bitmap to ARGB_8888"))
            }

            val width = argbBitmap.width
            val height = argbBitmap.height
            if (width <= 0 || height <= 0) {
                return AppResult.Failure(
                    AppError.Validation("Decoded bitmap has invalid dimensions: ${width}x${height}")
                )
            }

            val pixels = IntArray(width * height)
            argbBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            AppResult.Success(RgbaImage(width = width, height = height, pixels = pixels))
        } catch (oom: OutOfMemoryError) {
            AppResult.Failure(AppError.StorageIo("Out of memory decoding snapshot for PNG export", cause = oom))
        } catch (t: Throwable) {
            AppResult.Failure(AppError.StorageIo("Failed to decode snapshot bitmap: ${t.message}", cause = t))
        } finally {
            if (argbBitmap != null && argbBitmap !== decoded && !argbBitmap.isRecycled) {
                argbBitmap.recycle()
            }
            if (decoded != null && !decoded.isRecycled) {
                decoded.recycle()
            }
        }
    }
}
