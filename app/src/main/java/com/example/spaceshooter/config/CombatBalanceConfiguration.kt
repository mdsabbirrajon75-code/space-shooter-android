package com.example.spaceshooter.config

import androidx.compose.ui.graphics.Color

enum class ShipId(val storageKey: String) {
    AEGIS_V("aegis_v"),
    NOVA_DART("nova_dart"),
    TITAN_BASTION("titan_bastion"),
    ECLIPSE_WRAITH("eclipse_wraith");

    companion object {
        fun fromKey(key: String): ShipId = entries.find { it.storageKey == key } ?: AEGIS_V
    }
}

data class ShipSpec(
    val id: ShipId,
    val displayName: String,
    val roleTag: String,
    val description: String,
    val unlockCost: Int,
    val baseMaxHealth: Float,
    val baseMaxShield: Float,
    val baseFireIntervalSec: Float,
    val baseDamage: Float,
    val speedMultiplier: Float,
    val primaryColor: Color,
    val secondaryColor: Color,
    val engineColor: Color
)

enum class UpgradeType(
    val title: String,
    val subtitle: String,
    val maxLevel: Int = 5
) {
    HULL_PLATING("Hull Plating", "+20 Max Hull Integrity per level"),
    SHIELD_CAPACITOR("Shield Capacitor", "+18 Max Shield & faster recharge"),
    RAPID_LOADER("Rapid Auto-Loader", "+8% Fire Rate per level"),
    PLASMA_CORE("Plasma Core", "+14% Weapon Damage per level"),
    THRUSTER_JETS("Ion Thrusters", "+7% Ship Agility & responsiveness"),
    MAGNET_ARRAY("Tractor Magnet", "+22% Power-up & Credit pull radius")
}

object CombatBalanceConfiguration {
    const val GAMEPLAY_VERSION = "1.4.0"

    val ships: List<ShipSpec> = listOf(
        ShipSpec(
            id = ShipId.AEGIS_V,
            displayName = "Aegis V",
            roleTag = "VANGUARD INTERCEPTOR",
            description = "Balanced orbital striker with twin plasma emitters and reliable shield harmonics.",
            unlockCost = 0,
            baseMaxHealth = 100f,
            baseMaxShield = 60f,
            baseFireIntervalSec = 0.16f,
            baseDamage = 18f,
            speedMultiplier = 1.0f,
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF1D4ED8),
            engineColor = Color(0xFF22D3EE)
        ),
        ShipSpec(
            id = ShipId.NOVA_DART,
            displayName = "Nova Dart",
            roleTag = "HIGH-VELOCITY SCOUT",
            description = "Ultra-responsive delta interceptor with rapid-cycle pulse cannons and agile dodge.",
            unlockCost = 750,
            baseMaxHealth = 85f,
            baseMaxShield = 55f,
            baseFireIntervalSec = 0.125f,
            baseDamage = 15f,
            speedMultiplier = 1.24f,
            primaryColor = Color(0xFF34D399),
            secondaryColor = Color(0xFF047857),
            engineColor = Color(0xFF6EE7B7)
        ),
        ShipSpec(
            id = ShipId.TITAN_BASTION,
            displayName = "Titan Bastion",
            roleTag = "HEAVY DREAD-FIGHTER",
            description = "Reinforced gunship built to absorb barrage fire while unleashing heavy impact bolts.",
            unlockCost = 1400,
            baseMaxHealth = 145f,
            baseMaxShield = 95f,
            baseFireIntervalSec = 0.19f,
            baseDamage = 25f,
            speedMultiplier = 0.88f,
            primaryColor = Color(0xFFF59E0B),
            secondaryColor = Color(0xFFB45309),
            engineColor = Color(0xFFFDE047)
        ),
        ShipSpec(
            id = ShipId.ECLIPSE_WRAITH,
            displayName = "Eclipse Wraith",
            roleTag = "APEX PHANTOM",
            description = "Experimental void-tech fighter combining lethal plasma output with swift stealth thrusters.",
            unlockCost = 2200,
            baseMaxHealth = 115f,
            baseMaxShield = 80f,
            baseFireIntervalSec = 0.135f,
            baseDamage = 23f,
            speedMultiplier = 1.15f,
            primaryColor = Color(0xFFA78BFA),
            secondaryColor = Color(0xFF6D28D9),
            engineColor = Color(0xFFE879F9)
        )
    )

    fun getShip(id: ShipId): ShipSpec = ships.firstOrNull { it.id == id } ?: ships.first()

    fun upgradeCost(type: UpgradeType, currentLevel: Int): Int {
        val base = when (type) {
            UpgradeType.HULL_PLATING -> 180
            UpgradeType.SHIELD_CAPACITOR -> 200
            UpgradeType.RAPID_LOADER -> 220
            UpgradeType.PLASMA_CORE -> 240
            UpgradeType.THRUSTER_JETS -> 160
            UpgradeType.MAGNET_ARRAY -> 150
        }
        return base * (currentLevel + 1)
    }

    fun enemyHealthMultiplier(sector: Int): Float = 1f + (sector - 1) * 0.28f

    fun enemyFireRateMultiplier(sector: Int): Float =
        (1f + (sector - 1) * 0.12f).coerceAtMost(2.2f)

    fun enemySpeedMultiplier(sector: Int): Float =
        (1f + (sector - 1) * 0.08f).coerceAtMost(1.65f)

    fun scoreMultiplierForSector(sector: Int): Float = 1f + (sector - 1) * 0.25f

    // Configurable Mission XP Rewards
    const val LEVEL_1_CLEAR_XP = 100
    const val LEVEL_1_BOSS_XP = 50
    const val LEVEL_2_CLEAR_XP = 180
    const val LEVEL_2_BOSS_XP = 80

    fun clearXpForLevel(levelNumber: Int): Int = when (levelNumber) {
        1 -> LEVEL_1_CLEAR_XP
        2 -> LEVEL_2_CLEAR_XP
        else -> 180 + (levelNumber - 2).coerceAtLeast(1) * 60
    }

    fun bossXpForLevel(levelNumber: Int): Int = when (levelNumber) {
        1 -> LEVEL_1_BOSS_XP
        2 -> LEVEL_2_BOSS_XP
        else -> 80 + (levelNumber - 2).coerceAtLeast(1) * 30
    }

    const val PLAYER_INVULNERABILITY_SEC = 1.15f
    const val SHIELD_RECHARGE_DELAY_SEC = 4.0f
    const val BASE_SHIELD_RECHARGE_PER_SEC = 6.5f
    const val BASE_MAGNET_RADIUS_DP = 115f
    const val BASE_POWERUP_DROP_CHANCE = 0.24f
    const val ELITE_POWERUP_DROP_CHANCE = 0.55f
}

data class PlayerXpProgress(
    val level: Int,
    val totalXp: Long,
    val xpInCurrentLevel: Long,
    val xpForNextLevel: Long
) {
    val progressRatio: Float
        get() = if (xpForNextLevel > 0L) (xpInCurrentLevel.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f) else 0f
}

object PlayerXpSystem {
    fun xpRequiredForLevel(level: Int): Long {
        val safeLevel = level.coerceAtLeast(1)
        return 100L + (safeLevel - 1) * 75L
    }

    fun calculateProgress(totalXp: Long): PlayerXpProgress {
        var remaining = totalXp.coerceAtLeast(0L)
        var level = 1
        var req = xpRequiredForLevel(level)
        while (remaining >= req) {
            remaining -= req
            level++
            req = xpRequiredForLevel(level)
        }
        return PlayerXpProgress(
            level = level,
            totalXp = totalXp.coerceAtLeast(0L),
            xpInCurrentLevel = remaining,
            xpForNextLevel = req
        )
    }
}
