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
 * Central Boss Asset & Configuration Catalog holding the 5 unique futuristic space bosses.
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
