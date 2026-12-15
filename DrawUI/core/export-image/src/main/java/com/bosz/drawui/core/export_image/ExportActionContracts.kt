package com.bosz.drawui.core.export_image

import com.bosz.drawui.core.common.AppError
import com.bosz.drawui.core.common.AppResult
import com.bosz.drawui.core.model.ActionRecord
import com.bosz.drawui.core.model.NodeBounds
import com.bosz.drawui.core.model.ScreenGeometry
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PointPx(
    val x: Int,
    val y: Int
)

sealed interface OverlayPrimitive {
    data class NodeHighlight(
        val bounds: NodeBounds,
        val label: String? = null
    ) : OverlayPrimitive

    data class TapPoint(
        val x: Int,
        val y: Int,
        val radiusPx: Int = 22
    ) : OverlayPrimitive

    data class Arrow(
        val startX: Int,
        val startY: Int,
        val endX: Int,
        val endY: Int
    ) : OverlayPrimitive

    data class GesturePath(
        val points: List<PointPx>
    ) : OverlayPrimitive

    data class EmphasisRegion(
        val bounds: NodeBounds
    ) : OverlayPrimitive
}

data class OverlayGeometry(
    val primitives: List<OverlayPrimitive> = emptyList()
) {
    val isEmpty: Boolean
        get() = primitives.isEmpty()

    fun boundingBox(): NodeBounds? {
        var minL = Int.MAX_VALUE
        var minT = Int.MAX_VALUE
        var maxR = Int.MIN_VALUE
        var maxB = Int.MIN_VALUE
        var any = false

        fun includeRect(l: Int, t: Int, r: Int, b: Int) {
            minL = min(minL, min(l, r))
            minT = min(minT, min(t, b))
            maxR = max(maxR, max(l, r))
            maxB = max(maxB, max(t, b))
            any = true
        }

        for (primitive in primitives) {
            when (primitive) {
                is OverlayPrimitive.NodeHighlight -> {
                    if (primitive.bounds.isValid) {
                        includeRect(
                            primitive.bounds.left,
                            primitive.bounds.top,
                            primitive.bounds.right,
                            primitive.bounds.bottom
                        )
                    }
                }
                is OverlayPrimitive.EmphasisRegion -> {
                    if (primitive.bounds.isValid) {
                        includeRect(
                            primitive.bounds.left,
                            primitive.bounds.top,
                            primitive.bounds.right,
                            primitive.bounds.bottom
                        )
                    }
                }
                is OverlayPrimitive.TapPoint -> {
                    val r = primitive.radiusPx.coerceAtLeast(1)
                    includeRect(primitive.x - r, primitive.y - r, primitive.x + r, primitive.y + r)
                }
                is OverlayPrimitive.Arrow -> {
                    includeRect(primitive.startX, primitive.startY, primitive.endX, primitive.endY)
                }
                is OverlayPrimitive.GesturePath -> {
                    if (primitive.points.isNotEmpty()) {
                        for (pt in primitive.points) {
                            includeRect(pt.x, pt.y, pt.x, pt.y)
                        }
                    }
                }
            }
        }
        return if (any) NodeBounds(minL, minT, maxR, maxB) else null
    }
}

data class ActionExportCandidate(
    val action: ActionRecord,
    val screenGeometry: ScreenGeometry,
    val nodeLabel: String? = null,
    val sourceScreenLabel: String? = null,
    val targetScreenLabel: String? = null,
    val beforeAssetAvailable: Boolean = true,
    val afterAssetAvailable: Boolean = true,
    val explicitOverlay: OverlayGeometry? = null
)

enum class ActionRejectionReason {
    BLANK_ACTION_ID,
    DUPLICATE_ACTION_ID,
    MISSING_BEFORE_SNAPSHOT,
    MISSING_AFTER_SNAPSHOT,
    MISSING_BEFORE_ASSET,
    MISSING_AFTER_ASSET,
    INVALID_SCREEN_GEOMETRY,
    INVALID_BEFORE_BOUNDS,
    INVALID_AFTER_BOUNDS,
    INVALID_OVERLAY_JSON,
    INSUFFICIENT_CROP_GEOMETRY
}

data class ActionValidationRejection(
    val actionId: String,
    val sequence: Int,
    val reason: ActionRejectionReason,
    val detail: String
)

data class ValidatedActionForExport(
    val candidate: ActionExportCandidate,
    val resolvedOverlay: OverlayGeometry,
    val cropEligible: Boolean,
    val cropIneligibleReason: String? = null
)

data class ActionExportValidationResult(
    val eligibleActions: List<ValidatedActionForExport>,
    val rejectedActions: List<ActionValidationRejection>
)

data class ExportBatch(
    val batchIndexOneBased: Int,
    val actions: List<ValidatedActionForExport>
) {
    val actionIds: List<String>
        get() = actions.map { it.candidate.action.actionId }
}

data class ExportBatchPlan(
    val fullBatches: List<ExportBatch>,
    val cropBatches: List<ExportBatch>,
    val orderedActionIds: List<String>,
    val cropEligibleActionIds: List<String>,
    val cropSkippedActions: List<ActionValidationRejection>
)

data class CropRegion(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int
        get() = (right - left).coerceAtLeast(0)

    val height: Int
        get() = (bottom - top).coerceAtLeast(0)

    val isValid: Boolean
        get() = right > left && bottom > top
}

data class CropCoordinateTransform(
    val sourceWidth: Int,
    val sourceHeight: Int,
    val cropRegion: CropRegion,
    val outputWidth: Int,
    val outputHeight: Int
) {
    init {
        require(sourceWidth > 0 && sourceHeight > 0) { "Source dimensions must be > 0" }
        require(cropRegion.isValid) { "CropRegion must have positive width and height" }
        require(outputWidth > 0 && outputHeight > 0) { "Output dimensions must be > 0" }
    }

    val scaleX: Double
        get() = outputWidth.toDouble() / cropRegion.width.toDouble()

    val scaleY: Double
        get() = outputHeight.toDouble() / cropRegion.height.toDouble()

    fun mapX(sourceX: Int): Int = ((sourceX - cropRegion.left) * scaleX).roundToInt()

    fun mapY(sourceY: Int): Int = ((sourceY - cropRegion.top) * scaleY).roundToInt()

    fun mapPoint(point: PointPx): PointPx = PointPx(
        x = mapX(point.x),
        y = mapY(point.y)
    )

    fun mapBounds(bounds: NodeBounds): NodeBounds = NodeBounds(
        left = mapX(bounds.left),
        top = mapY(bounds.top),
        right = mapX(bounds.right),
        bottom = mapY(bounds.bottom)
    )

    fun mapOverlay(overlay: OverlayGeometry): OverlayGeometry {
        val avgScale = (scaleX + scaleY) * 0.5
        val mapped = overlay.primitives.map { primitive ->
            when (primitive) {
                is OverlayPrimitive.NodeHighlight -> OverlayPrimitive.NodeHighlight(
                    bounds = mapBounds(primitive.bounds),
                    label = primitive.label
                )
                is OverlayPrimitive.EmphasisRegion -> OverlayPrimitive.EmphasisRegion(
                    bounds = mapBounds(primitive.bounds)
                )
                is OverlayPrimitive.TapPoint -> OverlayPrimitive.TapPoint(
                    x = mapX(primitive.x),
                    y = mapY(primitive.y),
                    radiusPx = (primitive.radiusPx * avgScale).roundToInt().coerceAtLeast(2)
                )
                is OverlayPrimitive.Arrow -> OverlayPrimitive.Arrow(
                    startX = mapX(primitive.startX),
                    startY = mapY(primitive.startY),
                    endX = mapX(primitive.endX),
                    endY = mapY(primitive.endY)
                )
                is OverlayPrimitive.GesturePath -> OverlayPrimitive.GesturePath(
                    points = primitive.points.map(::mapPoint)
                )
            }
        }
        return OverlayGeometry(mapped)
    }
}

private typealias JsonObject = Map<String, Any?>

object OverlayGeometryJsonParser {
    fun parse(jsonText: String): AppResult<OverlayGeometry> {
        return try {
            val parser = SimpleJsonParser(jsonText)
            val root = parser.parseRootObject()
            val primitiveMaps: List<JsonObject> = if (root.containsKey("primitives")) {
                root.reqObjectList("primitives")
            } else {
                listOf(root)
            }
            val primitives = primitiveMaps.map(::parsePrimitive)
            AppResult.Success(OverlayGeometry(primitives))
        } catch (t: Throwable) {
            AppResult.Failure(
                AppError.Validation("Invalid overlayGeometryJson: ${t.message}", cause = t)
            )
        }
    }

    private fun parsePrimitive(obj: Map<String, Any?>): OverlayPrimitive {
        return when (val type = obj.reqString("type").uppercase()) {
            "NODE_HIGHLIGHT" -> OverlayPrimitive.NodeHighlight(
                bounds = parseBounds(obj),
                label = obj.optString("label")
            )
            "EMPHASIS_REGION" -> OverlayPrimitive.EmphasisRegion(
                bounds = parseBounds(obj)
            )
            "TAP_POINT" -> OverlayPrimitive.TapPoint(
                x = obj.reqInt("x"),
                y = obj.reqInt("y"),
                radiusPx = (obj.optInt("radiusPx") ?: 22).coerceAtLeast(1)
            )
            "ARROW" -> OverlayPrimitive.Arrow(
                startX = obj.reqInt("startX"),
                startY = obj.reqInt("startY"),
                endX = obj.reqInt("endX"),
                endY = obj.reqInt("endY")
            )
            "GESTURE_PATH" -> {
                val pts = obj.reqObjectList("points").map { p ->
                    PointPx(x = p.reqInt("x"), y = p.reqInt("y"))
                }
                if (pts.size < 2) {
                    throw IllegalArgumentException("GESTURE_PATH requires at least 2 points")
                }
                OverlayPrimitive.GesturePath(pts)
            }
            else -> throw IllegalArgumentException("Unsupported overlay primitive type: $type")
        }
    }

    private fun parseBounds(obj: Map<String, Any?>): NodeBounds {
        val bounds = NodeBounds(
            left = obj.reqInt("left"),
            top = obj.reqInt("top"),
            right = obj.reqInt("right"),
            bottom = obj.reqInt("bottom")
        )
        require(bounds.isValid) { "Overlay bounds invalid: $bounds" }
        return bounds
    }

    private fun Map<String, Any?>.reqString(key: String): String =
        (this[key] as? String) ?: throw IllegalArgumentException("Missing string '$key'")

    private fun Map<String, Any?>.optString(key: String): String? {
        val v = this[key] ?: return null
        return (v as? String) ?: throw IllegalArgumentException("Field '$key' must be string")
    }

    private fun Map<String, Any?>.reqInt(key: String): Int {
        val v = this[key]
        return when (v) {
            is Long -> v.toInt()
            is Double -> v.roundToInt()
            else -> throw IllegalArgumentException("Missing numeric '$key'")
        }
    }

    private fun Map<String, Any?>.optInt(key: String): Int? {
        val v = this[key] ?: return null
        return when (v) {
            is Long -> v.toInt()
            is Double -> v.roundToInt()
            else -> throw IllegalArgumentException("Field '$key' must be numeric")
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.reqObjectList(key: String): List<JsonObject> {
        val raw = (this[key] as? List<*>) ?: throw IllegalArgumentException("Missing array '$key'")
        return raw.map { item ->
            (item as? Map<String, Any?>) ?: throw IllegalArgumentException("Non-object item in '$key'")
        }
    }

    private class SimpleJsonParser(private val src: String) {
        private var pos: Int = 0

        fun parseRootObject(): Map<String, Any?> {
            skipWs()
            val obj = parseObject()
            skipWs()
            if (pos != src.length) throw IllegalArgumentException("Trailing content at index $pos")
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
                else -> throw IllegalArgumentException("Unexpected char '${src[pos]}' at $pos")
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
                map[key] = parseValue()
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
            val out = ArrayList<Any?>()
            if (peek(']')) {
                pos++
                return out
            }
            while (true) {
                out.add(parseValue())
                skipWs()
                if (peek(',')) {
                    pos++
                } else {
                    expect(']')
                    break
                }
            }
            return out
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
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
                                if (pos + 4 > src.length) throw IllegalArgumentException("Bad unicode escape")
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
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Any {
            val start = pos
            if (peek('-')) pos++
            var digits = false
            while (pos < src.length && src[pos] in '0'..'9') {
                pos++
                digits = true
            }
            if (!digits) throw IllegalArgumentException("Invalid number at $start")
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
            val tok = src.substring(start, pos)
            return if (isFloat) tok.toDouble() else tok.toLong()
        }

        private fun parseLiteral(lit: String, value: Any?): Any? {
            if (!src.startsWith(lit, pos)) throw IllegalArgumentException("Expected '$lit' at $pos")
            pos += lit.length
            return value
        }

        private fun expect(ch: Char) {
            if (pos >= src.length || src[pos] != ch) throw IllegalArgumentException("Expected '$ch' at $pos")
            pos++
        }

        private fun peek(ch: Char): Boolean = pos < src.length && src[pos] == ch

        private fun skipWs() {
            while (pos < src.length && src[pos] in " \t\r\n") pos++
        }
    }
}
