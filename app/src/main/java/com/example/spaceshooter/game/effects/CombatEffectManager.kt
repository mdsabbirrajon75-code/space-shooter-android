package com.example.spaceshooter.game.effects

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.data.storage.VisualQuality
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var radius: Float = 3f,
    var life: Float = 0f,
    var maxLife: Float = 0.5f,
    var color: Color = Color.White,
    var active: Boolean = false
)

data class ShockwaveRing(
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 10f,
    var maxRadius: Float = 120f,
    var life: Float = 0f,
    var maxLife: Float = 0.45f,
    var color: Color = Color.Cyan,
    var active: Boolean = false
)

data class FloatingPopup(
    var x: Float = 0f,
    var y: Float = 0f,
    var text: String = "",
    var color: Color = Color.White,
    var life: Float = 0f,
    var maxLife: Float = 0.85f,
    var active: Boolean = false
)

data class StarPoint(
    var xRatio: Float,
    var yRatio: Float,
    val speed: Float,
    val size: Float,
    val layer: Int,
    val alpha: Float
)

data class NebulaCloud(
    var xRatio: Float,
    var yRatio: Float,
    val radius: Float,
    val speed: Float,
    val isPrimary: Boolean
)

/**
 * Pooled visual effects & background starfield manager.
 */
class CombatEffectManager(maxParticles: Int = 180) {
    @PublishedApi internal val particles = Array(maxParticles) { Particle() }
    @PublishedApi internal val rings = Array(24) { ShockwaveRing() }
    @PublishedApi internal val popups = Array(32) { FloatingPopup() }

    val stars: List<StarPoint> = List(135) { index ->
        val layer = index % 3
        StarPoint(
            xRatio = Random.nextFloat(),
            yRatio = Random.nextFloat(),
            speed = when (layer) {
                0 -> 36f
                1 -> 78f
                else -> 145f
            },
            size = when (layer) {
                0 -> 1.3f
                1 -> 2.1f
                else -> 3.0f
            },
            layer = layer,
            alpha = when (layer) {
                0 -> 0.35f
                1 -> 0.62f
                else -> 0.92f
            }
        )
    }

    val nebulae: List<NebulaCloud> = List(6) { idx ->
        NebulaCloud(
            xRatio = (idx * 0.19f + 0.1f) % 1f,
            yRatio = (idx * 0.23f) % 1f,
            radius = 170f + (idx % 3) * 55f,
            speed = 18f + (idx % 2) * 8f,
            isPrimary = idx % 2 == 0
        )
    }

    var screenShakeTimer: Float = 0f
        private set
    var screenShakeIntensity: Float = 0f
        private set
    var empFlashAlpha: Float = 0f
        private set

    fun triggerShake(intensity: Float, duration: Float, enabled: Boolean) {
        if (!enabled) return
        if (intensity >= screenShakeIntensity || screenShakeTimer <= 0f) {
            screenShakeIntensity = intensity
            screenShakeTimer = duration
        }
    }

    fun triggerEmpFlash(enabled: Boolean) {
        if (enabled) empFlashAlpha = 0.55f
    }

    fun spawnExplosion(
        x: Float,
        y: Float,
        color: Color,
        count: Int,
        speedRange: Float,
        quality: VisualQuality
    ) {
        val cappedCount = ((count * quality.maxParticles) / VisualQuality.HIGH.maxParticles).coerceAtLeast(4)
        var spawned = 0
        for (p in particles) {
            if (p.active) continue
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val speed = (0.3f + Random.nextFloat() * 0.7f) * speedRange
            p.x = x
            p.y = y
            p.vx = cos(angle) * speed
            p.vy = sin(angle) * speed
            p.radius = 2.2f + Random.nextFloat() * 4.2f
            p.maxLife = 0.28f + Random.nextFloat() * 0.42f
            p.life = p.maxLife
            p.color = color
            p.active = true
            spawned++
            if (spawned >= cappedCount) break
        }
    }

    fun spawnShockwave(x: Float, y: Float, maxRadius: Float, color: Color, duration: Float = 0.45f) {
        val ring = rings.firstOrNull { !it.active } ?: return
        ring.x = x
        ring.y = y
        ring.radius = 12f
        ring.maxRadius = maxRadius
        ring.maxLife = duration
        ring.life = duration
        ring.color = color
        ring.active = true
    }

    fun spawnPopup(x: Float, y: Float, text: String, color: Color) {
        val popup = popups.firstOrNull { !it.active } ?: return
        popup.x = x
        popup.y = y
        popup.text = text
        popup.color = color
        popup.maxLife = 0.85f
        popup.life = popup.maxLife
        popup.active = true
    }

    fun update(dt: Float, worldHeight: Float, scrollMultiplier: Float = 1f) {
        for (star in stars) {
            star.yRatio += (star.speed * scrollMultiplier * dt) / worldHeight.coerceAtLeast(1f)
            if (star.yRatio > 1f) {
                star.yRatio -= 1f
                star.xRatio = Random.nextFloat()
            }
        }
        for (cloud in nebulae) {
            cloud.yRatio += (cloud.speed * scrollMultiplier * dt) / worldHeight.coerceAtLeast(1f)
            if (cloud.yRatio > 1.25f) {
                cloud.yRatio = -0.25f
            }
        }
        for (p in particles) {
            if (!p.active) continue
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.96f
            p.vy *= 0.96f
            p.life -= dt
            if (p.life <= 0f) p.active = false
        }
        for (r in rings) {
            if (!r.active) continue
            r.life -= dt
            val progress = 1f - (r.life / r.maxLife).coerceIn(0f, 1f)
            r.radius = 12f + (r.maxRadius - 12f) * progress
            if (r.life <= 0f) r.active = false
        }
        for (pop in popups) {
            if (!pop.active) continue
            pop.y -= 42f * dt
            pop.life -= dt
            if (pop.life <= 0f) pop.active = false
        }
        if (screenShakeTimer > 0f) {
            screenShakeTimer = (screenShakeTimer - dt).coerceAtLeast(0f)
            if (screenShakeTimer <= 0f) screenShakeIntensity = 0f
        }
        if (empFlashAlpha > 0f) {
            empFlashAlpha = (empFlashAlpha - dt * 1.4f).coerceAtLeast(0f)
        }
    }

    inline fun forEachActiveParticle(action: (Particle) -> Unit) {
        for (p in particles) if (p.active) action(p)
    }

    inline fun forEachActiveRing(action: (ShockwaveRing) -> Unit) {
        for (r in rings) if (r.active) action(r)
    }

    inline fun forEachActivePopup(action: (FloatingPopup) -> Unit) {
        for (pop in popups) if (pop.active) action(pop)
    }

    fun clearCombatEffects() {
        for (p in particles) p.active = false
        for (r in rings) r.active = false
        for (pop in popups) pop.active = false
        screenShakeTimer = 0f
        screenShakeIntensity = 0f
        empFlashAlpha = 0f
    }
}
