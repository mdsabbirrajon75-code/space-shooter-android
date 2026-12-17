package com.example.spaceshooter.data.repository

import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.PlayerXpSystem
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.config.UpgradeType
import com.example.spaceshooter.data.storage.AchievementEntity
import com.example.spaceshooter.data.storage.LevelRangeCodec
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.data.storage.RunHistoryEntity
import com.example.spaceshooter.data.storage.SpaceShooterDao
import com.example.spaceshooter.game.levels.LevelCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class MissionSummary(
    val score: Long,
    val sectorReached: Int,
    val enemiesDefeated: Int,
    val bossesDefeated: Int,
    val powerUpsCollected: Int,
    val creditsEarned: Int,
    val shipId: ShipId,
    val victory: Boolean,
    val bossName: String? = null,
    val firstClearCreditBonus: Int = 0,
    val missionRunId: Long = 0L,
    val gameplayXpEarned: Long = 0L,
    val wavesCompleted: Int = 0,
    val includeActivityXp: Boolean = false
)

data class MissionPersistenceResult(
    val updatedProfile: PlayerProfileEntity,
    val newlyUnlockedAchievements: List<AchievementEntity>,
    val isNewHighScore: Boolean,
    val creditsGained: Int = 0,
    val firstClearBonusAwarded: Boolean = false,
    val xpGained: Long = 0L,
    val previousXp: Long = 0L,
    val newXp: Long = 0L,
    val previousLevel: Int = 1,
    val newLevel: Int = 1,
    val leveledUp: Boolean = false,
    val duplicateRewardSkipped: Boolean = false
)

class ProgressionRepository(private val dao: SpaceShooterDao) {

    private val missionRecordMutex = Mutex()
    private val processedMissionRuns = mutableMapOf<Long, MissionPersistenceResult>()

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val achievementsFlow: Flow<List<AchievementEntity>> = dao.observeAchievements()
    val recentRunsFlow: Flow<List<RunHistoryEntity>> = dao.observeRecentRuns()

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val existing = dao.getAchievementsOnce()
        if (existing.isEmpty()) {
            dao.upsertAchievements(defaultAchievements())
        }
    }

    suspend fun selectShip(shipId: ShipId): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (!profile.unlockedShipSet().contains(shipId)) return false
        dao.upsertProfile(profile.copy(selectedShipId = shipId.storageKey))
        return true
    }

    suspend fun purchaseAndSelectShip(shipId: ShipId): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (profile.unlockedShipSet().contains(shipId)) {
            dao.upsertProfile(profile.copy(selectedShipId = shipId.storageKey))
            return true
        }
        val spec = CombatBalanceConfiguration.getShip(shipId)
        if (profile.credits < spec.unlockCost) return false
        val unlocked = (profile.unlockedShipSet() + shipId).joinToString(",") { it.storageKey }
        val updated = profile.copy(
            credits = profile.credits - spec.unlockCost,
            selectedShipId = shipId.storageKey,
            unlockedShipIds = unlocked
        )
        dao.upsertProfile(updated)
        evaluateAchievementProgress("fleet_commander", updated.unlockedShipSet().size)
        return true
    }

    suspend fun purchaseUpgrade(type: UpgradeType): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val level = profile.upgradeLevel(type)
        if (level >= type.maxLevel) return false
        val cost = CombatBalanceConfiguration.upgradeCost(type, level)
        if (profile.credits < cost) return false
        val updated = profile.withUpgradeIncremented(type)
            .copy(credits = profile.credits - cost)
        dao.upsertProfile(updated)
        val totalUpgrades = UpgradeType.entries.sumOf { updated.upgradeLevel(it) }
        evaluateAchievementProgress("engineer_elite", totalUpgrades)
        return true
    }

    suspend fun recordMissionResult(summary: MissionSummary): MissionPersistenceResult = missionRecordMutex.withLock {
        if (summary.missionRunId > 0L) {
            processedMissionRuns[summary.missionRunId]?.let { existing ->
                return@withLock existing.copy(duplicateRewardSkipped = true)
            }
        }
        ensureInitialized()
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val isNewHigh = summary.score > current.highScore
        val levelNumber = summary.sectorReached.coerceAtLeast(1)

        val alreadyClearedBefore = current.isLevelCleared(levelNumber)
        val alreadyDefeatedBossBefore = current.isLevelBossDefeated(levelNumber)

        var xpGained = summary.gameplayXpEarned.coerceAtLeast(0L)
        var firstClearCredits = 0
        var nextClearedIds = current.clearedLevelIds
        var nextDefeatedBossIds = current.defeatedBossLevelIds
        var nextUnlockedIds = current.unlockedLevelIds

        if (summary.bossesDefeated > 0) {
            if (!alreadyDefeatedBossBefore) {
                xpGained += CombatBalanceConfiguration.bossXpForLevel(levelNumber).toLong()
                nextDefeatedBossIds = LevelRangeCodec.add(nextDefeatedBossIds, levelNumber)
            } else if (summary.includeActivityXp) {
                xpGained += com.example.spaceshooter.game.procedural.XpEvolutionController
                    .xpForBossDefeat(levelNumber, alreadyDefeatedFirstTime = true)
            }
        }
        if (summary.victory) {
            val nextLevelToUnlock = if (levelNumber < Int.MAX_VALUE) levelNumber + 1 else Int.MAX_VALUE
            nextUnlockedIds = LevelRangeCodec.add(nextUnlockedIds, 1)
            nextUnlockedIds = LevelRangeCodec.add(nextUnlockedIds, levelNumber)
            nextUnlockedIds = LevelRangeCodec.add(nextUnlockedIds, nextLevelToUnlock)
            if (!alreadyClearedBefore) {
                xpGained += CombatBalanceConfiguration.clearXpForLevel(levelNumber).toLong()
                firstClearCredits = summary.firstClearCreditBonus.coerceAtLeast(0)
                nextClearedIds = LevelRangeCodec.add(nextClearedIds, levelNumber)
            }
        }

        val totalCreditsGained = (summary.creditsEarned.coerceAtLeast(0).toLong() + firstClearCredits.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val previousXp = current.xp
        val previousProgress = PlayerXpSystem.calculateProgress(previousXp)
        val newXp = previousXp + xpGained
        val newProgress = PlayerXpSystem.calculateProgress(newXp)
        val duplicateSkipped = summary.victory && alreadyClearedBefore && alreadyDefeatedBossBefore

        val safeCredits = (current.credits.toLong() + totalCreditsGained.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val safeTotalKills = (current.totalKills.toLong() + summary.enemiesDefeated.coerceAtLeast(0).toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val safeTotalBosses = (current.totalBossesDefeated.toLong() + summary.bossesDefeated.coerceAtLeast(0).toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val safeTotalMissions = (current.totalMissionsPlayed.toLong() + 1L)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val safeTotalPowerUps = (current.totalPowerUpsCollected.toLong() + summary.powerUpsCollected.coerceAtLeast(0).toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()

        var updatedProfile = current.copy(
            credits = safeCredits,
            xp = newXp,
            pilotRank = newProgress.level,
            highScore = maxOf(current.highScore, summary.score),
            highestSector = maxOf(current.highestSector, levelNumber),
            totalKills = safeTotalKills,
            totalBossesDefeated = safeTotalBosses,
            totalMissionsPlayed = safeTotalMissions,
            totalPowerUpsCollected = safeTotalPowerUps,
            clearedLevelIds = nextClearedIds,
            defeatedBossLevelIds = nextDefeatedBossIds,
            unlockedLevelIds = nextUnlockedIds
        ).withUpdatedLevelBestScore(levelNumber, summary.score)

        dao.insertRun(
            RunHistoryEntity(
                score = summary.score,
                sectorReached = levelNumber,
                enemiesDefeated = summary.enemiesDefeated,
                bossesDefeated = summary.bossesDefeated,
                creditsEarned = totalCreditsGained,
                shipId = summary.shipId.storageKey,
                victory = summary.victory
            )
        )

        val achievements = dao.getAchievementsOnce().ifEmpty { defaultAchievements() }
        val newlyUnlocked = mutableListOf<AchievementEntity>()
        var bonusCredits = 0

        val updatedAchievements = achievements.map { ach ->
            val progress = when (ach.id) {
                "first_sortie" -> updatedProfile.totalMissionsPlayed
                "ace_hunter_50" -> updatedProfile.totalKills
                "ace_hunter_250" -> updatedProfile.totalKills
                "boss_slayer_1" -> updatedProfile.totalBossesDefeated
                "boss_slayer_5" -> updatedProfile.totalBossesDefeated
                "sector_3" -> updatedProfile.highestSector
                "sector_6" -> updatedProfile.highestSector
                "high_roller_10k" -> updatedProfile.highScore.toInt().coerceAtMost(Int.MAX_VALUE)
                "high_roller_50k" -> updatedProfile.highScore.toInt().coerceAtMost(Int.MAX_VALUE)
                "power_collector" -> updatedProfile.totalPowerUpsCollected
                "fleet_commander" -> updatedProfile.unlockedShipSet().size
                "engineer_elite" -> UpgradeType.entries.sumOf { updatedProfile.upgradeLevel(it) }
                else -> ach.currentProgress
            }
            val clamped = maxOf(ach.currentProgress, progress).coerceAtMost(ach.targetProgress)
            val unlockedNow = !ach.isUnlocked && clamped >= ach.targetProgress
            if (unlockedNow) {
                bonusCredits += ach.rewardCredits
                val unlockedEntity = ach.copy(currentProgress = clamped, isUnlocked = true)
                newlyUnlocked += unlockedEntity
                unlockedEntity
            } else {
                ach.copy(currentProgress = clamped)
            }
        }

        if (summary.includeActivityXp && newlyUnlocked.isNotEmpty()) {
            val achXp = newlyUnlocked.size.toLong() *
                com.example.spaceshooter.game.procedural.XpEvolutionController.xpForAchievementUnlock()
            xpGained += achXp
            val finalXp = updatedProfile.xp + achXp
            val finalProgress = PlayerXpSystem.calculateProgress(finalXp)
            updatedProfile = updatedProfile.copy(xp = finalXp, pilotRank = finalProgress.level)
        }

        val finalNewProgress = PlayerXpSystem.calculateProgress(updatedProfile.xp)

        if (bonusCredits > 0) {
            updatedProfile = updatedProfile.copy(
                credits = (updatedProfile.credits.toLong() + bonusCredits.toLong())
                    .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            )
        }

        dao.upsertProfile(updatedProfile)
        dao.upsertAchievements(updatedAchievements)

        val result = MissionPersistenceResult(
            updatedProfile = updatedProfile,
            newlyUnlockedAchievements = newlyUnlocked,
            isNewHighScore = isNewHigh,
            creditsGained = totalCreditsGained,
            firstClearBonusAwarded = firstClearCredits > 0,
            xpGained = xpGained,
            previousXp = previousXp,
            newXp = updatedProfile.xp,
            previousLevel = previousProgress.level,
            newLevel = finalNewProgress.level,
            leveledUp = finalNewProgress.level > previousProgress.level,
            duplicateRewardSkipped = duplicateSkipped
        )
        if (summary.missionRunId > 0L) {
            processedMissionRuns[summary.missionRunId] = result
        }
        return@withLock result
    }

    private suspend fun evaluateAchievementProgress(achievementId: String, progress: Int) {
        val achievements = dao.getAchievementsOnce()
        var bonus = 0
        val updated = achievements.map { ach ->
            if (ach.id == achievementId) {
                val clamped = maxOf(ach.currentProgress, progress).coerceAtMost(ach.targetProgress)
                val unlockedNow = !ach.isUnlocked && clamped >= ach.targetProgress
                if (unlockedNow) bonus += ach.rewardCredits
                ach.copy(currentProgress = clamped, isUnlocked = ach.isUnlocked || unlockedNow)
            } else {
                ach
            }
        }
        dao.upsertAchievements(updated)
        if (bonus > 0) {
            val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
            dao.upsertProfile(profile.copy(credits = profile.credits + bonus))
        }
    }

    companion object {
        fun defaultAchievements(): List<AchievementEntity> = listOf(
            AchievementEntity("first_sortie", "Orbital Launch", "Complete your first arcade sortie.", "Missions", 1, rewardCredits = 100),
            AchievementEntity("ace_hunter_50", "Starfighter Ace", "Defeat 50 enemy craft.", "Combat", 50, rewardCredits = 150),
            AchievementEntity("ace_hunter_250", "Void Reaper", "Defeat 250 enemy craft.", "Combat", 250, rewardCredits = 400),
            AchievementEntity("boss_slayer_1", "Sentinel Breaker", "Defeat your first sector boss.", "Bosses", 1, rewardCredits = 250),
            AchievementEntity("boss_slayer_5", "Dreadnought Bane", "Defeat 5 sector bosses.", "Bosses", 5, rewardCredits = 600),
            AchievementEntity("sector_3", "Nebula Pioneer", "Reach Sector 3.", "Exploration", 3, rewardCredits = 220),
            AchievementEntity("sector_6", "Omega Vanguard", "Reach Sector 6.", "Exploration", 6, rewardCredits = 750),
            AchievementEntity("high_roller_10k", "Score Surge", "Achieve 10,000 points in one run.", "Score", 10_000, rewardCredits = 200),
            AchievementEntity("high_roller_50k", "Galactic Legend", "Achieve 50,000 points in one run.", "Score", 50_000, rewardCredits = 550),
            AchievementEntity("power_collector", "Module Hoarder", "Collect 30 power-up cores.", "Modules", 30, rewardCredits = 180),
            AchievementEntity("fleet_commander", "Fleet Commander", "Unlock 3 starships in the hangar.", "Hangar", 3, rewardCredits = 400),
            AchievementEntity("engineer_elite", "Chief Engineer", "Install 10 total ship upgrades.", "Hangar", 10, rewardCredits = 350)
        )
    }
}
