package com.example.spaceshooter.game.combat

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.config.ShipSpec
import com.example.spaceshooter.game.powerups.PowerUpId
import com.example.spaceshooter.game.powerups.PowerUpManager

enum class ProjectileStyle {
    PLASMA_BOLT,
    RAPID_NEEDLE,
    HEAVY_CANNON,
    RAIL_LANCE,
    SEEKER_MISSILE,
    DRONE_LASER,
    ENEMY_ORB,
    ENEMY_DART,
    BOSS_PLASMA
}

data class WeaponConfiguration(
    val fireIntervalSec: Float,
    val baseDamage: Float,
    val projectileSpeed: Float,
    val weaponTier: Int,
    val hasSpread: Boolean,
    val isPiercing: Boolean,
    val hasHomingSeekers: Boolean,
    val style: ProjectileStyle,
    val projectileColor: Color
) {
    companion object {
        fun buildForPlayer(
            ship: ShipSpec,
            fireRateUpgradeLevel: Int,
            weaponPowerUpgradeLevel: Int,
            powerUpManager: PowerUpManager,
            evolutionDamageMultiplier: Float = 1.0f,
            evolutionFireRateMultiplier: Float = 1.0f
        ): WeaponConfiguration {
            val fireRateBonus = (1f + fireRateUpgradeLevel * 0.08f) * evolutionFireRateMultiplier.coerceIn(1.0f, 1.55f)
            val rapidBonus = if (powerUpManager.isActive(PowerUpId.RAPID_CYCLER)) 1.45f else 1f
            val effectiveInterval = (ship.baseFireIntervalSec / (fireRateBonus * rapidBonus))
                .coerceAtLeast(0.065f)

            val powerBonus = (1f + weaponPowerUpgradeLevel * 0.14f) * evolutionDamageMultiplier.coerceIn(1.0f, 1.85f)
            val novaBonus = if (powerUpManager.isActive(PowerUpId.NOVA_BURST)) 1.35f else 1f
            val effectiveDamage = ship.baseDamage * powerBonus * novaBonus

            val weaponTier = (1 + powerUpManager.stackCount(PowerUpId.WEAPON_OVERCHARGE)).coerceIn(1, 4)
            val isPiercing = powerUpManager.isActive(PowerUpId.PIERCING_BEAM)
            val style = when {
                isPiercing -> ProjectileStyle.RAIL_LANCE
                ship.id.storageKey == "titan_bastion" -> ProjectileStyle.HEAVY_CANNON
                ship.id.storageKey == "nova_dart" -> ProjectileStyle.RAPID_NEEDLE
                else -> ProjectileStyle.PLASMA_BOLT
            }

            return WeaponConfiguration(
                fireIntervalSec = effectiveInterval,
                baseDamage = effectiveDamage,
                projectileSpeed = if (isPiercing) 1280f else 1020f,
                weaponTier = weaponTier,
                hasSpread = powerUpManager.isActive(PowerUpId.SPREAD_MATRIX),
                isPiercing = isPiercing,
                hasHomingSeekers = powerUpManager.isActive(PowerUpId.HOMING_SEEKERS),
                style = style,
                projectileColor = if (isPiercing) Color(0xFFA78BFA) else ship.engineColor
            )
        }
    }
}
