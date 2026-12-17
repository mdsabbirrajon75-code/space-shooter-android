package com.example.spaceshooter.game.components

import kotlin.math.sqrt

data class Vec2(val x: Float = 0f, val y: Float = 0f) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)

    fun length(): Float = sqrt(x * x + y * y)

    fun normalized(): Vec2 {
        val len = length()
        return if (len > 1e-5f) Vec2(x / len, y / len) else Vec2(0f, 0f)
    }
}

enum class CollisionCategory {
    PLAYER,
    ENEMY,
    PLAYER_PROJECTILE,
    ENEMY_PROJECTILE,
    COLLECTIBLE,
    OBSTACLE,
    SHIELD,
    BOSS
}

enum class GameState {
    LOADING,
    MAIN_MENU,
    LEVEL_SELECTION,
    SHIP_SELECTION,
    UPGRADES,
    ACHIEVEMENTS,
    STATISTICS,
    SETTINGS,
    PLAYING,
    PAUSED,
    BOSS_ENCOUNTER,
    LEVEL_COMPLETE,
    GAME_OVER,
    RESULTS
}

data class HealthComponent(
    var current: Float,
    var max: Float
) {
    val ratio: Float get() = if (max > 0f) (current / max).coerceIn(0f, 1f) else 0f
    val isAlive: Boolean get() = current > 0f

    fun damage(amount: Float): Float {
        if (amount <= 0f || current <= 0f) return 0f
        val applied = minOf(current, amount)
        current = (current - applied).coerceAtLeast(0f)
        return applied
    }

    fun heal(amount: Float): Float {
        if (amount <= 0f || current <= 0f) return 0f
        val before = current
        current = (current + amount).coerceAtMost(max)
        return current - before
    }

    fun reset(newMax: Float = max) {
        max = newMax
        current = newMax
    }
}

data class ShieldComponent(
    var current: Float,
    var max: Float,
    var rechargeRatePerSec: Float = 6.5f,
    var rechargeDelaySec: Float = 4.0f
) {
    var timeSinceLastHit: Float = rechargeDelaySec
    var flashTimer: Float = 0f

    val ratio: Float get() = if (max > 0f) (current / max).coerceIn(0f, 1f) else 0f
    val isActive: Boolean get() = current > 0.5f

    /**
     * Absorbs incoming damage. Returns remaining unabsorbed damage that spills into hull health.
     */
    fun absorbDamage(amount: Float): Float {
        if (amount <= 0f) return 0f
        timeSinceLastHit = 0f
        if (current <= 0f) return amount
        flashTimer = 0.25f
        return if (current >= amount) {
            current -= amount
            0f
        } else {
            val overflow = amount - current
            current = 0f
            overflow
        }
    }

    fun recharge(amount: Float) {
        if (amount <= 0f) return
        current = (current + amount).coerceAtMost(max)
        flashTimer = 0.3f
    }

    fun update(dt: Float, boostMultiplier: Float = 1f) {
        if (flashTimer > 0f) flashTimer = (flashTimer - dt).coerceAtLeast(0f)
        timeSinceLastHit += dt
        if (timeSinceLastHit >= rechargeDelaySec && current < max) {
            current = (current + rechargeRatePerSec * boostMultiplier * dt).coerceAtMost(max)
        }
    }

    fun reset(newMax: Float = max) {
        max = newMax
        current = newMax
        timeSinceLastHit = rechargeDelaySec
        flashTimer = 0f
    }
}
