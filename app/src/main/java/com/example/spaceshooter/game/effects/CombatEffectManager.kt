package com.example.spaceshooter.game.effects

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.data.storage.VisualQuality
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var radius: Float = 3f,
    var life: Float = 0f,
    var maxLife: Float = 0.5f,
    var color: Color = Color.White,
    var active: Boolean = false
)

data class ShockwaveRing(
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 10f,
    var maxRadius: Float = 120f,
    var life: Float = 0f,
    var maxLife: Float = 0.45f,
    var color: Color = Color.Cyan,
    var active: Boolean = false
)

data class FloatingPopup(
    var x: Float = 0f,
    var y: Float = 0f,
    var text: String = "",
    var color: Color = Color.White,
    var life: Float = 0f,
    var maxLife: Float = 0.85f,
    var active: Boolean = false
)

data class DebrisFragment(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angle: Float = 0f,
    var angularVelocity: Float = 0f,
    var width: Float = 10f,
    var height: Float = 6f,
    var color: Color = Color(0xFFCBD5E1),
    var edgeColor: Color = Color(0xFF38BDF8),
    var life: Float = 0f,
    var maxLife: Float = 0.95f,
    var sparkCooldown: Float = 0f,
    var active: Boolean = false
)

data class GlowBurst(
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 18f,
    var maxRadius: Float = 110f,
    var life: Float = 0f,
    var maxLife: Float = 0.55f,
    var color: Color = Color(0xFF67E8F9),
    var active: Boolean = false
)

enum class BossEntranceTheme {
    LEVEL1_CYBER_TITAN,
    LEVEL2_VOID_EMPEROR,
    VOID_REAPER_ABYSS,
    TITAN_OVERLORD_FORGE,
    NEBULA_EMPEROR_CROWN,
    ABYSSAL_LEVIATHAN_MAW,
    XENOMORPH_QUEEN_HIVE,
    ECLIPSE_SERAPH_CORONA,
    RIFT_STALKER_TEAR,
    NECRO_COLOSSUS_CRYPT,
    STAR_EATER_SINGULARITY,
    ASTRAL_ARACHNID_WEB,
    CHRONO_CHIMERA_DIAL,
    NULL_MATRIARCH_CATHEDRAL,
    ENTROPY_APEX_SUPERNOVA
}

data class BossEntranceVisual(
    var active: Boolean = false,
    var x: Float = 360f,
    var y: Float = 215f,
    var theme: BossEntranceTheme = BossEntranceTheme.LEVEL1_CYBER_TITAN,
    var elapsed: Float = 0f,
    var openingProgress: Float = 0f,
    var fadingOut: Boolean = false,
    var fadeTimer: Float = 0f,
    var fadeDuration: Float = 0.65f,
    var arrivalTriggered: Boolean = false,
    var particleCooldown: Float = 0f
)

data class StarPoint(
    var xRatio: Float,
    var yRatio: Float,
    val speed: Float,
    val size: Float,
    val layer: Int,
    val alpha: Float
)

data class NebulaCloud(
    var xRatio: Float,
    var yRatio: Float,
    val radius: Float,
    val speed: Float,
    val isPrimary: Boolean
)

/**
 * Pooled visual effects & background starfield manager.
 */
class CombatEffectManager(maxParticles: Int = 220) {
    @PublishedApi internal val particles = Array(maxParticles) { Particle() }
    @PublishedApi internal val rings = Array(24) { ShockwaveRing() }
    @PublishedApi internal val popups = Array(32) { FloatingPopup() }
    @PublishedApi internal val debris = Array(32) { DebrisFragment() }
    @PublishedApi internal val glowBursts = Array(8) { GlowBurst() }

    val bossEntrance = BossEntranceVisual()

    val stars: List<StarPoint> = List(135) { index ->
        val layer = index % 3
        StarPoint(
            xRatio = Random.nextFloat(),
            yRatio = Random.nextFloat(),
            speed = when (layer) {
                0 -> 36f
                1 -> 78f
                else -> 145f
            },
            size = when (layer) {
                0 -> 1.3f
                1 -> 2.1f
                else -> 3.0f
            },
            layer = layer,
            alpha = when (layer) {
                0 -> 0.35f
                1 -> 0.62f
                else -> 0.92f
            }
        )
    }

    val nebulae: List<NebulaCloud> = List(6) { idx ->
        NebulaCloud(
            xRatio = (idx * 0.19f + 0.1f) % 1f,
            yRatio = (idx * 0.23f) % 1f,
            radius = 170f + (idx % 3) * 55f,
            speed = 18f + (idx % 2) * 8f,
            isPrimary = idx % 2 == 0
        )
    }

    var screenShakeTimer: Float = 0f
        private set
    var screenShakeIntensity: Float = 0f
        private set
    var empFlashAlpha: Float = 0f
        private set
    var portalFlashAlpha: Float = 0f
        private set
    var portalFlashColor: Color = Color(0xFF38BDF8)
        private set

    fun triggerShake(intensity: Float, duration: Float, enabled: Boolean) {
        if (!enabled) return
        if (intensity >= screenShakeIntensity || screenShakeTimer <= 0f) {
            screenShakeIntensity = intensity
            screenShakeTimer = duration
        }
    }

    fun triggerEmpFlash(enabled: Boolean) {
        if (enabled) empFlashAlpha = 0.55f
    }

    fun startBossEntrance(
        x: Float,
        y: Float,
        sector: Int,
        quality: VisualQuality,
        themeOverride: BossEntranceTheme? = null
    ) {
        val theme = themeOverride ?: when (sector) {
            2 -> BossEntranceTheme.LEVEL2_VOID_EMPEROR
            3 -> BossEntranceTheme.VOID_REAPER_ABYSS
            4 -> BossEntranceTheme.TITAN_OVERLORD_FORGE
            5 -> BossEntranceTheme.NEBULA_EMPEROR_CROWN
            6 -> BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW
            7 -> BossEntranceTheme.XENOMORPH_QUEEN_HIVE
            8 -> BossEntranceTheme.ECLIPSE_SERAPH_CORONA
            9 -> BossEntranceTheme.RIFT_STALKER_TEAR
            10 -> BossEntranceTheme.NECRO_COLOSSUS_CRYPT
            11 -> BossEntranceTheme.STAR_EATER_SINGULARITY
            12 -> BossEntranceTheme.ASTRAL_ARACHNID_WEB
            13 -> BossEntranceTheme.CHRONO_CHIMERA_DIAL
            14 -> BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL
            15 -> BossEntranceTheme.ENTROPY_APEX_SUPERNOVA
            else -> BossEntranceTheme.LEVEL1_CYBER_TITAN
        }
        bossEntrance.active = true
        bossEntrance.x = x
        bossEntrance.y = y
        bossEntrance.theme = theme
        bossEntrance.elapsed = 0f
        bossEntrance.openingProgress = 0.08f
        bossEntrance.fadingOut = false
        bossEntrance.fadeDuration = when (theme) {
            BossEntranceTheme.LEVEL1_CYBER_TITAN -> 0.65f
            BossEntranceTheme.LEVEL2_VOID_EMPEROR -> 0.72f
            BossEntranceTheme.ENTROPY_APEX_SUPERNOVA -> 0.86f
            else -> 0.75f
        }
        bossEntrance.fadeTimer = bossEntrance.fadeDuration
        bossEntrance.arrivalTriggered = false
        bossEntrance.particleCooldown = 0f

        val ringColor = when (theme) {
            BossEntranceTheme.LEVEL1_CYBER_TITAN -> Color(0xFF38BDF8)
            BossEntranceTheme.LEVEL2_VOID_EMPEROR -> Color(0xFFA855F7)
            BossEntranceTheme.VOID_REAPER_ABYSS -> Color(0xFFC084FC)
            BossEntranceTheme.TITAN_OVERLORD_FORGE -> Color(0xFFFB923C)
            BossEntranceTheme.NEBULA_EMPEROR_CROWN -> Color(0xFF22D3EE)
            BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW -> Color(0xFF22D3EE)
            BossEntranceTheme.XENOMORPH_QUEEN_HIVE -> Color(0xFF22C55E)
            BossEntranceTheme.ECLIPSE_SERAPH_CORONA -> Color(0xFFEF4444)
            BossEntranceTheme.RIFT_STALKER_TEAR -> Color(0xFFE879F9)
            BossEntranceTheme.NECRO_COLOSSUS_CRYPT -> Color(0xFF84CC16)
            BossEntranceTheme.STAR_EATER_SINGULARITY -> Color(0xFFF59E0B)
            BossEntranceTheme.ASTRAL_ARACHNID_WEB -> Color(0xFF2DD4BF)
            BossEntranceTheme.CHRONO_CHIMERA_DIAL -> Color(0xFF14B8A6)
            BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL -> Color(0xFFFB7185)
            BossEntranceTheme.ENTROPY_APEX_SUPERNOVA -> Color(0xFF38BDF8)
        }
        spawnShockwave(x, y, maxRadius = 175f, color = ringColor, duration = 0.55f)
        if (quality != VisualQuality.LOW) {
            spawnExplosion(x, y, ringColor, count = 14, speedRange = 170f, quality = quality)
        }
    }

    fun triggerBossArrival(
        x: Float,
        y: Float,
        sector: Int,
        quality: VisualQuality,
        screenEffectsEnabled: Boolean
    ) {
        if (bossEntrance.arrivalTriggered) return
        bossEntrance.arrivalTriggered = true
        bossEntrance.x = x
        bossEntrance.y = y
        bossEntrance.fadingOut = true
        bossEntrance.fadeTimer = bossEntrance.fadeDuration

        val activeTheme = if (bossEntrance.active) {
            bossEntrance.theme
        } else {
            when (sector) {
                2 -> BossEntranceTheme.LEVEL2_VOID_EMPEROR
                3 -> BossEntranceTheme.VOID_REAPER_ABYSS
                4 -> BossEntranceTheme.TITAN_OVERLORD_FORGE
                5 -> BossEntranceTheme.NEBULA_EMPEROR_CROWN
                6 -> BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW
                7 -> BossEntranceTheme.XENOMORPH_QUEEN_HIVE
                8 -> BossEntranceTheme.ECLIPSE_SERAPH_CORONA
                9 -> BossEntranceTheme.RIFT_STALKER_TEAR
                10 -> BossEntranceTheme.NECRO_COLOSSUS_CRYPT
                11 -> BossEntranceTheme.STAR_EATER_SINGULARITY
                12 -> BossEntranceTheme.ASTRAL_ARACHNID_WEB
                13 -> BossEntranceTheme.CHRONO_CHIMERA_DIAL
                14 -> BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL
                15 -> BossEntranceTheme.ENTROPY_APEX_SUPERNOVA
                else -> BossEntranceTheme.LEVEL1_CYBER_TITAN
            }
        }
        when (activeTheme) {
            BossEntranceTheme.LEVEL2_VOID_EMPEROR -> {
                spawnShockwave(x, y, maxRadius = 295f, color = Color(0xFFE11D48), duration = 0.68f)
                spawnShockwave(x, y, maxRadius = 215f, color = Color(0xFFA855F7), duration = 0.50f)
                spawnExplosion(x, y, Color(0xFFA855F7), count = 24, speedRange = 280f, quality = quality)
                spawnExplosion(x, y, Color(0xFFE11D48), count = 16, speedRange = 230f, quality = quality)
                triggerArrivalGlow(x, y, radius = 28f, maxRadius = 210f, maxLife = 0.60f, color = Color(0xFFA855F7))
                if (screenEffectsEnabled) {
                    portalFlashColor = Color(0xFFA855F7)
                    portalFlashAlpha = 0.52f
                    triggerShake(11f, 0.34f, enabled = true)
                }
            }
            BossEntranceTheme.VOID_REAPER_ABYSS -> {
                spawnShockwave(x, y, maxRadius = 285f, color = Color(0xFF9333EA), duration = 0.66f)
                spawnShockwave(x, y, maxRadius = 205f, color = Color(0xFFC084FC), duration = 0.48f)
                spawnExplosion(x, y, Color(0xFFC084FC), count = 24, speedRange = 270f, quality = quality)
                spawnExplosion(x, y, Color(0xFF6B21A8), count = 16, speedRange = 220f, quality = quality)
                triggerArrivalGlow(x, y, radius = 28f, maxRadius = 200f, maxLife = 0.58f, color = Color(0xFFC084FC))
                if (screenEffectsEnabled) {
                    portalFlashColor = Color(0xFF9333EA)
                    portalFlashAlpha = 0.48f
                    triggerShake(11f, 0.32f, enabled = true)
                }
            }
            BossEntranceTheme.TITAN_OVERLORD_FORGE -> {
                spawnShockwave(x, y, maxRadius = 300f, color = Color(0xFFFB923C), duration = 0.66f)
                spawnShockwave(x, y, maxRadius = 210f, color = Color(0xFFF59E0B), duration = 0.48f)
                spawnExplosion(x, y, Color(0xFFFB923C), count = 24, speedRange = 290f, quality = quality)
                spawnExplosion(x, y, Color(0xFFFEF08A), count = 14, speedRange = 220f, quality = quality)
                triggerArrivalGlow(x, y, radius = 30f, maxRadius = 215f, maxLife = 0.60f, color = Color(0xFFFB923C))
                if (screenEffectsEnabled) {
                    portalFlashColor = Color(0xFFF97316)
                    portalFlashAlpha = 0.46f
                    triggerShake(13f, 0.36f, enabled = true)
                }
            }
            BossEntranceTheme.NEBULA_EMPEROR_CROWN -> {
                spawnShockwave(x, y, maxRadius = 315f, color = Color(0xFFFACC15), duration = 0.70f)
                spawnShockwave(x, y, maxRadius = 230f, color = Color(0xFF22D3EE), duration = 0.52f)
                spawnExplosion(x, y, Color(0xFF22D3EE), count = 22, speedRange = 280f, quality = quality)
                spawnExplosion(x, y, Color(0xFFFACC15), count = 18, speedRange = 240f, quality = quality)
                triggerArrivalGlow(x, y, radius = 32f, maxRadius = 230f, maxLife = 0.65f, color = Color(0xFF22D3EE))
                if (screenEffectsEnabled) {
                    portalFlashColor = Color(0xFFC084FC)
                    portalFlashAlpha = 0.50f
                    triggerShake(12f, 0.38f, enabled = true)
                }
            }
            BossEntranceTheme.LEVEL1_CYBER_TITAN -> {
                spawnShockwave(x, y, maxRadius = 270f, color = Color(0xFF67E8F9), duration = 0.62f)
                spawnShockwave(x, y, maxRadius = 190f, color = Color(0xFF38BDF8), duration = 0.45f)
                spawnExplosion(x, y, Color(0xFF67E8F9), count = 22, speedRange = 260f, quality = quality)
                spawnExplosion(x, y, Color(0xFF38BDF8), count = 14, speedRange = 210f, quality = quality)
                triggerArrivalGlow(x, y, radius = 24f, maxRadius = 185f, maxLife = 0.52f, color = Color(0xFF38BDF8))
                if (screenEffectsEnabled) {
                    portalFlashColor = Color(0xFF38BDF8)
                    portalFlashAlpha = 0.40f
                    triggerShake(8f, 0.26f, enabled = true)
                }
            }
            else -> {
                val (primary, secondary, shakeAmp) = when (activeTheme) {
                    BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW -> Triple(Color(0xFF22D3EE), Color(0xFFC026D3), 11f)
                    BossEntranceTheme.XENOMORPH_QUEEN_HIVE -> Triple(Color(0xFF22C55E), Color(0xFF14B8A6), 11f)
                    BossEntranceTheme.ECLIPSE_SERAPH_CORONA -> Triple(Color(0xFFEF4444), Color(0xFFF59E0B), 12f)
                    BossEntranceTheme.RIFT_STALKER_TEAR -> Triple(Color(0xFFE879F9), Color(0xFF6366F1), 12f)
                    BossEntranceTheme.NECRO_COLOSSUS_CRYPT -> Triple(Color(0xFF84CC16), Color(0xFFE2E8F0), 13f)
                    BossEntranceTheme.STAR_EATER_SINGULARITY -> Triple(Color(0xFFF59E0B), Color(0xFF7E22CE), 14f)
                    BossEntranceTheme.ASTRAL_ARACHNID_WEB -> Triple(Color(0xFF2DD4BF), Color(0xFF3B82F6), 11f)
                    BossEntranceTheme.CHRONO_CHIMERA_DIAL -> Triple(Color(0xFF14B8A6), Color(0xFFFACC15), 12f)
                    BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL -> Triple(Color(0xFFFB7185), Color(0xFF9F1239), 13f)
                    else -> Triple(Color(0xFF38BDF8), Color(0xFFFDE047), 15f)
                }
                spawnShockwave(x, y, maxRadius = 315f, color = primary, duration = 0.68f)
                spawnShockwave(x, y, maxRadius = 220f, color = secondary, duration = 0.50f)
                spawnExplosion(x, y, primary, count = 24, speedRange = 285f, quality = quality)
                spawnExplosion(x, y, secondary, count = 16, speedRange = 235f, quality = quality)
                triggerArrivalGlow(x, y, radius = 30f, maxRadius = 225f, maxLife = 0.62f, color = primary)
                if (screenEffectsEnabled) {
                    portalFlashColor = primary
                    portalFlashAlpha = 0.48f
                    triggerShake(shakeAmp, 0.36f, enabled = true)
                }
            }
        }
    }

    private fun triggerArrivalGlow(
        x: Float,
        y: Float,
        radius: Float,
        maxRadius: Float,
        maxLife: Float,
        color: Color
    ) {
        glowBursts.firstOrNull { !it.active }?.let { glow ->
            glow.x = x
            glow.y = y
            glow.radius = radius
            glow.maxRadius = maxRadius
            glow.maxLife = maxLife
            glow.life = glow.maxLife
            glow.color = color
            glow.active = true
        }
    }

    fun spawnExplosion(
        x: Float,
        y: Float,
        color: Color,
        count: Int,
        speedRange: Float,
        quality: VisualQuality
    ) {
        val cappedCount = ((count * quality.maxParticles) / VisualQuality.HIGH.maxParticles).coerceAtLeast(4)
        var spawned = 0
        for (p in particles) {
            if (p.active) continue
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val speed = (0.3f + Random.nextFloat() * 0.7f) * speedRange
            p.x = x
            p.y = y
            p.vx = cos(angle) * speed
            p.vy = sin(angle) * speed
            p.radius = 2.2f + Random.nextFloat() * 4.2f
            p.maxLife = 0.28f + Random.nextFloat() * 0.42f
            p.life = p.maxLife
            p.color = color
            p.active = true
            spawned++
            if (spawned >= cappedCount) break
        }
    }

    /**
     * Purely visual effect dispatch from VisualEffectRegistry.
     * Respects mobile particle budgets and never alters combat stats or threat clarity.
     */
    fun spawnProceduralVisual(
        effect: com.example.spaceshooter.game.procedural.VisualEffectDefinition?,
        x: Float,
        y: Float,
        quality: VisualQuality
    ) {
        if (effect == null) return
        val budgetCap = when (quality) {
            VisualQuality.LOW -> 6
            VisualQuality.MEDIUM -> 10
            VisualQuality.HIGH -> 14
        }
        val count = effect.particleCountHint.coerceIn(0, budgetCap)
        if (count > 0) {
            spawnExplosion(
                x = x,
                y = y,
                color = effect.primaryColor.copy(alpha = effect.maxAlpha),
                count = count,
                speedRange = 140f,
                quality = quality
            )
        }
        if (effect.ringCount > 0 && quality != VisualQuality.LOW) {
            spawnShockwave(
                x = x,
                y = y,
                maxRadius = 64f,
                color = effect.secondaryColor.copy(alpha = effect.maxAlpha * 0.75f),
                duration = 0.32f
            )
        }
    }

    /**
     * Spawns the player aircraft destruction visual:
     * outward-separating, rotating metallic hull fragments that fade and dissolve into
     * subtle electric-blue/white energy particles, accompanied by a soft cinematic glow burst.
     */
    fun spawnPlayerDestruction(
        x: Float,
        y: Float,
        quality: VisualQuality
    ) {
        val fragmentPalette = arrayOf(
            Color(0xFFF1F5F9) to Color(0xFF67E8F9), // White titanium nose/spine plate + cyan glow edge
            Color(0xFFCBD5E1) to Color(0xFF94A3B8), // Brushed metallic silver hull shard
            Color(0xFF1E3A8A) to Color(0xFF38BDF8), // Deep blue wing armor fragment
            Color(0xFFBE123C) to Color(0xFFFB7185)  // Crimson trim fin shard
        )
        val fragmentTarget = when (quality) {
            VisualQuality.LOW -> 10
            VisualQuality.MEDIUM -> 13
            VisualQuality.HIGH -> 16
        }
        var spawnedFragments = 0
        for (frag in debris) {
            if (frag.active) continue
            val baseAngle = (spawnedFragments.toFloat() / fragmentTarget) * Math.PI.toFloat() * 2f +
                (Random.nextFloat() - 0.5f) * 0.35f
            val speed = 85f + Random.nextFloat() * 190f
            val (fill, edge) = fragmentPalette[spawnedFragments % fragmentPalette.size]
            frag.x = x + cos(baseAngle) * (4f + Random.nextFloat() * 10f)
            frag.y = y + sin(baseAngle) * (4f + Random.nextFloat() * 10f)
            frag.vx = cos(baseAngle) * speed
            frag.vy = sin(baseAngle) * speed
            frag.angle = Random.nextFloat() * 360f
            val spinSign = if (spawnedFragments % 2 == 0) 1f else -1f
            frag.angularVelocity = spinSign * (150f + Random.nextFloat() * 290f)
            frag.width = 7f + Random.nextFloat() * 8f
            frag.height = 4f + Random.nextFloat() * 5.5f
            frag.color = fill
            frag.edgeColor = edge
            frag.maxLife = 0.72f + Random.nextFloat() * 0.42f
            frag.life = frag.maxLife
            frag.sparkCooldown = 0.03f + Random.nextFloat() * 0.05f
            frag.active = true
            spawnedFragments++
            if (spawnedFragments >= fragmentTarget) break
        }

        // Subtle cyan/blue + white-hot energy particles
        spawnExplosion(x, y, Color(0xFF38BDF8), count = 22, speedRange = 250f, quality = quality)
        spawnExplosion(x, y, Color.White, count = 12, speedRange = 175f, quality = quality)

        // Small centered cinematic glow & crisp shockwave ring
        glowBursts.firstOrNull { !it.active }?.let { glow ->
            glow.x = x
            glow.y = y
            glow.radius = 16f
            glow.maxRadius = 112f
            glow.maxLife = 0.52f
            glow.life = glow.maxLife
            glow.color = Color(0xFF67E8F9)
            glow.active = true
        }
        spawnShockwave(x, y, maxRadius = 150f, color = Color(0xFF67E8F9), duration = 0.52f)
    }

    private fun spawnDissolveSpark(x: Float, y: Float, vx: Float, vy: Float, color: Color) {
        val slot = particles.firstOrNull { !it.active } ?: return
        slot.x = x
        slot.y = y
        slot.vx = vx
        slot.vy = vy
        slot.radius = 1.6f + Random.nextFloat() * 2.1f
        slot.maxLife = 0.22f + Random.nextFloat() * 0.24f
        slot.life = slot.maxLife
        slot.color = color
        slot.active = true
    }

    fun spawnShockwave(x: Float, y: Float, maxRadius: Float, color: Color, duration: Float = 0.45f) {
        val ring = rings.firstOrNull { !it.active } ?: return
        ring.x = x
        ring.y = y
        ring.radius = 12f
        ring.maxRadius = maxRadius
        ring.maxLife = duration
        ring.life = duration
        ring.color = color
        ring.active = true
    }

    fun spawnPopup(x: Float, y: Float, text: String, color: Color) {
        val popup = popups.firstOrNull { !it.active } ?: return
        popup.x = x
        popup.y = y
        popup.text = text
        popup.color = color
        popup.maxLife = 0.85f
        popup.life = popup.maxLife
        popup.active = true
    }

    fun update(dt: Float, worldHeight: Float, scrollMultiplier: Float = 1f) {
        for (star in stars) {
            star.yRatio += (star.speed * scrollMultiplier * dt) / worldHeight.coerceAtLeast(1f)
            if (star.yRatio > 1f) {
                star.yRatio -= 1f
                star.xRatio = Random.nextFloat()
            }
        }
        for (cloud in nebulae) {
            cloud.yRatio += (cloud.speed * scrollMultiplier * dt) / worldHeight.coerceAtLeast(1f)
            if (cloud.yRatio > 1.25f) {
                cloud.yRatio = -0.25f
            }
        }
        for (p in particles) {
            if (!p.active) continue
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.96f
            p.vy *= 0.96f
            p.life -= dt
            if (p.life <= 0f) p.active = false
        }
        for (frag in debris) {
            if (!frag.active) continue
            frag.x += frag.vx * dt
            frag.y += frag.vy * dt
            frag.vx *= 0.965f
            frag.vy *= 0.965f
            frag.angle += frag.angularVelocity * dt
            frag.life -= dt
            frag.sparkCooldown -= dt
            if (frag.life > 0.1f && frag.sparkCooldown <= 0f) {
                frag.sparkCooldown = 0.065f
                val sparkColor = if (Random.nextFloat() < 0.65f) Color(0xFF67E8F9) else Color.White
                spawnDissolveSpark(
                    x = frag.x + (Random.nextFloat() - 0.5f) * 4f,
                    y = frag.y + (Random.nextFloat() - 0.5f) * 4f,
                    vx = frag.vx * 0.25f + (Random.nextFloat() - 0.5f) * 40f,
                    vy = frag.vy * 0.25f + (Random.nextFloat() - 0.5f) * 40f,
                    color = sparkColor
                )
            }
            if (frag.life <= 0f) frag.active = false
        }
        for (glow in glowBursts) {
            if (!glow.active) continue
            glow.life -= dt
            val progress = 1f - (glow.life / glow.maxLife).coerceIn(0f, 1f)
            glow.radius = 16f + (glow.maxRadius - 16f) * progress
            if (glow.life <= 0f) glow.active = false
        }
        for (r in rings) {
            if (!r.active) continue
            r.life -= dt
            val progress = 1f - (r.life / r.maxLife).coerceIn(0f, 1f)
            r.radius = 12f + (r.maxRadius - 12f) * progress
            if (r.life <= 0f) r.active = false
        }
        for (pop in popups) {
            if (!pop.active) continue
            pop.y -= 42f * dt
            pop.life -= dt
            if (pop.life <= 0f) pop.active = false
        }
        if (bossEntrance.active) {
            bossEntrance.elapsed += dt
            if (!bossEntrance.fadingOut) {
                bossEntrance.openingProgress = (bossEntrance.openingProgress + dt * 1.45f).coerceAtMost(1f)
                bossEntrance.particleCooldown -= dt
                if (bossEntrance.particleCooldown <= 0f) {
                    bossEntrance.particleCooldown = 0.045f
                    val spawnRadius = (64f + Random.nextFloat() * 56f) * bossEntrance.openingProgress
                    val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
                    val px = bossEntrance.x + cos(angle) * spawnRadius
                    val py = bossEntrance.y + sin(angle) * spawnRadius
                    val inward = bossEntrance.theme != BossEntranceTheme.LEVEL1_CYBER_TITAN
                    val radialPull = if (inward) -48f else 36f
                    val tangent = if (inward) -92f else 84f
                    val pColor = when (bossEntrance.theme) {
                        BossEntranceTheme.LEVEL2_VOID_EMPEROR ->
                            if (Random.nextFloat() < 0.58f) Color(0xFFA855F7) else Color(0xFFE11D48)
                        BossEntranceTheme.VOID_REAPER_ABYSS ->
                            if (Random.nextFloat() < 0.60f) Color(0xFFC084FC) else Color(0xFF7E22CE)
                        BossEntranceTheme.TITAN_OVERLORD_FORGE ->
                            if (Random.nextFloat() < 0.62f) Color(0xFFFB923C) else Color(0xFFFACC15)
                        BossEntranceTheme.NEBULA_EMPEROR_CROWN ->
                            if (Random.nextFloat() < 0.55f) Color(0xFF22D3EE) else Color(0xFFFACC15)
                        BossEntranceTheme.LEVEL1_CYBER_TITAN ->
                            if (Random.nextFloat() < 0.65f) Color(0xFF67E8F9) else Color(0xFF38BDF8)
                        BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW ->
                            if (Random.nextFloat() < 0.55f) Color(0xFF22D3EE) else Color(0xFFC026D3)
                        BossEntranceTheme.XENOMORPH_QUEEN_HIVE ->
                            if (Random.nextFloat() < 0.62f) Color(0xFF4ADE80) else Color(0xFF14B8A6)
                        BossEntranceTheme.ECLIPSE_SERAPH_CORONA ->
                            if (Random.nextFloat() < 0.58f) Color(0xFFEF4444) else Color(0xFFFBBF24)
                        BossEntranceTheme.RIFT_STALKER_TEAR ->
                            if (Random.nextFloat() < 0.58f) Color(0xFFE879F9) else Color(0xFF818CF8)
                        BossEntranceTheme.NECRO_COLOSSUS_CRYPT ->
                            if (Random.nextFloat() < 0.64f) Color(0xFFA3E635) else Color(0xFFE2E8F0)
                        BossEntranceTheme.STAR_EATER_SINGULARITY ->
                            if (Random.nextFloat() < 0.58f) Color(0xFFFBBF24) else Color(0xFF9333EA)
                        BossEntranceTheme.ASTRAL_ARACHNID_WEB ->
                            if (Random.nextFloat() < 0.58f) Color(0xFF2DD4BF) else Color(0xFF60A5FA)
                        BossEntranceTheme.CHRONO_CHIMERA_DIAL ->
                            if (Random.nextFloat() < 0.56f) Color(0xFF2DD4BF) else Color(0xFFFACC15)
                        BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL ->
                            if (Random.nextFloat() < 0.58f) Color(0xFFFB7185) else Color(0xFFBE123C)
                        BossEntranceTheme.ENTROPY_APEX_SUPERNOVA ->
                            when (Random.nextInt(3)) {
                                0 -> Color(0xFF22D3EE)
                                1 -> Color(0xFFFDE047)
                                else -> Color(0xFFA855F7)
                            }
                    }
                    spawnDissolveSpark(
                        x = px,
                        y = py,
                        vx = cos(angle) * radialPull - sin(angle) * tangent,
                        vy = sin(angle) * radialPull + cos(angle) * tangent,
                        color = pColor
                    )
                }
            } else {
                bossEntrance.fadeTimer -= dt
                if (bossEntrance.fadeTimer <= 0f) {
                    bossEntrance.active = false
                    bossEntrance.fadeTimer = 0f
                }
            }
        }
        if (screenShakeTimer > 0f) {
            screenShakeTimer = (screenShakeTimer - dt).coerceAtLeast(0f)
            if (screenShakeTimer <= 0f) screenShakeIntensity = 0f
        }
        if (empFlashAlpha > 0f) {
            empFlashAlpha = (empFlashAlpha - dt * 1.4f).coerceAtLeast(0f)
        }
        if (portalFlashAlpha > 0f) {
            portalFlashAlpha = (portalFlashAlpha - dt * 1.35f).coerceAtLeast(0f)
        }
    }

    inline fun forEachActiveParticle(action: (Particle) -> Unit) {
        for (p in particles) if (p.active) action(p)
    }

    inline fun forEachActiveDebris(action: (DebrisFragment) -> Unit) {
        for (frag in debris) if (frag.active) action(frag)
    }

    inline fun forEachActiveGlowBurst(action: (GlowBurst) -> Unit) {
        for (glow in glowBursts) if (glow.active) action(glow)
    }

    inline fun forEachActiveRing(action: (ShockwaveRing) -> Unit) {
        for (r in rings) if (r.active) action(r)
    }

    inline fun forEachActivePopup(action: (FloatingPopup) -> Unit) {
        for (pop in popups) if (pop.active) action(pop)
    }

    fun clearCombatEffects() {
        for (p in particles) p.active = false
        for (frag in debris) frag.active = false
        for (glow in glowBursts) glow.active = false
        for (r in rings) r.active = false
        for (pop in popups) pop.active = false
        bossEntrance.active = false
        bossEntrance.elapsed = 0f
        bossEntrance.openingProgress = 0f
        bossEntrance.fadingOut = false
        bossEntrance.fadeTimer = 0f
        bossEntrance.arrivalTriggered = false
        bossEntrance.particleCooldown = 0f
        screenShakeTimer = 0f
        screenShakeIntensity = 0f
        empFlashAlpha = 0f
        portalFlashAlpha = 0f
    }
}
