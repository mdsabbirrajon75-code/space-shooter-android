package com.example.spaceshooter.ui.gl3d

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.Matrix
import android.view.TextureView
import com.example.spaceshooter.data.storage.VisualQuality
import com.example.spaceshooter.game.GameEngine
import com.example.spaceshooter.game.components.GameState
import com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog
import com.example.spaceshooter.game.enemies3d.Enemy3DModelId
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

private data class RenderEnemySnapshot(
    val modelId: Enemy3DModelId,
    val x: Float,
    val y: Float,
    val zDepth: Float,
    val headingYawDeg: Float,
    val bankRollDeg: Float,
    val pitchDeg: Float,
    val spinAngleDeg: Float,
    val enginePulsePhase: Float,
    val thrusterIntensity: Float,
    val hitFlash: Float
)

/**
 * Hardware-accelerated transparent OpenGL ES 2.0 TextureView rendering all active 3D enemy
 * spacecraft with PBR metallic materials, real 3D geometry (LOD0/LOD1), smooth yaw/pitch/bank
 * kinematics, and glowing rear thruster exhaust plumes perfectly aligned with GameEngine coordinates.
 */
class Enemy3DTextureView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {

    private var renderThread: GlRenderThread? = null
    private val stateLock = Any()

    // Double-buffered immutable-value snapshot read by the GL render thread
    private var snapshotEnemies: MutableList<RenderEnemySnapshot> = ArrayList(24)
    private var snapshotWorldWidth: Float = 720f
    private var snapshotWorldHeight: Float = 1280f
    private var snapshotShakeX: Float = 0f
    private var snapshotShakeY: Float = 0f
    private var snapshotVisualQuality: VisualQuality = VisualQuality.HIGH
    private var snapshotGameplayActive: Boolean = false
    private var snapshotHasChanges: Boolean = true

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun syncFromEngine(
        engine: GameEngine,
        gameState: GameState,
        visualQuality: VisualQuality,
        shakeX: Float = 0f,
        shakeY: Float = 0f
    ) {
        val showGameplay = gameState != GameState.MAIN_MENU &&
            gameState != GameState.LEVEL_SELECTION &&
            gameState != GameState.SHIP_SELECTION &&
            gameState != GameState.UPGRADES &&
            gameState != GameState.ACHIEVEMENTS &&
            gameState != GameState.STATISTICS &&
            gameState != GameState.SETTINGS

        synchronized(stateLock) {
            snapshotWorldWidth = engine.worldWidth
            snapshotWorldHeight = engine.worldHeight
            snapshotShakeX = shakeX
            snapshotShakeY = shakeY
            snapshotVisualQuality = visualQuality
            snapshotGameplayActive = showGameplay
            snapshotEnemies.clear()
            if (showGameplay) {
                val enemies = engine.enemyController.enemies
                for (i in enemies.indices) {
                    val e = enemies[i]
                    if (!e.active) continue
                    val flashRatio = (e.damagedFlashTimer / 0.10f).coerceIn(0f, 1f)
                    snapshotEnemies.add(
                        RenderEnemySnapshot(
                            modelId = e.model3dId,
                            x = e.x,
                            y = e.y,
                            zDepth = e.zDepth,
                            headingYawDeg = e.headingYawDeg,
                            bankRollDeg = e.bankRollDeg,
                            pitchDeg = e.pitchDeg,
                            spinAngleDeg = e.spinAngleDeg,
                            enginePulsePhase = e.enginePulsePhase,
                            thrusterIntensity = e.thrusterIntensity,
                            hitFlash = flashRatio * 0.72f
                        )
                    )
                }
            }
            snapshotHasChanges = true
        }
        renderThread?.requestRender()
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        val thread = GlRenderThread(surface, width, height)
        renderThread = thread
        thread.start()
        thread.requestRender()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        renderThread?.updateSize(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        renderThread?.shutdown()
        renderThread = null
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    private inner class GlRenderThread(
        private val surfaceTexture: SurfaceTexture,
        initialWidth: Int,
        initialHeight: Int
    ) : Thread("Enemy3DRenderThread") {

        private val signalLock = Object()
        @Volatile private var running = true
        @Volatile private var renderRequested = true
        private var viewportW = initialWidth.coerceAtLeast(1)
        private var viewportH = initialHeight.coerceAtLeast(1)
        private var sizeDirty = true

        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        private var shader: Enemy3DPbrShader? = null
        private var cache: Enemy3DModelGpuCache? = null

        // Pre-allocated scratch matrices to avoid per-frame GC churn
        private val projMatrix = FloatArray(16)
        private val viewMatrix = FloatArray(16)
        private val vpMatrix = FloatArray(16)
        private val modelMatrix = FloatArray(16)
        private val mvpMatrix = FloatArray(16)
        private val nozzleModelMatrix = FloatArray(16)
        private val nozzleMvpMatrix = FloatArray(16)
        private val localList = ArrayList<RenderEnemySnapshot>(24)

        fun requestRender() {
            synchronized(signalLock) {
                renderRequested = true
                signalLock.notifyAll()
            }
        }

        fun updateSize(w: Int, h: Int) {
            synchronized(signalLock) {
                viewportW = w.coerceAtLeast(1)
                viewportH = h.coerceAtLeast(1)
                sizeDirty = true
                renderRequested = true
                signalLock.notifyAll()
            }
        }

        fun shutdown() {
            running = false
            synchronized(signalLock) {
                signalLock.notifyAll()
            }
            runCatching { join(800L) }
        }

        override fun run() {
            if (!initEgl()) return
            try {
                shader = Enemy3DPbrShader()
                cache = Enemy3DModelGpuCache(context.assets).also { it.warmupAll() }
                configureGlState()

                while (running) {
                    var widthNow = 1
                    var heightNow = 1
                    var needViewport = false
                    synchronized(signalLock) {
                        while (running && !renderRequested) {
                            signalLock.wait(250L)
                        }
                        if (!running) break
                        renderRequested = false
                        widthNow = viewportW
                        heightNow = viewportH
                        needViewport = sizeDirty
                        sizeDirty = false
                    }

                    if (needViewport) {
                        GLES20.glViewport(0, 0, widthNow, heightNow)
                    }

                    var worldW = 720f
                    var worldH = 1280f
                    var curShakeX = 0f
                    var curShakeY = 0f
                    var quality = VisualQuality.HIGH
                    synchronized(stateLock) {
                        worldW = snapshotWorldWidth
                        worldH = snapshotWorldHeight
                        curShakeX = snapshotShakeX
                        curShakeY = snapshotShakeY
                        quality = snapshotVisualQuality
                        localList.clear()
                        localList.addAll(snapshotEnemies)
                        snapshotHasChanges = false
                    }

                    drawFrame(widthNow, heightNow, worldW, worldH, curShakeX, curShakeY, quality, localList)
                    EGL14.eglSwapBuffers(eglDisplay, eglSurface)
                }
            } finally {
                cache?.release()
                shader?.release()
                destroyEgl()
            }
        }

        private fun configureGlState() {
            GLES20.glClearColor(0f, 0f, 0f, 0f)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glDepthFunc(GLES20.GL_LEQUAL)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glCullFace(GLES20.GL_BACK)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        }

        private fun drawFrame(
            widthPx: Int,
            heightPx: Int,
            worldW: Float,
            worldH: Float,
            shakeX: Float,
            shakeY: Float,
            quality: VisualQuality,
            enemies: List<RenderEnemySnapshot>
        ) {
            GLES20.glDepthMask(true)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            if (enemies.isEmpty() || widthPx <= 1 || heightPx <= 1) return

            val sh = shader ?: return
            val gpuCache = cache ?: return

            // Exact screen-space match with SpaceCanvasRenderer's letterbox/aspect fit
            val renderScale = minOf(widthPx.toFloat() / worldW, heightPx.toFloat() / worldH).coerceAtLeast(0.01f)
            val visibleWorldH = heightPx.toFloat() / renderScale
            val fovDeg = 32f
            val tanHalfFov = tan(Math.toRadians(fovDeg * 0.5)).toFloat().coerceAtLeast(0.01f)
            val cameraDist = (visibleWorldH * 0.5f) / tanHalfFov
            val aspect = widthPx.toFloat() / heightPx.toFloat().coerceAtLeast(1f)

            Matrix.perspectiveM(projMatrix, 0, fovDeg, aspect, cameraDist * 0.25f, cameraDist * 2.4f)
            Matrix.setLookAtM(viewMatrix, 0, 0f, 0f, cameraDist, 0f, 0f, 0f, 0f, 1f, 0f)
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            val centerWorldX = worldW * 0.5f - shakeX
            val centerWorldY = worldH * 0.5f - shakeY
            val useLod0 = when (quality) {
                VisualQuality.LOW -> false
                VisualQuality.MEDIUM -> enemies.size <= 7
                VisualQuality.HIGH -> enemies.size <= 11
            }

            // Pass 1: Opaque & PBR metallic aircraft hulls (depth write ON)
            GLES20.glUseProgram(sh.programId)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glDepthMask(true)
            GLES20.glUniform3f(sh.uCameraPos, 0f, 0f, cameraDist)

            for (i in enemies.indices) {
                val e = enemies[i]
                val spec = Enemy3DModelCatalog.specFor(e.modelId)
                val gpuModel = gpuCache.getOrLoadModel(e.modelId) ?: continue
                val mesh = if (useLod0) gpuModel.lod0 else gpuModel.lod1

                val glX = e.x - centerWorldX
                val glY = -(e.y - centerWorldY)
                val glZ = (e.zDepth * 2.6f).coerceIn(-145f, 115f)

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, glX, glY, glZ)
                Matrix.rotateM(modelMatrix, 0, e.headingYawDeg, 0f, 0f, 1f)
                Matrix.rotateM(modelMatrix, 0, 90f + e.pitchDeg, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, e.bankRollDeg, 0f, 0f, 1f)
                when (e.modelId) {
                    Enemy3DModelId.CYBER_DRONE -> {
                        Matrix.rotateM(modelMatrix, 0, sin(Math.toRadians(e.spinAngleDeg.toDouble())).toFloat() * 14f, 0f, 1f, 0f)
                    }
                    Enemy3DModelId.NEBULA_PULSAR -> {
                        Matrix.rotateM(modelMatrix, 0, sin(Math.toRadians(e.spinAngleDeg.toDouble())).toFloat() * 10f, 0f, 0f, 1f)
                    }
                    else -> Unit
                }
                Matrix.scaleM(modelMatrix, 0, spec.worldScale, spec.worldScale, spec.worldScale)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

                GLES20.glUniformMatrix4fv(sh.uMvpMatrix, 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(sh.uModelMatrix, 1, false, modelMatrix, 0)
                GLES20.glUniform3f(
                    sh.uRimColor,
                    spec.accentColor.red,
                    spec.accentColor.green,
                    spec.accentColor.blue
                )
                GLES20.glUniform1f(sh.uPulsePhase, e.enginePulsePhase)
                GLES20.glUniform1f(sh.uHitFlash, e.hitFlash)

                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, gpuModel.textureId)
                GLES20.glUniform1i(sh.uBaseTexture, 0)

                for (pIdx in mesh.primitives.indices) {
                    val prim = mesh.primitives[pIdx]
                    val mat = gpuModel.materials.getOrNull(prim.materialIndex)
                    val base = mat?.baseColor ?: floatArrayOf(0.75f, 0.78f, 0.85f, 1f)
                    val em = mat?.emissive ?: floatArrayOf(0f, 0f, 0f)
                    val metallic = mat?.metallic ?: 0.75f
                    val roughness = mat?.roughness ?: 0.30f
                    val useTex = if (mat?.useBaseColorTexture == true && gpuModel.textureId != 0) 1f else 0f

                    GLES20.glUniform4f(sh.uBaseColor, base[0], base[1], base[2], base[3])
                    GLES20.glUniform1f(sh.uMetallic, metallic)
                    GLES20.glUniform1f(sh.uRoughness, roughness)
                    GLES20.glUniform3f(sh.uEmissive, em[0], em[1], em[2])
                    GLES20.glUniform1f(sh.uUseTexture, useTex)

                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, prim.vertexVbo)
                    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, prim.indexIbo)

                    GLES20.glEnableVertexAttribArray(sh.aPosition)
                    GLES20.glVertexAttribPointer(sh.aPosition, 3, GLES20.GL_FLOAT, false, 32, 0)
                    GLES20.glEnableVertexAttribArray(sh.aNormal)
                    GLES20.glVertexAttribPointer(sh.aNormal, 3, GLES20.GL_FLOAT, false, 32, 12)
                    GLES20.glEnableVertexAttribArray(sh.aTexCoord)
                    GLES20.glVertexAttribPointer(sh.aTexCoord, 2, GLES20.GL_FLOAT, false, 32, 24)

                    GLES20.glDrawElements(GLES20.GL_TRIANGLES, prim.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
                }
            }

            GLES20.glDisableVertexAttribArray(sh.aPosition)
            GLES20.glDisableVertexAttribArray(sh.aNormal)
            GLES20.glDisableVertexAttribArray(sh.aTexCoord)

            // Pass 2: Volumetric 3D engine thruster flames attached to every nozzle (depth test ON, write OFF)
            val (tVbo, tIbo, tIdxCount) = gpuCache.ensureThrusterCone()
            if (tVbo != 0 && tIbo != 0) {
                GLES20.glUseProgram(sh.thrusterProgramId)
                GLES20.glDepthMask(false)
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, tVbo)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, tIbo)
                GLES20.glEnableVertexAttribArray(sh.tPosition)
                GLES20.glVertexAttribPointer(sh.tPosition, 3, GLES20.GL_FLOAT, false, 12, 0)

                for (i in enemies.indices) {
                    val e = enemies[i]
                    val spec = Enemy3DModelCatalog.specFor(e.modelId)
                    val glX = e.x - centerWorldX
                    val glY = -(e.y - centerWorldY)
                    val glZ = (e.zDepth * 2.6f).coerceIn(-145f, 115f)

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, glX, glY, glZ)
                    Matrix.rotateM(modelMatrix, 0, e.headingYawDeg, 0f, 0f, 1f)
                    Matrix.rotateM(modelMatrix, 0, 90f + e.pitchDeg, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, e.bankRollDeg, 0f, 0f, 1f)
                    when (e.modelId) {
                        Enemy3DModelId.CYBER_DRONE -> {
                            Matrix.rotateM(modelMatrix, 0, sin(Math.toRadians(e.spinAngleDeg.toDouble())).toFloat() * 14f, 0f, 1f, 0f)
                        }
                        Enemy3DModelId.NEBULA_PULSAR -> {
                            Matrix.rotateM(modelMatrix, 0, sin(Math.toRadians(e.spinAngleDeg.toDouble())).toFloat() * 10f, 0f, 0f, 1f)
                        }
                        else -> Unit
                    }
                    Matrix.scaleM(modelMatrix, 0, spec.worldScale, spec.worldScale, spec.worldScale)

                    GLES20.glUniform3f(
                        sh.tOuterColor,
                        spec.thrusterOuterColor.red,
                        spec.thrusterOuterColor.green,
                        spec.thrusterOuterColor.blue
                    )
                    GLES20.glUniform3f(
                        sh.tInnerColor,
                        spec.thrusterInnerColor.red,
                        spec.thrusterInnerColor.green,
                        spec.thrusterInnerColor.blue
                    )
                    GLES20.glUniform1f(sh.tIntensity, e.thrusterIntensity)

                    for (nIdx in spec.nozzles.indices) {
                        val nozzle = spec.nozzles[nIdx]
                        val flicker = 1.0f + 0.24f * sin(e.enginePulsePhase + nIdx * 1.4f) +
                            0.12f * cos(e.enginePulsePhase * 1.9f + nIdx)
                        val flameLen = (0.36f + e.thrusterIntensity * 0.22f) * flicker

                        System.arraycopy(modelMatrix, 0, nozzleModelMatrix, 0, 16)
                        Matrix.translateM(nozzleModelMatrix, 0, nozzle.xLocal, nozzle.yLocal, nozzle.zLocal)
                        Matrix.scaleM(nozzleModelMatrix, 0, nozzle.radius, nozzle.radius, flameLen)
                        Matrix.multiplyMM(nozzleMvpMatrix, 0, vpMatrix, 0, nozzleModelMatrix, 0)

                        GLES20.glUniformMatrix4fv(sh.tMvpMatrix, 1, false, nozzleMvpMatrix, 0)
                        GLES20.glDrawElements(GLES20.GL_TRIANGLES, tIdxCount, GLES20.GL_UNSIGNED_SHORT, 0)
                    }
                }

                GLES20.glDisableVertexAttribArray(sh.tPosition)
                GLES20.glDepthMask(true)
                GLES20.glEnable(GLES20.GL_CULL_FACE)
            }

            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        }

        private fun initEgl(): Boolean {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false
            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) return false

            val config = chooseEglConfig(samples = 4) ?: chooseEglConfig(samples = 0) ?: return false

            val ctxAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                EGL14.EGL_NONE
            )
            eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT) return false

            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, surfaceTexture, surfAttribs, 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) return false

            return EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
        }

        private fun chooseEglConfig(samples: Int): EGLConfig? {
            val attribs = if (samples > 0) {
                intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_DEPTH_SIZE, 16,
                    EGL14.EGL_SAMPLE_BUFFERS, 1,
                    EGL14.EGL_SAMPLES, samples,
                    EGL14.EGL_NONE
                )
            } else {
                intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_DEPTH_SIZE, 16,
                    EGL14.EGL_NONE
                )
            }
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            val ok = EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, 1, numConfig, 0)
            return if (ok && numConfig[0] > 0) configs[0] else null
        }

        private fun destroyEgl() {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                }
                if (eglContext != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                }
                EGL14.eglTerminate(eglDisplay)
            }
            eglDisplay = EGL14.EGL_NO_DISPLAY
            eglContext = EGL14.EGL_NO_CONTEXT
            eglSurface = EGL14.EGL_NO_SURFACE
        }
    }
}
