package com.example.spaceshooter.data.storage

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.config.UpgradeType

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val credits: Int = 250,
    val xp: Long = 0L,
    val pilotRank: Int = 1,
    val highScore: Long = 0L,
    val highestSector: Int = 1,
    val totalKills: Int = 0,
    val totalBossesDefeated: Int = 0,
    val totalMissionsPlayed: Int = 0,
    val totalPowerUpsCollected: Int = 0,
    val selectedShipId: String = ShipId.AEGIS_V.storageKey,
    val unlockedShipIds: String = ShipId.AEGIS_V.storageKey,
    val hullUpgradeLevel: Int = 0,
    val shieldUpgradeLevel: Int = 0,
    val fireRateUpgradeLevel: Int = 0,
    val weaponPowerUpgradeLevel: Int = 0,
    val agilityUpgradeLevel: Int = 0,
    val magnetUpgradeLevel: Int = 0,
    val clearedLevelIds: String = "",
    val defeatedBossLevelIds: String = "",
    val levelBestScores: String = ""
) {
    fun unlockedShipSet(): Set<ShipId> =
        unlockedShipIds.split(",")
            .filter { it.isNotBlank() }
            .map { ShipId.fromKey(it) }
            .toSet()

    fun clearedLevelSet(): Set<Int> =
        clearedLevelIds.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

    fun defeatedBossLevelSet(): Set<Int> =
        defeatedBossLevelIds.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

    fun isLevelUnlocked(levelNumber: Int): Boolean =
        levelNumber <= 1 || clearedLevelSet().contains(levelNumber - 1)

    fun bestScoreMap(): Map<Int, Long> =
        levelBestScores.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                val lvl = parts.getOrNull(0)?.trim()?.toIntOrNull()
                val sc = parts.getOrNull(1)?.trim()?.toLongOrNull()
                if (lvl != null && sc != null) lvl to sc else null
            }
            .toMap()

    fun bestScoreForLevel(levelNumber: Int): Long = bestScoreMap()[levelNumber] ?: 0L

    fun withUpdatedLevelBestScore(levelNumber: Int, score: Long): PlayerProfileEntity {
        val map = bestScoreMap().toMutableMap()
        val prev = map[levelNumber] ?: 0L
        if (score <= prev) return this
        map[levelNumber] = score
        val serialized = map.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }
        return copy(levelBestScores = serialized)
    }

    fun upgradeLevel(type: UpgradeType): Int = when (type) {
        UpgradeType.HULL_PLATING -> hullUpgradeLevel
        UpgradeType.SHIELD_CAPACITOR -> shieldUpgradeLevel
        UpgradeType.RAPID_LOADER -> fireRateUpgradeLevel
        UpgradeType.PLASMA_CORE -> weaponPowerUpgradeLevel
        UpgradeType.THRUSTER_JETS -> agilityUpgradeLevel
        UpgradeType.MAGNET_ARRAY -> magnetUpgradeLevel
    }

    fun withUpgradeIncremented(type: UpgradeType): PlayerProfileEntity = when (type) {
        UpgradeType.HULL_PLATING -> copy(hullUpgradeLevel = (hullUpgradeLevel + 1).coerceAtMost(type.maxLevel))
        UpgradeType.SHIELD_CAPACITOR -> copy(shieldUpgradeLevel = (shieldUpgradeLevel + 1).coerceAtMost(type.maxLevel))
        UpgradeType.RAPID_LOADER -> copy(fireRateUpgradeLevel = (fireRateUpgradeLevel + 1).coerceAtMost(type.maxLevel))
        UpgradeType.PLASMA_CORE -> copy(weaponPowerUpgradeLevel = (weaponPowerUpgradeLevel + 1).coerceAtMost(type.maxLevel))
        UpgradeType.THRUSTER_JETS -> copy(agilityUpgradeLevel = (agilityUpgradeLevel + 1).coerceAtMost(type.maxLevel))
        UpgradeType.MAGNET_ARRAY -> copy(magnetUpgradeLevel = (magnetUpgradeLevel + 1).coerceAtMost(type.maxLevel))
    }
}

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val targetProgress: Int,
    val currentProgress: Int = 0,
    val isUnlocked: Boolean = false,
    val rewardCredits: Int = 100
)

@Entity(tableName = "run_history")
data class RunHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val score: Long,
    val sectorReached: Int,
    val enemiesDefeated: Int,
    val bossesDefeated: Int,
    val creditsEarned: Int,
    val shipId: String,
    val victory: Boolean
)
