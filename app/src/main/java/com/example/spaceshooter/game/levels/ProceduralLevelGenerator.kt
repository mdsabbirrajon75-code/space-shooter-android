package com.example.spaceshooter.game.levels

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.enemies.EnemyMovementPattern
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.ln
import kotlin.random.Random

/**
 * Generates endless procedural levels, wave compositions, enemy formations,
 * movement patterns, and controlled boss selections for Level 1 .. 10,000+.
 */
object ProceduralLevelGenerator {

    private val seedCounter = AtomicLong(1L)

    private val texturedBossPool = com.example.spaceshooter.game.bosses.BossAssetCatalog.texturedArchetypes

    private val sectorPrefixes = listOf(
        "CYGNUS", "ORION", "SOLARIS", "HELIX", "KRONOS", "ASTRAL",
        "HYPERION", "ZENITH", "DRACO", "POLARIS", "VEGA", "SIRIUS",
        "NEBULA", "VORTEX", "ECLIPSE", "TITAN", "NEXUS", "VALKYRIE",
        "ANDROMEDA", "QUASAR", "CENTAURI", "PHOENIX", "OMEGA", "APEX"
    )

    private val sectorRegions = listOf(
        "PERIMETER", "FORTRESS", "RIFT", "CORONA", "BELT", "EXPANSE",
        "FRONTIER", "BASTION", "ABYSS", "GAUNTLET", "SPIRE", "CLUSTER",
        "SECTOR", "CRUCIBLE", "SANCTUM", "ARMADA"
    )

    private val spaceThemes = listOf(
        LevelTheme(
            spaceTop = Color(0xFF040714),
            spaceBottom = Color(0xFF09132E),
            nebulaPrimary = Color(0xFF0EA5E9),
            nebulaSecondary = Color(0xFF3B82F6),
            starTint = Color(0xFFE0F2FE)
        ),
        LevelTheme(
            spaceTop = Color(0xFF090514),
            spaceBottom = Color(0xFF1F0D24),
            nebulaPrimary = Color(0xFFE11D48),
            nebulaSecondary = Color(0xFFF59E0B),
            starTint = Color(0xFFFECDD3)
        ),
        LevelTheme(
            spaceTop = Color(0xFF040B1A),
            spaceBottom = Color(0xFF0F1D42),
            nebulaPrimary = Color(0xFF6366F1),
            nebulaSecondary = Color(0xFF22D3EE),
            starTint = Color(0xFFCFFAFE)
        ),
        LevelTheme(
            spaceTop = Color(0xFF0A0612),
            spaceBottom = Color(0xFF24140B),
            nebulaPrimary = Color(0xFFF59E0B),
            nebulaSecondary = Color(0xFF8B5CF6),
            starTint = Color(0xFFFEF3C7)
        ),
        LevelTheme(
            spaceTop = Color(0xFF041016),
            spaceBottom = Color(0xFF0B2530),
            nebulaPrimary = Color(0xFF14B8A6),
            nebulaSecondary = Color(0xFF38BDF8),
            starTint = Color(0xFFCCFBF1)
        )
    )

    fun nextRunSeed(sector: Int): Long {
        val seq = seedCounter.getAndIncrement()
        val timeMix = System.nanoTime()
        val randMix = Random.Default.nextLong()
        return timeMix xor
            (seq * 0x9E3779B97F4A7C15UL.toLong()) xor
            (sector.toLong() * 0xBF58476D1CE4E5B9UL.toLong()) xor
            randMix
    }

    fun previewLevelMetadata(sector: Int): LevelDefinition {
        val safeSector = sector.coerceAtLeast(1)
        val previewSeed = safeSector.toLong() * 0x517CC1B727220A95L
        val rng = Random(previewSeed)
        val boss = previewBossForSector(safeSector, rng)
        return buildMetadataOnly(safeSector, boss, previewSeed)
    }

    private val defaultController: com.example.spaceshooter.game.procedural.LevelController by lazy {
        com.example.spaceshooter.game.procedural.LevelController()
    }

    fun generateLevel(
        sector: Int,
        runSeed: Long = nextRunSeed(sector),
        profile: com.example.spaceshooter.data.storage.PlayerProfileEntity =
            com.example.spaceshooter.data.storage.PlayerProfileEntity(),
        telemetry: com.example.spaceshooter.game.procedural.PlayerPerformanceTelemetry =
            com.example.spaceshooter.game.procedural.PlayerPerformanceTelemetry(),
        visualQuality: com.example.spaceshooter.data.storage.VisualQuality =
            com.example.spaceshooter.data.storage.VisualQuality.HIGH
    ): LevelDefinition = defaultController.createLevel(
        sector = sector,
        profile = profile,
        telemetry = telemetry,
        visualQuality = visualQuality,
        runSeed = runSeed
    )

    private fun previewBossForSector(sector: Int, rng: Random): BossArchetype = when (sector) {
        1 -> BossArchetype.CYGNUS_GUARDIAN
        2 -> BossArchetype.ORBITAL_DESTROYER
        3 -> BossArchetype.VOID_REAPER
        4 -> BossArchetype.TITAN_OVERLORD
        5 -> BossArchetype.NEBULA_EMPEROR
        6 -> BossArchetype.ABYSSAL_LEVIATHAN
        7 -> BossArchetype.XENOMORPH_QUEEN
        8 -> BossArchetype.ECLIPSE_SERAPH
        9 -> BossArchetype.RIFT_STALKER
        10 -> BossArchetype.NECRO_COLOSSUS
        11 -> BossArchetype.STAR_EATER
        12 -> BossArchetype.ASTRAL_ARACHNID
        13 -> BossArchetype.CHRONO_CHIMERA
        14 -> BossArchetype.NULL_MATRIARCH
        15 -> BossArchetype.ENTROPY_APEX
        else -> texturedBossPool[rng.nextInt(texturedBossPool.size)]
    }

    fun buildLevelMetadata(sector: Int, boss: BossArchetype, seed: Long): LevelDefinition =
        buildMetadataOnly(sector, boss, seed)

    private fun buildMetadataOnly(sector: Int, boss: BossArchetype, seed: Long): LevelDefinition {
        if (sector == 1) {
            return LevelDefinition(
                sectorNumber = 1,
                sectorName = "CYGNUS PERIMETER",
                subtitle = "3 Stages • Procedural Defense Grid",
                description = "Sweep the outer orbital defense grid through 3 dynamic combat stages and destroy the Cygnus Guardian.",
                difficulty = MissionDifficulty.EASY,
                totalStages = 3,
                theme = spaceThemes[0],
                waves = emptyList(),
                bossArchetype = BossArchetype.CYGNUS_GUARDIAN,
                completionCreditBonus = CombatBalanceConfiguration.completionCreditBonusForLevel(1),
                clearXpReward = CombatBalanceConfiguration.LEVEL_1_CLEAR_XP,
                bossXpReward = CombatBalanceConfiguration.LEVEL_1_BOSS_XP,
                generationSeed = seed
            )
        }
        if (sector == 2) {
            return LevelDefinition(
                sectorNumber = 2,
                sectorName = "ORBITAL FORTRESS",
                subtitle = "3 Stages • Procedural Siege Armada",
                description = "Breach the fortified orbital bastion across 3 dynamic siege waves and defeat the Orbital Destroyer.",
                difficulty = MissionDifficulty.NORMAL,
                totalStages = 3,
                theme = spaceThemes[1],
                waves = emptyList(),
                bossArchetype = BossArchetype.ORBITAL_DESTROYER,
                completionCreditBonus = CombatBalanceConfiguration.completionCreditBonusForLevel(2),
                clearXpReward = CombatBalanceConfiguration.LEVEL_2_CLEAR_XP,
                bossXpReward = CombatBalanceConfiguration.LEVEL_2_BOSS_XP,
                generationSeed = seed
            )
        }

        val nameHash = (sector.toLong() * 2654435761L) and 0x7FFFFFFFL
        val prefix = sectorPrefixes[(nameHash % sectorPrefixes.size).toInt()]
        val region = sectorRegions[((nameHash / 7) % sectorRegions.size).toInt()]
        val stages = when {
            sector < 8 -> 3
            sector < 25 -> 3 + (sector % 2)
            else -> 4
        }
        val difficulty = when {
            sector <= 6 -> MissionDifficulty.HARD
            else -> MissionDifficulty.EXTREME
        }
        val theme = spaceThemes[((nameHash / 3) % spaceThemes.size).toInt()]
        val tierTag = if (sector >= 100) "TIER $sector" else "SECTOR ${sector.toString().padStart(2, '0')}"

        return LevelDefinition(
            sectorNumber = sector,
            sectorName = "$prefix $region",
            subtitle = "$stages Stages • $tierTag Endless Front",
            description = "Navigate procedurally generated enemy armadas across $stages dynamic stages and defeat ${boss.bossName}.",
            difficulty = difficulty,
            totalStages = stages,
            theme = theme,
            waves = emptyList(),
            bossArchetype = boss,
            completionCreditBonus = CombatBalanceConfiguration.completionCreditBonusForLevel(sector),
            clearXpReward = CombatBalanceConfiguration.clearXpForLevel(sector),
            bossXpReward = CombatBalanceConfiguration.bossXpForLevel(sector),
            generationSeed = seed
        )
    }

    private fun generateWaves(sector: Int, totalStages: Int, rng: Random): List<WaveStep> {
        val logLevel = ln(1.0 + sector.toDouble()).toFloat()
        val waveCount = when (sector) {
            1 -> 6
            2 -> 6 + rng.nextInt(2) // 6..7
            else -> (6 + (logLevel * 1.15f).toInt()).coerceIn(6, 10)
        }

        val waves = mutableListOf<WaveStep>()
        val allFormations = WaveFormation.entries
        var previousFormation: WaveFormation? = null
        var secondPreviousFormation: WaveFormation? = null

        val minInterval = (2.15f + 1.45f / (1f + sector * 0.14f)).coerceIn(2.15f, 3.65f)
        val maxInterval = (minInterval + 1.15f).coerceAtMost(4.8f)

        for (waveIdx in 0 until waveCount) {
            val progress = waveIdx.toFloat() / (waveCount - 1).coerceAtLeast(1).toFloat()
            val stageNum = ((waveIdx * totalStages) / waveCount + 1).coerceIn(1, totalStages)

            val delaySec = if (waveIdx == 0) {
                0.75f + rng.nextFloat() * 0.35f
            } else {
                minInterval + rng.nextFloat() * (maxInterval - minInterval)
            }

            // Pick a fresh formation avoiding 3 consecutive repeats
            val availableFormations = if (sector == 1 && waveIdx == 0) {
                listOf(WaveFormation.LINE, WaveFormation.V_SHAPE, WaveFormation.STAGGERED, WaveFormation.MULTI_LANE)
            } else {
                allFormations.filter { it != previousFormation || it != secondPreviousFormation }
            }
            val formation = availableFormations[rng.nextInt(availableFormations.size)]
            secondPreviousFormation = previousFormation
            previousFormation = formation

            val baseCount = when {
                sector == 1 -> 3 + rng.nextInt(3) // 3..5
                sector == 2 -> 4 + rng.nextInt(3) // 4..6
                else -> {
                    val extra = (logLevel * 0.75f).toInt().coerceAtMost(3)
                    (3 + extra + rng.nextInt(3)).coerceIn(3, 8)
                }
            }
            val desiredCount = when (formation) {
                WaveFormation.DIAMOND -> if (baseCount >= 5) 5 else 4
                WaveFormation.CIRCULAR -> baseCount.coerceIn(4, 7)
                else -> baseCount
            }

            val categories = buildWaveCategories(
                sector = sector,
                stageNumber = stageNum,
                totalStages = totalStages,
                progress = progress,
                desiredCount = desiredCount,
                formation = formation,
                rng = rng
            )
            val primaryCategory = categories.first()

            val movementPattern = pickMovementPattern(formation, primaryCategory, rng)
            val anchorXRatio = when (formation) {
                WaveFormation.DIAMOND, WaveFormation.CIRCULAR, WaveFormation.MIXED_SQUAD ->
                    0.34f + rng.nextFloat() * 0.32f
                WaveFormation.V_SHAPE, WaveFormation.STAGGERED ->
                    0.42f + rng.nextFloat() * 0.16f
                else -> 0.5f
            }

            val entryFromSide = when {
                formation == WaveFormation.FLANK_PINCER -> 0
                movementPattern == EnemyMovementPattern.FLANK_SWEEP -> if (rng.nextBoolean()) -1 else 1
                rng.nextFloat() < 0.22f -> if (rng.nextBoolean()) -1 else 1
                else -> 0
            }

            val asteroidChance = when {
                sector == 1 -> 0.28f
                else -> 0.42f
            }
            val asteroidCount = if (formation != WaveFormation.CIRCULAR && rng.nextFloat() < asteroidChance) {
                1 + rng.nextInt(if (sector <= 2) 2 else 3)
            } else {
                0
            }

            val specialEvent = when {
                categories.contains(EnemyCategory.MINI_BOSS) -> SpecialSequenceType.MINI_BOSS_WARNING
                categories.contains(EnemyCategory.ELITE) && rng.nextFloat() < 0.45f -> SpecialSequenceType.AMBUSH_SQUADRON
                categories.contains(EnemyCategory.SPECIAL) && rng.nextFloat() < 0.45f -> SpecialSequenceType.ION_SURGE
                asteroidCount >= 3 -> SpecialSequenceType.METEOR_SHOWER
                else -> SpecialSequenceType.NONE
            }

            waves += WaveStep(
                delaySec = delaySec,
                enemyCategory = primaryCategory,
                count = categories.size,
                formation = formation,
                specialEvent = specialEvent,
                asteroidCount = asteroidCount,
                stageNumber = stageNum,
                waveCategories = categories,
                movementPattern = movementPattern,
                anchorXRatio = anchorXRatio,
                entryFromSide = entryFromSide
            )
        }

        return waves
    }

    private fun buildWaveCategories(
        sector: Int,
        stageNumber: Int,
        totalStages: Int,
        progress: Float,
        desiredCount: Int,
        formation: WaveFormation,
        rng: Random
    ): List<EnemyCategory> {
        val pool = weightedCategoryPool(sector, stageNumber, totalStages, progress)
        val allowMiniBoss = (sector >= 2 && stageNumber >= totalStages) || (sector >= 3 && progress >= 0.65f)
        val isMixed = formation == WaveFormation.MIXED_SQUAD || rng.nextFloat() < 0.72f

        if (!isMixed) {
            var chosen = pool[rng.nextInt(pool.size)]
            if (chosen == EnemyCategory.MINI_BOSS && !allowMiniBoss) {
                chosen = EnemyCategory.HEAVY
            }
            val finalCount = if (chosen == EnemyCategory.MINI_BOSS) 1 else desiredCount
            return List(finalCount) { chosen }
        }

        val list = ArrayList<EnemyCategory>(desiredCount)
        var miniBossPlaced = false
        val leadCategory = pool[rng.nextInt(pool.size)].let {
            if (it == EnemyCategory.MINI_BOSS && !allowMiniBoss) EnemyCategory.ARMORED else it
        }
        val wingCategory = pool[rng.nextInt(pool.size)].let {
            if (it == EnemyCategory.MINI_BOSS) EnemyCategory.FAST else it
        }

        // Blend 2-3 regular enemy archetypes cleanly for tactical variety
        val mixStyle = rng.nextInt(3)
        for (i in 0 until desiredCount) {
            val cat = when (mixStyle) {
                0 -> if (i == 0 || i == desiredCount / 2) leadCategory else wingCategory
                1 -> if (i % 2 == 0) leadCategory else pool[rng.nextInt(pool.size)]
                else -> pool[rng.nextInt(pool.size)]
            }
            val safeCat = if (cat == EnemyCategory.MINI_BOSS) {
                if (allowMiniBoss && !miniBossPlaced) {
                    miniBossPlaced = true
                    EnemyCategory.MINI_BOSS
                } else {
                    EnemyCategory.ELITE
                }
            } else {
                cat
            }
            list += safeCat
        }

        // Cap heavy/armored density in early levels so waves stay fair and dodgeable
        if (sector == 1 && list.count { it == EnemyCategory.HEAVY || it == EnemyCategory.ARMORED } > 2) {
            return list.mapIndexed { idx, c ->
                if (idx >= 2 && (c == EnemyCategory.HEAVY || c == EnemyCategory.ARMORED)) EnemyCategory.FAST else c
            }
        }
        return list
    }

    private fun weightedCategoryPool(
        sector: Int,
        stageNumber: Int,
        totalStages: Int,
        progress: Float
    ): List<EnemyCategory> {
        val list = mutableListOf<EnemyCategory>()
        val isLateStage = stageNumber >= totalStages || progress >= 0.65f
        if (sector == 1) {
            repeat(5) { list += EnemyCategory.BASIC }
            repeat(4) { list += EnemyCategory.FAST }
            repeat(2) { list += EnemyCategory.SPECIAL }
            repeat(if (stageNumber >= 2) 2 else 1) { list += EnemyCategory.HEAVY }
            if (stageNumber >= 2) list += EnemyCategory.ARMORED
            if (isLateStage) list += EnemyCategory.ELITE
            return list
        }
        if (sector == 2) {
            repeat(3) { list += EnemyCategory.BASIC }
            repeat(4) { list += EnemyCategory.FAST }
            repeat(3) { list += EnemyCategory.HEAVY }
            repeat(3) { list += EnemyCategory.ARMORED }
            repeat(2) { list += EnemyCategory.SPECIAL }
            repeat(if (stageNumber >= 2) 3 else 1) { list += EnemyCategory.ELITE }
            if (isLateStage) list += EnemyCategory.MINI_BOSS
            return list
        }
        // Level 3..10,000+: Full 7-category roster dynamically weighted
        repeat(2) { list += EnemyCategory.BASIC }
        repeat(3) { list += EnemyCategory.FAST }
        repeat(3) { list += EnemyCategory.HEAVY }
        repeat(3) { list += EnemyCategory.ARMORED }
        repeat(3) { list += EnemyCategory.SPECIAL }
        repeat(3 + (sector / 4).coerceAtMost(2)) { list += EnemyCategory.ELITE }
        if (isLateStage) {
            repeat(1 + (sector / 10).coerceAtMost(1)) { list += EnemyCategory.MINI_BOSS }
        }
        return list
    }

    private fun pickMovementPattern(
        formation: WaveFormation,
        primaryCategory: EnemyCategory,
        rng: Random
    ): EnemyMovementPattern {
        if (primaryCategory == EnemyCategory.MINI_BOSS) {
            return EnemyMovementPattern.ORBITAL_WEAVE
        }
        return when (formation) {
            WaveFormation.FLANK_PINCER -> listOf(
                EnemyMovementPattern.FLANK_SWEEP,
                EnemyMovementPattern.SWOOP_SINE,
                EnemyMovementPattern.INTERCEPT_TRACK
            )[rng.nextInt(3)]
            WaveFormation.CIRCULAR -> listOf(
                EnemyMovementPattern.ORBITAL_WEAVE,
                EnemyMovementPattern.SWOOP_SINE
            )[rng.nextInt(2)]
            WaveFormation.DIAMOND, WaveFormation.V_SHAPE -> listOf(
                EnemyMovementPattern.STEADY_ADVANCE,
                EnemyMovementPattern.ZIGZAG_DIVE,
                EnemyMovementPattern.SWOOP_SINE
            )[rng.nextInt(3)]
            else -> {
                val patterns = EnemyMovementPattern.entries.filter { it != EnemyMovementPattern.DEFAULT }
                patterns[rng.nextInt(patterns.size)]
            }
        }
    }
}
