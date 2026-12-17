package com.example.spaceshooter.game.player

import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.ShipSpec
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.components.HealthComponent
import com.example.spaceshooter.game.components.ShieldComponent

data class PlayerShipState(
    var spec: ShipSpec,
    var x: Float = 640f,
    var y: Float = 560f,
    var radius: Float = 22f,
    val health: HealthComponent,
    val shield: ShieldComponent,
    var lives: Int = 3,
    val maxLives: Int = 5,
    var invulnerableTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var bankAngleRatio: Float = 0f,
    var thrusterPhase: Float = 0f,
    var droneOrbitPhase: Float = 0f,
    var agilityMultiplier: Float = 1f,
    var magnetRadius: Float = CombatBalanceConfiguration.BASE_MAGNET_RADIUS_DP,
    var evolutionDamageMultiplier: Float = 1.0f,
    var evolutionFireRateMultiplier: Float = 1.0f,
    var defenseReduction: Float = 0.0f,
    var weaponEfficiencyMultiplier: Float = 1.0f
) {
    val isInvulnerable: Boolean get() = invulnerableTimer > 0f

    fun updateTimers(dt: Float, shieldBoostActive: Boolean) {
        thrusterPhase += dt * 18f
        droneOrbitPhase += dt * 2.8f
        if (invulnerableTimer > 0f) {
            invulnerableTimer = (invulnerableTimer - dt).coerceAtLeast(0f)
        }
        if (hitFlashTimer > 0f) {
            hitFlashTimer = (hitFlashTimer - dt).coerceAtLeast(0f)
        }
        shield.update(dt, if (shieldBoostActive) 2.2f else 1f)
    }

    companion object {
        fun fromProfile(profile: PlayerProfileEntity, spec: ShipSpec): PlayerShipState {
            val evolution = com.example.spaceshooter.game.procedural.XpEvolutionController.computeEvolutionBonuses(profile.xp)
            val maxHp = spec.baseMaxHealth + profile.hullUpgradeLevel * 20f + evolution.maxHealthBonus
            val maxShield = spec.baseMaxShield + profile.shieldUpgradeLevel * 18f + evolution.maxShieldBonus
            val shieldRecharge = CombatBalanceConfiguration.BASE_SHIELD_RECHARGE_PER_SEC +
                profile.shieldUpgradeLevel * 1.4f
            val agility = spec.speedMultiplier * (1f + profile.agilityUpgradeLevel * 0.07f)
            val magnet = CombatBalanceConfiguration.BASE_MAGNET_RADIUS_DP *
                (1f + profile.magnetUpgradeLevel * 0.22f)

            return PlayerShipState(
                spec = spec,
                health = HealthComponent(maxHp, maxHp),
                shield = ShieldComponent(maxShield, maxShield, rechargeRatePerSec = shieldRecharge),
                agilityMultiplier = agility,
                magnetRadius = magnet,
                evolutionDamageMultiplier = evolution.weaponDamageMultiplier,
                evolutionFireRateMultiplier = evolution.fireRateMultiplier,
                defenseReduction = evolution.defenseReduction,
                weaponEfficiencyMultiplier = evolution.weaponEfficiencyMultiplier
            )
        }
    }
}
