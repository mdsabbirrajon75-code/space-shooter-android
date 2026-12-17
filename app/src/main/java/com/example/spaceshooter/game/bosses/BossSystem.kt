package com.example.spaceshooter.game.bosses

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.game.combat.CombatEvent
import com.example.spaceshooter.game.combat.CombatEventManager
import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.components.HealthComponent
import com.example.spaceshooter.game.projectiles.ProjectileManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class BossArchetype(
    val bossName: String,
    val title: String,
    val baseHp: Float,
    val radius: Float,
    val primaryColor: Color,
    val accentColor: Color,
    val scoreReward: Int,
    val creditReward: Int
) {
    CYGNUS_GUARDIAN(
        bossName = "CYGNUS GUARDIAN",
        title = "Sector 01 Orbital Sentinel",
        baseHp = 950f,
        radius = 56f,
        primaryColor = Color(0xFF0EA5E9),
        accentColor = Color(0xFF67E8F9),
        scoreReward = 3000,
        creditReward = 240
    ),
    ORBITAL_DESTROYER(
        bossName = "ORBITAL DESTROYER",
        title = "Sector 02 Siege Dreadnought",
        baseHp = 1850f,
        radius = 66f,
        primaryColor = Color(0xFFE11D48),
        accentColor = Color(0xFFFBBF24),
        scoreReward = 5500,
        creditReward = 420
    ),
    CHRONOS_SENTINEL(
        bossName = "CHRONOS SENTINEL",
        title = "Orbital Ring Guardian",
        baseHp = 1350f,
        radius = 58f,
        primaryColor = Color(0xFF0EA5E9),
        accentColor = Color(0xFF67E8F9),
        scoreReward = 3500,
        creditReward = 260
    ),
    CRIMSON_LEVIATHAN(
        bossName = "CRIMSON LEVIATHAN",
        title = "Siege Dreadnought",
        baseHp = 1850f,
        radius = 64f,
        primaryColor = Color(0xFFE11D48),
        accentColor = Color(0xFFFDA4AF),
        scoreReward = 4800,
        creditReward = 350
    ),
    VOID_SOVEREIGN(
        bossName = "VOID SOVEREIGN",
        title = "Tri-Wing Nexus",
        baseHp = 2400f,
        radius = 68f,
        primaryColor = Color(0xFF8B5CF6),
        accentColor = Color(0xFFE879F9),
        scoreReward = 6500,
        creditReward = 480
    ),
    OMEGA_SINGULARITY(
        bossName = "OMEGA SINGULARITY",
        title = "Apex Core Overlord",
        baseHp = 3100f,
        radius = 72f,
        primaryColor = Color(0xFFF59E0B),
        accentColor = Color(0xFFFEF08A),
        scoreReward = 9000,
        creditReward = 650
    )
}

enum class BossLifecycleState {
    NOT_SPAWNED,
    ENTERING,
    ACTIVE,
    ATTACKING,
    DAMAGED,
    DEFEATED;

    val isCombatActive: Boolean
        get() = this == ACTIVE || this == ATTACKING || this == DAMAGED
}

data class BossEntity(
    val id: Long,
    val archetype: BossArchetype,
    val sector: Int,
    var x: Float,
    var y: Float,
    val health: HealthComponent,
    var phase: Int = 1,
    var state: BossLifecycleState = BossLifecycleState.ENTERING,
    var stateTimer: Float = 0f,
    var attackTimer: Float = 1.25f,
    var secondaryAttackTimer: Float = 2.6f,
    var attackVisualTimer: Float = 0f,
    var movePhase: Float = 0f,
    var spiralAngle: Float = 0f,
    var flashTimer: Float = 0f,
    var defeatExplosionTimer: Float = 0f,
    var rewardsGranted: Boolean = false
)

class BossEncounterController {
    var activeBoss: BossEntity? = null
        private set
    private var nextBossId = 10_000L

    val currentState: BossLifecycleState
        get() = activeBoss?.state ?: BossLifecycleState.NOT_SPAWNED

    fun spawnBoss(archetype: BossArchetype, sector: Int, worldWidth: Float): BossEntity {
        val hpScale = if (archetype == BossArchetype.CYGNUS_GUARDIAN || archetype == BossArchetype.ORBITAL_DESTROYER) {
            1f
        } else {
            1f + (sector - 1) * 0.28f
        }
        val maxHp = archetype.baseHp * hpScale
        val boss = BossEntity(
            id = nextBossId++,
            archetype = archetype,
            sector = sector,
            x = worldWidth * 0.5f,
            y = -110f,
            health = HealthComponent(maxHp, maxHp),
            state = BossLifecycleState.ENTERING
        )
        activeBoss = boss
        return boss
    }

    fun update(
        dt: Float,
        worldWidth: Float,
        playerX: Float,
        playerY: Float,
        enemyTimeScale: Float,
        projectileManager: ProjectileManager,
        eventManager: CombatEventManager,
        restingY: Float = 215f,
        onDefeatSequenceFinished: (BossEntity) -> Unit
    ) {
        val boss = activeBoss ?: return
        val scaledDt = dt * enemyTimeScale

        if (boss.flashTimer > 0f) {
            boss.flashTimer = (boss.flashTimer - dt).coerceAtLeast(0f)
        }
        if (boss.attackVisualTimer > 0f) {
            boss.attackVisualTimer = (boss.attackVisualTimer - scaledDt).coerceAtLeast(0f)
        }
        boss.stateTimer += scaledDt
        boss.movePhase += scaledDt

        when (boss.state) {
            BossLifecycleState.NOT_SPAWNED -> Unit
            BossLifecycleState.ENTERING -> {
                boss.y += 165f * dt
                if (boss.y >= restingY) {
                    boss.y = restingY
                    boss.state = BossLifecycleState.ACTIVE
                    boss.stateTimer = 0f
                }
            }
            BossLifecycleState.ACTIVE,
            BossLifecycleState.ATTACKING,
            BossLifecycleState.DAMAGED -> {
                // Recover transient ATTACKING / DAMAGED visual states smoothly back to ACTIVE
                if (boss.state == BossLifecycleState.DAMAGED && boss.flashTimer <= 0f) {
                    boss.state = if (boss.attackVisualTimer > 0f) BossLifecycleState.ATTACKING else BossLifecycleState.ACTIVE
                } else if (boss.state == BossLifecycleState.ATTACKING && boss.attackVisualTimer <= 0f) {
                    boss.state = BossLifecycleState.ACTIVE
                }

                // Multi-phase threshold evaluation
                val hpRatio = boss.health.ratio
                val targetPhase = when {
                    hpRatio <= 0.33f -> 3
                    hpRatio <= 0.66f -> 2
                    else -> 1
                }
                if (targetPhase > boss.phase) {
                    boss.phase = targetPhase
                    boss.stateTimer = 0f
                    boss.attackTimer = 0.75f
                    eventManager.emit(CombatEvent.BossPhaseChanged(boss.archetype.bossName, boss.phase))
                }

                // Movement per phase & archetype
                val lateralRange = (worldWidth * 0.34f).coerceAtLeast(140f)
                val speedBase = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 0.72f else 0.92f
                val speedFactor = speedBase + (boss.phase - 1) * 0.38f
                boss.x = worldWidth * 0.5f + sin(boss.movePhase * speedFactor) * lateralRange
                boss.y = restingY + cos(boss.movePhase * 1.4f) * (12f + boss.phase * 5f)

                boss.attackTimer -= scaledDt
                if (boss.attackTimer <= 0f) {
                    boss.state = BossLifecycleState.ATTACKING
                    boss.attackVisualTimer = 0.28f
                    fireBossPrimaryPattern(boss, playerX, playerY, projectileManager)
                    val baseCd = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 1.38f else 1.05f
                    boss.attackTimer = (baseCd - boss.phase * 0.16f).coerceAtLeast(0.42f)
                }

                boss.secondaryAttackTimer -= scaledDt
                if (boss.secondaryAttackTimer <= 0f) {
                    boss.state = BossLifecycleState.ATTACKING
                    boss.attackVisualTimer = 0.28f
                    fireBossSecondaryPattern(boss, playerX, playerY, projectileManager)
                    val secCd = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 3.1f else 2.25f
                    boss.secondaryAttackTimer = (secCd - boss.phase * 0.3f).coerceAtLeast(1.15f)
                }
            }
            BossLifecycleState.DEFEATED -> {
                boss.defeatExplosionTimer += dt
                if (boss.defeatExplosionTimer >= 1.5f) {
                    activeBoss = null
                    onDefeatSequenceFinished(boss)
                }
            }
        }
    }

    fun markBossDamaged(boss: BossEntity) {
        boss.flashTimer = 0.09f
        if (boss.state == BossLifecycleState.ACTIVE || boss.state == BossLifecycleState.ATTACKING) {
            boss.state = BossLifecycleState.DAMAGED
        }
    }

    fun markBossDefeated(boss: BossEntity): Boolean {
        if (boss.state != BossLifecycleState.DEFEATED) {
            boss.state = BossLifecycleState.DEFEATED
            boss.defeatExplosionTimer = 0f
            return true
        }
        return false
    }

    private fun fireBossPrimaryPattern(
        boss: BossEntity,
        playerX: Float,
        playerY: Float,
        projectileManager: ProjectileManager
    ) {
        if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) {
            // Beginner-friendly predictable 3-way and dual-cannon bursts
            val speed = 250f + boss.phase * 24f
            val baseAngle = atan2(playerY - boss.y, playerX - boss.x)
            val spreadCount = if (boss.phase >= 2) 2 else 1
            for (i in -spreadCount..spreadCount) {
                val a = baseAngle + i * 0.24f
                projectileManager.spawn(
                    fromPlayer = false,
                    x = boss.x,
                    y = boss.y + boss.archetype.radius * 0.6f,
                    vx = cos(a) * speed,
                    vy = sin(a) * speed,
                    radius = 7f,
                    damage = 14f,
                    style = ProjectileStyle.BOSS_PLASMA,
                    color = boss.archetype.accentColor
                )
            }
            return
        }

        if (boss.archetype == BossArchetype.ORBITAL_DESTROYER) {
            val speed = 315f + boss.phase * 38f
            when (boss.phase) {
                1 -> {
                    // Twin heavy wing salvo + center aimed orb
                    for (offsetX in floatArrayOf(-44f, 44f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.5f,
                            vx = offsetX * 0.9f,
                            vy = speed,
                            radius = 8f,
                            damage = 18f,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = boss.archetype.accentColor
                        )
                    }
                    val a = atan2(playerY - boss.y, playerX - boss.x)
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x,
                        y = boss.y + boss.archetype.radius * 0.65f,
                        vx = cos(a) * speed,
                        vy = sin(a) * speed,
                        radius = 8.5f,
                        damage = 20f,
                        style = ProjectileStyle.ENEMY_ORB,
                        color = boss.archetype.primaryColor
                    )
                }
                2 -> {
                    // 5-way aimed dart spread + side flank bolts
                    val baseAngle = atan2(playerY - boss.y, playerX - boss.x)
                    for (i in -2..2) {
                        val a = baseAngle + i * 0.17f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.6f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 7.5f,
                            damage = 18f,
                            style = ProjectileStyle.ENEMY_DART,
                            color = boss.archetype.accentColor
                        )
                    }
                }
                else -> {
                    // Phase 3 rotating 10-arm siege spiral
                    boss.spiralAngle += 0.38f
                    val arms = 10
                    for (i in 0 until arms) {
                        val a = boss.spiralAngle + i * ((Math.PI.toFloat() * 2f) / arms)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.88f,
                            vy = sin(a) * speed * 0.88f,
                            radius = 7.5f,
                            damage = 19f,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = boss.archetype.accentColor
                        )
                    }
                }
            }
            return
        }

        // Remaining extended sector bosses
        val speed = 285f + boss.phase * 35f + boss.sector * 15f
        when (boss.phase) {
            1 -> {
                val baseAngle = atan2(playerY - boss.y, playerX - boss.x)
                for (i in -1..1) {
                    val a = baseAngle + i * 0.22f
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x,
                        y = boss.y + boss.archetype.radius * 0.65f,
                        vx = cos(a) * speed,
                        vy = sin(a) * speed,
                        radius = 7.5f,
                        damage = 18f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = boss.archetype.accentColor
                    )
                }
            }
            2 -> {
                for (offsetX in floatArrayOf(-38f, 38f)) {
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x + offsetX,
                        y = boss.y + boss.archetype.radius * 0.5f,
                        vx = offsetX * 1.4f,
                        vy = speed,
                        radius = 8f,
                        damage = 20f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = boss.archetype.accentColor
                    )
                }
                val baseAngle = atan2(playerY - boss.y, playerX - boss.x)
                for (i in -2..2) {
                    val a = baseAngle + i * 0.16f
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x,
                        y = boss.y + boss.archetype.radius * 0.6f,
                        vx = cos(a) * speed,
                        vy = sin(a) * speed,
                        radius = 7f,
                        damage = 17f,
                        style = ProjectileStyle.ENEMY_DART,
                        color = boss.archetype.primaryColor
                    )
                }
            }
            else -> {
                boss.spiralAngle += 0.42f
                val arms = 8
                for (i in 0 until arms) {
                    val a = boss.spiralAngle + i * ((Math.PI.toFloat() * 2f) / arms)
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x,
                        y = boss.y,
                        vx = cos(a) * speed * 0.92f,
                        vy = sin(a) * speed * 0.92f,
                        radius = 7.5f,
                        damage = 19f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = boss.archetype.accentColor
                    )
                }
            }
        }
    }

    private fun fireBossSecondaryPattern(
        boss: BossEntity,
        playerX: Float,
        playerY: Float,
        projectileManager: ProjectileManager
    ) {
        val count = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) {
            3 + boss.phase
        } else {
            5 + boss.phase * 2
        }
        val spread = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 1.25f else 1.7f
        val startAngle = (Math.PI.toFloat() / 2f) - spread * 0.5f
        val step = spread / (count - 1).coerceAtLeast(1)
        val speed = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 225f else 265f + boss.sector * 14f
        for (i in 0 until count) {
            val a = startAngle + i * step
            projectileManager.spawn(
                fromPlayer = false,
                x = boss.x,
                y = boss.y + boss.archetype.radius * 0.55f,
                vx = cos(a) * speed,
                vy = sin(a) * speed,
                radius = 7f,
                damage = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 14f else 17f,
                style = ProjectileStyle.ENEMY_ORB,
                color = boss.archetype.accentColor
            )
        }
    }

    fun clear() {
        activeBoss = null
    }
}
