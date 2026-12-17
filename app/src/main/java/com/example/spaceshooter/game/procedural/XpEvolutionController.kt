package com.example.spaceshooter.game.procedural

import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.PlayerXpProgress
import com.example.spaceshooter.config.PlayerXpSystem
import com.example.spaceshooter.config.UpgradeType
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.enemies.EnemyCategory
import kotlin.math.ln

/**
 * Bounded permanent aircraft evolution attributes derived from Player XP Rank.
 * Level 1 gives 1.0x / 0 bonuses to keep baseline balance untouched;
 * higher XP levels deliver meaningful, bounded upgrades without trivializing combat.
 */
data class PlayerEvolutionBonuses(
    val playerLevel: Int,
    val weaponDamageMultiplier: Float,
    val fireRateMultiplier: Float,
    val maxHealthBonus: Float,
    val defenseReduction: Float,
    val maxShieldBonus: Float,
    val weaponEfficiencyMultiplier: Float
) {
    companion object {
        val BASELINE = PlayerEvolutionBonuses(
            playerLevel = 1,
            weaponDamageMultiplier = 1.0f,
            fireRateMultiplier = 1.0f,
            maxHealthBonus = 0f,
            defenseReduction = 0f,
            maxShieldBonus = 0f,
            weaponEfficiencyMultiplier = 1.0f
        )
    }
}

/**
 * Integrated XP & Player Evolution Controller.
 * Awards persistent XP from enemies, waves, bosses, mission clears, and achievements,
 * and derives balanced, bounded evolution attributes and power scores.
 */
object XpEvolutionController {

    const val MAX_DAMAGE_MULTIPLIER = 1.85f
    const val MAX_FIRE_RATE_MULTIPLIER = 1.55f
    const val MAX_HEALTH_BONUS = 140f
    const val MAX_DEFENSE_REDUCTION = 0.28f
    const val MAX_SHIELD_BONUS = 110f
    const val MAX_EFFICIENCY_MULTIPLIER = 1.35f

    fun xpForEnemyDefeat(category: EnemyCategory, sectorNumber: Int): Long {
        val base = when (category) {
            EnemyCategory.BASIC -> 2L
            EnemyCategory.FAST -> 3L
            EnemyCategory.HEAVY -> 4L
            EnemyCategory.ARMORED -> 5L
            EnemyCategory.ELITE -> 6L
            EnemyCategory.SPECIAL -> 6L
            EnemyCategory.MINI_BOSS -> 14L
        }
        val tierBonus = (ln(1.0 + (sectorNumber.coerceAtLeast(1) - 1) * 0.25) * 1.4).toLong().coerceAtMost(8L)
        return base + tierBonus
    }

    fun xpForWaveCompleted(stageNumber: Int, sectorNumber: Int): Long {
        val stageTerm = (stageNumber.coerceAtLeast(1) - 1) * 3L
        val sectorBonus = (ln(1.0 + (sectorNumber.coerceAtLeast(1) - 1) * 0.2) * 3.0).toLong().coerceAtMost(14L)
        return 10L + stageTerm + sectorBonus
    }

    fun xpForBossDefeat(sectorNumber: Int, alreadyDefeatedFirstTime: Boolean): Long {
        val firstClear = CombatBalanceConfiguration.bossXpForLevel(sectorNumber).toLong()
        return if (!alreadyDefeatedFirstTime) firstClear else (firstClear / 4L).coerceIn(15L, 120L)
    }

    fun xpForAchievementUnlock(): Long = 25L

    fun progressForProfile(profile: PlayerProfileEntity): PlayerXpProgress =
        PlayerXpSystem.calculateProgress(profile.xp)

    fun computeEvolutionBonuses(totalXp: Long): PlayerEvolutionBonuses {
        val progress = PlayerXpSystem.calculateProgress(totalXp)
        return computeEvolutionBonusesForLevel(progress.level)
    }

    fun computeEvolutionBonusesForLevel(playerLevel: Int): PlayerEvolutionBonuses {
        val lvl = playerLevel.coerceAtLeast(1)
        if (lvl == 1) return PlayerEvolutionBonuses.BASELINE

        val steps = (lvl - 1).toFloat()
        // Smooth diminishing returns across all attributes with strict hard caps
        val damageMult = (1.0f + 0.85f * (1f - kotlin.math.exp(-0.085f * steps)))
            .coerceIn(1.0f, MAX_DAMAGE_MULTIPLIER)
        val fireRateMult = (1.0f + 0.55f * (1f - kotlin.math.exp(-0.075f * steps)))
            .coerceIn(1.0f, MAX_FIRE_RATE_MULTIPLIER)
        val healthBonus = (MAX_HEALTH_BONUS * (1f - kotlin.math.exp(-0.09f * steps)))
            .coerceIn(0f, MAX_HEALTH_BONUS)
        val defenseReduction = (MAX_DEFENSE_REDUCTION * (1f - kotlin.math.exp(-0.08f * steps)))
            .coerceIn(0f, MAX_DEFENSE_REDUCTION)
        val shieldBonus = (MAX_SHIELD_BONUS * (1f - kotlin.math.exp(-0.085f * steps)))
            .coerceIn(0f, MAX_SHIELD_BONUS)
        val efficiencyMult = (1.0f + 0.35f * (1f - kotlin.math.exp(-0.08f * steps)))
            .coerceIn(1.0f, MAX_EFFICIENCY_MULTIPLIER)

        return PlayerEvolutionBonuses(
            playerLevel = lvl,
            weaponDamageMultiplier = damageMult,
            fireRateMultiplier = fireRateMult,
            maxHealthBonus = healthBonus,
            defenseReduction = defenseReduction,
            maxShieldBonus = shieldBonus,
            weaponEfficiencyMultiplier = efficiencyMult
        )
    }

    /**
     * Normalized [0f .. 1f] combat strength combining hangar upgrades, ship tier, and XP evolution.
     */
    fun computePlayerPowerRating(profile: PlayerProfileEntity): Float {
        val maxUpgradeSum = UpgradeType.entries.sumOf { it.maxLevel }.coerceAtLeast(1).toFloat()
        val currentUpgradeSum = UpgradeType.entries.sumOf { profile.upgradeLevel(it) }.toFloat()
        val upgradeRatio = (currentUpgradeSum / maxUpgradeSum).coerceIn(0f, 1f)

        val evolution = computeEvolutionBonuses(profile.xp)
        val evolutionRatio = ((evolution.playerLevel - 1) / 20f).coerceIn(0f, 1f)

        val shipSpec = CombatBalanceConfiguration.getShip(
            com.example.spaceshooter.config.ShipId.fromKey(profile.selectedShipId)
        )
        val shipTierRatio = ((shipSpec.baseDamage - 15f) / 14f).coerceIn(0f, 0.35f)

        return (upgradeRatio * 0.58f + evolutionRatio * 0.30f + shipTierRatio * 0.12f)
            .coerceIn(0f, 1f)
    }
}
