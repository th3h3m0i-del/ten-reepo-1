package com.bosz.drawui.core.analysis

import com.bosz.drawui.core.analysis_api.AnalysisCandidateNode
import com.bosz.drawui.core.analysis_api.AnalysisInput
import com.bosz.drawui.core.analysis_api.AnalysisMethod
import com.bosz.drawui.core.analysis_api.AnalysisProvenance
import com.bosz.drawui.core.analysis_api.AnalysisStatus
import com.bosz.drawui.core.analysis_api.ProviderAnalysisResult
import com.bosz.drawui.core.analysis_api.ProviderExecutionReport
import com.bosz.drawui.core.analysis_api.ScreenAnalysisProvider
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.ScreenGeometry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridAnalysisEngineTest {

    private val geometry = ScreenGeometry(
        widthPx = 1080,
        heightPx = 2400,
        densityDpi = 440,
        orientation = "PORTRAIT"
    )

    private val sampleInput = AnalysisInput(
        snapshotId = "snap_01",
        revisionId = "rev_01",
        imageBytes = byteArrayOf(1, 2, 3, 4),
        geometry = geometry,
        packageName = "com.demo.app"
    )

    private class FakeProvider(
        override val method: AnalysisMethod,
        override val providerId: String,
        override val providerVersion: String = "1.0",
        private val status: AnalysisStatus = AnalysisStatus.SUCCESS,
        private val candidates: List<AnalysisCandidateNode> = emptyList(),
        private val diagnostic: String? = null,
        private val throwError: Boolean = false
    ) : ScreenAnalysisProvider {
        var callCount: Int = 0

        override suspend fun analyze(input: AnalysisInput): ProviderAnalysisResult {
            callCount++
            if (throwError) {
                throw IllegalStateException("Simulated crash in $providerId")
            }
            return ProviderAnalysisResult(
                report = ProviderExecutionReport(
                    method = method,
                    providerId = providerId,
                    providerVersion = providerVersion,
                    status = status,
                    candidateCount = candidates.size,
                    durationMillis = 12L,
                    diagnosticMessage = diagnostic
                ),
                candidates = candidates
            )
        }
    }

    @Test
    fun singleMethodVisionDoesNotFallbackToOcrWhenVisionUnavailable() = runBlocking {
        val ocr = FakeProvider(
            method = AnalysisMethod.OCR,
            providerId = "fake-ocr",
            candidates = listOf(
                AnalysisCandidateNode(
                    bounds = NodeBounds(100, 100, 300, 160),
                    label = "Login",
                    role = NodeRole.TEXT,
                    primarySource = NodeSource.OCR,
                    confidence = 0.95f,
                    provenance = listOf(AnalysisProvenance(AnalysisMethod.OCR, "fake-ocr", "1.0", 0.95f, "Login"))
                )
            )
        )
        val engine = HybridAnalysisEngine(mapOf(AnalysisMethod.OCR to ocr))

        val outcome = engine.analyze(sampleInput, AnalysisMethod.VISION)
        assertEquals(AnalysisStatus.UNAVAILABLE, outcome.status)
        assertTrue(outcome.candidates.isEmpty())
        assertEquals(0, ocr.callCount)
        assertEquals(1, outcome.providerReports.size)
        assertEquals(AnalysisMethod.VISION, outcome.providerReports.single().method)
    }

    @Test
    fun singleMethodOcrDoesNotFallbackToVisionWhenOcrFails() = runBlocking {
        val vision = FakeProvider(
            method = AnalysisMethod.VISION,
            providerId = "fake-vision",
            candidates = listOf(
                AnalysisCandidateNode(
                    bounds = NodeBounds(80, 90, 340, 180),
                    label = "Vision Box",
                    role = NodeRole.BUTTON,
                    primarySource = NodeSource.VISION,
                    confidence = 0.8f,
                    provenance = listOf(AnalysisProvenance(AnalysisMethod.VISION, "fake-vision", "1.0", 0.8f))
                )
            )
        )
        val failingOcr = FakeProvider(
            method = AnalysisMethod.OCR,
            providerId = "fake-ocr",
            throwError = true
        )
        val engine = HybridAnalysisEngine(
            mapOf(
                AnalysisMethod.VISION to vision,
                AnalysisMethod.OCR to failingOcr
            )
        )

        val outcome = engine.analyze(sampleInput, AnalysisMethod.OCR)
        assertEquals(AnalysisStatus.FAILED, outcome.status)
        assertTrue(outcome.candidates.isEmpty())
        assertEquals(0, vision.callCount)
        assertEquals(1, failingOcr.callCount)
    }

    @Test
    fun hybridMergesOverlappingVisionAndOcrWhilePreservingProvenance() = runBlocking {
        val visionBtn = AnalysisCandidateNode(
            bounds = NodeBounds(100, 400, 500, 520),
            label = "Region 1",
            role = NodeRole.BUTTON,
            primarySource = NodeSource.VISION,
            confidence = 0.70f,
            provenance = listOf(AnalysisProvenance(AnalysisMethod.VISION, "opencv-vision", "5.1.0", 0.70f, "Region 1"))
        )
        val ocrText = AnalysisCandidateNode(
            bounds = NodeBounds(160, 430, 440, 490),
            label = "Continue",
            role = NodeRole.TEXT,
            primarySource = NodeSource.OCR,
            confidence = 0.90f,
            provenance = listOf(AnalysisProvenance(AnalysisMethod.OCR, "mlkit-ocr", "16.0.1", 0.90f, "Continue"))
        )

        val engine = HybridAnalysisEngine(
            mapOf(
                AnalysisMethod.VISION to FakeProvider(AnalysisMethod.VISION, "opencv-vision", "5.1.0", candidates = listOf(visionBtn)),
                AnalysisMethod.OCR to FakeProvider(AnalysisMethod.OCR, "mlkit-ocr", "16.0.1", candidates = listOf(ocrText))
            )
        )

        val outcome = engine.analyze(sampleInput, AnalysisMethod.HYBRID)
        assertEquals(AnalysisStatus.SUCCESS, outcome.status)
        assertEquals(1, outcome.candidates.size)

        val merged = outcome.candidates.single()
        assertEquals(NodeSource.HYBRID, merged.primarySource)
        assertEquals("Continue", merged.label)
        assertEquals(NodeRole.BUTTON, merged.role)
        assertEquals(NodeBounds(100, 400, 500, 520), merged.bounds)
        assertEquals(2, merged.provenance.size)
        assertEquals(setOf(AnalysisMethod.VISION, AnalysisMethod.OCR), merged.provenance.map { it.method }.toSet())
        assertEquals(0.80f, merged.confidence ?: 0f, 0.001f)
    }

    @Test
    fun hybridKeepsDistinctVisionAndOcrNodesSeparate() = runBlocking {
        val visionTop = AnalysisCandidateNode(
            bounds = NodeBounds(50, 100, 300, 220),
            label = "Icon Box",
            role = NodeRole.IMAGE,
            primarySource = NodeSource.VISION,
            confidence = 0.75f,
            provenance = listOf(AnalysisProvenance(AnalysisMethod.VISION, "opencv-vision", "5.1.0", 0.75f))
        )
        val ocrBottom = AnalysisCandidateNode(
            bounds = NodeBounds(50, 800, 500, 880),
            label = "Settings",
            role = NodeRole.TEXT,
            primarySource = NodeSource.OCR,
            confidence = 0.92f,
            provenance = listOf(AnalysisProvenance(AnalysisMethod.OCR, "mlkit-ocr", "16.0.1", 0.92f, "Settings"))
        )

        val engine = HybridAnalysisEngine(
            mapOf(
                AnalysisMethod.VISION to FakeProvider(AnalysisMethod.VISION, "opencv-vision", "5.1.0", candidates = listOf(visionTop)),
                AnalysisMethod.OCR to FakeProvider(AnalysisMethod.OCR, "mlkit-ocr", "16.0.1", candidates = listOf(ocrBottom))
            )
        )

        val outcome = engine.analyze(sampleInput, AnalysisMethod.HYBRID)
        assertEquals(AnalysisStatus.SUCCESS, outcome.status)
        assertEquals(2, outcome.candidates.size)
        assertEquals(NodeSource.VISION, outcome.candidates[0].primarySource)
        assertEquals(NodeSource.OCR, outcome.candidates[1].primarySource)
    }

    @Test
    fun hybridReturnsPartialWhenOneProviderFailsAndPreservesErrorReport() = runBlocking {
        val ocrOnly = AnalysisCandidateNode(
            bounds = NodeBounds(100, 200, 400, 280),
            label = "Submit",
            role = NodeRole.TEXT,
            primarySource = NodeSource.OCR,
            confidence = 0.91f,
            provenance = listOf(AnalysisProvenance(AnalysisMethod.OCR, "mlkit-ocr", "16.0.1", 0.91f, "Submit"))
        )
        val engine = HybridAnalysisEngine(
            mapOf(
                AnalysisMethod.VISION to FakeProvider(
                    method = AnalysisMethod.VISION,
                    providerId = "opencv-vision",
                    status = AnalysisStatus.UNAVAILABLE,
                    diagnostic = "OpenCV native init failed"
                ),
                AnalysisMethod.OCR to FakeProvider(
                    method = AnalysisMethod.OCR,
                    providerId = "mlkit-ocr",
                    candidates = listOf(ocrOnly)
                )
            )
        )

        val outcome = engine.analyze(sampleInput, AnalysisMethod.HYBRID)
        assertEquals(AnalysisStatus.PARTIAL, outcome.status)
        assertEquals(1, outcome.candidates.size)
        assertEquals(2, outcome.providerReports.size)
        assertTrue(outcome.diagnosticMessage?.contains("OpenCV native init failed") == true)
    }

    @Test
    fun hybridReturnsFailedWhenAllProvidersFail() = runBlocking {
        val engine = HybridAnalysisEngine(
            mapOf(
                AnalysisMethod.VISION to FakeProvider(AnalysisMethod.VISION, "v", throwError = true),
                AnalysisMethod.OCR to FakeProvider(AnalysisMethod.OCR, "o", throwError = true)
            )
        )

        val outcome = engine.analyze(sampleInput, AnalysisMethod.HYBRID)
        assertEquals(AnalysisStatus.FAILED, outcome.status)
        assertTrue(outcome.candidates.isEmpty())
        assertEquals(2, outcome.providerReports.size)
    }

    @Test
    fun summaryJsonEscapesSpecialCharactersAndIncludesProvenanceMetadata() {
        val report = ProviderExecutionReport(
            method = AnalysisMethod.VISION,
            providerId = "opencv-vision",
            providerVersion = "5.1.0",
            status = AnalysisStatus.FAILED,
            candidateCount = 0,
            durationMillis = 15L,
            diagnosticMessage = "Line1\n\"quoted\"\\err"
        )
        val json = HybridAnalysisEngine.buildSummaryJson(
            snapshotId = "snap_\"1\"",
            requestedMethod = AnalysisMethod.HYBRID,
            status = AnalysisStatus.PARTIAL,
            candidateCount = 3,
            reports = listOf(report),
            diagnostic = "Warn: \"partial\""
        )
        assertTrue(json.contains("\"schemaVersion\":1"))
        assertTrue(json.contains("\"providerVersion\":\"5.1.0\""))
        assertTrue(json.contains("Line1\\n\\\"quoted\\\"\\\\err"))
        assertTrue(json.contains("snap_\\\"1\\\""))
    }
}
