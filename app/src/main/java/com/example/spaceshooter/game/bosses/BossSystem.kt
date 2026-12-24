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
    VOID_REAPER(
        bossName = "VOID REAPER",
        title = "Sector 03 Abyssal Entity",
        baseHp = 2350f,
        radius = 68f,
        primaryColor = Color(0xFF7E22CE),
        accentColor = Color(0xFFC084FC),
        scoreReward = 7200,
        creditReward = 540
    ),
    TITAN_OVERLORD(
        bossName = "TITAN OVERLORD",
        title = "Sector 04 Industrial War Machine",
        baseHp = 2900f,
        radius = 72f,
        primaryColor = Color(0xFF64748B),
        accentColor = Color(0xFFFB923C),
        scoreReward = 9000,
        creditReward = 680
    ),
    NEBULA_EMPEROR(
        bossName = "NEBULA EMPEROR",
        title = "Sector 05 Cosmic Sovereign",
        baseHp = 3500f,
        radius = 74f,
        primaryColor = Color(0xFF9333EA),
        accentColor = Color(0xFF22D3EE),
        scoreReward = 12000,
        creditReward = 900
    ),
    ABYSSAL_LEVIATHAN(
        bossName = "ABYSSAL LEVIATHAN",
        title = "Sector 06 Deep-Void Carapace",
        baseHp = 3850f,
        radius = 74f,
        primaryColor = Color(0xFF7E22CE),
        accentColor = Color(0xFF22D3EE),
        scoreReward = 13200,
        creditReward = 980
    ),
    XENOMORPH_QUEEN(
        bossName = "XENOMORPH QUEEN",
        title = "Sector 07 Chitin Brood Sovereign",
        baseHp = 4150f,
        radius = 74f,
        primaryColor = Color(0xFF0F766E),
        accentColor = Color(0xFF4ADE80),
        scoreReward = 14400,
        creditReward = 1060
    ),
    ECLIPSE_SERAPH(
        bossName = "ECLIPSE SERAPH",
        title = "Sector 08 Solar-Void Seraphim",
        baseHp = 4450f,
        radius = 76f,
        primaryColor = Color(0xFFDC2626),
        accentColor = Color(0xFFFBBF24),
        scoreReward = 15800,
        creditReward = 1140
    ),
    RIFT_STALKER(
        bossName = "RIFT STALKER",
        title = "Sector 09 Dimensional Razor",
        baseHp = 4750f,
        radius = 72f,
        primaryColor = Color(0xFF6366F1),
        accentColor = Color(0xFFE879F9),
        scoreReward = 17200,
        creditReward = 1220
    ),
    NECRO_COLOSSUS(
        bossName = "NECRO COLOSSUS",
        title = "Sector 10 Bone-Iron Dreadnought",
        baseHp = 5100f,
        radius = 78f,
        primaryColor = Color(0xFF4D7C0F),
        accentColor = Color(0xFFA3E635),
        scoreReward = 18600,
        creditReward = 1320
    ),
    STAR_EATER(
        bossName = "STAR EATER",
        title = "Sector 11 Singularity Maw",
        baseHp = 5450f,
        radius = 76f,
        primaryColor = Color(0xFF9333EA),
        accentColor = Color(0xFFF59E0B),
        scoreReward = 20200,
        creditReward = 1420
    ),
    ASTRAL_ARACHNID(
        bossName = "ASTRAL ARACHNID",
        title = "Sector 12 Cyber-Web Weaver",
        baseHp = 5800f,
        radius = 75f,
        primaryColor = Color(0xFF1D4ED8),
        accentColor = Color(0xFF2DD4BF),
        scoreReward = 21800,
        creditReward = 1520
    ),
    CHRONO_CHIMERA(
        bossName = "CHRONO CHIMERA",
        title = "Sector 13 Temporal Serpentine",
        baseHp = 6150f,
        radius = 76f,
        primaryColor = Color(0xFF0D9488),
        accentColor = Color(0xFFFACC15),
        scoreReward = 23500,
        creditReward = 1640
    ),
    NULL_MATRIARCH(
        bossName = "NULL MATRIARCH",
        title = "Sector 14 Gothic Cathedral Core",
        baseHp = 6550f,
        radius = 78f,
        primaryColor = Color(0xFF9F1239),
        accentColor = Color(0xFFFB7185),
        scoreReward = 25200,
        creditReward = 1760
    ),
    ENTROPY_APEX(
        bossName = "ENTROPY APEX",
        title = "Sector 15 Supernova Sovereign",
        baseHp = 7100f,
        radius = 80f,
        primaryColor = Color(0xFF7C3AED),
        accentColor = Color(0xFF22D3EE),
        scoreReward = 28500,
        creditReward = 2000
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

    fun spawnBoss(
        archetype: BossArchetype,
        sector: Int,
        worldWidth: Float,
        healthMultiplierOverride: Float? = null
    ): BossEntity {
        val safeSector = sector.coerceAtLeast(1)
        val isTexturedFivePool = BossAssetCatalog.hasCustomSprite(archetype)
        val baseHp = when {
            safeSector == 1 && archetype == BossArchetype.CYGNUS_GUARDIAN -> archetype.baseHp
            safeSector == 2 && archetype == BossArchetype.ORBITAL_DESTROYER -> archetype.baseHp
            safeSector >= 3 && isTexturedFivePool -> {
                val sectorScaledFloor = maxOf(archetype.baseHp, BossArchetype.ORBITAL_DESTROYER.baseHp)
                val mult = healthMultiplierOverride
                    ?: com.example.spaceshooter.config.CombatBalanceConfiguration.bossHealthMultiplier(safeSector)
                sectorScaledFloor * mult
            }
            else ->
                archetype.baseHp * (1f + (safeSector - 1).coerceAtMost(24) * 0.28f)
        }
        val maxHp = if (safeSector <= 2 && healthMultiplierOverride != null) {
            (baseHp * healthMultiplierOverride).coerceAtLeast(archetype.baseHp * 0.78f)
        } else {
            baseHp
        }
        val boss = BossEntity(
            id = nextBossId++,
            archetype = archetype,
            sector = safeSector,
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
        aggressionMultiplierOverride: Float? = null,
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

                // Movement per phase, archetype & endless level tier
                val bossConfig = BossAssetCatalog.configFor(boss.archetype)
                val aggression = aggressionMultiplierOverride
                    ?: com.example.spaceshooter.config.CombatBalanceConfiguration.bossAggressionMultiplier(boss.sector)
                val lateralRange = (worldWidth * 0.34f).coerceAtLeast(140f)
                val speedBase = bossConfig?.moveSpeedFactor
                    ?: if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 0.72f else 0.92f
                val speedFactor = speedBase * (0.9f + 0.1f * aggression) + (boss.phase - 1) * 0.38f
                boss.x = worldWidth * 0.5f + sin(boss.movePhase * speedFactor) * lateralRange
                boss.y = restingY + cos(boss.movePhase * 1.4f) * (12f + boss.phase * 5f)

                boss.attackTimer -= scaledDt
                if (boss.attackTimer <= 0f) {
                    boss.state = BossLifecycleState.ATTACKING
                    boss.attackVisualTimer = 0.28f
                    fireBossPrimaryPattern(boss, playerX, playerY, projectileManager, aggression)
                    val baseCd = bossConfig?.primaryAttackCooldownSec
                        ?: if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 1.38f else 1.05f
                    boss.attackTimer = ((baseCd - boss.phase * 0.16f) / aggression).coerceAtLeast(0.42f)
                }

                boss.secondaryAttackTimer -= scaledDt
                if (boss.secondaryAttackTimer <= 0f) {
                    boss.state = BossLifecycleState.ATTACKING
                    boss.attackVisualTimer = 0.28f
                    fireBossSecondaryPattern(boss, playerX, playerY, projectileManager)
                    val secCd = bossConfig?.secondaryAttackCooldownSec
                        ?: if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) 3.1f else 2.25f
                    boss.secondaryAttackTimer = ((secCd - boss.phase * 0.3f) / aggression).coerceAtLeast(1.05f)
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
        projectileManager: ProjectileManager,
        aggressionOverride: Float? = null
    ) {
        val effectiveAggro = aggressionOverride
            ?: com.example.spaceshooter.config.CombatBalanceConfiguration.bossAggressionMultiplier(boss.sector)
        val sectorSpeedBoost = if (boss.sector <= 2 && aggressionOverride == null) {
            1f
        } else {
            (1f + (effectiveAggro - 1f) * 0.55f).coerceIn(0.82f, 1.36f)
        }
        if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) {
            // Predictable 3-way and dual-cannon bursts scaling smoothly with sector
            val speed = (250f + boss.phase * 24f) * sectorSpeedBoost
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
            val speed = (315f + boss.phase * 38f) * sectorSpeedBoost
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

        if (boss.archetype == BossArchetype.VOID_REAPER) {
            val baseSpd = BossAssetCatalog.configFor(boss.archetype)?.projectileBaseSpeed ?: 320f
            val baseDmg = BossAssetCatalog.configFor(boss.archetype)?.projectileBaseDamage ?: 18f
            val speed = (baseSpd + boss.phase * 34f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    // Twin scythe wing energy orbs sweeping inward + aimed violet bolt
                    for (side in floatArrayOf(-1f, 1f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + side * 58f,
                            y = boss.y + boss.archetype.radius * 0.45f,
                            vx = -side * 75f,
                            vy = speed,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = boss.archetype.accentColor
                        )
                    }
                    val a = atan2(playerY - boss.y, playerX - boss.x)
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x,
                        y = boss.y + boss.archetype.radius * 0.55f,
                        vx = cos(a) * speed,
                        vy = sin(a) * speed,
                        radius = 8f,
                        damage = baseDmg + 2f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = boss.archetype.primaryColor
                    )
                }
                2 -> {
                    // Crescent arc of 5 violet plasma blades
                    val baseAngle = atan2(playerY - boss.y, playerX - boss.x)
                    for (i in -2..2) {
                        val a = baseAngle + i * 0.21f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + i * 16f,
                            y = boss.y + boss.archetype.radius * 0.5f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = boss.archetype.accentColor
                        )
                    }
                }
                else -> {
                    // Abyssal counter-rotating 8-arm singularity ring
                    boss.spiralAngle -= 0.44f
                    val arms = 8
                    for (i in 0 until arms) {
                        val a = boss.spiralAngle + i * ((Math.PI.toFloat() * 2f) / arms)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.90f,
                            vy = sin(a) * speed * 0.90f,
                            radius = 8f,
                            damage = baseDmg + 2f,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = boss.archetype.accentColor
                        )
                    }
                }
            }
            return
        }

        if (boss.archetype == BossArchetype.TITAN_OVERLORD) {
            val baseSpd = BossAssetCatalog.configFor(boss.archetype)?.projectileBaseSpeed ?: 295f
            val baseDmg = BossAssetCatalog.configFor(boss.archetype)?.projectileBaseDamage ?: 20f
            val speed = (baseSpd + boss.phase * 30f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    // Heavy industrial quad shoulder cannons
                    for (offsetX in floatArrayOf(-56f, -24f, 24f, 56f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.58f,
                            vx = offsetX * 0.45f,
                            vy = speed,
                            radius = 8.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = boss.archetype.accentColor
                        )
                    }
                }
                2 -> {
                    // Siege artillery fan + central molten reactor blast
                    val baseAngle = atan2(playerY - boss.y, playerX - boss.x)
                    for (i in -2..2) {
                        val a = baseAngle + i * 0.16f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.62f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = if (i == 0) 10f else 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i == 0) Color(0xFFFEF08A) else boss.archetype.accentColor
                        )
                    }
                }
                else -> {
                    // Overdrive reactor barrage: 12-spoke industrial ring
                    boss.spiralAngle += 0.34f
                    val arms = 12
                    for (i in 0 until arms) {
                        val a = boss.spiralAngle + i * ((Math.PI.toFloat() * 2f) / arms)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.85f,
                            vy = sin(a) * speed * 0.85f,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = boss.archetype.accentColor
                        )
                    }
                }
            }
            return
        }

        if (boss.archetype == BossArchetype.NEBULA_EMPEROR) {
            val baseSpd = BossAssetCatalog.configFor(boss.archetype)?.projectileBaseSpeed ?: 330f
            val baseDmg = BossAssetCatalog.configFor(boss.archetype)?.projectileBaseDamage ?: 21f
            val speed = (baseSpd + boss.phase * 36f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    // Sovereign twin-lance cyan beams + outer gold orbs
                    for (offsetX in floatArrayOf(-30f, 30f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.7f,
                            vx = offsetX * 0.35f,
                            vy = speed * 1.08f,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = boss.archetype.accentColor
                        )
                    }
                    val a = atan2(playerY - boss.y, playerX - boss.x)
                    for (i in -1..1) {
                        val ang = a + i * 0.24f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.55f,
                            vx = cos(ang) * speed,
                            vy = sin(ang) * speed,
                            radius = 8.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = Color(0xFFFACC15)
                        )
                    }
                }
                2 -> {
                    // Regal 6-node crystal fan
                    val baseAngle = atan2(playerY - boss.y, playerX - boss.x)
                    for (i in -2..2) {
                        val a = baseAngle + i * 0.15f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.6f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (i % 2 == 0) boss.archetype.accentColor else Color(0xFFFACC15)
                        )
                    }
                }
                else -> {
                    // Final Cosmic Sovereign 12-star alternating gold/cyan nova spiral
                    boss.spiralAngle += 0.42f
                    val arms = 12
                    for (i in 0 until arms) {
                        val a = boss.spiralAngle + i * ((Math.PI.toFloat() * 2f) / arms)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.90f,
                            vy = sin(a) * speed * 0.90f,
                            radius = 8f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i % 2 == 0) Color(0xFF22D3EE) else Color(0xFFFACC15)
                        )
                    }
                }
            }
            return
        }

        if (fireNewCosmicBossPattern(boss, playerX, playerY, sectorSpeedBoost, projectileManager)) {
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
        val speed = if (boss.archetype == BossArchetype.CYGNUS_GUARDIAN) {
            225f + (boss.sector - 1).coerceIn(0, 10) * 6f
        } else {
            265f + boss.sector.coerceAtMost(12) * 10f
        }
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
