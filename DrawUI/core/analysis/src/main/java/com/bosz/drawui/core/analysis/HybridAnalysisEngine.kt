package com.bosz.drawui.core.analysis

import com.bosz.drawui.core.analysis_api.AnalysisCandidateNode
import com.bosz.drawui.core.analysis_api.AnalysisInput
import com.bosz.drawui.core.analysis_api.AnalysisMethod
import com.bosz.drawui.core.analysis_api.AnalysisStatus
import com.bosz.drawui.core.analysis_api.ProviderAnalysisResult
import com.bosz.drawui.core.analysis_api.ProviderExecutionReport
import com.bosz.drawui.core.analysis_api.ScreenAnalysisEngine
import com.bosz.drawui.core.analysis_api.ScreenAnalysisOutcome
import com.bosz.drawui.core.analysis_api.ScreenAnalysisProvider
import com.bosz.drawui.core.model.BuildGeometryUtils
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.NodeRole
import com.bosz.drawui.core.model.NodeSource
import com.bosz.drawui.core.model.ScreenGeometry
import kotlin.math.max
import kotlin.math.min

class HybridAnalysisEngine(
    private val providers: Map<AnalysisMethod, ScreenAnalysisProvider>,
    private val maxCandidates: Int = DEFAULT_MAX_CANDIDATES
) : ScreenAnalysisEngine {

    override suspend fun analyze(
        input: AnalysisInput,
        requestedMethod: AnalysisMethod
    ): ScreenAnalysisOutcome {
        if (!input.geometry.isValid || input.imageBytes.isEmpty()) {
            val diag = "Analysis input is invalid (empty image bytes or invalid geometry)"
            val emptySummary = buildSummaryJson(
                snapshotId = input.snapshotId,
                requestedMethod = requestedMethod,
                status = AnalysisStatus.FAILED,
                candidateCount = 0,
                reports = emptyList(),
                diagnostic = diag
            )
            return ScreenAnalysisOutcome(
                snapshotId = input.snapshotId,
                requestedMethod = requestedMethod,
                status = AnalysisStatus.FAILED,
                candidates = emptyList(),
                providerReports = emptyList(),
                summaryJson = emptySummary,
                diagnosticMessage = diag
            )
        }

        // Anchor §6.6: Never silently fall back to another method when a single method is requested
        return when (requestedMethod) {
            AnalysisMethod.VISION,
            AnalysisMethod.OCR,
            AnalysisMethod.ACCESSIBILITY -> runSingleMethod(input, requestedMethod)
            AnalysisMethod.HYBRID -> runHybridOffline(input)
        }
    }

    private suspend fun runSingleMethod(
        input: AnalysisInput,
        method: AnalysisMethod
    ): ScreenAnalysisOutcome {
        val provider = providers[method]
        if (provider == null) {
            val report = ProviderExecutionReport(
                method = method,
                providerId = "unregistered-${method.name.lowercase()}",
                providerVersion = "none",
                status = AnalysisStatus.UNAVAILABLE,
                candidateCount = 0,
                durationMillis = 0L,
                diagnosticMessage = "Provider for ${method.name} is not registered"
            )
            val diag = report.diagnosticMessage
            return ScreenAnalysisOutcome(
                snapshotId = input.snapshotId,
                requestedMethod = method,
                status = AnalysisStatus.UNAVAILABLE,
                candidates = emptyList(),
                providerReports = listOf(report),
                summaryJson = buildSummaryJson(
                    snapshotId = input.snapshotId,
                    requestedMethod = method,
                    status = AnalysisStatus.UNAVAILABLE,
                    candidateCount = 0,
                    reports = listOf(report),
                    diagnostic = diag
                ),
                diagnosticMessage = diag
            )
        }

        val result = invokeProviderSafely(provider, input)
        val normalized = normalizeAndDeduplicate(result.candidates, input.geometry).take(maxCandidates)
        val finalReport = result.report.copy(candidateCount = normalized.size)
        val summary = buildSummaryJson(
            snapshotId = input.snapshotId,
            requestedMethod = method,
            status = finalReport.status,
            candidateCount = normalized.size,
            reports = listOf(finalReport),
            diagnostic = finalReport.diagnosticMessage
        )
        return ScreenAnalysisOutcome(
            snapshotId = input.snapshotId,
            requestedMethod = method,
            status = finalReport.status,
            candidates = normalized,
            providerReports = listOf(finalReport),
            summaryJson = summary,
            diagnosticMessage = finalReport.diagnosticMessage
        )
    }

    private suspend fun runHybridOffline(input: AnalysisInput): ScreenAnalysisOutcome {
        val targetMethods = listOf(AnalysisMethod.VISION, AnalysisMethod.OCR)
        val reports = mutableListOf<ProviderExecutionReport>()
        var visionCandidates = emptyList<AnalysisCandidateNode>()
        var ocrCandidates = emptyList<AnalysisCandidateNode>()

        for (method in targetMethods) {
            val provider = providers[method]
            if (provider == null) {
                reports.add(
                    ProviderExecutionReport(
                        method = method,
                        providerId = "unregistered-${method.name.lowercase()}",
                        providerVersion = "none",
                        status = AnalysisStatus.UNAVAILABLE,
                        candidateCount = 0,
                        durationMillis = 0L,
                        diagnosticMessage = "Provider for ${method.name} is not registered"
                    )
                )
                continue
            }

            val res = invokeProviderSafely(provider, input)
            val cleaned = normalizeAndDeduplicate(res.candidates, input.geometry)
            reports.add(res.report.copy(candidateCount = cleaned.size))
            if (method == AnalysisMethod.VISION) {
                visionCandidates = cleaned
            } else if (method == AnalysisMethod.OCR) {
                ocrCandidates = cleaned
            }
        }

        val merged = mergeVisionAndOcr(
            visionCandidates = visionCandidates,
            ocrCandidates = ocrCandidates,
            geometry = input.geometry
        ).take(maxCandidates)

        val statuses = reports.map { it.status }
        val okCount = statuses.count { it == AnalysisStatus.SUCCESS || it == AnalysisStatus.PARTIAL }
        val overallStatus = when {
            okCount == reports.size && reports.all { it.status == AnalysisStatus.SUCCESS } -> AnalysisStatus.SUCCESS
            okCount > 0 -> AnalysisStatus.PARTIAL
            reports.all { it.status == AnalysisStatus.UNAVAILABLE } -> AnalysisStatus.UNAVAILABLE
            else -> AnalysisStatus.FAILED
        }

        val diagnostic = reports
            .mapNotNull { r -> r.diagnosticMessage?.let { "${r.method.name}: $it" } }
            .joinToString(" | ")
            .takeIf { it.isNotEmpty() }

        val summary = buildSummaryJson(
            snapshotId = input.snapshotId,
            requestedMethod = AnalysisMethod.HYBRID,
            status = overallStatus,
            candidateCount = merged.size,
            reports = reports,
            diagnostic = diagnostic
        )

        return ScreenAnalysisOutcome(
            snapshotId = input.snapshotId,
            requestedMethod = AnalysisMethod.HYBRID,
            status = overallStatus,
            candidates = merged,
            providerReports = reports,
            summaryJson = summary,
            diagnosticMessage = diagnostic
        )
    }

    private suspend fun invokeProviderSafely(
        provider: ScreenAnalysisProvider,
        input: AnalysisInput
    ): ProviderAnalysisResult {
        return try {
            provider.analyze(input)
        } catch (t: Throwable) {
            ProviderAnalysisResult(
                report = ProviderExecutionReport(
                    method = provider.method,
                    providerId = provider.providerId,
                    providerVersion = provider.providerVersion,
                    status = AnalysisStatus.FAILED,
                    candidateCount = 0,
                    durationMillis = 0L,
                    diagnosticMessage = "Unhandled provider error: ${t.message ?: t::class.java.simpleName}"
                ),
                candidates = emptyList()
            )
        }
    }

    private fun normalizeAndDeduplicate(
        raw: List<AnalysisCandidateNode>,
        geometry: ScreenGeometry
    ): List<AnalysisCandidateNode> {
        val normalized = raw.mapNotNull { candidate ->
            if (!candidate.bounds.isValid || candidate.bounds.width < MIN_BOX_EDGE_PX || candidate.bounds.height < MIN_BOX_EDGE_PX) {
                return@mapNotNull null
            }
            val clamped = BuildGeometryUtils.clampBoundsToGeometry(
                left = candidate.bounds.left,
                top = candidate.bounds.top,
                right = candidate.bounds.right,
                bottom = candidate.bounds.bottom,
                geometry = geometry,
                minSizePx = MIN_BOX_EDGE_PX
            )
            candidate.copy(
                bounds = clamped,
                label = candidate.label.trim().ifEmpty { "Region" }
            )
        }.sortedWith(
            compareByDescending<AnalysisCandidateNode> { it.confidence ?: 0f }
                .thenBy { it.bounds.top }
                .thenBy { it.bounds.left }
        )

        val kept = mutableListOf<AnalysisCandidateNode>()
        for (item in normalized) {
            val duplicate = kept.any { existing ->
                computeIoU(existing.bounds, item.bounds) >= SAME_PROVIDER_DEDUP_IOU
            }
            if (!duplicate) {
                kept.add(item)
            }
        }
        return kept.sortedWith(
            compareBy<AnalysisCandidateNode> { it.bounds.top }
                .thenBy { it.bounds.left }
                .thenBy { it.bounds.right }
                .thenBy { it.bounds.bottom }
        )
    }

    private fun mergeVisionAndOcr(
        visionCandidates: List<AnalysisCandidateNode>,
        ocrCandidates: List<AnalysisCandidateNode>,
        geometry: ScreenGeometry
    ): List<AnalysisCandidateNode> {
        if (visionCandidates.isEmpty()) return ocrCandidates
        if (ocrCandidates.isEmpty()) return visionCandidates

        val matchedOcrIndices = HashSet<Int>()
        val result = mutableListOf<AnalysisCandidateNode>()

        for (vision in visionCandidates) {
            val visionArea = areaOf(vision.bounds)
            val attachedOcr = mutableListOf<Pair<Int, AnalysisCandidateNode>>()

            for (idx in ocrCandidates.indices) {
                if (idx in matchedOcrIndices) continue
                val ocr = ocrCandidates[idx]
                val iou = computeIoU(vision.bounds, ocr.bounds)
                val ocrContainment = computeContainment(inner = ocr.bounds, outer = vision.bounds)
                val ocrArea = areaOf(ocr.bounds).coerceAtLeast(1L)
                val areaRatioOk = visionArea <= ocrArea * MAX_VISION_TO_OCR_AREA_RATIO

                if (iou >= HYBRID_MATCH_IOU || (ocrContainment >= OCR_INSIDE_VISION_RATIO && areaRatioOk)) {
                    attachedOcr.add(idx to ocr)
                }
            }

            if (attachedOcr.isEmpty()) {
                result.add(vision)
            } else {
                attachedOcr.sortWith(
                    compareBy<Pair<Int, AnalysisCandidateNode>> { it.second.bounds.top }
                        .thenBy { it.second.bounds.left }
                )
                for ((idx, _) in attachedOcr) {
                    matchedOcrIndices.add(idx)
                }

                val mergedLabel = attachedOcr
                    .map { it.second.label.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                    .ifBlank { vision.label }

                val combinedProvenance = buildList {
                    addAll(vision.provenance)
                    for ((_, ocrNode) in attachedOcr) {
                        addAll(ocrNode.provenance)
                    }
                }

                val confValues = buildList {
                    vision.confidence?.let { add(it) }
                    for ((_, ocrNode) in attachedOcr) {
                        ocrNode.confidence?.let { add(it) }
                    }
                }
                val mergedConfidence = if (confValues.isNotEmpty()) {
                    (confValues.sum() / confValues.size).coerceIn(0f, 1f)
                } else {
                    null
                }

                val mergedRole = when {
                    vision.role == NodeRole.BUTTON || vision.role == NodeRole.INPUT -> vision.role
                    vision.bounds.width >= vision.bounds.height * 1.4f &&
                        vision.bounds.height <= (geometry.heightPx * 0.14f) -> NodeRole.BUTTON
                    else -> NodeRole.TEXT
                }

                result.add(
                    AnalysisCandidateNode(
                        bounds = vision.bounds,
                        label = mergedLabel,
                        role = mergedRole,
                        primarySource = NodeSource.HYBRID,
                        confidence = mergedConfidence,
                        provenance = combinedProvenance
                    )
                )
            }
        }

        // Keep unmatched OCR text nodes independently
        for (idx in ocrCandidates.indices) {
            if (idx !in matchedOcrIndices) {
                result.add(ocrCandidates[idx])
            }
        }

        return result.sortedWith(
            compareBy<AnalysisCandidateNode> { it.bounds.top }
                .thenBy { it.bounds.left }
                .thenBy { it.bounds.right }
                .thenBy { it.bounds.bottom }
        )
    }

    companion object {
        const val DEFAULT_MAX_CANDIDATES: Int = 60
        private const val MIN_BOX_EDGE_PX: Int = 8
        private const val SAME_PROVIDER_DEDUP_IOU: Float = 0.85f
        private const val HYBRID_MATCH_IOU: Float = 0.45f
        private const val OCR_INSIDE_VISION_RATIO: Float = 0.70f
        private const val MAX_VISION_TO_OCR_AREA_RATIO: Long = 12L

        fun areaOf(bounds: NodeBounds): Long =
            bounds.width.toLong() * bounds.height.toLong()

        fun intersectionArea(a: NodeBounds, b: NodeBounds): Long {
            val left = max(a.left, b.left)
            val top = max(a.top, b.top)
            val right = min(a.right, b.right)
            val bottom = min(a.bottom, b.bottom)
            if (right <= left || bottom <= top) return 0L
            return (right - left).toLong() * (bottom - top).toLong()
        }

        fun computeIoU(a: NodeBounds, b: NodeBounds): Float {
            val inter = intersectionArea(a, b)
            if (inter <= 0L) return 0f
            val union = areaOf(a) + areaOf(b) - inter
            return if (union <= 0L) 0f else (inter.toDouble() / union.toDouble()).toFloat()
        }

        fun computeContainment(inner: NodeBounds, outer: NodeBounds): Float {
            val innerArea = areaOf(inner)
            if (innerArea <= 0L) return 0f
            val inter = intersectionArea(inner, outer)
            return (inter.toDouble() / innerArea.toDouble()).toFloat()
        }

        fun buildSummaryJson(
            snapshotId: String,
            requestedMethod: AnalysisMethod,
            status: AnalysisStatus,
            candidateCount: Int,
            reports: List<ProviderExecutionReport>,
            diagnostic: String?
        ): String {
            val sb = StringBuilder(256)
            sb.append('{')
            sb.append("\"schemaVersion\":1,")
            sb.append("\"snapshotId\":\"").append(escapeJson(snapshotId)).append("\",")
            sb.append("\"requestedMethod\":\"").append(requestedMethod.name).append("\",")
            sb.append("\"status\":\"").append(status.name).append("\",")
            sb.append("\"candidateCount\":").append(candidateCount).append(',')
            sb.append("\"diagnostic\":")
            if (diagnostic == null) {
                sb.append("null")
            } else {
                sb.append('"').append(escapeJson(diagnostic)).append('"')
            }
            sb.append(",\"providers\":[")
            reports.forEachIndexed { idx, r ->
                if (idx > 0) sb.append(',')
                sb.append('{')
                sb.append("\"method\":\"").append(r.method.name).append("\",")
                sb.append("\"providerId\":\"").append(escapeJson(r.providerId)).append("\",")
                sb.append("\"providerVersion\":\"").append(escapeJson(r.providerVersion)).append("\",")
                sb.append("\"status\":\"").append(r.status.name).append("\",")
                sb.append("\"candidateCount\":").append(r.candidateCount).append(',')
                sb.append("\"durationMillis\":").append(r.durationMillis).append(',')
                sb.append("\"diagnostic\":")
                val repDiag = r.diagnosticMessage
                if (repDiag == null) {
                    sb.append("null")
                } else {
                    sb.append('"').append(escapeJson(repDiag)).append('"')
                }
                sb.append('}')
            }
            sb.append("]}")
            return sb.toString()
        }

        internal fun escapeJson(value: String): String {
            val out = StringBuilder(value.length + 8)
            for (ch in value) {
                when (ch) {
                    '\\' -> out.append("\\\\")
                    '"' -> out.append("\\\"")
                    '\n' -> out.append("\\n")
                    '\r' -> out.append("\\r")
                    '\t' -> out.append("\\t")
                    else -> if (ch.code < 0x20) out.append(' ') else out.append(ch)
                }
            }
            return out.toString()
        }
    }
}
