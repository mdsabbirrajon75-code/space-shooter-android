package com.example.spaceshooter.game.combat

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.game.player.PlayerShipState
import com.example.spaceshooter.game.powerups.PowerUpId
import com.example.spaceshooter.game.powerups.PowerUpManager
import com.example.spaceshooter.game.projectiles.ProjectileManager
import kotlin.math.cos
import kotlin.math.sin

/**
 * Independent automatic-firing controller. Fires continuously during active gameplay
 * based on weapon configuration, upgrade tiers, and active power-ups without requiring any fire button.
 */
class AutoFireController {
    private var primaryCooldown: Float = 0f
    private var seekerCooldown: Float = 0f
    private var droneCooldown: Float = 0f

    var enabled: Boolean = true

    fun reset() {
        primaryCooldown = 0f
        seekerCooldown = 0.25f
        droneCooldown = 0.15f
    }

    fun update(
        dt: Float,
        player: PlayerShipState,
        fireRateUpgradeLevel: Int,
        weaponPowerUpgradeLevel: Int,
        powerUpManager: PowerUpManager,
        projectileManager: ProjectileManager,
        eventManager: CombatEventManager
    ) {
        if (!enabled || !player.health.isAlive) return

        val config = WeaponConfiguration.buildForPlayer(
            ship = player.spec,
            fireRateUpgradeLevel = fireRateUpgradeLevel,
            weaponPowerUpgradeLevel = weaponPowerUpgradeLevel,
            powerUpManager = powerUpManager,
            evolutionDamageMultiplier = player.evolutionDamageMultiplier,
            evolutionFireRateMultiplier = player.evolutionFireRateMultiplier
        )

        primaryCooldown -= dt
        if (primaryCooldown <= 0f) {
            primaryCooldown = config.fireIntervalSec
            firePrimarySalvo(player, config, projectileManager)
            eventManager.emit(CombatEvent.PlayerFired(config.weaponTier, config.isPiercing))
        }

        if (config.hasHomingSeekers) {
            seekerCooldown -= dt
            if (seekerCooldown <= 0f) {
                seekerCooldown = 0.55f
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x - 18f,
                    y = player.y - 6f,
                    vx = -120f,
                    vy = -640f,
                    radius = 7f,
                    damage = config.baseDamage * 1.15f,
                    style = ProjectileStyle.SEEKER_MISSILE,
                    color = Color(0xFFF472B6),
                    isHoming = true
                )
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x + 18f,
                    y = player.y - 6f,
                    vx = 120f,
                    vy = -640f,
                    radius = 7f,
                    damage = config.baseDamage * 1.15f,
                    style = ProjectileStyle.SEEKER_MISSILE,
                    color = Color(0xFFF472B6),
                    isHoming = true
                )
            }
        }

        if (powerUpManager.isActive(PowerUpId.WINGMAN_DRONES)) {
            droneCooldown -= dt
            if (droneCooldown <= 0f) {
                droneCooldown = 0.28f
                val leftDroneX = player.x - 46f + cos(player.droneOrbitPhase) * 6f
                val rightDroneX = player.x + 46f - cos(player.droneOrbitPhase) * 6f
                val droneY = player.y + 8f + sin(player.droneOrbitPhase) * 4f
                projectileManager.spawn(
                    fromPlayer = true,
                    x = leftDroneX,
                    y = droneY - 10f,
                    vx = 0f,
                    vy = -960f,
                    radius = 5f,
                    damage = config.baseDamage * 0.55f,
                    style = ProjectileStyle.DRONE_LASER,
                    color = Color(0xFF818CF8)
                )
                projectileManager.spawn(
                    fromPlayer = true,
                    x = rightDroneX,
                    y = droneY - 10f,
                    vx = 0f,
                    vy = -960f,
                    radius = 5f,
                    damage = config.baseDamage * 0.55f,
                    style = ProjectileStyle.DRONE_LASER,
                    color = Color(0xFF818CF8)
                )
            }
        }
    }

    private fun firePrimarySalvo(
        player: PlayerShipState,
        config: WeaponConfiguration,
        projectileManager: ProjectileManager
    ) {
        val pierce = if (config.isPiercing) 2 else 0
        val speed = config.projectileSpeed
        val muzzleY = player.y - 24f

        when (config.weaponTier) {
            1 -> {
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x,
                    y = muzzleY,
                    vx = 0f,
                    vy = -speed,
                    radius = 6f,
                    damage = config.baseDamage,
                    style = config.style,
                    color = config.projectileColor,
                    piercingCount = pierce
                )
            }
            2 -> {
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x - 10f,
                    y = muzzleY + 4f,
                    vx = 0f,
                    vy = -speed,
                    radius = 6f,
                    damage = config.baseDamage * 0.82f,
                    style = config.style,
                    color = config.projectileColor,
                    piercingCount = pierce
                )
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x + 10f,
                    y = muzzleY + 4f,
                    vx = 0f,
                    vy = -speed,
                    radius = 6f,
                    damage = config.baseDamage * 0.82f,
                    style = config.style,
                    color = config.projectileColor,
                    piercingCount = pierce
                )
            }
            3 -> {
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x,
                    y = muzzleY - 4f,
                    vx = 0f,
                    vy = -speed,
                    radius = 6.5f,
                    damage = config.baseDamage * 0.85f,
                    style = config.style,
                    color = config.projectileColor,
                    piercingCount = pierce
                )
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x - 14f,
                    y = muzzleY + 6f,
                    vx = -75f,
                    vy = -speed * 0.98f,
                    radius = 5.5f,
                    damage = config.baseDamage * 0.65f,
                    style = config.style,
                    color = config.projectileColor,
                    piercingCount = pierce
                )
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x + 14f,
                    y = muzzleY + 6f,
                    vx = 75f,
                    vy = -speed * 0.98f,
                    radius = 5.5f,
                    damage = config.baseDamage * 0.65f,
                    style = config.style,
                    color = config.projectileColor,
                    piercingCount = pierce
                )
            }
            else -> {
                val offsets = floatArrayOf(-16f, -6f, 6f, 16f)
                val vxOffsets = floatArrayOf(-110f, -20f, 20f, 110f)
                for (i in offsets.indices) {
                    projectileManager.spawn(
                        fromPlayer = true,
                        x = player.x + offsets[i],
                        y = muzzleY + if (i == 0 || i == 3) 6f else 0f,
                        vx = vxOffsets[i],
                        vy = -speed,
                        radius = 6f,
                        damage = config.baseDamage * 0.65f,
                        style = config.style,
                        color = config.projectileColor,
                        piercingCount = pierce
                    )
                }
            }
        }

        if (config.hasSpread) {
            val spreadAngles = floatArrayOf(-0.34f, 0.34f)
            for (angle in spreadAngles) {
                projectileManager.spawn(
                    fromPlayer = true,
                    x = player.x,
                    y = muzzleY + 4f,
                    vx = sin(angle) * speed * 0.88f,
                    vy = -cos(angle) * speed * 0.88f,
                    radius = 5.5f,
                    damage = config.baseDamage * 0.6f,
                    style = config.style,
                    color = Color(0xFF60A5FA),
                    piercingCount = pierce
                )
            }
        }
    }
}
