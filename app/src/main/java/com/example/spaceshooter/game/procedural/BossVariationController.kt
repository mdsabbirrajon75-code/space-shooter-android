package com.example.spaceshooter.game.procedural

import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.data.storage.VisualQuality
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.levels.LevelDefinition
import com.example.spaceshooter.game.levels.ProceduralLevelGenerator
import kotlin.random.Random

/**
 * Intelligent Boss selection & scaling controller using existing textured Boss assets
 * (with PatternMemory anti-repetition and AdaptiveDifficulty scaling).
 */
class BossVariationController(
    private val patternMemory: PatternMemoryEngine,
    private val effectSelector: VisualEffectSelector = VisualEffectSelector()
) {
    /**
     * Future-extensible Boss pool initialized with all 15 custom textured Bosses.
     */
    private val bossPool = com.example.spaceshooter.game.bosses.BossAssetCatalog
        .texturedArchetypes
        .toMutableList()

    fun registerAdditionalBossArchetype(archetype: BossArchetype) {
        if (!bossPool.contains(archetype)) {
            bossPool.add(archetype)
        }
    }

    fun selectBossForLevel(
        sector: Int,
        rng: Random,
        recordMemory: Boolean = true
    ): BossArchetype {
        val chosen = when (sector.coerceAtLeast(1)) {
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
            else -> {
                val weights = FloatArray(bossPool.size)
                var total = 0f
                for (i in bossPool.indices) {
                    val b = bossPool[i]
                    val memW = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.BOSS_ARCHETYPE, b.name)
                    val immediatePenalty = if (patternMemory.wasImmediateLast(PatternMemoryEngine.Channel.BOSS_ARCHETYPE, b.name)) 0.25f else 1.0f
                    val w = (memW * immediatePenalty).coerceAtLeast(0.05f)
                    weights[i] = w
                    total += w
                }
                var cursor = rng.nextFloat() * total
                var pick = bossPool.last()
                for (i in bossPool.indices) {
                    cursor -= weights[i]
                    if (cursor <= 0f) {
                        pick = bossPool[i]
                        break
                    }
                }
                pick
            }
        }
        if (recordMemory) {
            patternMemory.record(PatternMemoryEngine.Channel.BOSS_ARCHETYPE, chosen.name)
        }
        return chosen
    }

    fun selectEntranceEffect(
        sector: Int,
        boss: BossArchetype,
        rng: Random,
        visualQuality: VisualQuality
    ): VisualEffectDefinition? {
        val fx = effectSelector.selectEffect(
            category = VisualEffectCategory.BOSS_ENTRANCE,
            levelNumber = sector,
            patternMemory = patternMemory,
            rng = rng,
            visualQuality = visualQuality
        )
        return fx ?: when (boss) {
            BossArchetype.CYGNUS_GUARDIAN -> VisualEffectRegistry.shared.get("fx_boss_cyber_portal")
            else -> VisualEffectRegistry.shared.get("fx_boss_void_portal")
        }
    }
}

/**
 * Top-level modular Level Controller coordinating:
 * - EnemyAssetRegistry & EnemySelectionEngine
 * - AdaptiveDifficultyController
 * - WaveGenerator & WaveFairnessValidator
 * - VisualEffectRegistry & VisualEffectSelector
 * - BossVariationController
 * - PatternMemoryEngine (avoiding identical consecutive levels)
 */
class LevelController(
    val enemyRegistry: EnemyAssetRegistry = EnemyAssetRegistry.shared,
    val effectRegistry: VisualEffectRegistry = VisualEffectRegistry.shared,
    val patternMemory: PatternMemoryEngine = PatternMemoryEngine()
) {
    private val enemySelector = EnemySelectionEngine(enemyRegistry)
    private val effectSelector = VisualEffectSelector(effectRegistry)
    private val waveGenerator = WaveGenerator(patternMemory, effectSelector)
    private val bossController = BossVariationController(patternMemory, effectSelector)

    fun createLevel(
        sector: Int,
        profile: PlayerProfileEntity = PlayerProfileEntity(),
        telemetry: PlayerPerformanceTelemetry = PlayerPerformanceTelemetry(),
        visualQuality: VisualQuality = VisualQuality.HIGH,
        runSeed: Long = ProceduralLevelGenerator.nextRunSeed(sector)
    ): LevelDefinition {
        val safeSector = sector.coerceAtLeast(1)
        val adaptive = AdaptiveDifficultyController.evaluate(safeSector, profile, telemetry)

        var selectedDef: LevelDefinition? = null
        // Attempt up to 3 seeds if an exact level signature matches recent history
        for (attempt in 0 until 3) {
            val attemptSeed = runSeed xor (attempt.toLong() * 0x9E3779B97F4A7C15UL.toLong())
            val rng = Random(attemptSeed xor (safeSector.toLong() * 0xBF58476D1CE4E5B9UL.toLong()))

            val maxTier = when (visualQuality) {
                VisualQuality.LOW -> PerformanceTier.LOW
                VisualQuality.MEDIUM -> PerformanceTier.MEDIUM
                VisualQuality.HIGH -> PerformanceTier.HIGH
            }
            val roster = enemySelector.selectMissionRoster(
                levelNumber = safeSector,
                adaptiveDifficulty = adaptive,
                patternMemory = patternMemory,
                rng = rng,
                maxPerformanceTier = maxTier
            )

            val boss = bossController.selectBossForLevel(safeSector, rng, recordMemory = attempt == 0)
            val baseMeta = ProceduralLevelGenerator.buildLevelMetadata(safeSector, boss, attemptSeed)
            val waves = waveGenerator.generateWaves(
                sector = safeSector,
                totalStages = baseMeta.totalStages,
                roster = roster,
                adaptive = adaptive,
                rng = rng,
                visualQuality = visualQuality
            )
            val envFx = effectSelector.selectEffect(
                VisualEffectCategory.ENVIRONMENT, safeSector, patternMemory, rng, visualQuality
            )
            val bossEntranceFx = bossController.selectEntranceEffect(safeSector, boss, rng, visualQuality)

            val sig = buildSignature(roster, waves.map { it.formation.name }, boss.name, envFx?.effectId.orEmpty())
            val candidate = baseMeta.copy(
                waves = waves,
                generationSeed = attemptSeed,
                activeEnemyAssets = roster,
                adaptiveDifficulty = adaptive,
                environmentEffectId = envFx?.effectId.orEmpty(),
                bossEntranceEffectId = bossEntranceFx?.effectId.orEmpty()
            )
            selectedDef = candidate
            if (!patternMemory.wasImmediateLast(PatternMemoryEngine.Channel.LEVEL_CONFIG_SIGNATURE, sig)) {
                patternMemory.recordLevelConfiguration(
                    levelNumber = safeSector,
                    assetIds = roster.map { it.assetId },
                    formations = waves.map { it.formation.name },
                    bossId = boss.name,
                    effectSignature = "${envFx?.effectId.orEmpty()}:${bossEntranceFx?.effectId.orEmpty()}"
                )
                break
            }
        }
        return selectedDef!!
    }

    private fun buildSignature(
        roster: List<EnemyAssetDefinition>,
        formations: List<String>,
        bossName: String,
        envEffectId: String
    ): String {
        val r = roster.map { it.assetId }.sorted().joinToString("+")
        val f = formations.take(4).joinToString(",")
        return "$r|$f|$bossName|$envEffectId"
    }
}
