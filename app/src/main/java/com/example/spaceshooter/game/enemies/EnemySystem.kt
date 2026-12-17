package com.example.spaceshooter.game.enemies

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.components.HealthComponent
import com.example.spaceshooter.game.projectiles.ProjectileManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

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
    var phaseOffset: Float = 0f,
    var active: Boolean = true,
    val stage: Int = 1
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
        stage: Int = 1
    ): EnemyEntity {
        val hp = category.baseHp * CombatBalanceConfiguration.enemyHealthMultiplier(sector)
        val enemy = EnemyEntity(
            id = nextId++,
            category = category,
            x = x,
            y = y,
            health = HealthComponent(hp, hp),
            state = EnemyBehaviorState.ENTERING,
            attackCooldown = (category.fireIntervalSec / CombatBalanceConfiguration.enemyFireRateMultiplier(sector)) * 0.7f,
            targetY = targetY,
            phaseOffset = phaseOffset,
            stage = stage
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
        projectileManager: ProjectileManager
    ) {
        val scaledDt = dt * enemyTimeScale
        val speedMult = CombatBalanceConfiguration.enemySpeedMultiplier(sector)
        val fireMult = CombatBalanceConfiguration.enemyFireRateMultiplier(sector)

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
            e.stateTimer += scaledDt
            e.phaseOffset += scaledDt * 2.2f

            when (e.state) {
                EnemyBehaviorState.ENTERING -> {
                    val enterSpeed = e.category.baseSpeed * speedMult * 1.4f
                    e.y += enterSpeed * scaledDt
                    if (e.y >= e.targetY) {
                        e.y = e.targetY
                        e.state = EnemyBehaviorState.MOVING
                        e.stateTimer = 0f
                    }
                }
                EnemyBehaviorState.ACTIVE, EnemyBehaviorState.MOVING -> {
                    updateEnemyMovement(e, scaledDt, worldWidth, speedMult, playerX)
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
                    fireEnemyWeapon(e, playerX, playerY, projectileManager, sector)
                    e.attackCooldown = e.category.fireIntervalSec / fireMult
                    e.state = EnemyBehaviorState.RECOVERING
                    e.stateTimer = 0f
                }
                EnemyBehaviorState.RECOVERING -> {
                    updateEnemyMovement(e, scaledDt * 0.65f, worldWidth, speedMult, playerX)
                    if (e.stateTimer >= 0.25f) {
                        e.state = EnemyBehaviorState.MOVING
                        e.stateTimer = 0f
                    }
                }
                EnemyBehaviorState.DAMAGED -> {
                    updateEnemyMovement(e, scaledDt * 0.8f, worldWidth, speedMult, playerX)
                    if (e.damagedFlashTimer <= 0f) {
                        e.state = EnemyBehaviorState.MOVING
                    }
                }
                EnemyBehaviorState.LEAVING -> {
                    e.y += (e.category.baseSpeed * 1.5f) * scaledDt
                    if (e.y > worldHeight + 80f) {
                        e.active = false
                    }
                }
                EnemyBehaviorState.DEFEATED -> {
                    e.active = false
                }
            }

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
        playerX: Float
    ) {
        val speed = e.category.baseSpeed * speedMult
        when (e.category) {
            EnemyCategory.BASIC -> {
                e.x += sin(e.phaseOffset) * speed * 0.7f * dt
                e.y += speed * 0.42f * dt
            }
            EnemyCategory.FAST -> {
                e.x += cos(e.phaseOffset * 1.6f) * speed * 1.05f * dt
                e.y += speed * 0.72f * dt
            }
            EnemyCategory.HEAVY -> {
                e.x += sin(e.phaseOffset * 0.7f) * speed * 0.55f * dt
                e.y += speed * 0.22f * dt
            }
            EnemyCategory.ARMORED -> {
                val dx = playerX - e.x
                e.x += dx.coerceIn(-speed * 0.6f, speed * 0.6f) * dt
                e.y += speed * 0.28f * dt
            }
            EnemyCategory.ELITE -> {
                e.x += sin(e.phaseOffset * 1.4f) * speed * 1.15f * dt
                e.y += cos(e.phaseOffset * 0.9f) * 28f * dt
            }
            EnemyCategory.SPECIAL -> {
                e.x += cos(e.phaseOffset) * speed * 0.85f * dt
                e.y += speed * 0.34f * dt
            }
            EnemyCategory.MINI_BOSS -> {
                e.x += sin(e.phaseOffset * 0.8f) * speed * 1.3f * dt
                e.y = e.targetY + sin(e.phaseOffset * 1.5f) * 18f
            }
        }
        val margin = e.category.radius + 18f
        e.x = e.x.coerceIn(margin, (worldWidth - margin).coerceAtLeast(margin))
    }

    private fun fireEnemyWeapon(
        e: EnemyEntity,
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

        when (e.category) {
            EnemyCategory.BASIC -> {
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x,
                    y = e.y + e.category.radius,
                    vx = 0f,
                    vy = 290f * speedScale,
                    radius = 5.5f,
                    damage = 14f,
                    style = ProjectileStyle.ENEMY_ORB,
                    color = e.category.accentColor
                )
            }
            EnemyCategory.FAST -> {
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x,
                    y = e.y + e.category.radius,
                    vx = nx * 360f * speedScale,
                    vy = ny * 360f * speedScale,
                    radius = 5f,
                    damage = 13f,
                    style = ProjectileStyle.ENEMY_DART,
                    color = e.category.accentColor
                )
            }
            EnemyCategory.HEAVY -> {
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x - 14f,
                    y = e.y + e.category.radius,
                    vx = -35f,
                    vy = 270f * speedScale,
                    radius = 7f,
                    damage = 18f,
                    style = ProjectileStyle.ENEMY_ORB,
                    color = e.category.accentColor
                )
                projectileManager.spawn(
                    fromPlayer = false,
                    x = e.x + 14f,
                    y = e.y + e.category.radius,
                    vx = 35f,
                    vy = 270f * speedScale,
                    radius = 7f,
                    damage = 18f,
                    style = ProjectileStyle.ENEMY_ORB,
                    color = e.category.accentColor
                )
            }
            EnemyCategory.ARMORED -> {
                val angles = floatArrayOf(-0.35f, 0f, 0.35f)
                for (a in angles) {
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = e.y + e.category.radius,
                        vx = sin(a) * 260f * speedScale,
                        vy = cos(a) * 260f * speedScale,
                        radius = 6.5f,
                        damage = 17f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = e.category.accentColor
                    )
                }
            }
            EnemyCategory.ELITE -> {
                val baseAngle = atan2(dy, dx)
                val offsets = floatArrayOf(-0.22f, 0f, 0.22f)
                for (off in offsets) {
                    val a = baseAngle + off
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = e.y + e.category.radius * 0.7f,
                        vx = cos(a) * 340f * speedScale,
                        vy = sin(a) * 340f * speedScale,
                        radius = 6f,
                        damage = 16f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = e.category.accentColor
                    )
                }
            }
            EnemyCategory.SPECIAL -> {
                for (i in 0 until 6) {
                    val angle = i * (Math.PI.toFloat() * 2f / 6f) + e.phaseOffset
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = e.y,
                        vx = cos(angle) * 220f * speedScale,
                        vy = sin(angle) * 220f * speedScale,
                        radius = 6f,
                        damage = 15f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = e.category.accentColor
                    )
                }
            }
            EnemyCategory.MINI_BOSS -> {
                val baseAngle = atan2(dy, dx)
                for (i in -2..2) {
                    val a = baseAngle + i * 0.16f
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = e.x,
                        y = e.y + e.category.radius * 0.6f,
                        vx = cos(a) * 310f * speedScale,
                        vy = sin(a) * 310f * speedScale,
                        radius = 7f,
                        damage = 19f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = e.category.accentColor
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
