package com.example.spaceshooter.game.procedural

import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.levels.WaveFormation
import com.example.spaceshooter.game.levels.WaveStep

data class FairnessValidationResult(
    val isValid: Boolean,
    val repairedWave: WaveStep,
    val violations: List<String> = emptyList()
)

/**
 * Validates generated waves before execution to guarantee playable spacing,
 * fair reaction windows, mobile performance budgets, and clear dodge corridors.
 */
object WaveFairnessValidator {

    const val MAX_WAVE_ENEMY_COUNT = 8
    const val MAX_ACTIVE_ENEMIES_LIMIT = 11
    const val MIN_REACTION_DELAY_SEC = 1.65f
    const val MAX_HEAVY_EMITTERS_PER_WAVE = 4
    const val MAX_ASTEROIDS_PER_WAVE = 3
    const val MAX_WAVE_PERFORMANCE_BUDGET = 16

    fun validateAndRepair(
        wave: WaveStep,
        levelNumber: Int,
        adaptive: AdaptiveDifficultyProfile,
        worldWidth: Float = 720f
    ): FairnessValidationResult {
        val violations = mutableListOf<String>()

        // 1. Validate & enforce safe enemy count limits
        val safeMaxForDifficulty = when {
            adaptive.skillRating < -0.35f -> 6
            levelNumber == 1 -> 5
            else -> MAX_WAVE_ENEMY_COUNT
        }
        var categories = if (wave.waveCategories.isNotEmpty()) {
            wave.waveCategories
        } else {
            List(wave.count.coerceAtLeast(1)) { wave.enemyCategory }
        }
        if (categories.size > safeMaxForDifficulty) {
            violations += "Wave count ${categories.size} exceeded safe limit $safeMaxForDifficulty"
            categories = categories.take(safeMaxForDifficulty)
        }
        if (categories.isEmpty()) {
            violations += "Empty wave categories"
            categories = listOf(EnemyCategory.BASIC, EnemyCategory.FAST, EnemyCategory.BASIC)
        }

        // 2. Prevent unfair full-screen wall / insufficient dodge corridors
        // Wide multi-enemy lines must stay spaced so gaps remain between ship radii
        val widestRadius = categories.maxOfOrNull { it.radius } ?: 18f
        val usableSpan = (worldWidth - 116f).coerceAtLeast(180f)
        val occupiedWidth = categories.size * (widestRadius * 2.15f)
        if (wave.formation == WaveFormation.LINE && occupiedWidth > usableSpan * 0.86f && categories.size > 5) {
            violations += "Line formation left insufficient horizontal dodge gaps"
            categories = categories.take(5)
        }

        // 3. Prevent excessive overlapping projectile emitters (MINI_BOSS / SPECIAL / ARMORED)
        var miniBossCount = 0
        var heavyEmitterCount = 0
        val balancedCategories = categories.map { cat ->
            when (cat) {
                EnemyCategory.MINI_BOSS -> {
                    miniBossCount++
                    if (miniBossCount > 1 || levelNumber <= 1) {
                        violations += "Too many MINI_BOSS entities in one wave"
                        EnemyCategory.ELITE
                    } else {
                        cat
                    }
                }
                EnemyCategory.SPECIAL, EnemyCategory.ARMORED, EnemyCategory.ELITE -> {
                    heavyEmitterCount++
                    if (heavyEmitterCount > MAX_HEAVY_EMITTERS_PER_WAVE) {
                        violations += "Overlapping high-firepower emitters capped"
                        EnemyCategory.FAST
                    } else {
                        cat
                    }
                }
                else -> cat
            }
        }

        // 4. Enforce minimum reaction window scaled by wave density
        val minRequiredDelay = (MIN_REACTION_DELAY_SEC * adaptive.spawnIntervalMultiplier)
            .coerceIn(1.60f, 3.20f)
        val safeDelay = if (wave.delaySec < 0.70f) {
            violations += "Reaction delay ${wave.delaySec}s too tight"
            minRequiredDelay
        } else {
            wave.delaySec.coerceIn(0.75f, 5.2f)
        }

        // 5. Enforce visual clarity & mobile performance budget (asteroids + heavy emitters)
        var safeAsteroids = wave.asteroidCount.coerceIn(0, MAX_ASTEROIDS_PER_WAVE)
        if (wave.formation == WaveFormation.CIRCULAR && safeAsteroids > 1) {
            violations += "Reduced asteroids during circular formation for threat clarity"
            safeAsteroids = 1
        }
        val perfCost = balancedCategories.sumOf {
            when (it) {
                EnemyCategory.MINI_BOSS -> 4
                EnemyCategory.ARMORED, EnemyCategory.ELITE, EnemyCategory.SPECIAL -> 2
                else -> 1
            }
        } + safeAsteroids
        val finalCategories = if (perfCost > MAX_WAVE_PERFORMANCE_BUDGET && balancedCategories.size > 4) {
            violations += "Wave performance budget $perfCost exceeded mobile limit"
            balancedCategories.take(4)
        } else {
            balancedCategories
        }

        // 6. Validate spawn anchor & side entry parameters
        val safeAnchorXRatio = wave.anchorXRatio.coerceIn(0.28f, 0.72f)
        val safeEntrySide = wave.entryFromSide.coerceIn(-1, 1)

        val assetIds = if (wave.assetIds.size >= finalCategories.size) {
            wave.assetIds.take(finalCategories.size)
        } else {
            finalCategories.map { EnemyAssetRegistry.shared.defaultForCategory(it).assetId }
        }

        val repaired = wave.copy(
            enemyCategory = finalCategories.first(),
            count = finalCategories.size,
            delaySec = safeDelay,
            asteroidCount = safeAsteroids,
            waveCategories = finalCategories,
            assetIds = assetIds,
            anchorXRatio = safeAnchorXRatio,
            entryFromSide = safeEntrySide
        )

        return FairnessValidationResult(
            isValid = violations.isEmpty(),
            repairedWave = repaired,
            violations = violations
        )
    }
}
