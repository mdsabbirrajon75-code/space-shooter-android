package com.example.spaceshooter.game.enemies

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.components.HealthComponent
import com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog
import com.example.spaceshooter.game.enemies3d.Enemy3DModelId
import com.example.spaceshooter.game.enemies3d.Enemy3DModelSpec
import com.example.spaceshooter.game.enemies3d.Enemy3DWeaponPattern
import com.example.spaceshooter.game.projectiles.ProjectileManager
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

enum class EnemyCategory(
    val displayName: String,
    val baseHp: Float,
    val radius: Float,
    val baseSpeed: Float,
    val fireIntervalSec: Float,
    val scoreReward: Int,
    val creditReward: Int,
    val primaryColor: Color,
    val accentColor: Color
) {
    BASIC("Viper Drone", 32f, 18f, 125f, 2.2f, 100, 8, Color(0xFFF43F5E), Color(0xFFFDA4AF)),
    FAST("Dart Interceptor", 22f, 15f, 245f, 1.65f, 140, 10, Color(0xFFFB923C), Color(0xFFFED7AA)),
    HEAVY("Titan Gunship", 95f, 28f, 75f, 1.9f, 260, 20, Color(0xFFE11D48), Color(0xFFFCA5A5)),
    ARMORED("Aegis Frigate", 135f, 26f, 88f, 2.3f, 320, 26, Color(0xFF94A3B8), Color(0xFF38BDF8)),
    ELITE("Phantom Striker", 78f, 21f, 155f, 1.35f, 380, 32, Color(0xFFA855F7), Color(0xFFE9D5FF)),
    SPECIAL("Ion Carrier", 68f, 22f, 105f, 2.6f, 300, 35, Color(0xFF14B8A6), Color(0xFF99F6E4)),
    MINI_BOSS("Valkyrie Corvette", 340f, 38f, 92f, 1.15f, 950, 90, Color(0xFFF59E0B), Color(0xFFFEF08A))
}

enum class EnemyBehaviorState {
    ENTERING,
    ACTIVE,
    MOVING,
    ATTACKING,
    RECOVERING,
    DAMAGED,
    DEFEATED,
    LEAVING
}

enum class EnemyMovementPattern {
    DEFAULT,
    SWOOP_SINE,
    ZIGZAG_DIVE,
    ORBITAL_WEAVE,
    FLANK_SWEEP,
    STEADY_ADVANCE,
    INTERCEPT_TRACK
}

data class EnemyEntity(
    val id: Long,
    val category: EnemyCategory,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val health: HealthComponent,
    var state: EnemyBehaviorState = EnemyBehaviorState.ENTERING,
    var stateTimer: Float = 0f,
    var attackCooldown: Float = 1.1f,
    var damagedFlashTimer: Float = 0f,
    var targetY: Float = 140f,
    var targetX: Float = x,
    var phaseOffset: Float = 0f,
    var active: Boolean = true,
    val stage: Int = 1,
    val movementPattern: EnemyMovementPattern = EnemyMovementPattern.DEFAULT,
    val assetId: String = "",
    val drawableResId: Int? = null,
    val explosionEffectId: String = "",
    val model3dId: Enemy3DModelId = Enemy3DModelCatalog.fallbackForCategory(category).modelId,
    var headingYawDeg: Float = 0f,
    var bankRollDeg: Float = 0f,
    var pitchDeg: Float = 14f,
    var spinAngleDeg: Float = 0f,
    var recoilTimer: Float = 0f,
    var enginePulsePhase: Float = phaseOffset,
    var thrusterIntensity: Float = 1f,
    var zDepth: Float = 0f,
    var vz: Float = 0f,
    var entryStartX: Float = x,
    var entryStartY: Float = y,
    var entryStartZ: Float = 0f,
    var entryCtrlX: Float = x,
    var entryCtrlY: Float = y,
    var entryProgress: Float = 0f,
    var entryDuration: Float = 0.8f,
    var yawRateDegPerSec: Float = 0f,
    var accelX: Float = 0f
)

data class AsteroidObstacle(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var rotation: Float,
    var rotationSpeed: Float,
    val health: HealthComponent,
    var flashTimer: Float = 0f,
    var active: Boolean = true
)

class EnemyCombatController {
    val enemies = mutableListOf<EnemyEntity>()
    val asteroids = mutableListOf<AsteroidObstacle>()
    private var nextId = 1L

    fun spawnEnemy(
        category: EnemyCategory,
        x: Float,
        y: Float,
        sector: Int,
        targetY: Float,
        phaseOffset: Float,
        stage: Int = 1,
        movementPattern: EnemyMovementPattern = EnemyMovementPattern.DEFAULT,
        targetX: Float = x,
        assetId: String = "",
        drawableResId: Int? = null,
        explosionEffectId: String = "",
        model3dId: Enemy3DModelId? = null,
        healthMultiplierOverride: Float? = null,
        fireRateMultiplierOverride: Float? = null
    ): EnemyEntity {
        val resolved3dId = model3dId
            ?: Enemy3DModelCatalog.specForAssetId(assetId)?.modelId
            ?: Enemy3DModelCatalog.fallbackForCategory(category).modelId
        val spec = Enemy3DModelCatalog.specFor(resolved3dId)
        val hpMult = healthMultiplierOverride ?: CombatBalanceConfiguration.enemyHealthMultiplier(sector)
        val fireMult = fireRateMultiplierOverride ?: CombatBalanceConfiguration.enemyFireRateMultiplier(sector)
        val hp = category.baseHp * spec.hpScale * hpMult
        val dx = targetX - x
        val dy = targetY - y
        val chordDist = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val arcSign = if (abs(dx) > 28f) {
            if (dx > 0f) 1f else -1f
        } else {
            if (nextId % 2L == 0L) 1f else -1f
        }
        val perpX = -dy / chordDist
        val perpY = dx / chordDist
        val curveOffset = minOf(105f, chordDist * 0.42f) * arcSign
        val ctrlX = (x + targetX) * 0.5f + perpX * curveOffset
        val ctrlY = (y + targetY) * 0.5f + perpY * curveOffset * 0.35f
        val entryDur = (chordDist / (category.baseSpeed * spec.speedScale * 1.32f).coerceAtLeast(95f))
            .coerceIn(0.45f, 1.85f)
        val startZ = -42f
        val initVx = 2f * (ctrlX - x) * (1.28f / entryDur)
        val initVy = 2f * (ctrlY - y) * (1.28f / entryDur)
        val initYaw = if (initVx * initVx + initVy * initVy > 20f) {
            (atan2(initVx, maxOf(initVy, 38f)) * (180f / Math.PI.toFloat())).coerceIn(-74f, 74f)
        } else {
            0f
        }

        val enemy = EnemyEntity(
            id = nextId++,
            category = category,
            x = x,
            y = y,
            vx = initVx,
            vy = initVy,
            health = HealthComponent(hp, hp),
            state = EnemyBehaviorState.ENTERING,
            attackCooldown = (category.fireIntervalSec * spec.fireCadenceScale / fireMult.coerceAtLeast(0.5f)) * 0.7f,
            targetY = targetY,
            targetX = targetX,
            phaseOffset = phaseOffset,
            stage = stage,
            movementPattern = movementPattern,
            assetId = assetId.ifBlank { spec.modelId.assetId },
            drawableResId = drawableResId,
            explosionEffectId = explosionEffectId,
            model3dId = resolved3dId,
            headingYawDeg = initYaw,
            pitchDeg = spec.basePitchDeg + 6f,
            enginePulsePhase = phaseOffset,
            zDepth = startZ,
            entryStartX = x,
            entryStartY = y,
            entryStartZ = startZ,
            entryCtrlX = ctrlX,
            entryCtrlY = ctrlY,
            entryProgress = 0f,
            entryDuration = entryDur
        )
        enemies.add(enemy)
        return enemy
    }

    fun spawnAsteroid(x: Float, y: Float, vx: Float, vy: Float, radius: Float, sector: Int): AsteroidObstacle {
        val hp = (35f + radius * 1.4f) * (1f + (sector - 1) * 0.15f)
        val rock = AsteroidObstacle(
            id = nextId++,
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            radius = radius,
            rotation = phaseFromId(nextId),
            rotationSpeed = if (nextId % 2L == 0L) 1.4f else -1.6f,
            health = HealthComponent(hp, hp)
        )
        asteroids.add(rock)
        return rock
    }

    private fun phaseFromId(id: Long): Float = ((id * 1.37f) % 6.28f)

    fun update(
        dt: Float,
        worldWidth: Float,
        worldHeight: Float,
        sector: Int,
        playerX: Float,
        playerY: Float,
        enemyTimeScale: Float,
        projectileManager: ProjectileManager,
        speedMultiplierOverride: Float? = null,
        fireRateMultiplierOverride: Float? = null
    ) {
        val scaledDt = dt * enemyTimeScale
        val speedMult = speedMultiplierOverride ?: CombatBalanceConfiguration.enemySpeedMultiplier(sector)
        val fireMult = fireRateMultiplierOverride ?: CombatBalanceConfiguration.enemyFireRateMultiplier(sector)

        val it = enemies.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (!e.active || e.state == EnemyBehaviorState.DEFEATED) {
                it.remove()
                continue
            }

            if (e.damagedFlashTimer > 0f) {
                e.damagedFlashTimer = (e.damagedFlashTimer - dt).coerceAtLeast(0f)
            }
            if (e.recoilTimer > 0f) {
                e.recoilTimer = (e.recoilTimer - dt).coerceAtLeast(0f)
            }
            e.stateTimer += scaledDt
            e.phaseOffset += scaledDt * 2.2f
            e.enginePulsePhase += dt * 10.5f

            val spec = Enemy3DModelCatalog.specFor(e.model3dId)

            when (e.state) {
                EnemyBehaviorState.ENTERING -> {
                    val prevX = e.x
                    val prevY = e.y
                    val prevZ = e.zDepth
                    val prevVx = e.vx
                    val dur = (e.entryDuration / speedMult.coerceAtLeast(0.6f)).coerceAtLeast(0.35f)
                    e.entryProgress = (e.entryProgress + scaledDt / dur).coerceIn(0f, 1f)

                    // Smooth curve parameter with positive terminal velocity (never snaps to zero speed)
                    val u = e.entryProgress
                    val t = u * (1.28f - 0.28f * u)
                    val oneMinusT = 1f - t
                    val nextX = oneMinusT * oneMinusT * e.entryStartX +
                        2f * oneMinusT * t * e.entryCtrlX +
                        t * t * e.targetX
                    val nextY = oneMinusT * oneMinusT * e.entryStartY +
                        2f * oneMinusT * t * e.entryCtrlY +
                        t * t * e.targetY
                    val nextZ = e.entryStartZ * (1f - t) + sin(t * Math.PI.toFloat()) * (spec.zSwoopAmplitude * 0.85f)

                    e.x = nextX
                    e.y = nextY
                    e.zDepth = nextZ
                    if (scaledDt > 1e-4f) {
                        e.vx = (nextX - prevX) / scaledDt
                        e.vy = (nextY - prevY) / scaledDt
                        e.vz = (nextZ - prevZ) / scaledDt
                        val rawAccelX = ((e.vx - prevVx) / scaledDt).coerceIn(-650f, 650f)
                        val accelAlpha = 1f - exp(-6.5f * scaledDt)
                        e.accelX += (rawAccelX - e.accelX) * accelAlpha
                    }
                    if (e.entryProgress >= 1f) {
                        e.state = EnemyBehaviorState.MOVING
                        e.stateTimer = 0f
                    }
                }
                EnemyBehaviorState.ACTIVE, EnemyBehaviorState.MOVING -> {
                    updateEnemyMovement(e, scaledDt, worldWidth, speedMult * spec.speedScale, playerX, spec)
                    e.attackCooldown -= scaledDt
                    if (e.attackCooldown <= 0f) {
                        e.state = EnemyBehaviorState.ATTACKING
                        e.stateTimer = 0f
                    } else if (e.category == EnemyCategory.BASIC || e.category == EnemyCategory.FAST) {
                        if (e.y > worldHeight + 48f) {
                            e.state = EnemyBehaviorState.LEAVING
                        }
                    } else if (e.stateTimer > 14f && e.category != EnemyCategory.MINI_BOSS) {
                        e.state = EnemyBehaviorState.LEAVING
                    }
                }
                EnemyBehaviorState.ATTACKING -> {
                    fireEnemyWeapon(e, spec, playerX, playerY, projectileManager, sector)
                    e.recoilTimer = 0.20f
                    e.attackCooldown = (e.category.fireIntervalSec * spec.fireCadenceScale) / fireMult
                    e.state = EnemyBehaviorState.RECOVERING
                    e.stateTimer = 0f
                }
                EnemyBehaviorState.RECOVERING -> {
                    updateEnemyMovement(e, scaledDt * 0.72f, worldWidth, speedMult * spec.speedScale, playerX, spec)
                    if (e.stateTimer >= 0.25f) {
                        e.state = EnemyBehaviorState.MOVING
                        e.stateTimer = 0f
                    }
                }
                EnemyBehaviorState.DAMAGED -> {
                    updateEnemyMovement(e, scaledDt * 0.85f, worldWidth, speedMult * spec.speedScale, playerX, spec)
                    if (e.damagedFlashTimer <= 0f) {
                        e.state = EnemyBehaviorState.MOVING
                    }
                }
                EnemyBehaviorState.LEAVING -> {
                    val leaveSpeedY = e.category.baseSpeed * spec.speedScale * 1.55f
                    val prevVx = e.vx
                    val alpha = 1f - exp(-4.2f * scaledDt)
                    e.vx += (0f - e.vx) * alpha
                    e.vy += (leaveSpeedY - e.vy) * alpha
                    e.vz += (-28f - e.zDepth) * 2.5f * scaledDt
                    e.accelX = if (scaledDt > 1e-4f) (e.vx - prevVx) / scaledDt else 0f
                    e.x += e.vx * scaledDt
                    e.y += e.vy * scaledDt
                    e.zDepth = (e.zDepth + e.vz * scaledDt).coerceIn(-55f, 42f)
                    if (e.y > worldHeight + 80f) {
                        e.active = false
                    }
                }
                EnemyBehaviorState.DEFEATED -> {
                    e.active = false
                }
            }

            update3DKinematics(e, dt, spec)

            if (e.y > worldHeight + 80f) {
                e.active = false
            }
        }

        val astIt = asteroids.iterator()
        while (astIt.hasNext()) {
            val a = astIt.next()
            if (!a.active) {
                astIt.remove()
                continue
            }
            if (a.flashTimer > 0f) a.flashTimer = (a.flashTimer - dt).coerceAtLeast(0f)
            a.x += a.vx * scaledDt
            a.y += a.vy * scaledDt
            a.rotation += a.rotationSpeed * scaledDt
            if (a.y > worldHeight + a.radius + 60f || a.x < -a.radius - 80f || a.x > worldWidth + a.radius + 80f) {
                a.active = false
            }
        }
    }

    private fun updateEnemyMovement(
        e: EnemyEntity,
        dt: Float,
        worldWidth: Float,
        speedMult: Float,
        playerX: Float,
        spec: Enemy3DModelSpec
    ) {
        if (dt <= 1e-5f) return
        val speed = e.category.baseSpeed * speedMult
        var desiredVx: Float
        var desiredVy: Float
        var desiredZ: Float

        when (e.movementPattern) {
            EnemyMovementPattern.SWOOP_SINE -> {
                desiredVx = sin(e.phaseOffset * 1.12f) * speed * 0.94f
                desiredVy = speed * (0.34f + 0.10f * cos(e.phaseOffset * 0.8f))
                desiredZ = sin(e.phaseOffset * 0.95f) * spec.zSwoopAmplitude
            }
            EnemyMovementPattern.ZIGZAG_DIVE -> {
                // Smooth rounded slalom curve rather than an instant mechanical square-wave snap
                val smoothSlalom = tanh(sin(e.phaseOffset * 1.48f) * 2.2f)
                desiredVx = smoothSlalom * speed * 0.82f
                desiredVy = speed * (0.40f + 0.12f * cos(e.phaseOffset * 2.96f))
                desiredZ = cos(e.phaseOffset * 1.48f) * spec.zSwoopAmplitude * 0.85f
            }
            EnemyMovementPattern.ORBITAL_WEAVE -> {
                desiredVx = cos(e.phaseOffset * 1.25f) * speed * 0.96f
                desiredVy = sin(e.phaseOffset * 1.25f) * 32f + speed * 0.15f
                desiredZ = sin(e.phaseOffset * 1.25f) * spec.zSwoopAmplitude
            }
            EnemyMovementPattern.FLANK_SWEEP -> {
                val toCenter = ((worldWidth * 0.5f - e.x) * 0.55f).coerceIn(-65f, 65f)
                desiredVx = sin(e.phaseOffset * 1.05f) * speed * 0.78f + toCenter
                desiredVy = speed * 0.36f
                desiredZ = cos(e.phaseOffset * 1.05f) * spec.zSwoopAmplitude * 0.9f
            }
            EnemyMovementPattern.STEADY_ADVANCE -> {
                desiredVx = sin(e.phaseOffset * 0.65f) * speed * 0.36f
                desiredVy = speed * 0.32f
                desiredZ = sin(e.phaseOffset * 0.55f) * spec.zSwoopAmplitude * 0.55f
            }
            EnemyMovementPattern.INTERCEPT_TRACK -> {
                val dx = playerX - e.x
                desiredVx = (dx * 1.15f).coerceIn(-speed * 0.58f, speed * 0.58f) + sin(e.phaseOffset) * 24f
                desiredVy = speed * 0.30f
                desiredZ = sin(e.phaseOffset * 0.9f) * spec.zSwoopAmplitude * 0.7f
            }
            EnemyMovementPattern.DEFAULT -> {
                when (e.category) {
                    EnemyCategory.BASIC -> {
                        desiredVx = sin(e.phaseOffset) * speed * 0.72f
                        desiredVy = speed * 0.42f
                        desiredZ = cos(e.phaseOffset * 0.85f) * spec.zSwoopAmplitude * 0.75f
                    }
                    EnemyCategory.FAST -> {
                        desiredVx = cos(e.phaseOffset * 1.5f) * speed * 1.04f
                        desiredVy = speed * 0.68f
                        desiredZ = sin(e.phaseOffset * 1.5f) * spec.zSwoopAmplitude
                    }
                    EnemyCategory.HEAVY -> {
                        desiredVx = sin(e.phaseOffset * 0.68f) * speed * 0.56f
                        desiredVy = speed * 0.22f
                        desiredZ = cos(e.phaseOffset * 0.52f) * spec.zSwoopAmplitude * 0.65f
                    }
                    EnemyCategory.ARMORED -> {
                        val dx = playerX - e.x
                        desiredVx = (dx * 1.05f).coerceIn(-speed * 0.60f, speed * 0.60f)
                        desiredVy = speed * 0.28f
                        desiredZ = sin(e.phaseOffset * 0.6f) * spec.zSwoopAmplitude * 0.6f
                    }
                    EnemyCategory.ELITE -> {
                        desiredVx = sin(e.phaseOffset * 1.32f) * speed * 1.12f
                        desiredVy = cos(e.phaseOffset * 0.88f) * 30f
                        desiredZ = cos(e.phaseOffset * 1.32f) * spec.zSwoopAmplitude
                    }
                    EnemyCategory.SPECIAL -> {
                        desiredVx = cos(e.phaseOffset * 0.95f) * speed * 0.85f
                        desiredVy = speed * 0.34f
                        desiredZ = sin(e.phaseOffset * 0.95f) * spec.zSwoopAmplitude * 0.85f
                    }
                    EnemyCategory.MINI_BOSS -> {
                        desiredVx = sin(e.phaseOffset * 0.78f) * speed * 1.25f
                        val hoverTargetY = e.targetY + sin(e.phaseOffset * 1.4f) * 20f
                        desiredVy = ((hoverTargetY - e.y) * 2.8f).coerceIn(-75f, 75f)
                        desiredZ = cos(e.phaseOffset * 0.78f) * spec.zSwoopAmplitude
                    }
                }
            }
        }

        // Soft aerodynamic boundary cushion so aircraft bank smoothly away from screen edges
        val margin = e.category.radius + 18f
        val softBoundary = margin + 46f
        val rightSoft = (worldWidth - softBoundary).coerceAtLeast(softBoundary)
        if (e.x < softBoundary) {
            val push = ((softBoundary - e.x) / 46f).coerceIn(0f, 1.4f)
            desiredVx += push * push * speed * 1.35f
        } else if (e.x > rightSoft) {
            val push = ((e.x - rightSoft) / 46f).coerceIn(0f, 1.4f)
            desiredVx -= push * push * speed * 1.35f
        }

        // Exponential inertia filtering weighted by ship turnAgility
        val alpha = 1f - exp(-spec.turnAgility * dt)
        val prevVx = e.vx
        e.vx += (desiredVx - e.vx) * alpha
        e.vy += (desiredVy - e.vy) * alpha
        val desiredVz = (desiredZ - e.zDepth) * 3.0f
        e.vz += (desiredVz - e.vz) * (1f - exp(-4.8f * dt))
        val rawAccelX = ((e.vx - prevVx) / dt).coerceIn(-650f, 650f)
        e.accelX += (rawAccelX - e.accelX) * (1f - exp(-6.5f * dt))

        val maxX = (worldWidth - margin).coerceAtLeast(margin)
        val unclampedX = e.x + e.vx * dt
        e.x = unclampedX.coerceIn(margin, maxX)
        if (unclampedX != e.x) {
            e.vx *= 0.25f
        }
        e.y += e.vy * dt
        e.zDepth = (e.zDepth + e.vz * dt).coerceIn(-55f, 42f)
    }

    private fun update3DKinematics(
        e: EnemyEntity,
        dt: Float,
        spec: Enemy3DModelSpec
    ) {
        if (dt <= 1e-5f) return

        // Target heading yaw follows actual velocity vector cleanly
        val speedSq = e.vx * e.vx + e.vy * e.vy
        val targetYawDeg = if (speedSq > 20f) {
            val rawYaw = atan2(e.vx, maxOf(e.vy, 38f)) * (180f / Math.PI.toFloat())
            val maxYaw = if (e.state == EnemyBehaviorState.ENTERING) 74f else 54f
            rawYaw.coerceIn(-maxYaw, maxYaw)
        } else {
            0f
        }

        val yawAlpha = 1f - exp(-(spec.turnAgility * 1.35f) * dt)
        val desiredYawStep = (targetYawDeg - e.headingYawDeg) * yawAlpha
        val maxYawStep = spec.turnRateDegPerSec * dt
        val appliedYawStep = desiredYawStep.coerceIn(-maxYawStep, maxYawStep)
        e.headingYawDeg += appliedYawStep
        e.yawRateDegPerSec = appliedYawStep / dt

        // Coordinated aerodynamic banking roll driven by turn-rate, lateral G-accel, and cruise sweep
        val turnBank = (-e.yawRateDegPerSec * 0.20f - e.accelX * spec.bankAccelGain - e.vx * 0.085f)
            .coerceIn(-spec.maxBankRollDeg, spec.maxBankRollDeg)
        val idleSway = sin(e.phaseOffset * spec.idleRollSpeed) * spec.idleRollAmplitudeDeg
        val targetRoll = (turnBank + idleSway).coerceIn(-spec.maxBankRollDeg - 8f, spec.maxBankRollDeg + 8f)
        val rollAlpha = 1f - exp(-spec.bankResponsiveness * dt)
        val maxRollStep = (spec.maxBankRollDeg * 5.8f + 45f) * dt
        e.bankRollDeg += ((targetRoll - e.bankRollDeg) * rollAlpha).coerceIn(-maxRollStep, maxRollStep)

        // Smooth dive pitch coupled with altitude Z velocity, bank flare, and attack recoil
        val divePitch = (e.vy * 0.055f + e.vz * 0.08f).coerceIn(-7f, spec.maxPitchDiveDeg)
        val bankFlarePitch = -abs(e.bankRollDeg) * 0.08f
        val recoilPitch = -(e.recoilTimer / 0.20f) * 9.5f
        val damageWobble = if (e.damagedFlashTimer > 0f) sin(e.damagedFlashTimer * 65f) * 7f else 0f
        val targetPitch = spec.basePitchDeg + divePitch + bankFlarePitch + recoilPitch + damageWobble
        val pitchAlpha = 1f - exp(-7.8f * dt)
        e.pitchDeg += (targetPitch - e.pitchDeg) * pitchAlpha

        // Dynamic thruster intensity based on speed + G-maneuver + state
        val speedNorm = (sqrt(speedSq) / 260f).coerceIn(0f, 1f)
        val maneuverBoost = (abs(e.accelX) / 480f).coerceIn(0f, 0.24f)
        e.thrusterIntensity = if (e.state == EnemyBehaviorState.ENTERING || e.state == EnemyBehaviorState.LEAVING) {
            1.15f + speedNorm * 0.35f + maneuverBoost * 0.5f
        } else {
            0.82f + speedNorm * 0.45f + maneuverBoost
        }

        // Subtle continuous gyro-roll for Cyber Drone & Nebula Pulsar
        e.spinAngleDeg = when (spec.modelId) {
            Enemy3DModelId.CYBER_DRONE -> (e.spinAngleDeg + dt * 42f) % 360f
            Enemy3DModelId.NEBULA_PULSAR -> (e.spinAngleDeg + dt * 28f) % 360f
            else -> sin(e.phaseOffset * 1.4f) * 4f
        }
    }

    private fun fireEnemyWeapon(
        e: EnemyEntity,
        spec: Enemy3DModelSpec,
        playerX: Float,
        playerY: Float,
        projectileManager: ProjectileManager,
        sector: Int
    ) {
        val speedScale = (1f + (sector - 1) * 0.08f).coerceAtMost(1.55f)
        val dx = playerX - e.x
        val dy = playerY - e.y
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val nx = dx / len
        val ny = dy / len
        val baseAngle = atan2(dy, dx)
        val muzY = e.y + spec.hitbox3D.fuselageHalfLength * 0.72f

        when (spec.weaponPattern) {
            Enemy3DWeaponPattern.INTERCEPTOR_TWIN_DART -> {
                // Scout Fighter: fast twin converging darts aimed toward player
                for (off in floatArrayOf(-0.10f, 0.10f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x + off * 48f,
                        y = muzY,
                        vx = cos(a) * 370f * speedScale,
                        vy = sin(a) * 370f * speedScale,
                        radius = 4.8f,
                        damage = 11f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.TACTICAL_DUAL_BOLT -> {
                // Striker: twin forward tactical plasma bolts
                for (offX in floatArrayOf(-11f, 11f)) {
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x + offX,
                        y = muzY,
                        vx = nx * 95f,
                        vy = 295f * speedScale,
                        radius = 5.2f,
                        damage = 13f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.DREADNOUGHT_HEAVY_SALVO -> {
                // Heavy Destroyer: twin broadside siege cannons + heavy center mortar orb
                for (offX in floatArrayOf(-18f, 18f)) {
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x + offX,
                        y = muzY,
                        vx = offX * 1.8f,
                        vy = 270f * speedScale,
                        radius = 7f,
                        damage = 18f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = spec.accentColor
                    )
                }
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x,
                    y = muzY + 4f,
                    vx = nx * 240f * speedScale,
                    vy = ny * 240f * speedScale,
                    radius = 7.5f,
                    damage = 19f,
                    style = ProjectileStyle.BOSS_PLASMA,
                    color = spec.thrusterInnerColor
                )
            }
            Enemy3DWeaponPattern.HYPER_BURST_LANCE -> {
                // Nova Interceptor: high-velocity center needle + flanking cyan wing darts
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x,
                    y = muzY,
                    vx = nx * 410f * speedScale,
                    vy = ny * 410f * speedScale,
                    radius = 5f,
                    damage = 14f,
                    style = ProjectileStyle.ENEMY_DART,
                    color = spec.accentColor
                )
                for (off in floatArrayOf(-0.18f, 0.18f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = muzY,
                        vx = cos(a) * 335f * speedScale,
                        vy = sin(a) * 335f * speedScale,
                        radius = 4.4f,
                        damage = 11f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = spec.thrusterInnerColor
                    )
                }
            }
            Enemy3DWeaponPattern.STEALTH_TRI_BLADE -> {
                // Shadow Stealth: 3-blade indigo spread fan
                for (off in floatArrayOf(-0.22f, 0f, 0.22f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = muzY,
                        vx = cos(a) * 345f * speedScale,
                        vy = sin(a) * 345f * speedScale,
                        radius = 5.8f,
                        damage = 16f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.BOMBER_PLASMA_RING -> {
                // Plasma Bomber: radial 6-orb emerald plasma ring burst
                for (i in 0 until 6) {
                    val angle = i * (Math.PI.toFloat() * 2f / 6f) + e.phaseOffset
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = e.y,
                        vx = cos(angle) * 220f * speedScale,
                        vy = sin(angle) * 220f * speedScale,
                        radius = 6.2f,
                        damage = 15f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.VOID_HOMING_FAN -> {
                // Void Hunter: converging 3-orb void fan + center heavy pulse
                for (off in floatArrayOf(-0.26f, 0f, 0.26f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = muzY,
                        vx = cos(a) * 320f * speedScale,
                        vy = sin(a) * 320f * speedScale,
                        radius = if (off == 0f) 6.8f else 5.5f,
                        damage = if (off == 0f) 17f else 14f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.CYBER_PRECISION_PULSE -> {
                // Cyber Drone: twin high-accuracy emerald pulses
                for (off in floatArrayOf(-0.07f, 0.07f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = muzY,
                        vx = cos(a) * 330f * speedScale,
                        vy = sin(a) * 330f * speedScale,
                        radius = 5f,
                        damage = 13f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.CRUISER_ARMORED_BARRAGE -> {
                // Titan Cruiser: wide 3-bolt armored cyan barrage
                for (a in floatArrayOf(-0.35f, 0f, 0.35f)) {
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = muzY,
                        vx = sin(a) * 265f * speedScale,
                        vy = cos(a) * 265f * speedScale,
                        radius = 6.5f,
                        damage = 17f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.ELITE_SOVEREIGN_FAN -> {
                // Phantom Elite: commanding 5-way sovereign gold-plasma fan
                for (i in -2..2) {
                    val a = baseAngle + i * 0.16f
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = muzY,
                        vx = cos(a) * 315f * speedScale,
                        vy = sin(a) * 315f * speedScale,
                        radius = 7f,
                        damage = 19f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.VIPER_CONVERGING_DARTS -> {
                // Vortex Viper: twin high-speed scarlet pincer darts converging ahead
                for (off in floatArrayOf(-0.14f, 0.14f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x + off * 65f,
                        y = muzY,
                        vx = cos(a) * 385f * speedScale,
                        vy = sin(a) * 385f * speedScale,
                        radius = 4.9f,
                        damage = 12f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.WRAITH_TRI_FANG -> {
                // Spectre Wraith: precision 3-bolt emerald stealth fan
                for (off in floatArrayOf(-0.19f, 0f, 0.19f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = muzY,
                        vx = cos(a) * 355f * speedScale,
                        vy = sin(a) * 355f * speedScale,
                        radius = 5.6f,
                        damage = 15f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = spec.accentColor
                    )
                }
            }
            Enemy3DWeaponPattern.BASTION_HEAVY_BROADSIDE -> {
                // Solar Bastion: twin bronze-amber autocannon bolts + heavy solar core
                for (offX in floatArrayOf(-20f, 20f)) {
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x + offX,
                        y = muzY,
                        vx = nx * 80f,
                        vy = 280f * speedScale,
                        radius = 6.8f,
                        damage = 18f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = spec.accentColor
                    )
                }
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x,
                    y = muzY + 5f,
                    vx = nx * 245f * speedScale,
                    vy = ny * 245f * speedScale,
                    radius = 7.4f,
                    damage = 19f,
                    style = ProjectileStyle.BOSS_PLASMA,
                    color = spec.thrusterInnerColor
                )
            }
            Enemy3DWeaponPattern.PULSAR_ION_RING -> {
                // Nebula Pulsar: 4-way rotating cobalt ion burst + aimed center lance
                for (i in 0 until 4) {
                    val angle = i * (Math.PI.toFloat() * 0.5f) + e.phaseOffset * 0.8f
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = e.y,
                        vx = cos(angle) * 235f * speedScale,
                        vy = sin(angle) * 235f * speedScale,
                        radius = 5.8f,
                        damage = 14f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = spec.accentColor
                    )
                }
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x,
                    y = muzY,
                    vx = nx * 320f * speedScale,
                    vy = ny * 320f * speedScale,
                    radius = 5.4f,
                    damage = 15f,
                    style = ProjectileStyle.ENEMY_DART,
                    color = spec.thrusterInnerColor
                )
            }
            Enemy3DWeaponPattern.DREADWING_TRIPLE_FAN -> {
                // Apex Dreadwing: sweeping 3-lance magenta-gold burst
                for (off in floatArrayOf(-0.22f, 0f, 0.22f)) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x + off * 45f,
                        y = muzY,
                        vx = cos(a) * 350f * speedScale,
                        vy = sin(a) * 350f * speedScale,
                        radius = if (off == 0f) 6.6f else 5.4f,
                        damage = if (off == 0f) 18f else 15f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = spec.accentColor
                    )
                }
            }
        }
    }

    fun nearestEnemyPosition(x: Float, y: Float): Pair<Float, Float>? {
        var bestDistSq = Float.MAX_VALUE
        var best: Pair<Float, Float>? = null
        for (e in enemies) {
            if (!e.active) continue
            val dx = e.x - x
            val dy = e.y - y
            val d2 = dx * dx + dy * dy
            if (d2 < bestDistSq) {
                bestDistSq = d2
                best = e.x to e.y
            }
        }
        return best
    }

    fun clear() {
        enemies.clear()
        asteroids.clear()
    }
}
