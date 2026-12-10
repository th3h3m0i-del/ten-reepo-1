package com.bosz.drawui.data.opencv

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc

class TemplateMatcher {
    companion object {
        init {
            System.loadLibrary(Core.NATIVE_LIBRARY_NAME)
        }
    }

    /**
     * Tìm vị trí template trong ảnh màn hình.
     * Trả về Pair(x, y) là tọa độ góc trên-trái của vùng khớp,
     * hoặc null nếu không tìm thấy (threshold không đạt).
     */
    fun findTemplate(
        screen: Bitmap,
        template: Bitmap,
        threshold: Double = 0.8
    ): Pair<Int, Int>? {
        val screenMat = Mat()
        val templateMat = Mat()
        val resultMat = Mat()

        try {
            Utils.bitmapToMat(screen, screenMat)
            Utils.bitmapToMat(template, templateMat)

            // Chuyển sang grayscale để matching ổn định hơn với ánh sáng
            Imgproc.cvtColor(screenMat, screenMat, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.cvtColor(templateMat, templateMat, Imgproc.COLOR_RGBA2GRAY)

            Imgproc.matchTemplate(
                screenMat, templateMat, resultMat, Imgproc.TM_CCOEFF_NORMED
            )

            val minMaxLocResult = Core.minMaxLoc(resultMat)
            val maxVal = minMaxLocResult.maxVal
            val maxLoc = minMaxLocResult.maxLoc

            return if (maxVal >= threshold) {
                Pair(maxLoc.x.toInt(), maxLoc.y.toInt())
            } else {
                null
            }
        } finally {
            screenMat.release()
            templateMat.release()
            resultMat.release()
        }
    }

    /**
     * Tìm tất cả vị trí khớp template trong ảnh màn hình (cho trường hợp nhiều nút giống nhau).
     * Trả về danh sách Pair(x, y) các vị trí khớp.
     */
    fun findAllTemplates(
        screen: Bitmap,
        template: Bitmap,
        threshold: Double = 0.8
    ): List<Pair<Int, Int>> {
        val screenMat = Mat()
        val templateMat = Mat()
        val resultMat = Mat()
        val results = mutableListOf<Pair<Int, Int>>()

        try {
            Utils.bitmapToMat(screen, screenMat)
            Utils.bitmapToMat(template, templateMat)

            Imgproc.cvtColor(screenMat, screenMat, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.cvtColor(templateMat, templateMat, Imgproc.COLOR_RGBA2GRAY)

            Imgproc.matchTemplate(
                screenMat, templateMat, resultMat, Imgproc.TM_CCOEFF_NORMED
            )

            val minMaxLocResult = Core.minMaxLoc(resultMat)
            val maxVal = minMaxLocResult.maxVal

            if (maxVal < threshold) return results

            // Duyệt qua resultMat để tìm tất cả vị trí >= threshold
            val rows = resultMat.rows()
            val cols = resultMat.cols()
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val value = resultMat.get(r, c)[0]
                    if (value >= threshold) {
                        results.add(Pair(c, r))
                    }
                }
            }
            return results
        } finally {
            screenMat.release()
            templateMat.release()
            resultMat.release()
        }
    }
}
