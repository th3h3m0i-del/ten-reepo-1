package com.bosz.drawui.core.analysis_vision

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.bosz.drawui.core.analysis_api.AnalysisCandidateNode
import com.bosz.drawui.core.analysis_api.AnalysisInput
import com.bosz.drawui.core.analysis_api.AnalysisMethod
import com.bosz.drawui.core.analysis_api.AnalysisProvenance
import com.bosz.drawui.core.analysis_api.AnalysisStatus
import com.bosz.drawui.core.analysis_api.ProviderAnalysisResult
import com.bosz.drawui.core.analysis_api.ProviderExecutionReport
import com.bosz.drawui.core.analysis_api.ScreenAnalysisProvider
import com.bosz.drawui.core.model.BuildGeometryUtils
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

class OpenCvVisionAnalysisProvider : ScreenAnalysisProvider {
    override val method: AnalysisMethod = AnalysisMethod.VISION
    override val providerId: String = "opencv-vision"
    override val providerVersion: String = "5.1.0"

    private val openCvInitialized: Boolean by lazy {
        try {
            OpenCVLoader.initLocal()
        } catch (_: Throwable) {
            false
        }
    }

    override suspend fun analyze(input: AnalysisInput): ProviderAnalysisResult =
        withContext(Dispatchers.Default) {
            val startNanos = System.nanoTime()
            if (!openCvInitialized) {
                val durMs = (System.nanoTime() - startNanos) / 1_000_000L
                return@withContext ProviderAnalysisResult(
                    report = ProviderExecutionReport(
                        method = method,
                        providerId = providerId,
                        providerVersion = providerVersion,
                        status = AnalysisStatus.UNAVAILABLE,
                        candidateCount = 0,
                        durationMillis = durMs,
                        diagnosticMessage = "OpenCV 5.1.0 native library failed to initialize"
                    ),
                    candidates = emptyList()
                )
            }

            val bitmap = decodeBoundedBitmap(input.imageBytes, MAX_VISION_EDGE_PX)
            if (bitmap == null) {
                val durMs = (System.nanoTime() - startNanos) / 1_000_000L
                return@withContext ProviderAnalysisResult(
                    report = ProviderExecutionReport(
                        method = method,
                        providerId = providerId,
                        providerVersion = providerVersion,
                        status = AnalysisStatus.FAILED,
                        candidateCount = 0,
                        durationMillis = durMs,
                        diagnosticMessage = "Could not decode snapshot bytes into ARGB_8888 bitmap"
                    ),
                    candidates = emptyList()
                )
            }

            val rgba = Mat()
            val gray = Mat()
            val blurred = Mat()
            val edges = Mat()
            val closed = Mat()
            val hierarchy = Mat()
            var kernel: Mat? = null
            val contours = ArrayList<MatOfPoint>()

            try {
                val bmpW = bitmap.width
                val bmpH = bitmap.height
                val scaleX = input.geometry.widthPx.toDouble() / bmpW.toDouble()
                val scaleY = input.geometry.heightPx.toDouble() / bmpH.toDouble()

                Utils.bitmapToMat(bitmap, rgba)
                Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
                Imgproc.GaussianBlur(gray, blurred, Size(3.0, 3.0), 0.0)
                Imgproc.Canny(blurred, edges, 45.0, 135.0)

                kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
                Imgproc.morphologyEx(edges, closed, Imgproc.MORPH_CLOSE, kernel)

                Imgproc.findContours(
                    closed,
                    contours,
                    hierarchy,
                    Imgproc.RETR_EXTERNAL,
                    Imgproc.CHAIN_APPROX_SIMPLE
                )

                val totalBmpArea = bmpW.toDouble() * bmpH.toDouble()
                val rawCandidates = mutableListOf<AnalysisCandidateNode>()
                var regionIndex = 0

                for (contour in contours) {
                    val pts = contour.toArray()
                    if (pts.size < 4) continue

                    var minX = Double.POSITIVE_INFINITY
                    var minY = Double.POSITIVE_INFINITY
                    var maxX = Double.NEGATIVE_INFINITY
                    var maxY = Double.NEGATIVE_INFINITY
                    for (pt in pts) {
                        if (pt.x < minX) minX = pt.x
                        if (pt.y < minY) minY = pt.y
                        if (pt.x > maxX) maxX = pt.x
                        if (pt.y > maxY) maxY = pt.y
                    }

                    val boxW = maxX - minX
                    val boxH = maxY - minY
                    if (boxW < MIN_BMP_BOX_W || boxH < MIN_BMP_BOX_H) continue

                    val boxArea = boxW * boxH
                    val areaRatio = boxArea / totalBmpArea
                    if (areaRatio < MIN_AREA_RATIO || areaRatio > MAX_AREA_RATIO) continue

                    val screenBounds = BuildGeometryUtils.clampBoundsToGeometry(
                        left = floor(minX * scaleX).roundToInt(),
                        top = floor(minY * scaleY).roundToInt(),
                        right = ceil(maxX * scaleX).roundToInt(),
                        bottom = ceil(maxY * scaleY).roundToInt(),
                        geometry = input.geometry
                    )

                    val aspect = screenBounds.width.toFloat() / max(1, screenBounds.height).toFloat()
                    val role = when {
                        areaRatio > 0.22 -> NodeRole.CONTAINER
                        aspect in 1.6f..8.5f && screenBounds.height <= (input.geometry.heightPx * 0.14f) -> NodeRole.BUTTON
                        aspect in 0.75f..1.35f && areaRatio >= 0.004 -> NodeRole.IMAGE
                        else -> NodeRole.CONTAINER
                    }

                    regionIndex++
                    val label = when (role) {
                        NodeRole.BUTTON -> "Vision Button $regionIndex"
                        NodeRole.IMAGE -> "Vision Graphic $regionIndex"
                        else -> "Vision Region $regionIndex"
                    }
                    val confidence = (0.55f + min(0.35f, (pts.size / 160f) * 0.35f)).coerceIn(0.55f, 0.90f)
                    rawCandidates.add(
                        AnalysisCandidateNode(
                            bounds = screenBounds,
                            label = label,
                            role = role,
                            primarySource = NodeSource.VISION,
                            confidence = confidence,
                            provenance = listOf(
                                AnalysisProvenance(
                                    method = method,
                                    providerId = providerId,
                                    providerVersion = providerVersion,
                                    confidence = confidence,
                                    rawLabel = label
                                )
                            )
                        )
                    )
                }

                val trimmed = rawCandidates
                    .sortedWith(
                        compareByDescending<AnalysisCandidateNode> { it.confidence ?: 0f }
                            .thenBy { it.bounds.top }
                            .thenBy { it.bounds.left }
                    )
                    .take(MAX_VISION_CANDIDATES)

                val durMs = (System.nanoTime() - startNanos) / 1_000_000L
                ProviderAnalysisResult(
                    report = ProviderExecutionReport(
                        method = method,
                        providerId = providerId,
                        providerVersion = providerVersion,
                        status = AnalysisStatus.SUCCESS,
                        candidateCount = trimmed.size,
                        durationMillis = durMs
                    ),
                    candidates = trimmed
                )
            } catch (t: Throwable) {
                val durMs = (System.nanoTime() - startNanos) / 1_000_000L
                ProviderAnalysisResult(
                    report = ProviderExecutionReport(
                        method = method,
                        providerId = providerId,
                        providerVersion = providerVersion,
                        status = AnalysisStatus.FAILED,
                        candidateCount = 0,
                        durationMillis = durMs,
                        diagnosticMessage = "OpenCV vision analysis failed: ${t.message ?: t::class.java.simpleName}"
                    ),
                    candidates = emptyList()
                )
            } finally {
                for (c in contours) {
                    c.release()
                }
                kernel?.release()
                hierarchy.release()
                closed.release()
                edges.release()
                blurred.release()
                gray.release()
                rgba.release()
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }

    companion object {
        private const val MAX_VISION_EDGE_PX: Int = 1080
        private const val MIN_BMP_BOX_W: Double = 18.0
        private const val MIN_BMP_BOX_H: Double = 14.0
        private const val MIN_AREA_RATIO: Double = 0.0005
        private const val MAX_AREA_RATIO: Double = 0.85
        private const val MAX_VISION_CANDIDATES: Int = 40

        internal fun decodeBoundedBitmap(bytes: ByteArray, maxEdgePx: Int): Bitmap? {
            if (bytes.isEmpty()) return null
            val boundsOpts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            val w = boundsOpts.outWidth
            val h = boundsOpts.outHeight
            if (w <= 0 || h <= 0) return null

            var sampleSize = 1
            while ((w / sampleSize) > maxEdgePx || (h / sampleSize) > maxEdgePx) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
            return if (decoded.config == Bitmap.Config.ARGB_8888) {
                decoded
            } else {
                val copy = decoded.copy(Bitmap.Config.ARGB_8888, false)
                decoded.recycle()
                copy
            }
        }
    }
}
