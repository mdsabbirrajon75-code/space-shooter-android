package com.example.spaceshooter.game.input

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

data class TouchControlConfig(
    val baseSpeed: Float = 920f,
    val acceleration: Float = 5600f,
    val deceleration: Float = 4800f,
    val smoothingFactor: Float = 20f,
    val maxStepPerFrame: Float = 52f,
    val horizontalPadding: Float = 34f,
    val topPadding: Float = 135f,
    val bottomPadding: Float = 48f,
    val sensitivity: Float = 1.15f
)

/**
 * Pure frame-rate independent touch-drag controller.
 * Supports smooth relative-drag steering anywhere on the gameplay canvas without virtual buttons or D-pads,
 * preventing sudden teleportation on multi-touch or pointer switches.
 */
class TouchControlController(
    var config: TouchControlConfig = TouchControlConfig()
) {
    private var activePointerId: Long? = null
    private var isTouching: Boolean = false
    private var targetX: Float = 0f
    private var targetY: Float = 0f
    private var velocityX: Float = 0f
    private var velocityY: Float = 0f

    var shipX: Float = 0f
        private set
    var shipY: Float = 0f
        private set

    val currentPointerId: Long?
        get() = activePointerId

    fun resetPosition(x: Float, y: Float) {
        shipX = x
        shipY = y
        targetX = x
        targetY = y
        velocityX = 0f
        velocityY = 0f
        activePointerId = null
        isTouching = false
    }

    fun forceBindPointer(pointerId: Long) {
        activePointerId = pointerId
        isTouching = true
        targetX = shipX
        targetY = shipY
    }

    fun onTouchDown(pointerId: Long) {
        if (activePointerId == null) {
            activePointerId = pointerId
            isTouching = true
            // Anchor target to current ship position to avoid jump/teleportation on tap
            targetX = shipX
            targetY = shipY
        }
    }

    fun onTouchDrag(
        pointerId: Long,
        deltaWorldX: Float,
        deltaWorldY: Float,
        worldWidth: Float,
        worldHeight: Float
    ) {
        if (activePointerId == null) {
            activePointerId = pointerId
            isTouching = true
            targetX = shipX
            targetY = shipY
        }
        if (activePointerId != pointerId) return

        val scaledDx = deltaWorldX * config.sensitivity
        val scaledDy = deltaWorldY * config.sensitivity

        targetX = clampX(targetX + scaledDx, worldWidth)
        targetY = clampY(targetY + scaledDy, worldHeight)
    }

    fun onTouchUp(pointerId: Long) {
        if (activePointerId == pointerId) {
            activePointerId = null
            isTouching = false
        }
    }

    fun onTouchCancelled() {
        activePointerId = null
        isTouching = false
        targetX = shipX
        targetY = shipY
        velocityX = 0f
        velocityY = 0f
    }

    fun update(
        dt: Float,
        worldWidth: Float,
        worldHeight: Float,
        agilityMultiplier: Float = 1f
    ) {
        if (dt <= 0f) return
        val safeDt = dt.coerceAtMost(0.05f)

        if (isTouching) {
            val dx = targetX - shipX
            val dy = targetY - shipY
            val dist = sqrt(dx * dx + dy * dy)

            if (dist > 0.25f) {
                val blend = (1f - kotlin.math.exp(-config.smoothingFactor * agilityMultiplier * safeDt)).coerceIn(0.15f, 1f)
                var stepX = dx * blend
                var stepY = dy * blend

                val stepDist = sqrt(stepX * stepX + stepY * stepY)
                val maxAllowed = min(
                    config.maxStepPerFrame * agilityMultiplier,
                    config.baseSpeed * agilityMultiplier * safeDt * 1.85f
                )
                if (stepDist > maxAllowed && stepDist > 1e-4f) {
                    val ratio = maxAllowed / stepDist
                    stepX *= ratio
                    stepY *= ratio
                }

                velocityX = stepX / safeDt
                velocityY = stepY / safeDt
                shipX = clampX(shipX + stepX, worldWidth)
                shipY = clampY(shipY + stepY, worldHeight)
            } else {
                velocityX = 0f
                velocityY = 0f
            }
        } else {
            // Smooth inertial deceleration when finger lifts
            val speed = sqrt(velocityX * velocityX + velocityY * velocityY)
            if (speed > 2f) {
                val drop = config.deceleration * safeDt
                val newSpeed = (speed - drop).coerceAtLeast(0f)
                val factor = newSpeed / speed
                velocityX *= factor
                velocityY *= factor
                shipX = clampX(shipX + velocityX * safeDt, worldWidth)
                shipY = clampY(shipY + velocityY * safeDt, worldHeight)
                targetX = shipX
                targetY = shipY
            } else {
                velocityX = 0f
                velocityY = 0f
            }
        }
    }

    val currentVelocityX: Float get() = velocityX
    val currentVelocityY: Float get() = velocityY
    val bankAngleRatio: Float get() = (velocityX / 550f).coerceIn(-1f, 1f)

    fun isActivelyTouching(): Boolean = isTouching

    private fun clampX(x: Float, worldWidth: Float): Float {
        val minX = config.horizontalPadding
        val maxX = (worldWidth - config.horizontalPadding).coerceAtLeast(minX)
        return x.coerceIn(minX, maxX)
    }

    private fun clampY(y: Float, worldHeight: Float): Float {
        val minY = config.topPadding
        val maxY = (worldHeight - config.bottomPadding).coerceAtLeast(minY)
        return y.coerceIn(minY, maxY)
    }

    fun isWithinBounds(worldWidth: Float, worldHeight: Float): Boolean {
        return abs(shipX - clampX(shipX, worldWidth)) < 0.01f &&
            abs(shipY - clampY(shipY, worldHeight)) < 0.01f
    }
}
