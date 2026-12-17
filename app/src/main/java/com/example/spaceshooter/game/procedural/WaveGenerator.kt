package com.example.spaceshooter.game.procedural

import com.example.spaceshooter.data.storage.VisualQuality
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.enemies.EnemyMovementPattern
import com.example.spaceshooter.game.levels.SpecialSequenceType
import com.example.spaceshooter.game.levels.WaveFormation
import com.example.spaceshooter.game.levels.WaveStep
import kotlin.math.ln
import kotlin.random.Random

/**
 * Independent Wave Generator consuming EnemySelectionEngine, AdaptiveDifficultyProfile,
 * PatternMemoryEngine, VisualEffectSelector, and WaveFairnessValidator.
 */
class WaveGenerator(
    private val patternMemory: PatternMemoryEngine,
    private val effectSelector: VisualEffectSelector = VisualEffectSelector()
) {

    fun generateWaves(
        sector: Int,
        totalStages: Int,
        roster: List<EnemyAssetDefinition>,
        adaptive: AdaptiveDifficultyProfile,
        rng: Random,
        visualQuality: VisualQuality = VisualQuality.HIGH
    ): List<WaveStep> {
        val safeSector = sector.coerceAtLeast(1)
        val safeRoster = roster.ifEmpty {
            listOf(EnemyAssetRegistry.shared.defaultForCategory(EnemyCategory.BASIC))
        }
        val logLevel = ln(1.0 + safeSector.toDouble()).toFloat()
        val rawWaveCount = when {
            safeSector == 1 -> 6
            safeSector == 2 -> 6 + rng.nextInt(2)
            else -> 6 + (logLevel * 1.1f).toInt() + (if (adaptive.waveComplexityTier >= 4) 1 else 0)
        }
        val waveCount = rawWaveCount.coerceIn(5, 10)

        val baseMinInterval = (2.15f + 1.40f / (1f + safeSector * 0.14f)) * adaptive.spawnIntervalMultiplier
        val minInterval = baseMinInterval.coerceIn(1.85f, 4.25f)
        val maxInterval = (minInterval + 1.15f).coerceAtMost(5.0f)

        val waves = mutableListOf<WaveStep>()
        for (waveIdx in 0 until waveCount) {
            val generated = buildCandidateWaveWithFairness(
                waveIdx = waveIdx,
                waveCount = waveCount,
                sector = safeSector,
                totalStages = totalStages,
                minInterval = minInterval,
                maxInterval = maxInterval,
                roster = safeRoster,
                adaptive = adaptive,
                rng = rng,
                visualQuality = visualQuality
            )
            waves += generated
        }
        return waves
    }

    private fun buildCandidateWaveWithFairness(
        waveIdx: Int,
        waveCount: Int,
        sector: Int,
        totalStages: Int,
        minInterval: Float,
        maxInterval: Float,
        roster: List<EnemyAssetDefinition>,
        adaptive: AdaptiveDifficultyProfile,
        rng: Random,
        visualQuality: VisualQuality
    ): WaveStep {
        val progress = waveIdx.toFloat() / (waveCount - 1).coerceAtLeast(1).toFloat()
        val stageNum = ((waveIdx * totalStages) / waveCount + 1).coerceIn(1, totalStages)

        var lastRepaired: WaveStep? = null
        // Try up to 3 controlled generations; if any fails strict fairness, repair cleanly
        for (attempt in 0 until 3) {
            val formation = pickFormation(sector, waveIdx, adaptive, rng)
            val delaySec = if (waveIdx == 0) {
                0.78f + rng.nextFloat() * 0.34f
            } else {
                minInterval + rng.nextFloat() * (maxInterval - minInterval)
            }

            val baseCount = when {
                sector == 1 -> 3 + rng.nextInt(3)
                sector == 2 -> 4 + rng.nextInt(3)
                else -> {
                    val levelBonus = ln(1.0 + sector.toDouble()).toFloat() * 0.72f
                    (3.2f + levelBonus + rng.nextInt(3)).toInt()
                }
            }
            val scaledCount = kotlin.math.round(baseCount * adaptive.enemyQuantityMultiplier).toInt()
                .coerceIn(3, 8)
            val desiredCount = when (formation) {
                WaveFormation.DIAMOND -> if (scaledCount >= 5) 5 else 4
                WaveFormation.CIRCULAR -> scaledCount.coerceIn(4, 7)
                else -> scaledCount
            }

            val selectedAssets = pickWaveAssets(
                sector = sector,
                stageNumber = stageNum,
                totalStages = totalStages,
                progress = progress,
                desiredCount = desiredCount,
                formation = formation,
                roster = roster,
                adaptive = adaptive,
                rng = rng
            )
            val categories = selectedAssets.map { it.category }
            val primaryAsset = selectedAssets.first()
            val movementPattern = pickMovementPattern(formation, primaryAsset.category, adaptive, rng)

            val anchorXRatio = when (formation) {
                WaveFormation.DIAMOND, WaveFormation.CIRCULAR, WaveFormation.MIXED_SQUAD ->
                    0.34f + rng.nextFloat() * 0.32f
                WaveFormation.V_SHAPE, WaveFormation.STAGGERED ->
                    0.40f + rng.nextFloat() * 0.20f
                else -> 0.5f
            }

            val entryFromSide = pickSpawnSequenceDirection(formation, movementPattern, rng)

            val asteroidChance = when {
                adaptive.skillRating < -0.35f -> 0.18f
                sector == 1 -> 0.28f
                else -> 0.40f
            }
            val asteroidCount = if (formation != WaveFormation.CIRCULAR && rng.nextFloat() < asteroidChance) {
                1 + rng.nextInt(if (sector <= 2) 2 else 3)
            } else {
                0
            }

            val specialEvent = when {
                categories.contains(EnemyCategory.MINI_BOSS) -> SpecialSequenceType.MINI_BOSS_WARNING
                categories.contains(EnemyCategory.ELITE) && rng.nextFloat() < 0.42f -> SpecialSequenceType.AMBUSH_SQUADRON
                categories.contains(EnemyCategory.SPECIAL) && rng.nextFloat() < 0.42f -> SpecialSequenceType.ION_SURGE
                asteroidCount >= 3 -> SpecialSequenceType.METEOR_SHOWER
                else -> SpecialSequenceType.NONE
            }

            val spawnFx = effectSelector.selectEffect(
                VisualEffectCategory.ENEMY_SPAWN, sector, patternMemory, rng, visualQuality
            )
            val explosionFx = effectSelector.selectEffect(
                VisualEffectCategory.EXPLOSION, sector, patternMemory, rng, visualQuality
            )

            val candidate = WaveStep(
                delaySec = delaySec,
                enemyCategory = primaryAsset.category,
                count = categories.size,
                formation = formation,
                specialEvent = specialEvent,
                asteroidCount = asteroidCount,
                stageNumber = stageNum,
                waveCategories = categories,
                movementPattern = movementPattern,
                anchorXRatio = anchorXRatio,
                entryFromSide = entryFromSide,
                assetIds = selectedAssets.map { it.assetId },
                spawnEffectId = spawnFx?.effectId.orEmpty(),
                explosionEffectId = explosionFx?.effectId.orEmpty()
            )

            val validation = WaveFairnessValidator.validateAndRepair(candidate, sector, adaptive)
            lastRepaired = validation.repairedWave
            if (validation.isValid) {
                recordWavePatterns(validation.repairedWave)
                return validation.repairedWave
            }
        }

        val finalWave = lastRepaired!!
        recordWavePatterns(finalWave)
        return finalWave
    }

    private fun recordWavePatterns(wave: WaveStep) {
        patternMemory.record(PatternMemoryEngine.Channel.FORMATION, wave.formation.name)
        patternMemory.record(PatternMemoryEngine.Channel.MOVEMENT_PATTERN, wave.movementPattern.name)
        val seqKey = when {
            wave.entryFromSide < 0 -> "LEFT_FLANK"
            wave.entryFromSide > 0 -> "RIGHT_FLANK"
            wave.formation == WaveFormation.FLANK_PINCER -> "PINCER"
            else -> "TOP_DROP"
        }
        patternMemory.record(PatternMemoryEngine.Channel.SPAWN_SEQUENCE, seqKey)
    }

    private fun pickFormation(
        sector: Int,
        waveIdx: Int,
        adaptive: AdaptiveDifficultyProfile,
        rng: Random
    ): WaveFormation {
        val pool = if (sector == 1 && waveIdx == 0) {
            listOf(WaveFormation.LINE, WaveFormation.V_SHAPE, WaveFormation.STAGGERED, WaveFormation.MULTI_LANE)
        } else if (adaptive.formationDifficultyTier <= 1) {
            listOf(
                WaveFormation.LINE,
                WaveFormation.V_SHAPE,
                WaveFormation.STAGGERED,
                WaveFormation.MULTI_LANE,
                WaveFormation.DIAMOND
            )
        } else {
            WaveFormation.entries
        }
        val weights = FloatArray(pool.size)
        var total = 0f
        for (i in pool.indices) {
            val f = pool[i]
            val memW = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.FORMATION, f.name)
            val diffBias = when (f) {
                WaveFormation.CIRCULAR, WaveFormation.FLANK_PINCER, WaveFormation.MIXED_SQUAD ->
                    0.75f + adaptive.formationDifficultyTier * 0.14f
                else -> 1.0f
            }
            val w = (memW * diffBias).coerceAtLeast(0.05f)
            weights[i] = w
            total += w
        }
        var cursor = rng.nextFloat() * total
        for (i in pool.indices) {
            cursor -= weights[i]
            if (cursor <= 0f) return pool[i]
        }
        return pool.last()
    }

    private fun pickWaveAssets(
        sector: Int,
        stageNumber: Int,
        totalStages: Int,
        progress: Float,
        desiredCount: Int,
        formation: WaveFormation,
        roster: List<EnemyAssetDefinition>,
        adaptive: AdaptiveDifficultyProfile,
        rng: Random
    ): List<EnemyAssetDefinition> {
        val allowMiniBoss = (sector >= 2 && stageNumber >= totalStages) || (sector >= 3 && progress >= 0.65f)
        val filteredPool = roster.filter {
            if (it.category == EnemyCategory.MINI_BOSS) allowMiniBoss else true
        }.ifEmpty { roster }

        val isMixed = formation == WaveFormation.MIXED_SQUAD || rng.nextFloat() < 0.74f
        if (!isMixed) {
            val chosen = pickWeightedAsset(filteredPool, stageNumber, progress, adaptive, rng)
            val count = if (chosen.category == EnemyCategory.MINI_BOSS) 1 else desiredCount
            return List(count) { chosen }
        }

        val lead = pickWeightedAsset(filteredPool, stageNumber, progress, adaptive, rng)
        val wingPool = filteredPool.filter { it.category != EnemyCategory.MINI_BOSS }.ifEmpty { filteredPool }
        val wing = pickWeightedAsset(wingPool, stageNumber, progress, adaptive, rng)
        val mixStyle = rng.nextInt(3)
        var miniBossPlaced = false

        val result = ArrayList<EnemyAssetDefinition>(desiredCount)
        for (i in 0 until desiredCount) {
            val rawPick = when (mixStyle) {
                0 -> if (i == 0 || i == desiredCount / 2) lead else wing
                1 -> if (i % 2 == 0) lead else pickWeightedAsset(wingPool, stageNumber, progress, adaptive, rng)
                else -> pickWeightedAsset(filteredPool, stageNumber, progress, adaptive, rng)
            }
            val safePick = if (rawPick.category == EnemyCategory.MINI_BOSS) {
                if (allowMiniBoss && !miniBossPlaced) {
                    miniBossPlaced = true
                    rawPick
                } else {
                    wingPool.firstOrNull { it.category == EnemyCategory.ELITE } ?: wing
                }
            } else {
                rawPick
            }
            result += safePick
        }
        return result
    }

    private fun pickWeightedAsset(
        pool: List<EnemyAssetDefinition>,
        stageNumber: Int,
        progress: Float,
        adaptive: AdaptiveDifficultyProfile,
        rng: Random
    ): EnemyAssetDefinition {
        if (pool.size == 1) return pool.first()
        val weights = FloatArray(pool.size)
        var total = 0f
        for (i in pool.indices) {
            val a = pool[i]
            val stageBias = when (a.category) {
                EnemyCategory.BASIC, EnemyCategory.FAST -> if (stageNumber == 1) 1.35f else 0.95f
                EnemyCategory.HEAVY, EnemyCategory.ARMORED -> if (stageNumber >= 2) 1.2f else 0.85f
                EnemyCategory.ELITE, EnemyCategory.SPECIAL -> 0.8f + progress * 0.6f
                EnemyCategory.MINI_BOSS -> 0.55f + adaptive.waveComplexityTier * 0.1f
            }
            val memW = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.ENEMY_ASSET, a.assetId)
            val w = (a.selectionWeight * stageBias * memW).coerceAtLeast(0.04f)
            weights[i] = w
            total += w
        }
        var cursor = rng.nextFloat() * total
        for (i in pool.indices) {
            cursor -= weights[i]
            if (cursor <= 0f) return pool[i]
        }
        return pool.last()
    }

    private fun pickMovementPattern(
        formation: WaveFormation,
        primaryCategory: EnemyCategory,
        adaptive: AdaptiveDifficultyProfile,
        rng: Random
    ): EnemyMovementPattern {
        if (primaryCategory == EnemyCategory.MINI_BOSS) {
            return EnemyMovementPattern.ORBITAL_WEAVE
        }
        val candidates = when (formation) {
            WaveFormation.FLANK_PINCER -> listOf(
                EnemyMovementPattern.FLANK_SWEEP,
                EnemyMovementPattern.SWOOP_SINE,
                EnemyMovementPattern.INTERCEPT_TRACK
            )
            WaveFormation.CIRCULAR -> listOf(
                EnemyMovementPattern.ORBITAL_WEAVE,
                EnemyMovementPattern.SWOOP_SINE
            )
            WaveFormation.DIAMOND, WaveFormation.V_SHAPE -> listOf(
                EnemyMovementPattern.STEADY_ADVANCE,
                EnemyMovementPattern.ZIGZAG_DIVE,
                EnemyMovementPattern.SWOOP_SINE
            )
            else -> EnemyMovementPattern.entries.filter { it != EnemyMovementPattern.DEFAULT }
        }
        val weights = FloatArray(candidates.size)
        var total = 0f
        for (i in candidates.indices) {
            val pat = candidates[i]
            val memW = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.MOVEMENT_PATTERN, pat.name)
            val skillBias = if (adaptive.skillRating < -0.35f && pat == EnemyMovementPattern.INTERCEPT_TRACK) 0.55f else 1.0f
            val w = (memW * skillBias).coerceAtLeast(0.05f)
            weights[i] = w
            total += w
        }
        var cursor = rng.nextFloat() * total
        for (i in candidates.indices) {
            cursor -= weights[i]
            if (cursor <= 0f) return candidates[i]
        }
        return candidates.last()
    }

    private fun pickSpawnSequenceDirection(
        formation: WaveFormation,
        movementPattern: EnemyMovementPattern,
        rng: Random
    ): Int {
        if (formation == WaveFormation.FLANK_PINCER) return 0
        val leftWeight = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.SPAWN_SEQUENCE, "LEFT_FLANK")
        val rightWeight = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.SPAWN_SEQUENCE, "RIGHT_FLANK")
        val topWeight = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.SPAWN_SEQUENCE, "TOP_DROP")
        if (movementPattern == EnemyMovementPattern.FLANK_SWEEP) {
            return if (rng.nextFloat() * (leftWeight + rightWeight) < leftWeight) -1 else 1
        }
        val total = topWeight * 2.2f + leftWeight * 0.45f + rightWeight * 0.45f
        val pick = rng.nextFloat() * total
        return when {
            pick < topWeight * 2.2f -> 0
            pick < topWeight * 2.2f + leftWeight * 0.45f -> -1
            else -> 1
        }
    }
}
