package com.bosz.drawui.core.analysis_ocr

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
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class MlKitOcrAnalysisProvider : ScreenAnalysisProvider {
    override val method: AnalysisMethod = AnalysisMethod.OCR
    override val providerId: String = "mlkit-text-bundled"
    override val providerVersion: String = "16.0.1"

    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun analyze(input: AnalysisInput): ProviderAnalysisResult =
        withContext(Dispatchers.Default) {
            val startNanos = System.nanoTime()
            val bitmap = decodeBoundedBitmap(input.imageBytes, MAX_OCR_EDGE_PX)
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
                        diagnosticMessage = "Could not decode snapshot bytes for OCR"
                    ),
                    candidates = emptyList()
                )
            }

            try {
                val scaleX = input.geometry.widthPx.toDouble() / bitmap.width.toDouble()
                val scaleY = input.geometry.heightPx.toDouble() / bitmap.height.toDouble()

                val inputImage = InputImage.fromBitmap(bitmap, 0)
                val recognized: Text = recognizer.process(inputImage).awaitResult()

                val candidates = mutableListOf<AnalysisCandidateNode>()
                for (block in recognized.textBlocks) {
                    for (line in block.lines) {
                        val rawText = line.text.trim()
                        val box = line.boundingBox ?: continue
                        if (rawText.isEmpty() || box.width() <= 0 || box.height() <= 0) continue

                        val screenBounds = BuildGeometryUtils.clampBoundsToGeometry(
                            left = floor(box.left * scaleX).roundToInt(),
                            top = floor(box.top * scaleY).roundToInt(),
                            right = ceil(box.right * scaleX).roundToInt(),
                            bottom = ceil(box.bottom * scaleY).roundToInt(),
                            geometry = input.geometry
                        )
                        val lineConf = line.confidence
                        val normalizedConf = if (lineConf.isFinite() && lineConf in 0f..1f) lineConf else 0.85f

                        candidates.add(
                            AnalysisCandidateNode(
                                bounds = screenBounds,
                                label = rawText,
                                role = NodeRole.TEXT,
                                primarySource = NodeSource.OCR,
                                confidence = normalizedConf,
                                provenance = listOf(
                                    AnalysisProvenance(
                                        method = method,
                                        providerId = providerId,
                                        providerVersion = providerVersion,
                                        confidence = normalizedConf,
                                        rawLabel = rawText
                                    )
                                )
                            )
                        )
                    }
                }

                val durMs = (System.nanoTime() - startNanos) / 1_000_000L
                ProviderAnalysisResult(
                    report = ProviderExecutionReport(
                        method = method,
                        providerId = providerId,
                        providerVersion = providerVersion,
                        status = AnalysisStatus.SUCCESS,
                        candidateCount = candidates.size,
                        durationMillis = durMs
                    ),
                    candidates = candidates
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
                        diagnosticMessage = "ML Kit OCR failed: ${t.message ?: t::class.java.simpleName}"
                    ),
                    candidates = emptyList()
                )
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }

    fun close() {
        recognizer.close()
    }

    private suspend fun <T> Task<T>.awaitResult(): T =
        suspendCancellableCoroutine { cont ->
            addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            addOnFailureListener { exc ->
                if (cont.isActive) cont.resumeWithException(exc)
            }
            addOnCanceledListener {
                if (cont.isActive) cont.cancel()
            }
        }

    companion object {
        private const val MAX_OCR_EDGE_PX: Int = 1600

        private fun decodeBoundedBitmap(bytes: ByteArray, maxEdgePx: Int): Bitmap? {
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
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        }
    }
}
