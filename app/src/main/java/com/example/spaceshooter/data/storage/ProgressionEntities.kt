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
    val levelBestScores: String = "",
    val unlockedLevelIds: String = "1"
) {
    fun unlockedShipSet(): Set<ShipId> =
        unlockedShipIds.split(",")
            .filter { it.isNotBlank() }
            .map { ShipId.fromKey(it) }
            .toSet()

    fun clearedLevelSet(): Set<Int> =
        LevelRangeCodec.decodeToSet(clearedLevelIds)

    fun defeatedBossLevelSet(): Set<Int> =
        LevelRangeCodec.decodeToSet(defeatedBossLevelIds)

    fun unlockedLevelSet(): Set<Int> {
        val explicit = LevelRangeCodec.decodeToSet(unlockedLevelIds)
        val cleared = clearedLevelSet()
        val result = linkedSetOf(1)
        result.addAll(explicit)
        cleared.forEach { lvl ->
            result.add(lvl)
            if (lvl < Int.MAX_VALUE) result.add(lvl + 1)
        }
        return result
    }

    fun isLevelCleared(levelNumber: Int): Boolean =
        levelNumber >= 1 && LevelRangeCodec.contains(clearedLevelIds, levelNumber)

    fun isLevelBossDefeated(levelNumber: Int): Boolean =
        levelNumber >= 1 && LevelRangeCodec.contains(defeatedBossLevelIds, levelNumber)

    fun isLevelUnlocked(levelNumber: Int): Boolean {
        if (levelNumber <= 1) return true
        if (LevelRangeCodec.contains(unlockedLevelIds, levelNumber)) return true
        return LevelRangeCodec.contains(clearedLevelIds, levelNumber - 1) ||
            LevelRangeCodec.contains(clearedLevelIds, levelNumber)
    }

    fun highestClearedLevel(): Int =
        LevelRangeCodec.maxValue(clearedLevelIds).coerceAtLeast(0)

    fun highestUnlockedLevel(): Int {
        val maxExplicit = LevelRangeCodec.maxValue(unlockedLevelIds)
        val maxCleared = LevelRangeCodec.maxValue(clearedLevelIds)
        val derivedNext = if (maxCleared in 1 until Int.MAX_VALUE) maxCleared + 1 else maxCleared
        return maxOf(1, maxExplicit, derivedNext)
    }

    fun withLevelCleared(levelNumber: Int): PlayerProfileEntity =
        copy(clearedLevelIds = LevelRangeCodec.add(clearedLevelIds, levelNumber))

    fun withBossDefeatedForLevel(levelNumber: Int): PlayerProfileEntity =
        copy(defeatedBossLevelIds = LevelRangeCodec.add(defeatedBossLevelIds, levelNumber))

    fun withLevelsUnlocked(vararg levelNumbers: Int): PlayerProfileEntity {
        var encoded = unlockedLevelIds
        if (!LevelRangeCodec.contains(encoded, 1)) {
            encoded = LevelRangeCodec.add(encoded, 1)
        }
        for (lvl in levelNumbers) {
            if (lvl >= 1) {
                encoded = LevelRangeCodec.add(encoded, lvl)
            }
        }
        return copy(unlockedLevelIds = encoded)
    }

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

object LevelRangeCodec {

    fun parseRanges(encoded: String): List<IntRange> {
        if (encoded.isBlank()) return emptyList()
        val raw = mutableListOf<IntRange>()
        for (token in encoded.split(",")) {
            val trimmed = token.trim()
            if (trimmed.isEmpty()) continue
            val dashIndex = trimmed.indexOf('-')
            if (dashIndex > 0) {
                val start = trimmed.substring(0, dashIndex).trim().toIntOrNull()
                val end = trimmed.substring(dashIndex + 1).trim().toIntOrNull()
                if (start != null && end != null && start >= 1 && end >= 1) {
                    raw.add(minOf(start, end)..maxOf(start, end))
                }
            } else {
                val value = trimmed.toIntOrNull()
                if (value != null && value >= 1) {
                    raw.add(value..value)
                }
            }
        }
        if (raw.size <= 1) return raw
        raw.sortBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (r in raw) {
            if (merged.isEmpty()) {
                merged.add(r)
            } else {
                val prev = merged.last()
                if (prev.last.toLong() + 1L >= r.first.toLong()) {
                    merged[merged.lastIndex] = prev.first..maxOf(prev.last, r.last)
                } else {
                    merged.add(r)
                }
            }
        }
        return merged
    }

    fun contains(encoded: String, levelNumber: Int): Boolean {
        if (levelNumber < 1 || encoded.isBlank()) return false
        for (token in encoded.split(",")) {
            val trimmed = token.trim()
            if (trimmed.isEmpty()) continue
            val dashIndex = trimmed.indexOf('-')
            if (dashIndex > 0) {
                val start = trimmed.substring(0, dashIndex).trim().toIntOrNull() ?: continue
                val end = trimmed.substring(dashIndex + 1).trim().toIntOrNull() ?: continue
                if (levelNumber in minOf(start, end)..maxOf(start, end)) return true
            } else {
                val value = trimmed.toIntOrNull() ?: continue
                if (value == levelNumber) return true
            }
        }
        return false
    }

    fun maxValue(encoded: String): Int {
        if (encoded.isBlank()) return 0
        var best = 0
        for (token in encoded.split(",")) {
            val trimmed = token.trim()
            if (trimmed.isEmpty()) continue
            val dashIndex = trimmed.indexOf('-')
            if (dashIndex > 0) {
                val start = trimmed.substring(0, dashIndex).trim().toIntOrNull() ?: continue
                val end = trimmed.substring(dashIndex + 1).trim().toIntOrNull() ?: continue
                best = maxOf(best, maxOf(start, end))
            } else {
                val value = trimmed.toIntOrNull() ?: continue
                best = maxOf(best, value)
            }
        }
        return best
    }

    fun add(encoded: String, levelNumber: Int): String {
        if (levelNumber < 1) return encoded
        val ranges = parseRanges(encoded).toMutableList()
        ranges.add(levelNumber..levelNumber)
        ranges.sortBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (r in ranges) {
            if (merged.isEmpty()) {
                merged.add(r)
            } else {
                val prev = merged.last()
                if (prev.last.toLong() + 1L >= r.first.toLong()) {
                    merged[merged.lastIndex] = prev.first..maxOf(prev.last, r.last)
                } else {
                    merged.add(r)
                }
            }
        }
        val totalCount = merged.sumOf { (it.last.toLong() - it.first.toLong() + 1L) }
        return if (totalCount <= 10L) {
            merged.flatMap { it.toList() }.joinToString(",")
        } else {
            merged.joinToString(",") { r ->
                if (r.first == r.last) "${r.first}" else "${r.first}-${r.last}"
            }
        }
    }

    fun decodeToSet(encoded: String): Set<Int> {
        val ranges = parseRanges(encoded)
        if (ranges.isEmpty()) return emptySet()
        val out = linkedSetOf<Int>()
        for (r in ranges) {
            for (v in r) {
                out.add(v)
            }
        }
        return out
    }
}

