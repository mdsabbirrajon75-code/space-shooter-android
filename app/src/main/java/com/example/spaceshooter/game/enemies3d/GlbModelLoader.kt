package com.example.spaceshooter.game.enemies3d

import java.nio.ByteBuffer
import java.nio.ByteOrder

data class GlbMaterialDesc(
    val name: String,
    val baseColor: FloatArray,
    val metallic: Float,
    val roughness: Float,
    val emissive: FloatArray,
    val useBaseColorTexture: Boolean
)

data class GlbPrimitiveData(
    val positions: FloatArray,
    val normals: FloatArray,
    val texCoords: FloatArray,
    val indices: ShortArray,
    val materialIndex: Int,
    val vertexCount: Int,
    val indexCount: Int
)

data class GlbLodMesh(
    val name: String,
    val primitives: List<GlbPrimitiveData>,
    val triangleCount: Int
)

data class GlbModelData(
    val lod0: GlbLodMesh,
    val lod1: GlbLodMesh,
    val materials: List<GlbMaterialDesc>,
    val embeddedPngBytes: ByteArray?
)

/**
 * Dependency-free binary glTF 2.0 (.glb) parser running identically on Android and pure JVM unit tests.
 * Reads LOD0/LOD1 meshes, POSITION/NORMAL/TEXCOORD_0/INDICES, PBR material factors, and embedded PNG texture.
 */
object GlbModelLoader {

    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942 // "BIN\0"

    fun parse(glbBytes: ByteArray): GlbModelData {
        require(glbBytes.size >= 28) { "GLB too small (${glbBytes.size} bytes)" }
        val buf = ByteBuffer.wrap(glbBytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        val version = buf.int
        val totalLen = buf.int
        require(magic == GLB_MAGIC) { "Invalid GLB magic: 0x${magic.toString(16)}" }
        require(version == 2) { "Unsupported glTF version: $version" }
        require(totalLen <= glbBytes.size) { "Truncated GLB ($totalLen vs ${glbBytes.size})" }

        var jsonText: String? = null
        var binOffset = -1
        var binLen = 0

        while (buf.position() + 8 <= totalLen) {
            val chunkLen = buf.int
            val chunkType = buf.int
            val payloadPos = buf.position()
            require(payloadPos + chunkLen <= totalLen) { "GLB chunk exceeds file length" }
            when (chunkType) {
                CHUNK_JSON -> {
                    jsonText = String(glbBytes, payloadPos, chunkLen, Charsets.UTF_8)
                }
                CHUNK_BIN -> {
                    binOffset = payloadPos
                    binLen = chunkLen
                }
            }
            buf.position(payloadPos + chunkLen)
        }

        val root = MinimalJson.parseObject(
            requireNotNull(jsonText) { "Missing JSON chunk in GLB" }
        )
        require(binOffset >= 0 && binLen > 0) { "Missing BIN chunk in GLB" }

        val bufferViews = root.arr("bufferViews").map { it.asObj() }
        val accessors = root.arr("accessors").map { it.asObj() }
        val materials = root.arr("materials").map { matObj ->
            val m = matObj.asObj()
            val pbr = m.obj("pbrMetallicRoughness")
            val baseCol = pbr.floatList("baseColorFactor", floatArrayOf(1f, 1f, 1f, 1f), 4)
            val emissive = m.floatList("emissiveFactor", floatArrayOf(0f, 0f, 0f), 3)
            GlbMaterialDesc(
                name = m.str("name", "Mat"),
                baseColor = baseCol,
                metallic = pbr.float("metallicFactor", 0.7f),
                roughness = pbr.float("roughnessFactor", 0.35f),
                emissive = emissive,
                useBaseColorTexture = pbr.has("baseColorTexture")
            )
        }

        val images = root.arr("images")
        val pngBytes: ByteArray? = if (images.isNotEmpty()) {
            val imgBvIdx = images[0].asObj().int("bufferView", -1)
            if (imgBvIdx in bufferViews.indices) {
                val bv = bufferViews[imgBvIdx]
                val off = binOffset + bv.int("byteOffset", 0)
                val len = bv.int("byteLength", 0)
                if (off >= binOffset && off + len <= binOffset + binLen && len > 0) {
                    glbBytes.copyOfRange(off, off + len)
                } else null
            } else null
        } else null

        val binBuf = ByteBuffer.wrap(glbBytes, binOffset, binLen).slice().order(ByteOrder.LITTLE_ENDIAN)

        fun readFloatAccessor(accIdx: Int, floatsPerElem: Int): FloatArray {
            val acc = accessors[accIdx]
            val count = acc.int("count", 0)
            val bv = bufferViews[acc.int("bufferView", 0)]
            val baseOff = bv.int("byteOffset", 0) + acc.int("byteOffset", 0)
            val out = FloatArray(count * floatsPerElem)
            val slice = binBuf.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            slice.position(baseOff)
            for (i in out.indices) {
                out[i] = slice.float
            }
            return out
        }

        fun readShortIndices(accIdx: Int): ShortArray {
            val acc = accessors[accIdx]
            val count = acc.int("count", 0)
            val compType = acc.int("componentType", 5123)
            val bv = bufferViews[acc.int("bufferView", 0)]
            val baseOff = bv.int("byteOffset", 0) + acc.int("byteOffset", 0)
            val out = ShortArray(count)
            val slice = binBuf.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            slice.position(baseOff)
            if (compType == 5123 || compType == 5122) {
                for (i in 0 until count) out[i] = slice.short
            } else {
                for (i in 0 until count) out[i] = slice.int.toShort()
            }
            return out
        }

        val meshesJson = root.arr("meshes").map { it.asObj() }
        require(meshesJson.isNotEmpty()) { "No meshes found in GLB" }

        fun buildLodMesh(meshObj: JsonMap): GlbLodMesh {
            val prims = meshObj.arr("primitives").map { pVal ->
                val p = pVal.asObj()
                val attrs = p.obj("attributes")
                val pos = readFloatAccessor(attrs.int("POSITION", 0), 3)
                val norm = readFloatAccessor(attrs.int("NORMAL", 1), 3)
                val uv = readFloatAccessor(attrs.int("TEXCOORD_0", 2), 2)
                val idx = readShortIndices(p.int("indices", 3))
                GlbPrimitiveData(
                    positions = pos,
                    normals = norm,
                    texCoords = uv,
                    indices = idx,
                    materialIndex = p.int("material", 0),
                    vertexCount = pos.size / 3,
                    indexCount = idx.size
                )
            }
            val totalTris = prims.sumOf { it.indexCount / 3 }
            return GlbLodMesh(
                name = meshObj.str("name", "Mesh"),
                primitives = prims,
                triangleCount = totalTris
            )
        }

        val lod0 = buildLodMesh(meshesJson[0])
        val lod1 = if (meshesJson.size >= 2) buildLodMesh(meshesJson[1]) else lod0
        return GlbModelData(
            lod0 = lod0,
            lod1 = lod1,
            materials = materials,
            embeddedPngBytes = pngBytes
        )
    }
}

private class JsonMap(private val map: Map<String, Any?>) {
    fun has(key: String): Boolean = map.containsKey(key) && map[key] != null
    fun str(key: String, default: String): String = (map[key] as? String) ?: default
    fun int(key: String, default: Int): Int = (map[key] as? Number)?.toInt() ?: default
    fun float(key: String, default: Float): Float = (map[key] as? Number)?.toFloat() ?: default

    @Suppress("UNCHECKED_CAST")
    fun obj(key: String): JsonMap = JsonMap((map[key] as? Map<String, Any?>) ?: emptyMap())

    @Suppress("UNCHECKED_CAST")
    fun arr(key: String): List<Any?> = (map[key] as? List<Any?>) ?: emptyList()

    fun floatList(key: String, default: FloatArray, expectedSize: Int): FloatArray {
        val raw = map[key] as? List<*> ?: return default
        if (raw.size < expectedSize) return default
        val out = FloatArray(expectedSize)
        for (i in 0 until expectedSize) {
            out[i] = (raw[i] as? Number)?.toFloat() ?: default[i]
        }
        return out
    }
}

@Suppress("UNCHECKED_CAST")
private fun Any?.asObj(): JsonMap = JsonMap((this as? Map<String, Any?>) ?: emptyMap())

private object MinimalJson {
    fun parseObject(src: String): JsonMap = Parser(src).parseValue().asObj()

    private class Parser(private val s: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= s.length) return null
            return when (val ch = s[pos]) {
                '{' -> parseObj()
                '[' -> parseArr()
                '"' -> parseStr()
                't', 'f' -> parseBool()
                'n' -> {
                    pos += 4
                    null
                }
                else -> parseNum()
            }
        }

        private fun parseObj(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return map
            }
            while (pos < s.length) {
                skipWs()
                val key = parseStr()
                skipWs()
                if (pos < s.length && s[pos] == ':') pos++
                val v = parseValue()
                map[key] = v
                skipWs()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                } else {
                    if (pos < s.length && s[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArr(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return list
            }
            while (pos < s.length) {
                list.add(parseValue())
                skipWs()
                if (pos < s.length && s[pos] == ',') {
                    pos++
                } else {
                    if (pos < s.length && s[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseStr(): String {
            if (s[pos] == '"') pos++
            val sb = StringBuilder()
            while (pos < s.length) {
                val c = s[pos++]
                if (c == '"') break
                if (c == '\\' && pos < s.length) {
                    val esc = s[pos++]
                    when (esc) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> if (pos + 4 <= s.length) {
                            sb.append(s.substring(pos, pos + 4).toInt(16).toChar())
                            pos += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseBool(): Boolean {
            return if (s.startsWith("true", pos)) {
                pos += 4
                true
            } else {
                pos += 5
                false
            }
        }

        private fun parseNum(): Double {
            val start = pos
            while (pos < s.length) {
                val c = s[pos]
                if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++
                } else break
            }
            return s.substring(start, pos).toDoubleOrNull() ?: 0.0
        }

        private fun skipWs() {
            while (pos < s.length && s[pos] <= ' ') pos++
        }
    }
}
