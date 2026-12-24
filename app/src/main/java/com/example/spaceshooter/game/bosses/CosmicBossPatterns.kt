package com.example.spaceshooter.game.bosses

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.projectiles.ProjectileManager
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bespoke 3-phase primary combat patterns for the 10 cosmic void & bio-mechanical bosses
 * introduced on Levels 6 through 15. Returns true if the archetype was handled.
 */
internal fun fireNewCosmicBossPattern(
    boss: BossEntity,
    playerX: Float,
    playerY: Float,
    sectorSpeedBoost: Float,
    projectileManager: ProjectileManager
): Boolean {
    val cfg = BossAssetCatalog.configFor(boss.archetype) ?: return false
    val baseDmg = cfg.projectileBaseDamage
    val aim = atan2(playerY - boss.y, playerX - boss.x)
    val twoPi = Math.PI.toFloat() * 2f

    when (boss.archetype) {
        BossArchetype.ABYSSAL_LEVIATHAN -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 32f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (side in floatArrayOf(-1f, 1f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + side * 62f,
                            y = boss.y + boss.archetype.radius * 0.45f,
                            vx = -side * 88f,
                            vy = speed * 0.96f,
                            radius = 8.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = boss.archetype.accentColor
                        )
                    }
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x,
                        y = boss.y + boss.archetype.radius * 0.58f,
                        vx = cos(aim) * speed * 1.05f,
                        vy = sin(aim) * speed * 1.05f,
                        radius = 9f,
                        damage = baseDmg + 2f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = boss.archetype.primaryColor
                    )
                }
                2 -> {
                    val phaseShift = sin(boss.movePhase * 2.5f) * 0.14f
                    for (i in -2..2) {
                        val a = aim + i * 0.19f + phaseShift
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + i * 18f,
                            y = boss.y + boss.archetype.radius * 0.52f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
                else -> {
                    boss.spiralAngle += 0.36f
                    for (i in 0 until 10) {
                        val dir = if (i % 2 == 0) 1f else -1f
                        val a = boss.spiralAngle * dir + i * (twoPi / 10f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.88f,
                            vy = sin(a) * speed * 0.88f,
                            radius = 8f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.XENOMORPH_QUEEN -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 30f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (offsetX in floatArrayOf(-50f, -18f, 18f, 50f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.56f,
                            vx = offsetX * 0.72f,
                            vy = speed * 0.94f,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = boss.archetype.accentColor
                        )
                    }
                }
                2 -> {
                    for (i in -2..2) {
                        val a = aim + i * 0.16f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.6f,
                            vx = cos(a) * speed * 1.02f,
                            vy = sin(a) * speed * 1.02f,
                            radius = 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = if (i == 0) Color(0xFFD9F99D) else boss.archetype.accentColor
                        )
                    }
                }
                else -> {
                    boss.spiralAngle += 0.40f
                    for (i in 0 until 10) {
                        val a = boss.spiralAngle + i * (twoPi / 10f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.86f,
                            vy = sin(a) * speed * 0.86f,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i % 2 == 0) boss.archetype.accentColor else Color(0xFFD9F99D)
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.ECLIPSE_SERAPH -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 34f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (offsetX in floatArrayOf(-38f, 38f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.65f,
                            vx = -offsetX * 0.4f,
                            vy = speed * 1.08f,
                            radius = 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = Color(0xFFFDE047)
                        )
                    }
                    projectileManager.spawn(
                        fromPlayer = false,
                        x = boss.x,
                        y = boss.y + boss.archetype.radius * 0.55f,
                        vx = cos(aim) * speed,
                        vy = sin(aim) * speed,
                        radius = 9f,
                        damage = baseDmg + 2f,
                        style = ProjectileStyle.BOSS_PLASMA,
                        color = boss.archetype.primaryColor
                    )
                }
                2 -> {
                    for (i in -3..3) {
                        if (i == 0) continue
                        val a = aim + i * 0.14f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.58f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 7f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = if (i % 2 == 0) boss.archetype.accentColor else Color(0xFFFDE047)
                        )
                    }
                }
                else -> {
                    boss.spiralAngle += 0.34f
                    for (i in 0 until 12) {
                        val a = boss.spiralAngle + i * (twoPi / 12f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.90f,
                            vy = sin(a) * speed * 0.90f,
                            radius = 7.5f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (i % 2 == 0) boss.archetype.primaryColor else Color(0xFFFDE047)
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.RIFT_STALKER -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 38f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (i in -1..1) {
                        val a = aim + i * 0.28f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + i * 28f,
                            y = boss.y + boss.archetype.radius * 0.5f,
                            vx = cos(a) * speed * 1.06f,
                            vy = sin(a) * speed * 1.06f,
                            radius = 7f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = boss.archetype.accentColor
                        )
                    }
                }
                2 -> {
                    for (side in floatArrayOf(-1f, 1f)) {
                        for (k in 0..1) {
                            val a = aim + side * (0.14f + k * 0.16f)
                            projectileManager.spawn(
                                fromPlayer = false,
                                x = boss.x + side * 44f,
                                y = boss.y + boss.archetype.radius * 0.45f,
                                vx = cos(a) * speed * 1.05f,
                                vy = sin(a) * speed * 1.05f,
                                radius = 7f,
                                damage = baseDmg,
                                style = ProjectileStyle.ENEMY_DART,
                                color = if (k == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                            )
                        }
                    }
                }
                else -> {
                    boss.spiralAngle -= 0.48f
                    for (i in 0 until 9) {
                        val a = boss.spiralAngle + i * (twoPi / 9f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.96f,
                            vy = sin(a) * speed * 0.96f,
                            radius = 7.5f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.ENEMY_DART,
                            color = if (i % 3 == 0) boss.archetype.primaryColor else boss.archetype.accentColor
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.NECRO_COLOSSUS -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 28f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (offsetX in floatArrayOf(-64f, -24f, 24f, 64f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.58f,
                            vx = offsetX * 0.40f,
                            vy = speed,
                            radius = 9f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = boss.archetype.accentColor
                        )
                    }
                }
                2 -> {
                    for (i in -2..2) {
                        val a = aim + i * 0.17f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.62f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = if (i == 0) 10.5f else 8f,
                            damage = baseDmg + if (i == 0) 3f else 0f,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i == 0) Color(0xFFECFCCB) else boss.archetype.accentColor
                        )
                    }
                }
                else -> {
                    boss.spiralAngle += 0.31f
                    for (i in 0 until 10) {
                        val a = boss.spiralAngle + i * (twoPi / 10f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.84f,
                            vy = sin(a) * speed * 0.84f,
                            radius = 8.5f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.STAR_EATER -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 32f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (side in floatArrayOf(-1f, 1f)) {
                        for (k in 0..1) {
                            projectileManager.spawn(
                                fromPlayer = false,
                                x = boss.x + side * (32f + k * 34f),
                                y = boss.y + boss.archetype.radius * 0.52f,
                                vx = -side * (35f + k * 55f),
                                vy = speed * (0.98f - k * 0.08f),
                                radius = 8.5f,
                                damage = baseDmg,
                                style = ProjectileStyle.ENEMY_ORB,
                                color = if (k == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                            )
                        }
                    }
                }
                2 -> {
                    for (i in -3..3) {
                        val a = aim + i * 0.14f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.58f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
                else -> {
                    boss.spiralAngle -= 0.39f
                    for (i in 0 until 12) {
                        val a = boss.spiralAngle + i * (twoPi / 12f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.88f,
                            vy = sin(a) * speed * 0.88f,
                            radius = 8f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.ASTRAL_ARACHNID -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 34f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (offsetX in floatArrayOf(-70f, -40f, 40f, 70f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.42f,
                            vx = -offsetX * 0.55f,
                            vy = speed * 1.02f,
                            radius = 7f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = boss.archetype.accentColor
                        )
                    }
                }
                2 -> {
                    for (i in -3..3) {
                        val a = (Math.PI.toFloat() / 2f) + i * 0.22f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + i * 14f,
                            y = boss.y + boss.archetype.radius * 0.52f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
                else -> {
                    boss.spiralAngle += 0.46f
                    for (i in 0 until 10) {
                        val a = boss.spiralAngle + i * (twoPi / 10f)
                        val spdScale = if (i % 2 == 0) 0.96f else 0.78f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * spdScale,
                            vy = sin(a) * speed * spdScale,
                            radius = 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = if (i % 2 == 0) boss.archetype.accentColor else Color(0xFFCCFBF1)
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.CHRONO_CHIMERA -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 34f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    val swing = sin(boss.movePhase * 3.0f) * 0.20f
                    for (offsetX in floatArrayOf(-36f, 0f, 36f)) {
                        val a = aim + swing * if (offsetX == 0f) 0f else (offsetX / 36f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.6f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = if (offsetX == 0f) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
                2 -> {
                    for (i in -2..2) {
                        val a1 = aim + i * 0.16f - 0.08f
                        val a2 = aim + i * 0.16f + 0.08f
                        val a = if (i % 2 == 0) a1 else a2
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.56f,
                            vx = cos(a) * speed * (if (i % 2 == 0) 1.04f else 0.88f),
                            vy = sin(a) * speed * (if (i % 2 == 0) 1.04f else 0.88f),
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
                else -> {
                    boss.spiralAngle += 0.37f
                    for (i in 0 until 12) {
                        val sign = if (i % 2 == 0) 1f else -1f
                        val a = boss.spiralAngle * sign + i * (twoPi / 12f)
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.88f,
                            vy = sin(a) * speed * 0.88f,
                            radius = 7.5f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.NULL_MATRIARCH -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 34f) * sectorSpeedBoost
            when (boss.phase) {
                1 -> {
                    for (offsetX in floatArrayOf(-46f, 46f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.66f,
                            vx = offsetX * 0.25f,
                            vy = speed * 1.08f,
                            radius = 8.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = boss.archetype.accentColor
                        )
                    }
                    for (i in -1..1) {
                        val a = aim + i * 0.22f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.55f,
                            vx = cos(a) * speed * 0.94f,
                            vy = sin(a) * speed * 0.94f,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = Color(0xFFFFE4E6)
                        )
                    }
                }
                2 -> {
                    for (i in -3..3) {
                        val a = aim + i * 0.15f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + i * 10f,
                            y = boss.y + boss.archetype.radius * 0.58f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 8f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
                else -> {
                    boss.spiralAngle -= 0.35f
                    for (i in 0 until 12) {
                        val a = boss.spiralAngle + i * (twoPi / 12f)
                        val waveRad = if (i % 2 == 0) 8.5f else 7f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * (if (i % 2 == 0) 0.94f else 0.80f),
                            vy = sin(a) * speed * (if (i % 2 == 0) 0.94f else 0.80f),
                            radius = waveRad,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = if (i % 2 == 0) boss.archetype.accentColor else boss.archetype.primaryColor
                        )
                    }
                }
            }
            return true
        }

        BossArchetype.ENTROPY_APEX -> {
            val speed = (cfg.projectileBaseSpeed + boss.phase * 36f) * sectorSpeedBoost
            val gold = Color(0xFFFACC15)
            when (boss.phase) {
                1 -> {
                    for (offsetX in floatArrayOf(-58f, 0f, 58f)) {
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x + offsetX,
                            y = boss.y + boss.archetype.radius * 0.64f,
                            vx = offsetX * 0.42f,
                            vy = speed * 1.06f,
                            radius = 8.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = if (offsetX == 0f) gold else boss.archetype.accentColor
                        )
                    }
                    for (i in -1..1) {
                        val a = aim + i * 0.24f
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.56f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 7.5f,
                            damage = baseDmg,
                            style = ProjectileStyle.ENEMY_DART,
                            color = boss.archetype.primaryColor
                        )
                    }
                }
                2 -> {
                    for (i in -3..3) {
                        val a = aim + i * 0.14f
                        val c = when (Math.abs(i) % 3) {
                            0 -> gold
                            1 -> boss.archetype.accentColor
                            else -> boss.archetype.primaryColor
                        }
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y + boss.archetype.radius * 0.6f,
                            vx = cos(a) * speed,
                            vy = sin(a) * speed,
                            radius = 8f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.BOSS_PLASMA,
                            color = c
                        )
                    }
                }
                else -> {
                    boss.spiralAngle += 0.44f
                    for (i in 0 until 14) {
                        val a = boss.spiralAngle + i * (twoPi / 14f)
                        val c = when (i % 3) {
                            0 -> boss.archetype.accentColor
                            1 -> gold
                            else -> boss.archetype.primaryColor
                        }
                        projectileManager.spawn(
                            fromPlayer = false,
                            x = boss.x,
                            y = boss.y,
                            vx = cos(a) * speed * 0.90f,
                            vy = sin(a) * speed * 0.90f,
                            radius = 8f,
                            damage = baseDmg + 1f,
                            style = ProjectileStyle.ENEMY_ORB,
                            color = c
                        )
                    }
                }
            }
            return true
        }

        else -> return false
    }
}
