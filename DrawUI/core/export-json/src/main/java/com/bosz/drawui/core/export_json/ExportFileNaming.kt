package com.bosz.drawui.core.export_json

object ExportFileNaming {
    fun sanitizeSegmentToken(
        raw: String,
        fallback: String = "doc",
        maxLength: Int = 48
    ): String {
        val cleaned = buildString {
            for (ch in raw.trim()) {
                when {
                    ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch == '-' || ch == '_' -> append(ch)
                    else -> append('_')
                }
            }
        }
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(maxLength)
            .trim('_')
        return if (cleaned.isEmpty()) fallback else cleaned
    }

    fun imageFileName(
        documentId: String,
        variant: ExportVariantKind,
        batchNumberOneBased: Int,
        uniquenessTag: String? = null
    ): String {
        require(batchNumberOneBased >= 1) { "batchNumberOneBased must be >= 1" }
        val docToken = sanitizeSegmentToken(documentId, fallback = "document")
        val batchPadded = batchNumberOneBased.toString().padStart(3, '0')
        val tagPart = uniquenessTag
            ?.takeIf { it.isNotBlank() }
            ?.let { "_" + sanitizeSegmentToken(it, fallback = "job", maxLength = 32) }
            .orEmpty()
        return "${docToken}${tagPart}_${variant.name}_${batchPadded}.png"
    }

    fun manifestFileName(
        documentId: String,
        uniquenessTag: String? = null
    ): String {
        val docToken = sanitizeSegmentToken(documentId, fallback = "document")
        val tagPart = uniquenessTag
            ?.takeIf { it.isNotBlank() }
            ?.let { "_" + sanitizeSegmentToken(it, fallback = "job", maxLength = 32) }
            .orEmpty()
        return "${docToken}${tagPart}_manifest.json"
    }
}
