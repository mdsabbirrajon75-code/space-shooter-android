package com.example.spaceshooter.ui.gl3d

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog
import com.example.spaceshooter.game.enemies3d.Enemy3DModelId
import com.example.spaceshooter.game.enemies3d.GlbLodMesh
import com.example.spaceshooter.game.enemies3d.GlbMaterialDesc
import com.example.spaceshooter.game.enemies3d.GlbModelData
import com.example.spaceshooter.game.enemies3d.GlbModelLoader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin

class GpuPrimitiveBuffers(
    val vertexVbo: Int,
    val indexIbo: Int,
    val indexCount: Int,
    val materialIndex: Int
)

class GpuLodMesh(
    val primitives: List<GpuPrimitiveBuffers>
)

class GpuEnemyModel(
    val modelId: Enemy3DModelId,
    val lod0: GpuLodMesh,
    val lod1: GpuLodMesh,
    val materials: List<GlbMaterialDesc>,
    val textureId: Int
)

/**
 * Uploads parsed .glb LOD0/LOD1 meshes and embedded PNG hull textures into OpenGL ES VBO/IBO memory
 * once per GL context so frame rendering performs zero allocations or disk I/O.
 */
class Enemy3DModelGpuCache(
    private val assets: AssetManager
) {
    private val models = HashMap<Enemy3DModelId, GpuEnemyModel>(12)
    private var thrusterVbo: Int = 0
    private var thrusterIbo: Int = 0
    private var thrusterIndexCount: Int = 0

    fun getOrLoadModel(modelId: Enemy3DModelId): GpuEnemyModel? {
        models[modelId]?.let { return it }
        val spec = Enemy3DModelCatalog.specFor(modelId)
        val parsed: GlbModelData = runCatching {
            assets.open(spec.assetPath).use { stream ->
                GlbModelLoader.parse(stream.readBytes())
            }
        }.getOrNull() ?: return null

        val texId = uploadEmbeddedTexture(parsed.embeddedPngBytes)
        val gpuModel = GpuEnemyModel(
            modelId = modelId,
            lod0 = uploadLod(parsed.lod0),
            lod1 = uploadLod(parsed.lod1),
            materials = parsed.materials,
            textureId = texId
        )
        models[modelId] = gpuModel
        return gpuModel
    }

    fun warmupAll() {
        for (spec in Enemy3DModelCatalog.allSpecs) {
            getOrLoadModel(spec.modelId)
        }
        ensureThrusterCone()
    }

    fun ensureThrusterCone(): Triple<Int, Int, Int> {
        if (thrusterVbo != 0 && thrusterIbo != 0) {
            return Triple(thrusterVbo, thrusterIbo, thrusterIndexCount)
        }
        val segs = 12
        // Apex ring + tip
        val verts = FloatArray((segs * 2) * 3)
        val indices = ShortArray(segs * 6)
        var vi = 0
        for (i in 0 until segs) {
            val a = i * (Math.PI.toFloat() * 2f / segs)
            val c = cos(a)
            val s = sin(a)
            // Nozzle mouth at z = 0 (radius 1.0)
            verts[vi++] = c
            verts[vi++] = s
            verts[vi++] = 0f
            // Exhaust tip at z = -1.0 (tapered radius 0.08)
            verts[vi++] = c * 0.08f
            verts[vi++] = s * 0.08f
            verts[vi++] = -1f
        }
        var ii = 0
        for (i in 0 until segs) {
            val next = (i + 1) % segs
            val b0 = (i * 2).toShort()
            val t0 = (i * 2 + 1).toShort()
            val b1 = (next * 2).toShort()
            val t1 = (next * 2 + 1).toShort()
            indices[ii++] = b0
            indices[ii++] = b1
            indices[ii++] = t1
            indices[ii++] = b0
            indices[ii++] = t1
            indices[ii++] = t0
        }

        val vboIds = IntArray(1)
        val iboIds = IntArray(1)
        GLES20.glGenBuffers(1, vboIds, 0)
        GLES20.glGenBuffers(1, iboIds, 0)
        thrusterVbo = vboIds[0]
        thrusterIbo = iboIds[0]
        thrusterIndexCount = indices.size

        val vBuf = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vBuf.put(verts).position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, thrusterVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, verts.size * 4, vBuf, GLES20.GL_STATIC_DRAW)

        val iBuf = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        iBuf.put(indices).position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, thrusterIbo)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        return Triple(thrusterVbo, thrusterIbo, thrusterIndexCount)
    }

    private fun uploadLod(lod: GlbLodMesh): GpuLodMesh {
        val prims = lod.primitives.map { prim ->
            val vCount = prim.vertexCount
            // Interleaved float stride: pos(3) + norm(3) + uv(2) = 8 floats = 32 bytes
            val interleaved = FloatArray(vCount * 8)
            var outIdx = 0
            for (i in 0 until vCount) {
                val p3 = i * 3
                val u2 = i * 2
                interleaved[outIdx++] = prim.positions[p3]
                interleaved[outIdx++] = prim.positions[p3 + 1]
                interleaved[outIdx++] = prim.positions[p3 + 2]
                interleaved[outIdx++] = prim.normals[p3]
                interleaved[outIdx++] = prim.normals[p3 + 1]
                interleaved[outIdx++] = prim.normals[p3 + 2]
                interleaved[outIdx++] = prim.texCoords[u2]
                interleaved[outIdx++] = prim.texCoords[u2 + 1]
            }

            val ids = IntArray(2)
            GLES20.glGenBuffers(2, ids, 0)
            val vbo = ids[0]
            val ibo = ids[1]

            val vBuf = ByteBuffer.allocateDirect(interleaved.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            vBuf.put(interleaved).position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, interleaved.size * 4, vBuf, GLES20.GL_STATIC_DRAW)

            val iBuf = ByteBuffer.allocateDirect(prim.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
            iBuf.put(prim.indices).position(0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo)
            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, prim.indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)

            GpuPrimitiveBuffers(
                vertexVbo = vbo,
                indexIbo = ibo,
                indexCount = prim.indexCount,
                materialIndex = prim.materialIndex
            )
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        return GpuLodMesh(prims)
    }

    private fun uploadEmbeddedTexture(pngBytes: ByteArray?): Int {
        if (pngBytes == null || pngBytes.isEmpty()) return 0
        val bmp = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size) ?: return 0
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        val texId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        bmp.recycle()
        return texId
    }

    fun release() {
        val bufIds = ArrayList<Int>()
        val texIds = ArrayList<Int>()
        for (model in models.values) {
            if (model.textureId != 0) texIds.add(model.textureId)
            for (p in model.lod0.primitives) {
                bufIds.add(p.vertexVbo)
                bufIds.add(p.indexIbo)
            }
            for (p in model.lod1.primitives) {
                bufIds.add(p.vertexVbo)
                bufIds.add(p.indexIbo)
            }
        }
        if (thrusterVbo != 0) bufIds.add(thrusterVbo)
        if (thrusterIbo != 0) bufIds.add(thrusterIbo)
        if (bufIds.isNotEmpty()) {
            val arr = bufIds.toIntArray()
            GLES20.glDeleteBuffers(arr.size, arr, 0)
        }
        if (texIds.isNotEmpty()) {
            val arr = texIds.toIntArray()
            GLES20.glDeleteTextures(arr.size, arr, 0)
        }
        models.clear()
        thrusterVbo = 0
        thrusterIbo = 0
    }
}
