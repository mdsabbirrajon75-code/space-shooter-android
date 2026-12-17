package com.example.spaceshooter.game.levels

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.enemies.EnemyCategory

enum class MissionDifficulty(val label: String) {
    EASY("EASY"),
    NORMAL("NORMAL"),
    HARD("HARD")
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
    val stageNumber: Int = 1
)

enum class WaveFormation {
    LINE,
    V_SHAPE,
    STAGGERED,
    FLANK_PINCER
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
    val bossXpReward: Int = CombatBalanceConfiguration.bossXpForLevel(sectorNumber)
)

object LevelCatalog {

    val campaignLevels: List<LevelDefinition> = listOf(
        // LEVEL 01 — EASY (3 beginner-friendly stages + CYGNUS GUARDIAN)
        LevelDefinition(
            sectorNumber = 1,
            sectorName = "CYGNUS PERIMETER",
            subtitle = "3 Stages • Outer Orbital Defense Grid",
            description = "Sweep the outer orbital defense grid through 3 introductory combat stages and destroy the Cygnus Guardian.",
            difficulty = MissionDifficulty.EASY,
            totalStages = 3,
            theme = LevelTheme(
                spaceTop = Color(0xFF040714),
                spaceBottom = Color(0xFF09132E),
                nebulaPrimary = Color(0xFF0EA5E9),
                nebulaSecondary = Color(0xFF3B82F6),
                starTint = Color(0xFFE0F2FE)
            ),
            waves = listOf(
                // Stage 1
                WaveStep(0.8f, EnemyCategory.BASIC, 4, WaveFormation.LINE, stageNumber = 1),
                WaveStep(3.8f, EnemyCategory.FAST, 3, WaveFormation.V_SHAPE, stageNumber = 1),
                // Stage 2
                WaveStep(4.0f, EnemyCategory.BASIC, 5, WaveFormation.STAGGERED, asteroidCount = 2, stageNumber = 2),
                WaveStep(4.2f, EnemyCategory.SPECIAL, 2, WaveFormation.FLANK_PINCER, SpecialSequenceType.ION_SURGE, stageNumber = 2),
                // Stage 3
                WaveStep(4.4f, EnemyCategory.HEAVY, 2, WaveFormation.LINE, asteroidCount = 2, stageNumber = 3),
                WaveStep(4.5f, EnemyCategory.FAST, 4, WaveFormation.V_SHAPE, stageNumber = 3)
            ),
            bossArchetype = BossArchetype.CYGNUS_GUARDIAN,
            completionCreditBonus = 220,
            clearXpReward = CombatBalanceConfiguration.LEVEL_1_CLEAR_XP,
            bossXpReward = CombatBalanceConfiguration.LEVEL_1_BOSS_XP
        ),
        // LEVEL 02 — NORMAL (3 harder stages + ORBITAL DESTROYER)
        LevelDefinition(
            sectorNumber = 2,
            sectorName = "ORBITAL FORTRESS",
            subtitle = "3 Stages • Heavy Bastion & Siege Armada",
            description = "Breach the fortified orbital bastion across 3 escalating siege waves and defeat the Orbital Destroyer.",
            difficulty = MissionDifficulty.NORMAL,
            totalStages = 3,
            theme = LevelTheme(
                spaceTop = Color(0xFF090514),
                spaceBottom = Color(0xFF1F0D24),
                nebulaPrimary = Color(0xFFE11D48),
                nebulaSecondary = Color(0xFFF59E0B),
                starTint = Color(0xFFFECDD3)
            ),
            waves = listOf(
                // Stage 1
                WaveStep(0.8f, EnemyCategory.FAST, 5, WaveFormation.V_SHAPE, asteroidCount = 3, stageNumber = 1),
                WaveStep(3.8f, EnemyCategory.ARMORED, 3, WaveFormation.LINE, SpecialSequenceType.METEOR_SHOWER, asteroidCount = 4, stageNumber = 1),
                // Stage 2
                WaveStep(4.0f, EnemyCategory.HEAVY, 3, WaveFormation.FLANK_PINCER, stageNumber = 2),
                WaveStep(4.0f, EnemyCategory.ELITE, 3, WaveFormation.STAGGERED, SpecialSequenceType.AMBUSH_SQUADRON, stageNumber = 2),
                // Stage 3
                WaveStep(4.4f, EnemyCategory.SPECIAL, 3, WaveFormation.FLANK_PINCER, SpecialSequenceType.ION_SURGE, asteroidCount = 3, stageNumber = 3),
                WaveStep(4.6f, EnemyCategory.MINI_BOSS, 1, WaveFormation.LINE, SpecialSequenceType.MINI_BOSS_WARNING, stageNumber = 3)
            ),
            bossArchetype = BossArchetype.ORBITAL_DESTROYER,
            completionCreditBonus = 380,
            clearXpReward = CombatBalanceConfiguration.LEVEL_2_CLEAR_XP,
            bossXpReward = CombatBalanceConfiguration.LEVEL_2_BOSS_XP
        )
    )

    private val extendedLevels: List<LevelDefinition> = listOf(
        LevelDefinition(
            sectorNumber = 3,
            sectorName = "ION STORM RIFT",
            subtitle = "3 Stages • Unstable Plasma Nebula",
            description = "Navigate ionized turbulence and ambush squadrons before confronting the Void Sovereign.",
            difficulty = MissionDifficulty.HARD,
            totalStages = 3,
            theme = LevelTheme(
                spaceTop = Color(0xFF040B1A),
                spaceBottom = Color(0xFF0F1D42),
                nebulaPrimary = Color(0xFF6366F1),
                nebulaSecondary = Color(0xFF22D3EE),
                starTint = Color(0xFFCFFAFE)
            ),
            waves = listOf(
                WaveStep(0.8f, EnemyCategory.ARMORED, 3, WaveFormation.LINE, stageNumber = 1),
                WaveStep(4.2f, EnemyCategory.ELITE, 2, WaveFormation.FLANK_PINCER, SpecialSequenceType.AMBUSH_SQUADRON, stageNumber = 1),
                WaveStep(4.5f, EnemyCategory.FAST, 5, WaveFormation.V_SHAPE, asteroidCount = 3, stageNumber = 2),
                WaveStep(4.2f, EnemyCategory.SPECIAL, 3, WaveFormation.STAGGERED, stageNumber = 2),
                WaveStep(4.8f, EnemyCategory.HEAVY, 3, WaveFormation.LINE, stageNumber = 3),
                WaveStep(5.0f, EnemyCategory.MINI_BOSS, 1, WaveFormation.LINE, SpecialSequenceType.MINI_BOSS_WARNING, stageNumber = 3)
            ),
            bossArchetype = BossArchetype.VOID_SOVEREIGN,
            completionCreditBonus = 480
        ),
        LevelDefinition(
            sectorNumber = 4,
            sectorName = "BINARY STAR CORE",
            subtitle = "3 Stages • High-Radiation Corona Zone",
            description = "Endure intense corona hazards and elite strike wings guarding the Omega Singularity.",
            difficulty = MissionDifficulty.HARD,
            totalStages = 3,
            theme = LevelTheme(
                spaceTop = Color(0xFF0A0612),
                spaceBottom = Color(0xFF24140B),
                nebulaPrimary = Color(0xFFF59E0B),
                nebulaSecondary = Color(0xFF8B5CF6),
                starTint = Color(0xFFFEF3C7)
            ),
            waves = listOf(
                WaveStep(0.7f, EnemyCategory.ELITE, 3, WaveFormation.V_SHAPE, stageNumber = 1),
                WaveStep(4.0f, EnemyCategory.HEAVY, 3, WaveFormation.LINE, SpecialSequenceType.METEOR_SHOWER, asteroidCount = 6, stageNumber = 1),
                WaveStep(4.4f, EnemyCategory.ARMORED, 3, WaveFormation.STAGGERED, stageNumber = 2),
                WaveStep(4.2f, EnemyCategory.FAST, 6, WaveFormation.FLANK_PINCER, stageNumber = 2),
                WaveStep(4.6f, EnemyCategory.SPECIAL, 3, WaveFormation.LINE, SpecialSequenceType.ION_SURGE, stageNumber = 3),
                WaveStep(5.0f, EnemyCategory.ELITE, 4, WaveFormation.V_SHAPE, stageNumber = 3)
            ),
            bossArchetype = BossArchetype.OMEGA_SINGULARITY,
            completionCreditBonus = 620
        )
    )

    fun forSector(sector: Int): LevelDefinition {
        val all = campaignLevels + extendedLevels
        if (sector <= all.size) {
            return all[(sector - 1).coerceAtLeast(0)]
        }
        val template = all[(sector - 1) % all.size]
        val extraCount = ((sector - all.size) / 2).coerceAtMost(3)
        return template.copy(
            sectorNumber = sector,
            sectorName = "${template.sectorName} Ω-$sector",
            subtitle = "3 Stages • Escalation Tier $sector",
            waves = template.waves.map { wave ->
                wave.copy(count = wave.count + extraCount, delaySec = (wave.delaySec * 0.9f).coerceAtLeast(2.6f))
            },
            completionCreditBonus = template.completionCreditBonus + (sector - 4) * 180
        )
    }

    fun hasNextCampaignLevel(levelNumber: Int): Boolean =
        campaignLevels.any { it.sectorNumber == levelNumber + 1 }
}
