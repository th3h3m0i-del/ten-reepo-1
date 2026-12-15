package com.bosz.drawui.core.export_json

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.filesystem.LocalAssetFileStore
import com.bosz.drawui.core.filesystem.StoredFileReceipt
import com.bosz.drawui.core.model.AssetCategory
import java.nio.charset.StandardCharsets

private typealias JsonObject = Map<String, Any?>

object ExportManifestJsonCodec {
    fun encode(manifest: ExportManifest): String {
        val sb = StringBuilder(1024)
        sb.append("{\n")
        appendIntField(sb, 1, "schemaVersion", manifest.schemaVersion, trailingComma = true)
        appendStringField(sb, 1, "exportJobId", manifest.exportJobId, trailingComma = true)
        appendStringField(sb, 1, "renderEngineVersion", manifest.renderEngineVersion, trailingComma = true)
        appendLongField(sb, 1, "createdAtEpochMillis", manifest.createdAtEpochMillis, trailingComma = true)
        appendStringField(sb, 1, "overallStatus", manifest.overallStatus.name, trailingComma = true)

        sb.append("  \"source\": {\n")
        appendStringField(sb, 2, "kind", manifest.source.kind.name, trailingComma = true)
        appendStringField(sb, 2, "workspaceId", manifest.source.workspaceId, trailingComma = true)
        appendStringField(sb, 2, "documentId", manifest.source.documentId, trailingComma = true)
        appendNullableStringField(sb, 2, "revisionId", manifest.source.revisionId, trailingComma = true)
        appendNullableIntField(sb, 2, "revisionNumber", manifest.source.revisionNumber, trailingComma = true)
        appendNullableStringField(sb, 2, "sessionId", manifest.source.sessionId, trailingComma = false)
        sb.append("  },\n")

        sb.append("  \"actionIds\": ")
        appendStringArrayInline(sb, manifest.actionIds)
        sb.append(",\n")

        sb.append("  \"fullImages\": ")
        appendArtifactArray(sb, manifest.fullImages)
        sb.append(",\n")

        sb.append("  \"cropImages\": ")
        appendArtifactArray(sb, manifest.cropImages)
        sb.append(",\n")

        sb.append("  \"rejectedActions\": ")
        appendRejectedArray(sb, manifest.rejectedActions)
        sb.append("\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun decode(jsonText: String): AppResult<ExportManifest> {
        return try {
            val parser = MiniJsonParser(jsonText)
            val root = parser.parseRootObject()
            val schemaVersion = root.reqInt("schemaVersion")
            val exportJobId = root.reqString("exportJobId")
            val renderEngineVersion = root.reqString("renderEngineVersion")
            val createdAt = root.reqLong("createdAtEpochMillis")
            val overallStatus = ExportPartStatus.valueOf(root.reqString("overallStatus"))

            val srcObj = root.reqObject("source")
            val source = ExportSourceReference(
                kind = ExportSourceKind.valueOf(srcObj.reqString("kind")),
                workspaceId = srcObj.reqString("workspaceId"),
                documentId = srcObj.reqString("documentId"),
                revisionId = srcObj.optString("revisionId"),
                revisionNumber = srcObj.optInt("revisionNumber"),
                sessionId = srcObj.optString("sessionId")
            )

            val actionIds = root.reqStringList("actionIds")
            val fullImages = root.reqObjectList("fullImages").map(::parseArtifactEntry)
            val cropImages = root.reqObjectList("cropImages").map(::parseArtifactEntry)
            val rejectedActions = root.reqObjectList("rejectedActions").map { obj ->
                ExportRejectedActionEntry(
                    actionId = obj.reqString("actionId"),
                    sequence = obj.reqInt("sequence"),
                    reasonCode = obj.reqString("reasonCode"),
                    message = obj.reqString("message")
                )
            }

            AppResult.Success(
                ExportManifest(
                    schemaVersion = schemaVersion,
                    exportJobId = exportJobId,
                    renderEngineVersion = renderEngineVersion,
                    createdAtEpochMillis = createdAt,
                    overallStatus = overallStatus,
                    source = source,
                    actionIds = actionIds,
                    fullImages = fullImages,
                    cropImages = cropImages,
                    rejectedActions = rejectedActions
                )
            )
        } catch (e: IllegalArgumentException) {
            AppResult.Failure(AppError.Validation("Invalid export manifest JSON: ${e.message}", cause = e))
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Validation("Failed to decode export manifest JSON: ${t.message}", cause = t))
        }
    }

    private fun parseArtifactEntry(obj: Map<String, Any?>): ExportArtifactFileEntry =
        ExportArtifactFileEntry(
            variant = ExportVariantKind.valueOf(obj.reqString("variant")),
            batchIndex = obj.reqInt("batchIndex"),
            fileName = obj.reqString("fileName"),
            relativePath = obj.reqString("relativePath"),
            widthPx = obj.reqInt("widthPx"),
            heightPx = obj.reqInt("heightPx"),
            sizeBytes = obj.reqLong("sizeBytes"),
            sha256 = obj.reqString("sha256"),
            actionIds = obj.reqStringList("actionIds"),
            status = ExportPartStatus.valueOf(obj.reqString("status"))
        )

    private fun appendIndent(sb: StringBuilder, depth: Int) {
        repeat(depth) { sb.append("  ") }
    }

    private fun appendStringField(
        sb: StringBuilder,
        depth: Int,
        key: String,
        value: String,
        trailingComma: Boolean
    ) {
        appendIndent(sb, depth)
        sb.append(quote(key)).append(": ").append(quote(value))
        if (trailingComma) sb.append(',')
        sb.append('\n')
    }

    private fun appendNullableStringField(
        sb: StringBuilder,
        depth: Int,
        key: String,
        value: String?,
        trailingComma: Boolean
    ) {
        appendIndent(sb, depth)
        sb.append(quote(key)).append(": ")
        if (value == null) sb.append("null") else sb.append(quote(value))
        if (trailingComma) sb.append(',')
        sb.append('\n')
    }

    private fun appendIntField(
        sb: StringBuilder,
        depth: Int,
        key: String,
        value: Int,
        trailingComma: Boolean
    ) {
        appendIndent(sb, depth)
        sb.append(quote(key)).append(": ").append(value)
        if (trailingComma) sb.append(',')
        sb.append('\n')
    }

    private fun appendNullableIntField(
        sb: StringBuilder,
        depth: Int,
        key: String,
        value: Int?,
        trailingComma: Boolean
    ) {
        appendIndent(sb, depth)
        sb.append(quote(key)).append(": ").append(value?.toString() ?: "null")
        if (trailingComma) sb.append(',')
        sb.append('\n')
    }

    private fun appendLongField(
        sb: StringBuilder,
        depth: Int,
        key: String,
        value: Long,
        trailingComma: Boolean
    ) {
        appendIndent(sb, depth)
        sb.append(quote(key)).append(": ").append(value)
        if (trailingComma) sb.append(',')
        sb.append('\n')
    }

    private fun appendStringArrayInline(sb: StringBuilder, items: List<String>) {
        sb.append('[')
        items.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(", ")
            sb.append(quote(item))
        }
        sb.append(']')
    }

    private fun appendArtifactArray(sb: StringBuilder, entries: List<ExportArtifactFileEntry>) {
        if (entries.isEmpty()) {
            sb.append("[]")
            return
        }
        sb.append("[\n")
        entries.forEachIndexed { idx, entry ->
            sb.append("    {\n")
            appendStringField(sb, 3, "variant", entry.variant.name, trailingComma = true)
            appendIntField(sb, 3, "batchIndex", entry.batchIndex, trailingComma = true)
            appendStringField(sb, 3, "fileName", entry.fileName, trailingComma = true)
            appendStringField(sb, 3, "relativePath", entry.relativePath, trailingComma = true)
            appendIntField(sb, 3, "widthPx", entry.widthPx, trailingComma = true)
            appendIntField(sb, 3, "heightPx", entry.heightPx, trailingComma = true)
            appendLongField(sb, 3, "sizeBytes", entry.sizeBytes, trailingComma = true)
            appendStringField(sb, 3, "sha256", entry.sha256, trailingComma = true)
            appendIndent(sb, 3)
            sb.append("\"actionIds\": ")
            appendStringArrayInline(sb, entry.actionIds)
            sb.append(",\n")
            appendStringField(sb, 3, "status", entry.status.name, trailingComma = false)
            sb.append("    }")
            if (idx < entries.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ]")
    }

    private fun appendRejectedArray(sb: StringBuilder, entries: List<ExportRejectedActionEntry>) {
        if (entries.isEmpty()) {
            sb.append("[]")
            return
        }
        sb.append("[\n")
        entries.forEachIndexed { idx, entry ->
            sb.append("    {\n")
            appendStringField(sb, 3, "actionId", entry.actionId, trailingComma = true)
            appendIntField(sb, 3, "sequence", entry.sequence, trailingComma = true)
            appendStringField(sb, 3, "reasonCode", entry.reasonCode, trailingComma = true)
            appendStringField(sb, 3, "message", entry.message, trailingComma = false)
            sb.append("    }")
            if (idx < entries.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append("  ]")
    }

    internal fun quote(value: String): String {
        val out = StringBuilder(value.length + 2)
        out.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        out.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        out.append(ch)
                    }
                }
            }
        }
        out.append('"')
        return out.toString()
    }

    private fun Map<String, Any?>.reqString(key: String): String =
        (this[key] as? String) ?: throw IllegalArgumentException("Missing or non-string field '$key'")

    private fun Map<String, Any?>.optString(key: String): String? {
        val v = this[key] ?: return null
        return (v as? String) ?: throw IllegalArgumentException("Field '$key' must be string or null")
    }

    private fun Map<String, Any?>.reqLong(key: String): Long {
        val v = this[key]
        return (v as? Long) ?: throw IllegalArgumentException("Missing or non-integer field '$key'")
    }

    private fun Map<String, Any?>.reqInt(key: String): Int = reqLong(key).toInt()

    private fun Map<String, Any?>.optInt(key: String): Int? {
        val v = this[key] ?: return null
        return (v as? Long)?.toInt() ?: throw IllegalArgumentException("Field '$key' must be int or null")
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.reqObject(key: String): Map<String, Any?> =
        (this[key] as? Map<String, Any?>) ?: throw IllegalArgumentException("Missing or non-object field '$key'")

    private fun Map<String, Any?>.reqStringList(key: String): List<String> {
        val raw = (this[key] as? List<*>) ?: throw IllegalArgumentException("Missing or non-array field '$key'")
        return raw.map { item ->
            (item as? String) ?: throw IllegalArgumentException("Non-string element in array '$key'")
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.reqObjectList(key: String): List<JsonObject> {
        val raw = (this[key] as? List<*>) ?: throw IllegalArgumentException("Missing or non-array field '$key'")
        return raw.map { item ->
            (item as? Map<String, Any?>) ?: throw IllegalArgumentException("Non-object element in array '$key'")
        }
    }

    private class MiniJsonParser(private val src: String) {
        private var pos: Int = 0

        fun parseRootObject(): Map<String, Any?> {
            skipWs()
            val obj = parseObject()
            skipWs()
            if (pos != src.length) {
                throw IllegalArgumentException("Unexpected trailing content at index $pos")
            }
            return obj
        }

        private fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected token '${src[pos]}' at index $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWs()
            val map = LinkedHashMap<String, Any?>()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWs()
                if (peek(',')) {
                    pos++
                } else {
                    expect('}')
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWs()
            val list = ArrayList<Any?>()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWs()
                if (peek(',')) {
                    pos++
                } else {
                    expect(']')
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Incomplete unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> throw IllegalArgumentException("Unknown escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string literal")
        }

        private fun parseNumber(): Any {
            val start = pos
            if (peek('-')) pos++
            var hasDigits = false
            while (pos < src.length && src[pos] in '0'..'9') {
                pos++
                hasDigits = true
            }
            if (!hasDigits) throw IllegalArgumentException("Invalid number at index $start")
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun parseLiteral(expected: String, value: Any?): Any? {
            if (!src.startsWith(expected, pos)) {
                throw IllegalArgumentException("Expected '$expected' at index $pos")
            }
            pos += expected.length
            return value
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) {
                throw IllegalArgumentException("Expected '$ch' at index $pos")
            }
            pos++
        }

        private fun peek(ch: Char): Boolean = pos < src.length && src[pos] == ch

        private fun skipWs() {
            while (pos < src.length && src[pos] in " \t\r\n") {
                pos++
            }
        }
    }
}

class ExportManifestWriter(
    private val fileStore: LocalAssetFileStore
) {
    suspend fun writeManifest(
        manifest: ExportManifest,
        fileName: String,
        immutable: Boolean = true
    ): AppResult<StoredFileReceipt> {
        val encoded = ExportManifestJsonCodec.encode(manifest)
        val bytes = encoded.toByteArray(StandardCharsets.UTF_8)
        return fileStore.writeAtomic(
            workspaceId = manifest.source.workspaceId,
            categoryDir = AssetCategory.MANIFESTS.dirName,
            fileName = fileName,
            bytes = bytes,
            immutable = immutable
        )
    }

    suspend fun readVerifiedManifest(
        relativePath: String,
        expectedSha256: String
    ): AppResult<ExportManifest> {
        return when (val bytesRes = fileStore.readVerified(relativePath, expectedSha256)) {
            is AppResult.Failure -> bytesRes
            is AppResult.Success -> ExportManifestJsonCodec.decode(
                String(bytesRes.value, StandardCharsets.UTF_8)
            )
        }
    }
}
