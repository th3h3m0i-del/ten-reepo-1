package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PurePngCodecTest {

    @Test
    fun encodeAndDecodeRoundTripsEveryPixelDeterministically() {
        val img = RgbaImage(37, 29)
        for (y in 0 until img.height) {
            for (x in 0 until img.width) {
                val r = (x * 7) and 0xFF
                val g = (y * 9) and 0xFF
                val b = ((x + y) * 5) and 0xFF
                val a = if ((x + y) % 5 == 0) 0x80 else 0xFF
                img.setPixel(x, y, (a shl 24) or (r shl 16) or (g shl 8) or b)
            }
        }

        val bytes1 = PurePngCodec.encode(img)
        val bytes2 = PurePngCodec.encode(img)
        assertArrayEquals("PurePngCodec must be byte-for-byte deterministic", bytes1, bytes2)

        val decodedRes = PurePngCodec.decode(bytes1)
        assertTrue("Expected decode Success, got $decodedRes", decodedRes is AppResult.Success)
        val decoded = (decodedRes as AppResult.Success).value
        assertEquals(img.width, decoded.width)
        assertEquals(img.height, decoded.height)
        assertArrayEquals(img.pixels, decoded.pixels)
    }

    @Test
    fun decodeRejectsCorruptedCrcAndInvalidSignature() {
        val img = RgbaImage.solid(16, 16, 0xFF112233.toInt())
        val validPng = PurePngCodec.encode(img)

        val corrupted = validPng.copyOf()
        corrupted[corrupted.size - 15] = (corrupted[corrupted.size - 15].toInt() xor 0xFF).toByte()
        val crcFail = PurePngCodec.decode(corrupted)
        assertTrue("Expected CRC Validation failure", crcFail is AppResult.Failure && crcFail.error is AppError.Validation)

        val badSig = validPng.copyOf()
        badSig[0] = 0x00
        val sigFail = PurePngCodec.decode(badSig)
        assertTrue("Expected signature Validation failure", sigFail is AppResult.Failure && sigFail.error is AppError.Validation)
    }
}
