package com.bosz.drawui.core.analysis_api

import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.ScreenGeometry

enum class AnalysisMethod {
    ACCESSIBILITY,
    VISION,
    OCR,
    HYBRID
}

enum class AnalysisStatus {
    SUCCESS,
    PARTIAL,
    UNAVAILABLE,
    FAILED
}

data class AnalysisInput(
    val snapshotId: String,
    val revisionId: String? = null,
    val imageBytes: ByteArray,
    val geometry: ScreenGeometry,
    val packageName: String? = null
)

data class AnalysisProvenance(
    val method: AnalysisMethod,
    val providerId: String,
    val providerVersion: String,
    val confidence: Float? = null,
    val rawLabel: String? = null
)

data class AnalysisCandidateNode(
    val bounds: NodeBounds,
    val label: String,
    val role: NodeRole,
    val primarySource: NodeSource,
    val confidence: Float? = null,
    val provenance: List<AnalysisProvenance>
)

data class ProviderExecutionReport(
    val method: AnalysisMethod,
    val providerId: String,
    val providerVersion: String,
    val status: AnalysisStatus,
    val candidateCount: Int,
    val durationMillis: Long,
    val diagnosticMessage: String? = null
)

data class ProviderAnalysisResult(
    val report: ProviderExecutionReport,
    val candidates: List<AnalysisCandidateNode>
)

data class ScreenAnalysisOutcome(
    val snapshotId: String,
    val requestedMethod: AnalysisMethod,
    val status: AnalysisStatus,
    val candidates: List<AnalysisCandidateNode>,
    val providerReports: List<ProviderExecutionReport>,
    val summaryJson: String,
    val diagnosticMessage: String? = null
)

interface ScreenAnalysisProvider {
    val method: AnalysisMethod
    val providerId: String
    val providerVersion: String

    suspend fun analyze(input: AnalysisInput): ProviderAnalysisResult
}

interface ScreenAnalysisEngine {
    suspend fun analyze(
        input: AnalysisInput,
        requestedMethod: AnalysisMethod
    ): ScreenAnalysisOutcome
}
