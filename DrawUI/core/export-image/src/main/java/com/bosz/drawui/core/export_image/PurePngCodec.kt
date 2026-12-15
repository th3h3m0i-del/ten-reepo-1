package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.abs

/**
 * Pure Kotlin/JVM PNG encoder and decoder (8-bit RGB/RGBA, non-interlaced, full CRC32 verification
 * and all 5 PNG scanline unfilters). Runs identically in Termux JVM tests and Android 17 runtime.
 */
object PurePngCodec {
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    fun encode(image: RgbaImage, compressionLevel: Int = Deflater.BEST_SPEED): ByteArray {
        val w = image.width
        val h = image.height
        val rowStride = 1 + w * 4
        val raw = ByteArray(rowStride * h)

        for (y in 0 until h) {
            val dstRow = y * rowStride
            raw[dstRow] = 0 // Filter type 0: None
            val srcRow = y * w
            var outIdx = dstRow + 1
            for (x in 0 until w) {
                val px = image.pixels[srcRow + x]
                raw[outIdx++] = ((px ushr 16) and 0xFF).toByte() // R
                raw[outIdx++] = ((px ushr 8) and 0xFF).toByte()  // G
                raw[outIdx++] = (px and 0xFF).toByte()           // B
                raw[outIdx++] = ((px ushr 24) and 0xFF).toByte() // A
            }
        }

        val compressed = deflate(raw, compressionLevel)
        val out = ByteArrayOutputStream(64 + compressed.size)
        out.write(PNG_SIGNATURE)

        val ihdr = ByteArray(13)
        writeIntBE(ihdr, 0, w)
        writeIntBE(ihdr, 4, h)
        ihdr[8] = 8  // bit depth
        ihdr[9] = 6  // color type: RGBA
        ihdr[10] = 0 // compression method
        ihdr[11] = 0 // filter method
        ihdr[12] = 0 // interlace method: none
        writeChunk(out, "IHDR", ihdr)
        writeChunk(out, "IDAT", compressed)
        writeChunk(out, "IEND", ByteArray(0))

        return out.toByteArray()
    }

    fun decode(bytes: ByteArray): AppResult<RgbaImage> {
        if (bytes.size < 33) {
            return AppResult.Failure(AppError.Validation("PNG data too short: ${bytes.size} bytes"))
        }
        for (i in PNG_SIGNATURE.indices) {
            if (bytes[i] != PNG_SIGNATURE[i]) {
                return AppResult.Failure(AppError.Validation("Invalid PNG signature"))
            }
        }

        var pos = 8
        var width = 0
        var height = 0
        var bitDepth = 0
        var colorType = -1
        var interlace = 0
        var seenIhdr = false
        var seenIend = false
        val idatStream = ByteArrayOutputStream()

        while (pos + 12 <= bytes.size) {
            val length = readIntBE(bytes, pos)
            if (length < 0 || pos + 12L + length.toLong() > bytes.size.toLong()) {
                return AppResult.Failure(AppError.Validation("Corrupt PNG chunk length at offset $pos"))
            }
            val typeStart = pos + 4
            val dataStart = pos + 8
            val crcStart = dataStart + length

            val expectedCrc = readIntBE(bytes, crcStart)
            val crc = CRC32()
            crc.update(bytes, typeStart, 4 + length)
            if (crc.value.toInt() != expectedCrc) {
                return AppResult.Failure(AppError.Validation("PNG chunk CRC mismatch at offset $pos"))
            }

            val chunkType = String(bytes, typeStart, 4, Charsets.US_ASCII)
            when (chunkType) {
                "IHDR" -> {
                    if (length != 13) {
                        return AppResult.Failure(AppError.Validation("Invalid IHDR length: $length"))
                    }
                    width = readIntBE(bytes, dataStart)
                    height = readIntBE(bytes, dataStart + 4)
                    bitDepth = bytes[dataStart + 8].toInt() and 0xFF
                    colorType = bytes[dataStart + 9].toInt() and 0xFF
                    val compression = bytes[dataStart + 10].toInt() and 0xFF
                    val filterMethod = bytes[dataStart + 11].toInt() and 0xFF
                    interlace = bytes[dataStart + 12].toInt() and 0xFF
                    if (width <= 0 || height <= 0 || bitDepth != 8 || compression != 0 || filterMethod != 0 || interlace != 0) {
                        return AppResult.Failure(
                            AppError.Validation(
                                "Unsupported PNG header: ${width}x${height} depth=$bitDepth color=$colorType interlace=$interlace"
                            )
                        )
                    }
                    if (colorType != 6 && colorType != 2) {
                        return AppResult.Failure(
                            AppError.Validation("Unsupported PNG colorType=$colorType (expected 2=RGB or 6=RGBA)")
                        )
                    }
                    seenIhdr = true
                }
                "IDAT" -> {
                    if (!seenIhdr) {
                        return AppResult.Failure(AppError.Validation("IDAT appeared before IHDR"))
                    }
                    idatStream.write(bytes, dataStart, length)
                }
                "IEND" -> {
                    seenIend = true
                    break
                }
            }
            pos = crcStart + 4
        }

        if (!seenIhdr || !seenIend) {
            return AppResult.Failure(AppError.Validation("Incomplete PNG: seenIhdr=$seenIhdr seenIend=$seenIend"))
        }

        val bpp = if (colorType == 6) 4 else 3
        val rowBytes = width * bpp
        val expectedRawSize = height * (1 + rowBytes)
        val raw = try {
            inflate(idatStream.toByteArray(), expectedRawSize)
        } catch (t: Throwable) {
            return AppResult.Failure(AppError.Validation("Failed to inflate PNG IDAT: ${t.message}", cause = t))
        }

        if (raw.size != expectedRawSize) {
            return AppResult.Failure(
                AppError.Validation("Inflated PNG byte size mismatch: expected=$expectedRawSize actual=${raw.size}")
            )
        }

        val reconPrev = ByteArray(rowBytes)
        val reconCurr = ByteArray(rowBytes)
        val pixels = IntArray(width * height)

        for (y in 0 until height) {
            val rowOff = y * (1 + rowBytes)
            val filter = raw[rowOff].toInt() and 0xFF
            val srcStart = rowOff + 1
            when (filter) {
                0 -> System.arraycopy(raw, srcStart, reconCurr, 0, rowBytes)
                1 -> {
                    for (i in 0 until rowBytes) {
                        val left = if (i >= bpp) reconCurr[i - bpp].toInt() and 0xFF else 0
                        reconCurr[i] = (((raw[srcStart + i].toInt() and 0xFF) + left) and 0xFF).toByte()
                    }
                }
                2 -> {
                    for (i in 0 until rowBytes) {
                        val up = reconPrev[i].toInt() and 0xFF
                        reconCurr[i] = (((raw[srcStart + i].toInt() and 0xFF) + up) and 0xFF).toByte()
                    }
                }
                3 -> {
                    for (i in 0 until rowBytes) {
                        val left = if (i >= bpp) reconCurr[i - bpp].toInt() and 0xFF else 0
                        val up = reconPrev[i].toInt() and 0xFF
                        val avg = (left + up) ushr 1
                        reconCurr[i] = (((raw[srcStart + i].toInt() and 0xFF) + avg) and 0xFF).toByte()
                    }
                }
                4 -> {
                    for (i in 0 until rowBytes) {
                        val a = if (i >= bpp) reconCurr[i - bpp].toInt() and 0xFF else 0
                        val b = reconPrev[i].toInt() and 0xFF
                        val c = if (i >= bpp) reconPrev[i - bpp].toInt() and 0xFF else 0
                        val p = paethPredictor(a, b, c)
                        reconCurr[i] = (((raw[srcStart + i].toInt() and 0xFF) + p) and 0xFF).toByte()
                    }
                }
                else -> return AppResult.Failure(AppError.Validation("Unknown PNG filter type $filter at row $y"))
            }

            val dstRow = y * width
            if (bpp == 4) {
                var idx = 0
                for (x in 0 until width) {
                    val r = reconCurr[idx++].toInt() and 0xFF
                    val g = reconCurr[idx++].toInt() and 0xFF
                    val b = reconCurr[idx++].toInt() and 0xFF
                    val a = reconCurr[idx++].toInt() and 0xFF
                    pixels[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            } else {
                var idx = 0
                for (x in 0 until width) {
                    val r = reconCurr[idx++].toInt() and 0xFF
                    val g = reconCurr[idx++].toInt() and 0xFF
                    val b = reconCurr[idx++].toInt() and 0xFF
                    pixels[dstRow + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            System.arraycopy(reconCurr, 0, reconPrev, 0, rowBytes)
        }

        return AppResult.Success(RgbaImage(width, height, pixels))
    }

    private fun paethPredictor(a: Int, b: Int, c: Int): Int {
        val p = a + b - c
        val pa = abs(p - a)
        val pb = abs(p - b)
        val pc = abs(p - c)
        return when {
            pa <= pb && pa <= pc -> a
            pb <= pc -> b
            else -> c
        }
    }

    private fun deflate(input: ByteArray, level: Int): ByteArray {
        val deflater = Deflater(level)
        try {
            deflater.setInput(input)
            deflater.finish()
            val baos = ByteArrayOutputStream(input.size / 2 + 64)
            val buf = ByteArray(16384)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                if (count > 0) {
                    baos.write(buf, 0, count)
                } else {
                    break
                }
            }
            return baos.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun inflate(input: ByteArray, expectedHint: Int): ByteArray {
        val inflater = Inflater()
        try {
            inflater.setInput(input)
            val baos = ByteArrayOutputStream(expectedHint.coerceAtLeast(1024))
            val buf = ByteArray(16384)
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count > 0) {
                    baos.write(buf, 0, count)
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    break
                }
            }
            return baos.toByteArray()
        } finally {
            inflater.end()
        }
    }

    private fun writeChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        val header = ByteArray(8)
        writeIntBE(header, 0, data.size)
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        System.arraycopy(typeBytes, 0, header, 4, 4)
        out.write(header)
        out.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data)
        val crcBytes = ByteArray(4)
        writeIntBE(crcBytes, 0, crc.value.toInt())
        out.write(crcBytes)
    }

    private fun writeIntBE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 24) and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 3] = (value and 0xFF).toByte()
    }

    private fun readIntBE(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0xFF) shl 24) or
            ((buf[offset + 1].toInt() and 0xFF) shl 16) or
            ((buf[offset + 2].toInt() and 0xFF) shl 8) or
            (buf[offset + 3].toInt() and 0xFF)
    }
}
