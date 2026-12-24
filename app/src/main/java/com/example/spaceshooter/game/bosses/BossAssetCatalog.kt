package com.example.spaceshooter.game.bosses

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.spaceshooter.game.effects.BossEntranceTheme

data class BossNozzleSpec(
    val xNorm: Float,
    val yNorm: Float
)

/**
 * Independent sprite, thruster nozzle, entrance portal, and combat tuning
 * configuration for each Boss archetype.
 */
data class BossAssetConfig(
    val archetype: BossArchetype,
    val textureKey: String,
    @DrawableRes val drawableResId: Int,
    val spriteSpanMultiplier: Float,
    val nozzles: List<BossNozzleSpec>,
    val exhaustOuterColor: Color,
    val exhaustMidColor: Color,
    val exhaustCoreColor: Color,
    val exhaustBaseLength: Float,
    val exhaustHalfWidth: Float,
    val haloColor: Color,
    val entranceTheme: BossEntranceTheme,
    val moveSpeedFactor: Float,
    val primaryAttackCooldownSec: Float,
    val secondaryAttackCooldownSec: Float,
    val projectileBaseSpeed: Float,
    val projectileBaseDamage: Float
)

/**
 * Central Boss Asset & Configuration Catalog holding the 15 unique futuristic space bosses.
 * Each boss can be independently tuned for HP, damage, cadence, silhouette scale, and visual FX.
 */
object BossAssetCatalog {

    val allConfigs: List<BossAssetConfig> = listOf(
        // 1. CYGNUS GUARDIAN — Blue & cyan alien guardian, symmetrical mechanical wings, medium size
        BossAssetConfig(
            archetype = BossArchetype.CYGNUS_GUARDIAN,
            textureKey = "img_boss_level1",
            drawableResId = R.drawable.img_boss_level1,
            spriteSpanMultiplier = 2.95f,
            nozzles = listOf(
                BossNozzleSpec(0.360f, 0.054f),
                BossNozzleSpec(0.421f, 0.024f),
                BossNozzleSpec(0.577f, 0.024f),
                BossNozzleSpec(0.639f, 0.054f)
            ),
            exhaustOuterColor = Color(0xFF38BDF8),
            exhaustMidColor = Color(0xFF0284C7),
            exhaustCoreColor = Color(0xFF67E8F9),
            exhaustBaseLength = 34f,
            exhaustHalfWidth = 6.2f,
            haloColor = Color(0xFF38BDF8),
            entranceTheme = BossEntranceTheme.LEVEL1_CYBER_TITAN,
            moveSpeedFactor = 0.72f,
            primaryAttackCooldownSec = 1.38f,
            secondaryAttackCooldownSec = 3.10f,
            projectileBaseSpeed = 250f,
            projectileBaseDamage = 14f
        ),
        // 2. ORBITAL DESTROYER — Heavy dark metallic battleship with red glowing energy core
        BossAssetConfig(
            archetype = BossArchetype.ORBITAL_DESTROYER,
            textureKey = "img_boss_level2",
            drawableResId = R.drawable.img_boss_level2,
            spriteSpanMultiplier = 2.95f,
            nozzles = listOf(
                BossNozzleSpec(0.284f, 0.062f),
                BossNozzleSpec(0.415f, 0.024f),
                BossNozzleSpec(0.582f, 0.024f),
                BossNozzleSpec(0.713f, 0.062f)
            ),
            exhaustOuterColor = Color(0xFFEF4444),
            exhaustMidColor = Color(0xFFA855F7),
            exhaustCoreColor = Color(0xFFFB923C),
            exhaustBaseLength = 40f,
            exhaustHalfWidth = 6.8f,
            haloColor = Color(0xFFA855F7),
            entranceTheme = BossEntranceTheme.LEVEL2_VOID_EMPEROR,
            moveSpeedFactor = 0.92f,
            primaryAttackCooldownSec = 1.05f,
            secondaryAttackCooldownSec = 2.25f,
            projectileBaseSpeed = 315f,
            projectileBaseDamage = 18f
        ),
        // 3. VOID REAPER — Dark alien organic-mechanical entity, violet core, curved scythe silhouette
        BossAssetConfig(
            archetype = BossArchetype.VOID_REAPER,
            textureKey = "img_boss_void_reaper",
            drawableResId = R.drawable.img_boss_void_reaper,
            spriteSpanMultiplier = 3.05f,
            nozzles = listOf(
                BossNozzleSpec(0.406f, 0.012f),
                BossNozzleSpec(0.594f, 0.012f)
            ),
            exhaustOuterColor = Color(0xFF9333EA),
            exhaustMidColor = Color(0xFF581C87),
            exhaustCoreColor = Color(0xFFE9D5FF),
            exhaustBaseLength = 42f,
            exhaustHalfWidth = 8.4f,
            haloColor = Color(0xFFC084FC),
            entranceTheme = BossEntranceTheme.VOID_REAPER_ABYSS,
            moveSpeedFactor = 0.98f,
            primaryAttackCooldownSec = 1.02f,
            secondaryAttackCooldownSec = 2.20f,
            projectileBaseSpeed = 320f,
            projectileBaseDamage = 18f
        ),
        // 4. TITAN OVERLORD — Massive gunmetal & orange war machine, industrial orange reactor
        BossAssetConfig(
            archetype = BossArchetype.TITAN_OVERLORD,
            textureKey = "img_boss_titan_overlord",
            drawableResId = R.drawable.img_boss_titan_overlord,
            spriteSpanMultiplier = 3.08f,
            nozzles = listOf(
                BossNozzleSpec(0.328f, 0.028f),
                BossNozzleSpec(0.422f, 0.010f),
                BossNozzleSpec(0.578f, 0.010f),
                BossNozzleSpec(0.672f, 0.028f)
            ),
            exhaustOuterColor = Color(0xFFF97316),
            exhaustMidColor = Color(0xFFDC2626),
            exhaustCoreColor = Color(0xFFFEF08A),
            exhaustBaseLength = 44f,
            exhaustHalfWidth = 7.4f,
            haloColor = Color(0xFFFB923C),
            entranceTheme = BossEntranceTheme.TITAN_OVERLORD_FORGE,
            moveSpeedFactor = 0.84f,
            primaryAttackCooldownSec = 0.98f,
            secondaryAttackCooldownSec = 2.15f,
            projectileBaseSpeed = 295f,
            projectileBaseDamage = 20f
        ),
        // 5. NEBULA EMPEROR — Legendary deep purple, gold & cyan cosmic flagship final boss
        BossAssetConfig(
            archetype = BossArchetype.NEBULA_EMPEROR,
            textureKey = "img_boss_nebula_emperor",
            drawableResId = R.drawable.img_boss_nebula_emperor,
            spriteSpanMultiplier = 3.15f,
            nozzles = listOf(
                BossNozzleSpec(0.344f, 0.075f),
                BossNozzleSpec(0.422f, 0.012f),
                BossNozzleSpec(0.578f, 0.012f),
                BossNozzleSpec(0.656f, 0.075f)
            ),
            exhaustOuterColor = Color(0xFF22D3EE),
            exhaustMidColor = Color(0xFF9333EA),
            exhaustCoreColor = Color(0xFFFEF08A),
            exhaustBaseLength = 46f,
            exhaustHalfWidth = 7.2f,
            haloColor = Color(0xFF22D3EE),
            entranceTheme = BossEntranceTheme.NEBULA_EMPEROR_CROWN,
            moveSpeedFactor = 0.96f,
            primaryAttackCooldownSec = 0.94f,
            secondaryAttackCooldownSec = 2.05f,
            projectileBaseSpeed = 330f,
            projectileBaseDamage = 21f
        ),
        // 6. ABYSSAL LEVIATHAN — Obsidian carapace, violet ribs, twin crescent mandibles
        BossAssetConfig(
            archetype = BossArchetype.ABYSSAL_LEVIATHAN,
            textureKey = "img_boss_abyssal_leviathan",
            drawableResId = R.drawable.img_boss_abyssal_leviathan,
            spriteSpanMultiplier = 3.16f,
            nozzles = listOf(
                BossNozzleSpec(0.386f, 0.008f),
                BossNozzleSpec(0.612f, 0.008f)
            ),
            exhaustOuterColor = Color(0xFFC026D3),
            exhaustMidColor = Color(0xFF581C87),
            exhaustCoreColor = Color(0xFF67E8F9),
            exhaustBaseLength = 44f,
            exhaustHalfWidth = 8.4f,
            haloColor = Color(0xFF22D3EE),
            entranceTheme = BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW,
            moveSpeedFactor = 0.90f,
            primaryAttackCooldownSec = 0.98f,
            secondaryAttackCooldownSec = 2.15f,
            projectileBaseSpeed = 325f,
            projectileBaseDamage = 20f
        ),
        // 7. XENOMORPH QUEEN — Chitinous gunmetal-teal exoskeleton with acid-emerald brood sacs
        BossAssetConfig(
            archetype = BossArchetype.XENOMORPH_QUEEN,
            textureKey = "img_boss_xenomorph_queen",
            drawableResId = R.drawable.img_boss_xenomorph_queen,
            spriteSpanMultiplier = 3.12f,
            nozzles = listOf(
                BossNozzleSpec(0.295f, 0.042f),
                BossNozzleSpec(0.402f, 0.006f),
                BossNozzleSpec(0.598f, 0.006f),
                BossNozzleSpec(0.705f, 0.042f)
            ),
            exhaustOuterColor = Color(0xFF22C55E),
            exhaustMidColor = Color(0xFF0F766E),
            exhaustCoreColor = Color(0xFFD9F99D),
            exhaustBaseLength = 42f,
            exhaustHalfWidth = 6.8f,
            haloColor = Color(0xFF4ADE80),
            entranceTheme = BossEntranceTheme.XENOMORPH_QUEEN_HIVE,
            moveSpeedFactor = 0.95f,
            primaryAttackCooldownSec = 0.96f,
            secondaryAttackCooldownSec = 2.10f,
            projectileBaseSpeed = 330f,
            projectileBaseDamage = 20f
        ),
        // 8. ECLIPSE SERAPH — Blackened porcelain & void-gold skeletal wings, crimson eclipse core
        BossAssetConfig(
            archetype = BossArchetype.ECLIPSE_SERAPH,
            textureKey = "img_boss_eclipse_seraph",
            drawableResId = R.drawable.img_boss_eclipse_seraph,
            spriteSpanMultiplier = 3.18f,
            nozzles = listOf(
                BossNozzleSpec(0.392f, 0.008f),
                BossNozzleSpec(0.605f, 0.008f)
            ),
            exhaustOuterColor = Color(0xFFEF4444),
            exhaustMidColor = Color(0xFF991B1B),
            exhaustCoreColor = Color(0xFFFDE047),
            exhaustBaseLength = 46f,
            exhaustHalfWidth = 8.6f,
            haloColor = Color(0xFFEF4444),
            entranceTheme = BossEntranceTheme.ECLIPSE_SERAPH_CORONA,
            moveSpeedFactor = 1.00f,
            primaryAttackCooldownSec = 0.94f,
            secondaryAttackCooldownSec = 2.02f,
            projectileBaseSpeed = 340f,
            projectileBaseDamage = 21f
        ),
        // 9. RIFT STALKER — Angular midnight-indigo crystalline hull with magenta rift fissures
        BossAssetConfig(
            archetype = BossArchetype.RIFT_STALKER,
            textureKey = "img_boss_rift_stalker",
            drawableResId = R.drawable.img_boss_rift_stalker,
            spriteSpanMultiplier = 3.06f,
            nozzles = listOf(
                BossNozzleSpec(0.345f, 0.006f),
                BossNozzleSpec(0.653f, 0.006f)
            ),
            exhaustOuterColor = Color(0xFFE879F9),
            exhaustMidColor = Color(0xFF6366F1),
            exhaustCoreColor = Color(0xFFFAE8FF),
            exhaustBaseLength = 45f,
            exhaustHalfWidth = 8.2f,
            haloColor = Color(0xFFE879F9),
            entranceTheme = BossEntranceTheme.RIFT_STALKER_TEAR,
            moveSpeedFactor = 1.08f,
            primaryAttackCooldownSec = 0.90f,
            secondaryAttackCooldownSec = 1.98f,
            projectileBaseSpeed = 355f,
            projectileBaseDamage = 21f
        ),
        // 10. NECRO COLOSSUS — Bone-ivory & obsidian bio-dreadnought with toxic-lime vents
        BossAssetConfig(
            archetype = BossArchetype.NECRO_COLOSSUS,
            textureKey = "img_boss_necro_colossus",
            drawableResId = R.drawable.img_boss_necro_colossus,
            spriteSpanMultiplier = 3.16f,
            nozzles = listOf(
                BossNozzleSpec(0.248f, 0.025f),
                BossNozzleSpec(0.404f, 0.006f),
                BossNozzleSpec(0.594f, 0.006f),
                BossNozzleSpec(0.749f, 0.025f)
            ),
            exhaustOuterColor = Color(0xFF84CC16),
            exhaustMidColor = Color(0xFF3F6212),
            exhaustCoreColor = Color(0xFFECFCCB),
            exhaustBaseLength = 44f,
            exhaustHalfWidth = 7.4f,
            haloColor = Color(0xFFA3E635),
            entranceTheme = BossEntranceTheme.NECRO_COLOSSUS_CRYPT,
            moveSpeedFactor = 0.82f,
            primaryAttackCooldownSec = 0.95f,
            secondaryAttackCooldownSec = 2.08f,
            projectileBaseSpeed = 310f,
            projectileBaseDamage = 22f
        ),
        // 11. STAR EATER — Volcanic-black maw hull around swirling amber-violet singularity
        BossAssetConfig(
            archetype = BossArchetype.STAR_EATER,
            textureKey = "img_boss_star_eater",
            drawableResId = R.drawable.img_boss_star_eater,
            spriteSpanMultiplier = 3.14f,
            nozzles = listOf(
                BossNozzleSpec(0.280f, 0.027f),
                BossNozzleSpec(0.414f, 0.006f),
                BossNozzleSpec(0.583f, 0.006f),
                BossNozzleSpec(0.717f, 0.027f)
            ),
            exhaustOuterColor = Color(0xFFF59E0B),
            exhaustMidColor = Color(0xFF7E22CE),
            exhaustCoreColor = Color(0xFFFEF08A),
            exhaustBaseLength = 46f,
            exhaustHalfWidth = 7.4f,
            haloColor = Color(0xFFF59E0B),
            entranceTheme = BossEntranceTheme.STAR_EATER_SINGULARITY,
            moveSpeedFactor = 0.86f,
            primaryAttackCooldownSec = 0.92f,
            secondaryAttackCooldownSec = 2.00f,
            projectileBaseSpeed = 325f,
            projectileBaseDamage = 22f
        ),
        // 12. ASTRAL ARACHNID — 6-limbed midnight-cobalt mechanical spider-cruiser
        BossAssetConfig(
            archetype = BossArchetype.ASTRAL_ARACHNID,
            textureKey = "img_boss_astral_arachnid",
            drawableResId = R.drawable.img_boss_astral_arachnid,
            spriteSpanMultiplier = 3.12f,
            nozzles = listOf(
                BossNozzleSpec(0.403f, 0.006f),
                BossNozzleSpec(0.591f, 0.006f)
            ),
            exhaustOuterColor = Color(0xFF2DD4BF),
            exhaustMidColor = Color(0xFF1D4ED8),
            exhaustCoreColor = Color(0xFFCCFBF1),
            exhaustBaseLength = 42f,
            exhaustHalfWidth = 8.0f,
            haloColor = Color(0xFF2DD4BF),
            entranceTheme = BossEntranceTheme.ASTRAL_ARACHNID_WEB,
            moveSpeedFactor = 1.04f,
            primaryAttackCooldownSec = 0.89f,
            secondaryAttackCooldownSec = 1.96f,
            projectileBaseSpeed = 345f,
            projectileBaseDamage = 21f
        ),
        // 13. CHRONO CHIMERA — Pearl-silver, obsidian chitin & antique gold temporal ring flagship
        BossAssetConfig(
            archetype = BossArchetype.CHRONO_CHIMERA,
            textureKey = "img_boss_chrono_chimera",
            drawableResId = R.drawable.img_boss_chrono_chimera,
            spriteSpanMultiplier = 3.14f,
            nozzles = listOf(
                BossNozzleSpec(0.263f, 0.033f),
                BossNozzleSpec(0.406f, 0.006f),
                BossNozzleSpec(0.592f, 0.006f),
                BossNozzleSpec(0.735f, 0.033f)
            ),
            exhaustOuterColor = Color(0xFF14B8A6),
            exhaustMidColor = Color(0xFF0E7490),
            exhaustCoreColor = Color(0xFFFEF08A),
            exhaustBaseLength = 44f,
            exhaustHalfWidth = 7.0f,
            haloColor = Color(0xFFFACC15),
            entranceTheme = BossEntranceTheme.CHRONO_CHIMERA_DIAL,
            moveSpeedFactor = 0.98f,
            primaryAttackCooldownSec = 0.88f,
            secondaryAttackCooldownSec = 1.95f,
            projectileBaseSpeed = 348f,
            projectileBaseDamage = 22f
        ),
        // 14. NULL MATRIARCH — Gothic soot-black cathedral dreadnought with rose-violet plasma heart
        BossAssetConfig(
            archetype = BossArchetype.NULL_MATRIARCH,
            textureKey = "img_boss_null_matriarch",
            drawableResId = R.drawable.img_boss_null_matriarch,
            spriteSpanMultiplier = 3.20f,
            nozzles = listOf(
                BossNozzleSpec(0.324f, 0.045f),
                BossNozzleSpec(0.674f, 0.045f)
            ),
            exhaustOuterColor = Color(0xFFFB7185),
            exhaustMidColor = Color(0xFF9F1239),
            exhaustCoreColor = Color(0xFFFFE4E6),
            exhaustBaseLength = 48f,
            exhaustHalfWidth = 7.8f,
            haloColor = Color(0xFFFB7185),
            entranceTheme = BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL,
            moveSpeedFactor = 0.92f,
            primaryAttackCooldownSec = 0.87f,
            secondaryAttackCooldownSec = 1.92f,
            projectileBaseSpeed = 342f,
            projectileBaseDamage = 23f
        ),
        // 15. ENTROPY APEX — Iridescent midnight cosmic sovereign with prismatic supernova reactor
        BossAssetConfig(
            archetype = BossArchetype.ENTROPY_APEX,
            textureKey = "img_boss_entropy_apex",
            drawableResId = R.drawable.img_boss_entropy_apex,
            spriteSpanMultiplier = 3.28f,
            nozzles = listOf(
                BossNozzleSpec(0.305f, 0.060f),
                BossNozzleSpec(0.422f, 0.015f),
                BossNozzleSpec(0.576f, 0.015f),
                BossNozzleSpec(0.695f, 0.060f)
            ),
            exhaustOuterColor = Color(0xFF22D3EE),
            exhaustMidColor = Color(0xFF7C3AED),
            exhaustCoreColor = Color(0xFFFEF08A),
            exhaustBaseLength = 50f,
            exhaustHalfWidth = 7.8f,
            haloColor = Color(0xFF22D3EE),
            entranceTheme = BossEntranceTheme.ENTROPY_APEX_SUPERNOVA,
            moveSpeedFactor = 1.00f,
            primaryAttackCooldownSec = 0.84f,
            secondaryAttackCooldownSec = 1.85f,
            projectileBaseSpeed = 358f,
            projectileBaseDamage = 24f
        )
    )

    private val byArchetype: Map<BossArchetype, BossAssetConfig> =
        allConfigs.associateBy { it.archetype }

    val texturedArchetypes: List<BossArchetype> =
        allConfigs.map { it.archetype }

    fun configFor(archetype: BossArchetype): BossAssetConfig? = byArchetype[archetype]

    fun hasCustomSprite(archetype: BossArchetype): Boolean = byArchetype.containsKey(archetype)

    fun allDrawableResIds(): List<Int> = allConfigs.map { it.drawableResId }
}
