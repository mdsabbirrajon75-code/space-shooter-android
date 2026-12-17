package com.example.spaceshooter.game.procedural

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.data.storage.VisualQuality
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

enum class VisualEffectCategory {
    ENEMY_SPAWN,
    BOSS_ENTRANCE,
    EXPLOSION,
    ENGINE_FLAME,
    ENERGY_TRAIL,
    LIGHTNING,
    SHOCKWAVE,
    PARTICLE,
    POWERUP,
    ENVIRONMENT
}

enum class VisualEffectStyleTag {
    PLASMA_BURST,
    ARC_PULSE,
    NOVA_SHATTER,
    ION_RIPPLE,
    CRYO_SPARK,
    SOLAR_FLARE,
    VOID_RIFT,
    CYBER_PORTAL,
    STARLIGHT_STREAK
}

/**
 * Purely cosmetic visual effect definition.
 * Must NEVER alter combat damage, health, collision radius, or gameplay physics.
 */
data class VisualEffectDefinition(
    val effectId: String,
    val category: VisualEffectCategory,
    val styleTag: VisualEffectStyleTag,
    val primaryColor: Color,
    val secondaryColor: Color,
    val selectionWeight: Float = 1.0f,
    val minLevel: Int = 1,
    val performanceTier: PerformanceTier = PerformanceTier.LOW,
    val particleCountHint: Int = 10,
    val ringCount: Int = 1,
    val maxAlpha: Float = 0.72f
)

/**
 * Extensible registry for procedural visual effects across all 10 visual categories.
 * Future visual effect packs can register new IDs without modifying gameplay loops.
 */
class VisualEffectRegistry(registerDefaults: Boolean = true) {

    private val effects = ConcurrentHashMap<String, VisualEffectDefinition>()
    @Volatile private var snapshot: List<VisualEffectDefinition> = emptyList()

    init {
        if (registerDefaults) {
            registerBuiltInEffects()
        }
    }

    fun registerBuiltInEffects() {
        val builtIns = listOf(
            // ENEMY_SPAWN
            VisualEffectDefinition("fx_spawn_warp_cyan", VisualEffectCategory.ENEMY_SPAWN, VisualEffectStyleTag.ION_RIPPLE, Color(0xFF38BDF8), Color(0xFF67E8F9), 1.2f, particleCountHint = 6, maxAlpha = 0.55f),
            VisualEffectDefinition("fx_spawn_crimson_rift", VisualEffectCategory.ENEMY_SPAWN, VisualEffectStyleTag.VOID_RIFT, Color(0xFFF43F5E), Color(0xFFFDA4AF), 1.0f, particleCountHint = 8, maxAlpha = 0.55f),
            VisualEffectDefinition("fx_spawn_amber_flash", VisualEffectCategory.ENEMY_SPAWN, VisualEffectStyleTag.ARC_PULSE, Color(0xFFF59E0B), Color(0xFFFEF08A), 0.9f, minLevel = 2, particleCountHint = 8, maxAlpha = 0.52f),

            // BOSS_ENTRANCE
            VisualEffectDefinition("fx_boss_cyber_portal", VisualEffectCategory.BOSS_ENTRANCE, VisualEffectStyleTag.CYBER_PORTAL, Color(0xFF38BDF8), Color(0xFF67E8F9), 1.0f, performanceTier = PerformanceTier.MEDIUM, particleCountHint = 22, ringCount = 2, maxAlpha = 0.65f),
            VisualEffectDefinition("fx_boss_void_portal", VisualEffectCategory.BOSS_ENTRANCE, VisualEffectStyleTag.VOID_RIFT, Color(0xFFA855F7), Color(0xFFE11D48), 1.0f, performanceTier = PerformanceTier.MEDIUM, particleCountHint = 24, ringCount = 2, maxAlpha = 0.65f),

            // EXPLOSION
            VisualEffectDefinition("fx_exp_solar_flare", VisualEffectCategory.EXPLOSION, VisualEffectStyleTag.SOLAR_FLARE, Color(0xFFFB923C), Color(0xFFFEF08A), 1.15f, particleCountHint = 16, ringCount = 1, maxAlpha = 0.72f),
            VisualEffectDefinition("fx_exp_ion_shatter", VisualEffectCategory.EXPLOSION, VisualEffectStyleTag.NOVA_SHATTER, Color(0xFF38BDF8), Color(0xFFBAE6FD), 1.1f, particleCountHint = 16, ringCount = 1, maxAlpha = 0.70f),
            VisualEffectDefinition("fx_exp_crimson_core", VisualEffectCategory.EXPLOSION, VisualEffectStyleTag.PLASMA_BURST, Color(0xFFE11D48), Color(0xFFFCA5A5), 1.05f, particleCountHint = 18, ringCount = 1, maxAlpha = 0.72f),
            VisualEffectDefinition("fx_exp_void_bloom", VisualEffectCategory.EXPLOSION, VisualEffectStyleTag.VOID_RIFT, Color(0xFFA855F7), Color(0xFFE9D5FF), 0.95f, minLevel = 2, performanceTier = PerformanceTier.MEDIUM, particleCountHint = 18, ringCount = 2, maxAlpha = 0.70f),

            // ENGINE_FLAME
            VisualEffectDefinition("fx_flame_cyan_ion", VisualEffectCategory.ENGINE_FLAME, VisualEffectStyleTag.PLASMA_BURST, Color(0xFF22D3EE), Color.White, 1.1f, particleCountHint = 4, maxAlpha = 0.68f),
            VisualEffectDefinition("fx_flame_violet_drive", VisualEffectCategory.ENGINE_FLAME, VisualEffectStyleTag.ARC_PULSE, Color(0xFFA78BFA), Color(0xFFE879F9), 1.0f, particleCountHint = 4, maxAlpha = 0.65f),

            // ENERGY_TRAIL
            VisualEffectDefinition("fx_trail_hyper_stream", VisualEffectCategory.ENERGY_TRAIL, VisualEffectStyleTag.STARLIGHT_STREAK, Color(0xFF67E8F9), Color(0xFF38BDF8), 1.1f, particleCountHint = 5, maxAlpha = 0.50f),
            VisualEffectDefinition("fx_trail_emerald_arc", VisualEffectCategory.ENERGY_TRAIL, VisualEffectStyleTag.ARC_PULSE, Color(0xFF34D399), Color(0xFF6EE7B7), 0.95f, particleCountHint = 5, maxAlpha = 0.48f),

            // LIGHTNING
            VisualEffectDefinition("fx_lightning_arc_blue", VisualEffectCategory.LIGHTNING, VisualEffectStyleTag.ARC_PULSE, Color(0xFF38BDF8), Color.White, 1.05f, performanceTier = PerformanceTier.MEDIUM, particleCountHint = 8, maxAlpha = 0.65f),
            VisualEffectDefinition("fx_lightning_arc_gold", VisualEffectCategory.LIGHTNING, VisualEffectStyleTag.SOLAR_FLARE, Color(0xFFFBBF24), Color(0xFFFEF08A), 0.95f, minLevel = 2, performanceTier = PerformanceTier.MEDIUM, particleCountHint = 8, maxAlpha = 0.65f),

            // SHOCKWAVE
            VisualEffectDefinition("fx_shock_cryo_ring", VisualEffectCategory.SHOCKWAVE, VisualEffectStyleTag.ION_RIPPLE, Color(0xFF67E8F9), Color(0xFF38BDF8), 1.1f, particleCountHint = 0, ringCount = 1, maxAlpha = 0.60f),
            VisualEffectDefinition("fx_shock_crimson_pulse", VisualEffectCategory.SHOCKWAVE, VisualEffectStyleTag.PLASMA_BURST, Color(0xFFF43F5E), Color(0xFFFDA4AF), 1.0f, particleCountHint = 0, ringCount = 2, maxAlpha = 0.58f),

            // PARTICLE
            VisualEffectDefinition("fx_particle_stardust", VisualEffectCategory.PARTICLE, VisualEffectStyleTag.CRYO_SPARK, Color(0xFFBAE6FD), Color.White, 1.1f, particleCountHint = 10, maxAlpha = 0.62f),
            VisualEffectDefinition("fx_particle_ember_storm", VisualEffectCategory.PARTICLE, VisualEffectStyleTag.SOLAR_FLARE, Color(0xFFFB923C), Color(0xFFFDE68A), 1.0f, particleCountHint = 12, maxAlpha = 0.62f),

            // POWERUP
            VisualEffectDefinition("fx_powerup_teal_halo", VisualEffectCategory.POWERUP, VisualEffectStyleTag.ION_RIPPLE, Color(0xFF14B8A6), Color(0xFF99F6E4), 1.1f, particleCountHint = 8, ringCount = 1, maxAlpha = 0.64f),
            VisualEffectDefinition("fx_powerup_gold_radiance", VisualEffectCategory.POWERUP, VisualEffectStyleTag.SOLAR_FLARE, Color(0xFFFBBF24), Color.White, 1.0f, particleCountHint = 10, ringCount = 1, maxAlpha = 0.66f),

            // ENVIRONMENT
            VisualEffectDefinition("fx_env_nebula_drift", VisualEffectCategory.ENVIRONMENT, VisualEffectStyleTag.STARLIGHT_STREAK, Color(0xFF0EA5E9), Color(0xFF3B82F6), 1.1f, particleCountHint = 6, maxAlpha = 0.30f),
            VisualEffectDefinition("fx_env_solar_aurora", VisualEffectCategory.ENVIRONMENT, VisualEffectStyleTag.SOLAR_FLARE, Color(0xFFF59E0B), Color(0xFF8B5CF6), 1.0f, particleCountHint = 6, maxAlpha = 0.28f),
            VisualEffectDefinition("fx_env_void_currents", VisualEffectCategory.ENVIRONMENT, VisualEffectStyleTag.VOID_RIFT, Color(0xFF6366F1), Color(0xFF22D3EE), 1.0f, particleCountHint = 6, maxAlpha = 0.30f)
        )
        registerBulk(builtIns)
    }

    fun registerEffect(definition: VisualEffectDefinition) {
        if (definition.effectId.isBlank()) return
        effects[definition.effectId] = definition
        snapshot = effects.values.toList()
    }

    fun registerBulk(definitions: List<VisualEffectDefinition>) {
        if (definitions.isEmpty()) return
        for (def in definitions) {
            if (def.effectId.isBlank()) continue
            effects[def.effectId] = def
        }
        snapshot = effects.values.toList()
    }

    fun get(effectId: String): VisualEffectDefinition? = effects[effectId]

    fun byCategory(
        category: VisualEffectCategory,
        levelNumber: Int = 1,
        maxPerformanceTier: PerformanceTier = PerformanceTier.HIGH
    ): List<VisualEffectDefinition> {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val filtered = snapshot.filter {
            it.category == category &&
                safeLevel >= it.minLevel &&
                it.performanceTier.costScore <= maxPerformanceTier.costScore &&
                it.selectionWeight > 0f
        }
        return filtered.ifEmpty { snapshot.filter { it.category == category } }
    }

    fun size(): Int = snapshot.size

    companion object {
        val shared: VisualEffectRegistry by lazy { VisualEffectRegistry(registerDefaults = true) }
    }
}

/**
 * Selects varied procedural visual effects with PatternMemory anti-repetition and
 * strict mobile performance capping, completely decoupled from combat physics.
 */
class VisualEffectSelector(
    private val registry: VisualEffectRegistry = VisualEffectRegistry.shared
) {
    fun selectEffect(
        category: VisualEffectCategory,
        levelNumber: Int,
        patternMemory: PatternMemoryEngine,
        rng: Random,
        visualQuality: VisualQuality = VisualQuality.HIGH
    ): VisualEffectDefinition? {
        val maxTier = when (visualQuality) {
            VisualQuality.LOW -> PerformanceTier.LOW
            VisualQuality.MEDIUM -> PerformanceTier.MEDIUM
            VisualQuality.HIGH -> PerformanceTier.HIGH
        }
        val candidates = registry.byCategory(category, levelNumber, maxTier)
        if (candidates.isEmpty()) return null

        val memoryChannel = when (category) {
            VisualEffectCategory.BOSS_ENTRANCE -> PatternMemoryEngine.Channel.ENTRANCE_EFFECT
            VisualEffectCategory.EXPLOSION -> PatternMemoryEngine.Channel.EXPLOSION_EFFECT
            else -> PatternMemoryEngine.Channel.EFFECT_COMBO
        }

        val weights = FloatArray(candidates.size)
        var total = 0f
        for (i in candidates.indices) {
            val fx = candidates[i]
            val memW = patternMemory.weightMultiplierFor(memoryChannel, fx.effectId)
            val w = (fx.selectionWeight * memW).coerceAtLeast(0.05f)
            weights[i] = w
            total += w
        }

        var cursor = rng.nextFloat() * total
        var selected = candidates.last()
        for (i in candidates.indices) {
            cursor -= weights[i]
            if (cursor <= 0f) {
                selected = candidates[i]
                break
            }
        }
        patternMemory.record(memoryChannel, selected.effectId)
        return selected
    }
}
