package com.example.spaceshooter.game.combat

import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.game.bosses.BossEncounterController
import com.example.spaceshooter.game.bosses.BossEntity
import com.example.spaceshooter.game.bosses.BossLifecycleState
import com.example.spaceshooter.game.enemies.AsteroidObstacle
import com.example.spaceshooter.game.enemies.EnemyBehaviorState
import com.example.spaceshooter.game.enemies.EnemyCombatController
import com.example.spaceshooter.game.enemies.EnemyEntity
import com.example.spaceshooter.game.enemies3d.Enemy3DHitboxTest
import com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog
import com.example.spaceshooter.game.player.PlayerShipState
import com.example.spaceshooter.game.powerups.PowerUpDefinition
import com.example.spaceshooter.game.powerups.PowerUpId
import com.example.spaceshooter.game.powerups.PowerUpManager
import com.example.spaceshooter.game.projectiles.ProjectileManager

import com.example.spaceshooter.game.procedural.XpEvolutionController

data class CollisionOutcome(
    val scoreGained: Long = 0L,
    val creditsGained: Int = 0,
    val enemiesDefeated: Int = 0,
    val powerUpsCollected: List<PowerUpDefinition> = emptyList(),
    val playerLostLife: Boolean = false,
    val gameOver: Boolean = false,
    val damageTaken: Float = 0f,
    val activityXpGained: Long = 0L
)

/**
 * Centralized DamageResolver separating collision detection from response,
 * preventing duplicate hit processing per projectile, and respecting invulnerability windows & shields.
 */
class DamageResolver {

    fun resolveAll(
        player: PlayerShipState,
        projectileManager: ProjectileManager,
        enemyController: EnemyCombatController,
        bossController: BossEncounterController,
        powerUpManager: PowerUpManager,
        eventManager: CombatEventManager,
        sector: Int = 1,
        onEnemyDefeatedDrop: (EnemyEntity) -> Unit
    ): CollisionOutcome {
        var scoreGained = 0L
        var creditsGained = 0
        var enemiesDefeated = 0
        var activityXpGained = 0L
        val collectedPowerUps = mutableListOf<PowerUpDefinition>()
        var playerLostLife = false
        var gameOver = false

        val scoreMult = powerUpManager.scoreMultiplier().toLong()
        val creditMult = powerUpManager.creditMultiplier()
        val boss = bossController.activeBoss

        // 1. Player Projectiles -> Enemies, Boss, Asteroids
        projectileManager.forEachActive { proj ->
            if (!proj.fromPlayer) return@forEachActive

            // Check Boss first
            if (boss != null && boss.state.isCombatActive && !proj.hitTargetIds.contains(boss.id)) {
                val r = proj.radius + boss.archetype.radius * 0.86f
                if (distSq(proj.x, proj.y, boss.x, boss.y) <= r * r) {
                    proj.hitTargetIds.add(boss.id)
                    val dmg = proj.damage
                    boss.health.damage(dmg)
                    bossController.markBossDamaged(boss)
                    eventManager.emit(CombatEvent.EnemyDamaged(proj.x, proj.y, dmg.toInt(), boss.archetype.accentColor))

                    if (proj.piercingRemaining > 0) {
                        proj.piercingRemaining--
                    } else {
                        proj.active = false
                    }

                    if (!boss.health.isAlive && bossController.markBossDefeated(boss)) {
                        projectileManager.clearEnemyProjectiles()
                        if (!boss.rewardsGranted) {
                            boss.rewardsGranted = true
                            scoreGained += boss.archetype.scoreReward * scoreMult
                            creditsGained += (boss.archetype.creditReward * creditMult).toInt()
                        }
                        eventManager.emit(
                            CombatEvent.EnemyDefeated(
                                boss.x,
                                boss.y,
                                (boss.archetype.scoreReward * scoreMult).toInt(),
                                isBoss = true,
                                color = boss.archetype.primaryColor
                            )
                        )
                    }
                    if (!proj.active) return@forEachActive
                }
            }

            // Check regular enemies
            for (enemy in enemyController.enemies) {
                if (!enemy.active || enemy.state == EnemyBehaviorState.DEFEATED) continue
                if (proj.hitTargetIds.contains(enemy.id)) continue

                val spec = Enemy3DModelCatalog.specFor(enemy.model3dId)
                if (Enemy3DHitboxTest.intersectsCircle(
                        circleX = proj.x,
                        circleY = proj.y,
                        circleRadius = proj.radius,
                        enemyX = enemy.x,
                        enemyY = enemy.y,
                        headingYawDeg = enemy.headingYawDeg,
                        bankRollDeg = enemy.bankRollDeg,
                        hitbox = spec.hitbox3D
                    )
                ) {
                    proj.hitTargetIds.add(enemy.id)
                    val dmg = if (enemy.category.name == "ARMORED") proj.damage * 0.85f else proj.damage
                    enemy.health.damage(dmg)
                    enemy.damagedFlashTimer = 0.10f
                    if (enemy.state != EnemyBehaviorState.ENTERING) {
                        enemy.state = EnemyBehaviorState.DAMAGED
                    }
                    eventManager.emit(CombatEvent.EnemyDamaged(proj.x, proj.y, dmg.toInt(), spec.accentColor))

                    if (!enemy.health.isAlive) {
                        enemy.state = EnemyBehaviorState.DEFEATED
                        enemy.active = false
                        enemiesDefeated++
                        val pts = enemy.category.scoreReward * scoreMult
                        val cr = (enemy.category.creditReward * creditMult).toInt()
                        scoreGained += pts
                        creditsGained += cr
                        activityXpGained += XpEvolutionController.xpForEnemyDefeat(enemy.category, sector)
                        eventManager.emit(
                            CombatEvent.EnemyDefeated(
                                x = enemy.x,
                                y = enemy.y,
                                scoreAwarded = pts.toInt(),
                                isBoss = false,
                                color = spec.accentColor,
                                explosionEffectId = enemy.explosionEffectId
                            )
                        )
                        onEnemyDefeatedDrop(enemy)
                    }

                    if (proj.piercingRemaining > 0) {
                        proj.piercingRemaining--
                    } else {
                        proj.active = false
                        break
                    }
                }
            }

            if (!proj.active) return@forEachActive

            // Check asteroids
            for (rock in enemyController.asteroids) {
                if (!rock.active || proj.hitTargetIds.contains(rock.id)) continue
                val r = proj.radius + rock.radius
                if (distSq(proj.x, proj.y, rock.x, rock.y) <= r * r) {
                    proj.hitTargetIds.add(rock.id)
                    rock.health.damage(proj.damage)
                    rock.flashTimer = 0.08f
                    if (!rock.health.isAlive) {
                        rock.active = false
                        scoreGained += 45L * scoreMult
                        creditsGained += (4 * creditMult).toInt()
                        eventManager.emit(
                            CombatEvent.EnemyDefeated(rock.x, rock.y, (45 * scoreMult).toInt(), false, androidx.compose.ui.graphics.Color(0xFF94A3B8))
                        )
                    }
                    if (proj.piercingRemaining > 0) {
                        proj.piercingRemaining--
                    } else {
                        proj.active = false
                        break
                    }
                }
            }
        }

        // 2. Collectibles -> Player
        for (pickup in powerUpManager.pickups) {
            if (!pickup.active) continue
            val r = player.radius + pickup.radius + 8f
            if (distSq(player.x, player.y, pickup.x, pickup.y) <= r * r) {
                pickup.active = false
                collectedPowerUps.add(pickup.definition)
                eventManager.emit(
                    CombatEvent.PowerUpCollected(
                        pickup.x,
                        pickup.y,
                        pickup.definition.displayName,
                        pickup.definition.color
                    )
                )
            }
        }

        // 3. Hostile hits -> Player (Enemy Projectiles, Enemies, Asteroids, Boss body)
        val hasAegis = powerUpManager.isActive(PowerUpId.AEGIS_BARRIER)
        val hasPhase = powerUpManager.isActive(PowerUpId.PHASE_CLOAK)

        var incomingPlayerDamage = 0f

        projectileManager.forEachActive { proj ->
            if (proj.fromPlayer) return@forEachActive
            val r = player.radius * 0.72f + proj.radius
            if (distSq(player.x, player.y, proj.x, proj.y) <= r * r) {
                proj.active = false
                if (!hasAegis && !player.isInvulnerable) {
                    incomingPlayerDamage += proj.damage
                }
            }
        }

        if (!hasAegis && !player.isInvulnerable) {
            for (enemy in enemyController.enemies) {
                if (!enemy.active) continue
                val spec = Enemy3DModelCatalog.specFor(enemy.model3dId)
                if (Enemy3DHitboxTest.intersectsCircle(
                        circleX = player.x,
                        circleY = player.y,
                        circleRadius = player.radius * 0.75f,
                        enemyX = enemy.x,
                        enemyY = enemy.y,
                        headingYawDeg = enemy.headingYawDeg,
                        bankRollDeg = enemy.bankRollDeg,
                        hitbox = spec.hitbox3D,
                        scaleFactor = 0.88f
                    )
                ) {
                    incomingPlayerDamage += 28f
                    enemy.health.damage(45f)
                    if (!enemy.health.isAlive) {
                        enemy.active = false
                        enemy.state = EnemyBehaviorState.DEFEATED
                        enemiesDefeated++
                        activityXpGained += XpEvolutionController.xpForEnemyDefeat(enemy.category, sector)
                        eventManager.emit(
                            CombatEvent.EnemyDefeated(
                                x = enemy.x,
                                y = enemy.y,
                                scoreAwarded = enemy.category.scoreReward,
                                isBoss = false,
                                color = spec.accentColor,
                                explosionEffectId = enemy.explosionEffectId
                            )
                        )
                    }
                    break
                }
            }

            for (rock in enemyController.asteroids) {
                if (!rock.active) continue
                val r = player.radius * 0.75f + rock.radius * 0.85f
                if (distSq(player.x, player.y, rock.x, rock.y) <= r * r) {
                    incomingPlayerDamage += 24f
                    rock.active = false
                    eventManager.emit(
                        CombatEvent.EnemyDefeated(rock.x, rock.y, 0, false, androidx.compose.ui.graphics.Color(0xFF94A3B8))
                    )
                    break
                }
            }

            if (boss != null && boss.state.isCombatActive) {
                val r = player.radius * 0.75f + boss.archetype.radius * 0.8f
                if (distSq(player.x, player.y, boss.x, boss.y) <= r * r) {
                    incomingPlayerDamage += 34f
                }
            }
        }

        if (incomingPlayerDamage > 0f) {
            val phaseMult = if (hasPhase) 0.4f else 1f
            val defenseMult = (1f - player.defenseReduction).coerceIn(0.65f, 1f)
            val reducedDamage = incomingPlayerDamage * phaseMult * defenseMult
            val shieldWasActive = player.shield.isActive
            val overflow = player.shield.absorbDamage(reducedDamage)
            val shieldBroke = shieldWasActive && !player.shield.isActive
            if (shieldBroke) {
                eventManager.emit(CombatEvent.ShieldBroken)
            }
            if (overflow > 0f) {
                player.health.damage(overflow)
                player.hitFlashTimer = 0.25f
                player.invulnerableTimer = CombatBalanceConfiguration.PLAYER_INVULNERABILITY_SEC
                eventManager.emit(CombatEvent.PlayerDamaged(player.x, player.y, absorbedByShield = false))
            } else {
                player.invulnerableTimer = 0.28f
                eventManager.emit(CombatEvent.PlayerDamaged(player.x, player.y, absorbedByShield = true))
            }

            if (!player.health.isAlive) {
                if (player.lives > 1) {
                    player.lives--
                    player.health.reset()
                    player.shield.reset()
                    player.invulnerableTimer = 2.2f
                    playerLostLife = true
                } else {
                    player.lives = 0
                    gameOver = true
                }
            }
        }

        return CollisionOutcome(
            scoreGained = scoreGained,
            creditsGained = creditsGained,
            enemiesDefeated = enemiesDefeated,
            powerUpsCollected = collectedPowerUps,
            playerLostLife = playerLostLife,
            gameOver = gameOver,
            damageTaken = incomingPlayerDamage,
            activityXpGained = activityXpGained
        )
    }

    private fun distSq(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return dx * dx + dy * dy
    }
}
