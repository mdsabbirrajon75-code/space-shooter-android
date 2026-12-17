package com.example.spaceshooter.game.levels

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.enemies.EnemyMovementPattern

enum class MissionDifficulty(val label: String) {
    EASY("EASY"),
    NORMAL("NORMAL"),
    HARD("HARD"),
    EXTREME("EXTREME")
}

enum class SpecialSequenceType(val bannerText: String) {
    NONE(""),
    METEOR_SHOWER("ALERT: ASTEROID FIELD INBOUND"),
    AMBUSH_SQUADRON("ALERT: ELITE INTERCEPTOR SQUADRON"),
    MINI_BOSS_WARNING("ALERT: VALKYRIE CORVETTE DETECTED"),
    ION_SURGE("ALERT: ION CARRIER CONVOY")
}

data class LevelTheme(
    val spaceTop: Color,
    val spaceBottom: Color,
    val nebulaPrimary: Color,
    val nebulaSecondary: Color,
    val starTint: Color
)

data class WaveStep(
    val delaySec: Float,
    val enemyCategory: EnemyCategory,
    val count: Int,
    val formation: WaveFormation,
    val specialEvent: SpecialSequenceType = SpecialSequenceType.NONE,
    val asteroidCount: Int = 0,
    val stageNumber: Int = 1,
    val waveCategories: List<EnemyCategory> = emptyList(),
    val movementPattern: EnemyMovementPattern = EnemyMovementPattern.DEFAULT,
    val anchorXRatio: Float = 0.5f,
    val entryFromSide: Int = 0,
    val assetIds: List<String> = emptyList(),
    val spawnEffectId: String = "",
    val explosionEffectId: String = ""
)

enum class WaveFormation {
    LINE,
    V_SHAPE,
    STAGGERED,
    FLANK_PINCER,
    DIAMOND,
    CIRCULAR,
    MULTI_LANE,
    MIXED_SQUAD
}

data class LevelDefinition(
    val sectorNumber: Int,
    val sectorName: String,
    val subtitle: String,
    val description: String,
    val difficulty: MissionDifficulty,
    val totalStages: Int,
    val theme: LevelTheme,
    val waves: List<WaveStep>,
    val bossArchetype: BossArchetype,
    val completionCreditBonus: Int,
    val clearXpReward: Int = CombatBalanceConfiguration.clearXpForLevel(sectorNumber),
    val bossXpReward: Int = CombatBalanceConfiguration.bossXpForLevel(sectorNumber),
    val generationSeed: Long = 0L,
    val activeEnemyAssets: List<com.example.spaceshooter.game.procedural.EnemyAssetDefinition> = emptyList(),
    val adaptiveDifficulty: com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile? = null,
    val environmentEffectId: String = "",
    val bossEntranceEffectId: String = ""
)

object LevelCatalog {

    val campaignLevels: List<LevelDefinition>
        get() = listOf(
            previewForSector(1),
            previewForSector(2)
        )

    fun previewForSector(sector: Int): LevelDefinition =
        ProceduralLevelGenerator.previewLevelMetadata(sector)

    fun forSector(
        sector: Int,
        runSeed: Long = ProceduralLevelGenerator.nextRunSeed(sector)
    ): LevelDefinition = ProceduralLevelGenerator.generateLevel(sector, runSeed)

    /**
     * Endless arcade progression: every level always leads to a next procedural level.
     */
    fun hasNextCampaignLevel(levelNumber: Int): Boolean = levelNumber in 1 until Int.MAX_VALUE
}
