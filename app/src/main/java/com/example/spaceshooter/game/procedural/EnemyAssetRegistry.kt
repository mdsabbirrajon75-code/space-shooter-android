package com.example.spaceshooter.game.procedural

import androidx.annotation.DrawableRes
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog
import com.example.spaceshooter.game.enemies3d.Enemy3DModelId
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

enum class AssetRarity(val baseWeightBoost: Float) {
    COMMON(1.15f),
    UNCOMMON(1.0f),
    RARE(0.78f),
    ELITE(0.58f),
    LEGENDARY(0.42f)
}

enum class PerformanceTier(val costScore: Int) {
    LOW(1),
    MEDIUM(2),
    HIGH(3)
}

/**
 * Metadata-only definition for any current or future enemy ship asset.
 * Thousands of definitions can be registered without loading mesh/texture data eagerly.
 */
data class EnemyAssetDefinition(
    val assetId: String,
    val displayName: String,
    val category: EnemyCategory,
    val textureKey: String,
    @DrawableRes val drawableResId: Int? = null,
    val model3dId: Enemy3DModelId? = null,
    val rarity: AssetRarity = AssetRarity.COMMON,
    val selectionWeight: Float = 1.0f,
    val minLevel: Int = 1,
    val maxLevel: Int = Int.MAX_VALUE,
    val performanceTier: PerformanceTier = PerformanceTier.LOW
) {
    fun isEligibleAt(levelNumber: Int, maxPerformanceTier: PerformanceTier): Boolean =
        levelNumber in minLevel..maxLevel &&
            performanceTier.costScore <= maxPerformanceTier.costScore &&
            selectionWeight > 0f
}

/**
 * Scalable Enemy Asset Registry supporting 10,000+ future enemy aircraft textures
 * with O(1) lookup, lazy texture resolution, and zero rewriting of main game logic.
 */
class EnemyAssetRegistry(registerDefaults: Boolean = true) {

    private val assets = ConcurrentHashMap<String, EnemyAssetDefinition>()
    @Volatile private var cachedSnapshot: List<EnemyAssetDefinition> = emptyList()
    private val defaultByCategory = ConcurrentHashMap<EnemyCategory, EnemyAssetDefinition>()

    init {
        if (registerDefaults) {
            registerBuiltInAssets()
        }
    }

    fun registerBuiltInAssets() {
        // Primary 35 realistic 3D enemy aircraft
        val models3d = Enemy3DModelCatalog.allSpecs.map { spec ->
            val rarity = when (spec.modelId) {
                Enemy3DModelId.SCOUT_FIGHTER,
                Enemy3DModelId.STRIKER,
                Enemy3DModelId.NOVA_INTERCEPTOR,
                Enemy3DModelId.CYBER_DRONE,
                Enemy3DModelId.VORTEX_VIPER,
                Enemy3DModelId.AETHER_RAZOR,
                Enemy3DModelId.PULSE_HORNET,
                Enemy3DModelId.MIRAGE_LANCER,
                Enemy3DModelId.KESTREL_RECON,
                Enemy3DModelId.CRYO_FALCON,
                Enemy3DModelId.MANTIS_FANG,
                Enemy3DModelId.SCARAB_DRONE,
                Enemy3DModelId.HIVE_WASP -> AssetRarity.COMMON
                Enemy3DModelId.HEAVY_DESTROYER,
                Enemy3DModelId.TITAN_CRUISER,
                Enemy3DModelId.SOLAR_BASTION,
                Enemy3DModelId.KRAKEN_MAW,
                Enemy3DModelId.BLIGHT_NAUTILUS,
                Enemy3DModelId.IRONCLAD_HAMMER,
                Enemy3DModelId.AEGIS_BULWARK,
                Enemy3DModelId.OBSIDIAN_MORTAR -> AssetRarity.UNCOMMON
                Enemy3DModelId.SHADOW_STEALTH,
                Enemy3DModelId.PLASMA_BOMBER,
                Enemy3DModelId.VOID_HUNTER,
                Enemy3DModelId.SPECTRE_WRAITH,
                Enemy3DModelId.NEBULA_PULSAR,
                Enemy3DModelId.CHRONO_NEEDLE,
                Enemy3DModelId.SERAPH_SPORE,
                Enemy3DModelId.TEMPEST_CARRIER -> AssetRarity.RARE
                Enemy3DModelId.PHANTOM_ELITE,
                Enemy3DModelId.APEX_DREADWING,
                Enemy3DModelId.ECLIPSE_WISP,
                Enemy3DModelId.VIPER_HYDRA,
                Enemy3DModelId.VALKYRIE_SOVEREIGN,
                Enemy3DModelId.GOLIATH_CITADEL -> AssetRarity.ELITE
            }
            val perfTier = when (spec.category) {
                EnemyCategory.BASIC, EnemyCategory.FAST, EnemyCategory.HEAVY -> PerformanceTier.LOW
                EnemyCategory.ARMORED, EnemyCategory.ELITE, EnemyCategory.SPECIAL -> PerformanceTier.MEDIUM
                EnemyCategory.MINI_BOSS -> PerformanceTier.HIGH
            }
            EnemyAssetDefinition(
                assetId = spec.modelId.assetId,
                displayName = spec.displayName,
                category = spec.category,
                textureKey = spec.assetPath,
                drawableResId = null,
                model3dId = spec.modelId,
                rarity = rarity,
                selectionWeight = spec.selectionWeight,
                minLevel = spec.minLevel,
                performanceTier = perfTier
            )
        }
        registerBulk(models3d)

        // Legacy compatibility aliases mapped directly to matching 3D spacecraft models
        // (selectionWeight = 0f keeps mission rosters exclusively on the 15 named 3D aircraft)
        val legacyAliases = listOf(
            "enemy_viper_drone" to EnemyCategory.BASIC,
            "enemy_dart_interceptor" to EnemyCategory.FAST,
            "enemy_titan_gunship" to EnemyCategory.HEAVY,
            "enemy_aegis_frigate" to EnemyCategory.ARMORED,
            "enemy_phantom_striker" to EnemyCategory.ELITE,
            "enemy_ion_carrier" to EnemyCategory.SPECIAL,
            "enemy_valkyrie_corvette" to EnemyCategory.MINI_BOSS
        ).map { (legacyId, cat) ->
            val fallbackSpec = Enemy3DModelCatalog.fallbackForCategory(cat)
            EnemyAssetDefinition(
                assetId = legacyId,
                displayName = fallbackSpec.displayName,
                category = cat,
                textureKey = fallbackSpec.assetPath,
                drawableResId = null,
                model3dId = fallbackSpec.modelId,
                rarity = AssetRarity.COMMON,
                selectionWeight = 0f,
                minLevel = if (cat == EnemyCategory.MINI_BOSS) 2 else 1,
                performanceTier = PerformanceTier.LOW
            )
        }
        registerBulk(legacyAliases)
    }

    fun registerAsset(definition: EnemyAssetDefinition) {
        if (definition.assetId.isBlank()) return
        assets[definition.assetId] = definition
        defaultByCategory.putIfAbsent(definition.category, definition)
        cachedSnapshot = assets.values.toList()
    }

    fun registerBulk(definitions: List<EnemyAssetDefinition>) {
        if (definitions.isEmpty()) return
        for (def in definitions) {
            if (def.assetId.isBlank()) continue
            assets[def.assetId] = def
            defaultByCategory.putIfAbsent(def.category, definitionForDefault(def))
        }
        cachedSnapshot = assets.values.toList()
    }

    private fun definitionForDefault(def: EnemyAssetDefinition): EnemyAssetDefinition = def

    fun unregisterAsset(assetId: String) {
        assets.remove(assetId)
        cachedSnapshot = assets.values.toList()
    }

    fun size(): Int = cachedSnapshot.size

    fun get(assetId: String): EnemyAssetDefinition? = assets[assetId]

    fun defaultForCategory(category: EnemyCategory): EnemyAssetDefinition =
        defaultByCategory[category] ?: cachedSnapshot.firstOrNull { it.category == category }
            ?: Enemy3DModelCatalog.fallbackForCategory(category).let { fallback ->
                EnemyAssetDefinition(
                    assetId = fallback.modelId.assetId,
                    displayName = fallback.displayName,
                    category = category,
                    textureKey = fallback.assetPath,
                    drawableResId = null,
                    model3dId = fallback.modelId
                )
            }

    fun eligibleAssets(
        levelNumber: Int,
        maxPerformanceTier: PerformanceTier = PerformanceTier.HIGH
    ): List<EnemyAssetDefinition> {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val filtered = cachedSnapshot.filter { it.isEligibleAt(safeLevel, maxPerformanceTier) }
        return if (filtered.isNotEmpty()) {
            filtered
        } else {
            cachedSnapshot.filter { it.category != EnemyCategory.MINI_BOSS || safeLevel >= 2 }
                .ifEmpty { cachedSnapshot }
        }
    }

    companion object {
        val shared: EnemyAssetRegistry by lazy { EnemyAssetRegistry(registerDefaults = true) }
    }
}

/**
 * Selects a curated mission pool of enemy definitions from an arbitrarily large
 * EnemyAssetRegistry (e.g. 7 today or 10,000+ in future updates) using weighted
 * random selection + PatternMemoryEngine anti-repetition.
 */
class EnemySelectionEngine(
    private val registry: EnemyAssetRegistry = EnemyAssetRegistry.shared
) {

    fun selectMissionRoster(
        levelNumber: Int,
        adaptiveDifficulty: AdaptiveDifficultyProfile,
        patternMemory: PatternMemoryEngine,
        rng: Random,
        desiredRosterSize: Int = defaultRosterTarget(levelNumber, registry.size()),
        maxPerformanceTier: PerformanceTier = PerformanceTier.HIGH
    ): List<EnemyAssetDefinition> {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val eligible = registry.eligibleAssets(safeLevel, maxPerformanceTier)
        if (eligible.isEmpty()) return emptyList()

        val targetCount = desiredRosterSize.coerceIn(1, minOf(12, eligible.size))
        val remaining = eligible.toMutableList()
        val chosen = mutableListOf<EnemyAssetDefinition>()

        // Sample a diverse category-balanced active subset first, up to targetCount
        // When there are 10,000+ registered assets, this picks up to targetCount (e.g. 8-10)
        // dynamically without spawning 10,000 types at once or repeating the exact same roster.
        var attempts = 0
        while (chosen.size < targetCount && remaining.isNotEmpty() && attempts < targetCount * 3) {
            attempts++
            val candidatePool = if (remaining.size > 48) {
                // Fast reservoir pre-slice when registry holds 10,000+ entries so selection stays O(1) per mission
                val sampleSize = minOf(48, remaining.size)
                List(sampleSize) { remaining[rng.nextInt(remaining.size)] }.distinctBy { it.assetId }
            } else {
                remaining
            }

            val weights = FloatArray(candidatePool.size)
            var totalWeight = 0f
            for (i in candidatePool.indices) {
                val asset = candidatePool[i]
                val categoryAlreadyPickedCount = chosen.count { it.category == asset.category }
                val categoryDiversityPenalty = when (categoryAlreadyPickedCount) {
                    0 -> 1.35f
                    1 -> 0.72f
                    else -> 0.35f
                }
                val difficultyCategoryBias = categoryDifficultyBias(asset.category, safeLevel, adaptiveDifficulty)
                val memoryWeight = patternMemory.weightMultiplierFor(PatternMemoryEngine.Channel.ENEMY_ASSET, asset.assetId)
                val w = (asset.selectionWeight *
                    asset.rarity.baseWeightBoost *
                    categoryDiversityPenalty *
                    difficultyCategoryBias *
                    memoryWeight).coerceAtLeast(0.02f)
                weights[i] = w
                totalWeight += w
            }

            val picked = weightedPick(candidatePool, weights, totalWeight, rng)
            if (chosen.none { it.assetId == picked.assetId }) {
                chosen += picked
                remaining.removeAll { it.assetId == picked.assetId }
            }
        }

        // Guarantee at least 1 approachable frontline fighter so early waves in the level always open fairly
        if (chosen.none { it.category == EnemyCategory.BASIC || it.category == EnemyCategory.FAST }) {
            eligible.firstOrNull { it.category == EnemyCategory.BASIC || it.category == EnemyCategory.FAST }
                ?.let { frontliner ->
                    if (chosen.size >= targetCount) chosen[chosen.lastIndex] = frontliner else chosen.add(0, frontliner)
                }
        }

        // Guarantee Mini-Boss only enters pool for Level 2+ (and Level 1 still respects stage progression)
        val sanitized = if (safeLevel == 1) {
            chosen.filter { it.category != EnemyCategory.MINI_BOSS }
                .ifEmpty { listOf(registry.defaultForCategory(EnemyCategory.BASIC)) }
        } else {
            chosen
        }

        for (asset in sanitized) {
            patternMemory.record(PatternMemoryEngine.Channel.ENEMY_ASSET, asset.assetId)
        }
        return sanitized
    }

    private fun categoryDifficultyBias(
        category: EnemyCategory,
        levelNumber: Int,
        adaptive: AdaptiveDifficultyProfile
    ): Float {
        val complexity = adaptive.waveComplexityTier
        return when (category) {
            EnemyCategory.BASIC -> if (levelNumber <= 2) 1.25f else (1.1f - complexity * 0.08f).coerceAtLeast(0.65f)
            EnemyCategory.FAST -> 1.15f
            EnemyCategory.HEAVY -> (0.85f + complexity * 0.10f).coerceAtMost(1.30f)
            EnemyCategory.ARMORED -> if (levelNumber == 1) 0.75f else (0.90f + complexity * 0.12f).coerceAtMost(1.35f)
            EnemyCategory.ELITE -> if (levelNumber == 1) 0.65f else (0.85f + complexity * 0.14f).coerceAtMost(1.42f)
            EnemyCategory.SPECIAL -> (0.82f + complexity * 0.10f).coerceAtMost(1.25f)
            EnemyCategory.MINI_BOSS -> when {
                levelNumber <= 1 -> 0.05f
                adaptive.skillRating < -0.35f -> 0.45f
                else -> (0.60f + complexity * 0.12f).coerceAtMost(1.15f)
            }
        }
    }

    private fun <T> weightedPick(items: List<T>, weights: FloatArray, totalWeight: Float, rng: Random): T {
        if (items.size == 1 || totalWeight <= 0f) return items.first()
        var cursor = rng.nextFloat() * totalWeight
        for (i in items.indices) {
            cursor -= weights[i]
            if (cursor <= 0f) return items[i]
        }
        return items.last()
    }

    companion object {
        fun defaultRosterTarget(levelNumber: Int, registrySize: Int): Int {
            val baseTarget = when {
                levelNumber == 1 -> 11
                else -> 12
            }
            return baseTarget.coerceAtMost(registrySize.coerceAtLeast(1))
        }
    }
}
