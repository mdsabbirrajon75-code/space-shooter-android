package com.example.spaceshooter.game.projectiles

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.game.combat.ProjectileStyle
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Projectile(
    var id: Long = 0L,
    var fromPlayer: Boolean = true,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var radius: Float = 6f,
    var damage: Float = 15f,
    var style: ProjectileStyle = ProjectileStyle.PLASMA_BOLT,
    var color: Color = Color.Cyan,
    var piercingRemaining: Int = 0,
    var isHoming: Boolean = false,
    var active: Boolean = false,
    val hitTargetIds: MutableSet<Long> = HashSet(4)
)

/**
 * Pooled projectile manager to minimize per-frame object allocations during intense arcade fire.
 */
class ProjectileManager(maxPoolSize: Int = 360) {
    @PublishedApi internal val pool: Array<Projectile> = Array(maxPoolSize) { Projectile() }
    private var nextId = 1L

    fun spawn(
        fromPlayer: Boolean,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        damage: Float,
        style: ProjectileStyle,
        color: Color,
        piercingCount: Int = 0,
        isHoming: Boolean = false
    ): Projectile? {
        val slot = pool.firstOrNull { !it.active } ?: return null
        slot.id = nextId++
        slot.fromPlayer = fromPlayer
        slot.x = x
        slot.y = y
        slot.vx = vx
        slot.vy = vy
        slot.radius = radius
        slot.damage = damage
        slot.style = style
        slot.color = color
        slot.piercingRemaining = piercingCount
        slot.isHoming = isHoming
        slot.active = true
        slot.hitTargetIds.clear()
        return slot
    }

    fun update(
        dt: Float,
        worldWidth: Float,
        worldHeight: Float,
        enemyTimeScale: Float = 1f,
        nearestEnemyProvider: ((Float, Float) -> Pair<Float, Float>?)? = null
    ) {
        val margin = 72f
        for (p in pool) {
            if (!p.active) continue
            val timeScale = if (p.fromPlayer) 1f else enemyTimeScale
            if (p.fromPlayer && p.isHoming && nearestEnemyProvider != null) {
                val target = nearestEnemyProvider(p.x, p.y)
                if (target != null) {
                    val dx = target.first - p.x
                    val dy = target.second - p.y
                    val speed = sqrt(p.vx * p.vx + p.vy * p.vy).coerceAtLeast(520f)
                    val desiredAngle = atan2(dy, dx)
                    val curAngle = atan2(p.vy, p.vx)
                    var diff = desiredAngle - curAngle
                    while (diff > Math.PI) diff -= (2.0 * Math.PI).toFloat()
                    while (diff < -Math.PI) diff += (2.0 * Math.PI).toFloat()
                    val turn = diff.coerceIn(-5.5f * dt, 5.5f * dt)
                    val nextAngle = curAngle + turn
                    p.vx = cos(nextAngle) * speed
                    p.vy = sin(nextAngle) * speed
                }
            }
            p.x += p.vx * dt * timeScale
            p.y += p.vy * dt * timeScale

            if (p.x < -margin || p.x > worldWidth + margin || p.y < -margin || p.y > worldHeight + margin) {
                p.active = false
            }
        }
    }

    inline fun forEachActive(action: (Projectile) -> Unit) {
        for (p in pool) {
            if (p.active) action(p)
        }
    }

    fun clearEnemyProjectiles(): Int {
        var cleared = 0
        for (p in pool) {
            if (p.active && !p.fromPlayer) {
                p.active = false
                cleared++
            }
        }
        return cleared
    }

    fun activeCount(fromPlayer: Boolean? = null): Int {
        var count = 0
        for (p in pool) {
            if (p.active && (fromPlayer == null || p.fromPlayer == fromPlayer)) count++
        }
        return count
    }

    fun clearAll() {
        for (p in pool) {
            p.active = false
        }
    }
}
