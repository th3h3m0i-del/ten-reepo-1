package com.bosz.drawui.core.export_image

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Platform-independent ARGB8888 pixel buffer (`0xAARRGGBB`) ensuring deterministic,
 * bit-exact rendering between Termux JVM Golden Tests and Android 17 runtime.
 */
class RgbaImage(
    val width: Int,
    val height: Int,
    val pixels: IntArray = IntArray(width * height)
) {
    init {
        require(width > 0 && height > 0) { "RgbaImage dimensions must be positive: ${width}x${height}" }
        require(pixels.size == width * height) {
            "Pixel buffer size (${pixels.size}) does not match ${width}x${height}"
        }
    }

    fun copy(): RgbaImage = RgbaImage(width, height, pixels.copyOf())

    fun fill(argb: Int) {
        pixels.fill(argb)
    }

    fun getPixel(x: Int, y: Int): Int {
        require(x in 0 until width && y in 0 until height) {
            "Pixel ($x,$y) out of bounds for ${width}x${height}"
        }
        return pixels[y * width + x]
    }

    fun setPixel(x: Int, y: Int, argb: Int) {
        if (x in 0 until width && y in 0 until height) {
            pixels[y * width + x] = argb
        }
    }

    fun blendPixel(x: Int, y: Int, argb: Int) {
        if (x !in 0 until width || y !in 0 until height) return
        val srcA = (argb ushr 24) and 0xFF
        if (srcA == 0) return
        if (srcA == 255) {
            pixels[y * width + x] = argb
            return
        }
        val dst = pixels[y * width + x]
        val invA = 255 - srcA
        val r = (((argb ushr 16) and 0xFF) * srcA + ((dst ushr 16) and 0xFF) * invA) / 255
        val g = (((argb ushr 8) and 0xFF) * srcA + ((dst ushr 8) and 0xFF) * invA) / 255
        val b = ((argb and 0xFF) * srcA + (dst and 0xFF) * invA) / 255
        pixels[y * width + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun fillRect(left: Int, top: Int, right: Int, bottom: Int, argb: Int) {
        val x0 = max(0, min(left, right))
        val y0 = max(0, min(top, bottom))
        val x1 = min(width, max(left, right))
        val y1 = min(height, max(top, bottom))
        if (x0 >= x1 || y0 >= y1) return
        val alpha = (argb ushr 24) and 0xFF
        if (alpha == 255) {
            for (y in y0 until y1) {
                val rowOff = y * width
                for (x in x0 until x1) {
                    pixels[rowOff + x] = argb
                }
            }
        } else if (alpha > 0) {
            for (y in y0 until y1) {
                for (x in x0 until x1) {
                    blendPixel(x, y, argb)
                }
            }
        }
    }

    fun drawRectOutline(left: Int, top: Int, right: Int, bottom: Int, argb: Int, thickness: Int = 2) {
        val t = thickness.coerceAtLeast(1)
        val l = min(left, right)
        val r = max(left, right)
        val topEdge = min(top, bottom)
        val botEdge = max(top, bottom)
        fillRect(l, topEdge, r, topEdge + t, argb)
        fillRect(l, botEdge - t, r, botEdge, argb)
        fillRect(l, topEdge, l + t, botEdge, argb)
        fillRect(r - t, topEdge, r, botEdge, argb)
    }

    fun fillCircle(cx: Int, cy: Int, radius: Int, argb: Int) {
        val r = radius.coerceAtLeast(1)
        val r2 = r * r
        for (dy in -r..r) {
            val y = cy + dy
            if (y !in 0 until height) continue
            for (dx in -r..r) {
                if (dx * dx + dy * dy <= r2) {
                    blendPixel(cx + dx, y, argb)
                }
            }
        }
    }

    fun drawCircleOutline(cx: Int, cy: Int, radius: Int, argb: Int, thickness: Int = 2) {
        val outer = radius.coerceAtLeast(1)
        val inner = max(0, outer - thickness.coerceAtLeast(1))
        val outer2 = outer * outer
        val inner2 = inner * inner
        for (dy in -outer..outer) {
            val y = cy + dy
            if (y !in 0 until height) continue
            for (dx in -outer..outer) {
                val d2 = dx * dx + dy * dy
                if (d2 in inner2..outer2) {
                    blendPixel(cx + dx, y, argb)
                }
            }
        }
    }

    fun drawLine(x0: Int, y0: Int, x1: Int, y1: Int, argb: Int, thickness: Int = 2) {
        val half = thickness.coerceAtLeast(1) / 2
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val dy = abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx - dy

        while (true) {
            if (half == 0) {
                blendPixel(cx, cy, argb)
            } else {
                fillRect(cx - half, cy - half, cx + half + 1, cy + half + 1, argb)
            }
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy
                cx += sx
            }
            if (e2 < dx) {
                err += dx
                cy += sy
            }
        }
    }

    fun drawArrow(startX: Int, startY: Int, endX: Int, endY: Int, argb: Int, thickness: Int = 3, headLength: Int = 12) {
        drawLine(startX, startY, endX, endY, argb, thickness)
        val angle = atan2((endY - startY).toDouble(), (endX - startX).toDouble())
        val spread = Math.toRadians(28.0)
        val hx1 = (endX - headLength * cos(angle - spread)).roundToInt()
        val hy1 = (endY - headLength * sin(angle - spread)).roundToInt()
        val hx2 = (endX - headLength * cos(angle + spread)).roundToInt()
        val hy2 = (endY - headLength * sin(angle + spread)).roundToInt()
        drawLine(endX, endY, hx1, hy1, argb, thickness)
        drawLine(endX, endY, hx2, hy2, argb, thickness)
    }

    fun blit(src: RgbaImage, dstX: Int, dstY: Int) {
        val startY = max(0, -dstY)
        val endY = min(src.height, height - dstY)
        val startX = max(0, -dstX)
        val endX = min(src.width, width - dstX)
        if (startX >= endX || startY >= endY) return
        val copyW = endX - startX
        for (sy in startY until endY) {
            val srcOff = sy * src.width + startX
            val dstOff = (dstY + sy) * width + (dstX + startX)
            System.arraycopy(src.pixels, srcOff, pixels, dstOff, copyW)
        }
    }

    fun cropAndScale(cropRegion: CropRegion, outWidth: Int, outHeight: Int): RgbaImage {
        require(cropRegion.isValid) { "Invalid cropRegion: $cropRegion" }
        require(outWidth > 0 && outHeight > 0) { "Output dimensions must be > 0" }
        val safeL = cropRegion.left.coerceIn(0, width - 1)
        val safeT = cropRegion.top.coerceIn(0, height - 1)
        val safeR = cropRegion.right.coerceIn(safeL + 1, width)
        val safeB = cropRegion.bottom.coerceIn(safeT + 1, height)
        val cropW = safeR - safeL
        val cropH = safeB - safeT

        val outPixels = IntArray(outWidth * outHeight)
        for (oy in 0 until outHeight) {
            val sy = (safeT + ((oy + 0.5) * cropH / outHeight).toInt()).coerceIn(safeT, safeB - 1)
            val srcRow = sy * width
            val dstRow = oy * outWidth
            for (ox in 0 until outWidth) {
                val sx = (safeL + ((ox + 0.5) * cropW / outWidth).toInt()).coerceIn(safeL, safeR - 1)
                outPixels[dstRow + ox] = pixels[srcRow + sx]
            }
        }
        return RgbaImage(outWidth, outHeight, outPixels)
    }

    companion object {
        fun solid(width: Int, height: Int, argb: Int): RgbaImage {
            val img = RgbaImage(width, height)
            img.fill(argb)
            return img
        }
    }
}
