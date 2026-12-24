package com.example.spaceshooter.game.enemies3d

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.game.enemies.EnemyCategory
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class Enemy3DModelId(val assetId: String) {
    SCOUT_FIGHTER("enemy_3d_scout_fighter"),
    STRIKER("enemy_3d_striker"),
    HEAVY_DESTROYER("enemy_3d_heavy_destroyer"),
    NOVA_INTERCEPTOR("enemy_3d_nova_interceptor"),
    SHADOW_STEALTH("enemy_3d_shadow_stealth"),
    PLASMA_BOMBER("enemy_3d_plasma_bomber"),
    VOID_HUNTER("enemy_3d_void_hunter"),
    CYBER_DRONE("enemy_3d_cyber_drone"),
    TITAN_CRUISER("enemy_3d_titan_cruiser"),
    PHANTOM_ELITE("enemy_3d_phantom_elite"),
    VORTEX_VIPER("enemy_3d_vortex_viper"),
    SPECTRE_WRAITH("enemy_3d_spectre_wraith"),
    SOLAR_BASTION("enemy_3d_solar_bastion"),
    NEBULA_PULSAR("enemy_3d_nebula_pulsar"),
    APEX_DREADWING("enemy_3d_apex_dreadwing"),
    AETHER_RAZOR("enemy_3d_aether_razor"),
    PULSE_HORNET("enemy_3d_pulse_hornet"),
    MIRAGE_LANCER("enemy_3d_mirage_lancer"),
    KESTREL_RECON("enemy_3d_kestrel_recon"),
    ECLIPSE_WISP("enemy_3d_eclipse_wisp"),
    CHRONO_NEEDLE("enemy_3d_chrono_needle"),
    CRYO_FALCON("enemy_3d_cryo_falcon"),
    MANTIS_FANG("enemy_3d_mantis_fang"),
    SCARAB_DRONE("enemy_3d_scarab_drone"),
    HIVE_WASP("enemy_3d_hive_wasp"),
    KRAKEN_MAW("enemy_3d_kraken_maw"),
    SERAPH_SPORE("enemy_3d_seraph_spore"),
    VIPER_HYDRA("enemy_3d_viper_hydra"),
    BLIGHT_NAUTILUS("enemy_3d_blight_nautilus"),
    IRONCLAD_HAMMER("enemy_3d_ironclad_hammer"),
    AEGIS_BULWARK("enemy_3d_aegis_bulwark"),
    OBSIDIAN_MORTAR("enemy_3d_obsidian_mortar"),
    TEMPEST_CARRIER("enemy_3d_tempest_carrier"),
    VALKYRIE_SOVEREIGN("enemy_3d_valkyrie_sovereign"),
    GOLIATH_CITADEL("enemy_3d_goliath_citadel")
}

enum class Enemy3DWeaponPattern {
    INTERCEPTOR_TWIN_DART,
    TACTICAL_DUAL_BOLT,
    DREADNOUGHT_HEAVY_SALVO,
    HYPER_BURST_LANCE,
    STEALTH_TRI_BLADE,
    BOMBER_PLASMA_RING,
    VOID_HOMING_FAN,
    CYBER_PRECISION_PULSE,
    CRUISER_ARMORED_BARRAGE,
    ELITE_SOVEREIGN_FAN,
    VIPER_CONVERGING_DARTS,
    WRAITH_TRI_FANG,
    BASTION_HEAVY_BROADSIDE,
    PULSAR_ION_RING,
    DREADWING_TRIPLE_FAN,
    AETHER_NEEDLE_PAIR,
    HORNET_QUAD_STING,
    MIRAGE_SWEEP_DARTS,
    KESTREL_SCOUT_BURST,
    ECLIPSE_PHANTOM_ARC,
    CHRONO_PHASE_TRIAD,
    CRYO_FROST_LANCE,
    MANTIS_SCYTHE_DUO,
    SCARAB_ACID_ORB,
    WASP_BIO_SPURT,
    KRAKEN_MAW_VOLLEY,
    SERAPH_SPORE_BLOOM,
    HYDRA_TWIN_FANG,
    NAUTILUS_SHELL_BURST,
    HAMMER_SIEGE_SLAM,
    BULWARK_SHIELD_FAN,
    MORTAR_HEAVY_TWINS,
    CARRIER_DRONE_PULSE,
    VALKYRIE_ROYAL_FAN,
    GOLIATH_CITADEL_SALVO
}

data class Nozzle3DOffset(
    val xLocal: Float,
    val yLocal: Float,
    val zLocal: Float,
    val radius: Float
)

/**
 * Dual-zone 3D aircraft hitbox matched directly to each .glb fuselage + wingspan.
 */
data class EnemyHitbox3D(
    val wingHalfWidth: Float,
    val wingHalfDepth: Float,
    val wingOffsetForward: Float,
    val fuselageHalfWidth: Float,
    val fuselageHalfLength: Float,
    val boundingRadius: Float
)

data class Enemy3DModelSpec(
    val modelId: Enemy3DModelId,
    val displayName: String,
    val assetPath: String,
    val category: EnemyCategory,
    val worldScale: Float,
    val hitbox3D: EnemyHitbox3D,
    val nozzles: List<Nozzle3DOffset>,
    val thrusterOuterColor: Color,
    val thrusterInnerColor: Color,
    val accentColor: Color,
    val basePitchDeg: Float,
    val maxBankRollDeg: Float,
    val maxPitchDiveDeg: Float,
    val idleRollAmplitudeDeg: Float,
    val idleRollSpeed: Float,
    val turnRateDegPerSec: Float,
    val speedScale: Float,
    val hpScale: Float,
    val fireCadenceScale: Float,
    val weaponPattern: Enemy3DWeaponPattern,
    val selectionWeight: Float,
    val minLevel: Int,
    val turnAgility: Float = 5.5f,
    val bankResponsiveness: Float = 6.5f,
    val bankAccelGain: Float = 0.082f,
    val zSwoopAmplitude: Float = 26f,
    val evasionStrength: Float = 0.75f,
    val evasionCooldownSec: Float = 2.4f,
    val canDive: Boolean = true,
    val cohesionStrength: Float = 0.45f
)

object Enemy3DModelCatalog {

    val allSpecs: List<Enemy3DModelSpec> = listOf(
        // 1. SCOUT FIGHTER — Small, fast 3D interceptor
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.SCOUT_FIGHTER,
            displayName = "Scout Fighter",
            assetPath = "models/enemies/scout_fighter.glb",
            category = EnemyCategory.FAST,
            worldScale = 23f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 19f,
                wingHalfDepth = 8f,
                wingOffsetForward = -1f,
                fuselageHalfWidth = 6f,
                fuselageHalfLength = 21f,
                boundingRadius = 24f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.14f, 0.01f, -0.86f, 0.07f),
                Nozzle3DOffset(0.14f, 0.01f, -0.86f, 0.07f)
            ),
            thrusterOuterColor = Color(0xFFFB923C),
            thrusterInnerColor = Color(0xFFFEF08A),
            accentColor = Color(0xFFFB923C),
            basePitchDeg = 16f,
            maxBankRollDeg = 34f,
            maxPitchDiveDeg = 18f,
            idleRollAmplitudeDeg = 7f,
            idleRollSpeed = 2.6f,
            turnRateDegPerSec = 260f,
            speedScale = 1.06f,
            hpScale = 0.92f,
            fireCadenceScale = 0.94f,
            weaponPattern = Enemy3DWeaponPattern.INTERCEPTOR_TWIN_DART,
            selectionWeight = 1.28f,
            minLevel = 1,
            turnAgility = 7.4f,
            bankResponsiveness = 8.6f,
            bankAccelGain = 0.095f,
            zSwoopAmplitude = 34f
        ),
        // 2. STRIKER — Medium tactical fighter
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.STRIKER,
            displayName = "Striker",
            assetPath = "models/enemies/striker.glb",
            category = EnemyCategory.BASIC,
            worldScale = 27f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 25f,
                wingHalfDepth = 10f,
                wingOffsetForward = -5f,
                fuselageHalfWidth = 8f,
                fuselageHalfLength = 24f,
                boundingRadius = 29f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.16f, 0.0f, -0.87f, 0.085f),
                Nozzle3DOffset(0.16f, 0.0f, -0.87f, 0.085f)
            ),
            thrusterOuterColor = Color(0xFFF43F5E),
            thrusterInnerColor = Color(0xFFFDA4AF),
            accentColor = Color(0xFFF43F5E),
            basePitchDeg = 15f,
            maxBankRollDeg = 28f,
            maxPitchDiveDeg = 15f,
            idleRollAmplitudeDeg = 6f,
            idleRollSpeed = 2.1f,
            turnRateDegPerSec = 210f,
            speedScale = 1.0f,
            hpScale = 1.0f,
            fireCadenceScale = 1.0f,
            weaponPattern = Enemy3DWeaponPattern.TACTICAL_DUAL_BOLT,
            selectionWeight = 1.35f,
            minLevel = 1,
            turnAgility = 5.8f,
            bankResponsiveness = 7.0f,
            bankAccelGain = 0.084f,
            zSwoopAmplitude = 26f
        ),
        // 3. HEAVY DESTROYER — Large armored warship
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.HEAVY_DESTROYER,
            displayName = "Heavy Destroyer",
            assetPath = "models/enemies/heavy_destroyer.glb",
            category = EnemyCategory.HEAVY,
            worldScale = 36f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 34f,
                wingHalfDepth = 14f,
                wingOffsetForward = -4f,
                fuselageHalfWidth = 20f,
                fuselageHalfLength = 32f,
                boundingRadius = 40f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.44f, -0.01f, -0.85f, 0.09f),
                Nozzle3DOffset(-0.20f, 0.03f, -0.85f, 0.09f),
                Nozzle3DOffset(0.20f, 0.03f, -0.85f, 0.09f),
                Nozzle3DOffset(0.44f, -0.01f, -0.85f, 0.09f)
            ),
            thrusterOuterColor = Color(0xFFEF4444),
            thrusterInnerColor = Color(0xFFFDBA74),
            accentColor = Color(0xFFE11D48),
            basePitchDeg = 13f,
            maxBankRollDeg = 17f,
            maxPitchDiveDeg = 10f,
            idleRollAmplitudeDeg = 3.5f,
            idleRollSpeed = 1.3f,
            turnRateDegPerSec = 135f,
            speedScale = 0.96f,
            hpScale = 1.05f,
            fireCadenceScale = 1.0f,
            weaponPattern = Enemy3DWeaponPattern.DREADNOUGHT_HEAVY_SALVO,
            selectionWeight = 1.08f,
            minLevel = 1,
            turnAgility = 3.4f,
            bankResponsiveness = 4.5f,
            bankAccelGain = 0.062f,
            zSwoopAmplitude = 18f
        ),
        // 4. NOVA INTERCEPTOR — Sleek high-speed spacecraft
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.NOVA_INTERCEPTOR,
            displayName = "Nova Interceptor",
            assetPath = "models/enemies/nova_interceptor.glb",
            category = EnemyCategory.FAST,
            worldScale = 25.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 24f,
                wingHalfDepth = 9f,
                wingOffsetForward = -5f,
                fuselageHalfWidth = 6.5f,
                fuselageHalfLength = 25f,
                boundingRadius = 28f
            ),
            nozzles = listOf(
                Nozzle3DOffset(0.0f, 0.0f, -0.92f, 0.095f),
                Nozzle3DOffset(-0.22f, 0.04f, -0.76f, 0.055f),
                Nozzle3DOffset(0.22f, 0.04f, -0.76f, 0.055f)
            ),
            thrusterOuterColor = Color(0xFF06B6D4),
            thrusterInnerColor = Color(0xFFE0F2FE),
            accentColor = Color(0xFF22D3EE),
            basePitchDeg = 16f,
            maxBankRollDeg = 36f,
            maxPitchDiveDeg = 18f,
            idleRollAmplitudeDeg = 8f,
            idleRollSpeed = 2.8f,
            turnRateDegPerSec = 275f,
            speedScale = 1.12f,
            hpScale = 1.04f,
            fireCadenceScale = 0.90f,
            weaponPattern = Enemy3DWeaponPattern.HYPER_BURST_LANCE,
            selectionWeight = 1.18f,
            minLevel = 1,
            turnAgility = 7.8f,
            bankResponsiveness = 9.0f,
            bankAccelGain = 0.098f,
            zSwoopAmplitude = 38f
        ),
        // 5. SHADOW STEALTH — Dark stealth aircraft
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.SHADOW_STEALTH,
            displayName = "Shadow Stealth",
            assetPath = "models/enemies/shadow_stealth.glb",
            category = EnemyCategory.ELITE,
            worldScale = 30.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 31f,
                wingHalfDepth = 12f,
                wingOffsetForward = -2f,
                fuselageHalfWidth = 12f,
                fuselageHalfLength = 25f,
                boundingRadius = 35f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.16f, 0.01f, -0.67f, 0.07f),
                Nozzle3DOffset(0.16f, 0.01f, -0.67f, 0.07f)
            ),
            thrusterOuterColor = Color(0xFF6366F1),
            thrusterInnerColor = Color(0xFFE0E7FF),
            accentColor = Color(0xFF818CF8),
            basePitchDeg = 14f,
            maxBankRollDeg = 30f,
            maxPitchDiveDeg = 14f,
            idleRollAmplitudeDeg = 6.5f,
            idleRollSpeed = 2.2f,
            turnRateDegPerSec = 225f,
            speedScale = 1.08f,
            hpScale = 0.96f,
            fireCadenceScale = 0.95f,
            weaponPattern = Enemy3DWeaponPattern.STEALTH_TRI_BLADE,
            selectionWeight = 0.98f,
            minLevel = 1,
            turnAgility = 6.4f,
            bankResponsiveness = 7.8f,
            bankAccelGain = 0.090f,
            zSwoopAmplitude = 32f
        ),
        // 6. PLASMA BOMBER — Heavy futuristic bomber
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.PLASMA_BOMBER,
            displayName = "Plasma Bomber",
            assetPath = "models/enemies/plasma_bomber.glb",
            category = EnemyCategory.SPECIAL,
            worldScale = 31.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 31f,
                wingHalfDepth = 13f,
                wingOffsetForward = -2f,
                fuselageHalfWidth = 12f,
                fuselageHalfLength = 27f,
                boundingRadius = 36f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.26f, 0.0f, -0.86f, 0.078f),
                Nozzle3DOffset(0.0f, 0.0f, -0.86f, 0.095f),
                Nozzle3DOffset(0.26f, 0.0f, -0.86f, 0.078f)
            ),
            thrusterOuterColor = Color(0xFF14B8A6),
            thrusterInnerColor = Color(0xFF99F6E4),
            accentColor = Color(0xFF5EEAD4),
            basePitchDeg = 14f,
            maxBankRollDeg = 20f,
            maxPitchDiveDeg = 12f,
            idleRollAmplitudeDeg = 4.5f,
            idleRollSpeed = 1.7f,
            turnRateDegPerSec = 170f,
            speedScale = 0.98f,
            hpScale = 1.06f,
            fireCadenceScale = 1.0f,
            weaponPattern = Enemy3DWeaponPattern.BOMBER_PLASMA_RING,
            selectionWeight = 1.02f,
            minLevel = 1,
            turnAgility = 4.5f,
            bankResponsiveness = 5.6f,
            bankAccelGain = 0.072f,
            zSwoopAmplitude = 22f
        ),
        // 7. VOID HUNTER — Alien-inspired purple spacecraft
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.VOID_HUNTER,
            displayName = "Void Hunter",
            assetPath = "models/enemies/void_hunter.glb",
            category = EnemyCategory.ELITE,
            worldScale = 29.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 23f,
                wingHalfDepth = 16f,
                wingOffsetForward = 6f,
                fuselageHalfWidth = 10f,
                fuselageHalfLength = 27f,
                boundingRadius = 31f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.15f, 0.04f, -0.78f, 0.07f),
                Nozzle3DOffset(0.15f, 0.04f, -0.78f, 0.07f)
            ),
            thrusterOuterColor = Color(0xFFA855F7),
            thrusterInnerColor = Color(0xFFF5D0FE),
            accentColor = Color(0xFFE879F9),
            basePitchDeg = 15f,
            maxBankRollDeg = 32f,
            maxPitchDiveDeg = 16f,
            idleRollAmplitudeDeg = 8.5f,
            idleRollSpeed = 2.4f,
            turnRateDegPerSec = 235f,
            speedScale = 1.05f,
            hpScale = 1.05f,
            fireCadenceScale = 0.94f,
            weaponPattern = Enemy3DWeaponPattern.VOID_HOMING_FAN,
            selectionWeight = 0.96f,
            minLevel = 1,
            turnAgility = 6.6f,
            bankResponsiveness = 8.0f,
            bankAccelGain = 0.092f,
            zSwoopAmplitude = 34f
        ),
        // 8. CYBER DRONE — Advanced robotic fighter
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.CYBER_DRONE,
            displayName = "Cyber Drone",
            assetPath = "models/enemies/cyber_drone.glb",
            category = EnemyCategory.BASIC,
            worldScale = 25.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 22f,
                wingHalfDepth = 12f,
                wingOffsetForward = 2f,
                fuselageHalfWidth = 14f,
                fuselageHalfLength = 22f,
                boundingRadius = 26f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.46f, 0.0f, -0.50f, 0.068f),
                Nozzle3DOffset(0.0f, 0.0f, -0.82f, 0.074f),
                Nozzle3DOffset(0.46f, 0.0f, -0.50f, 0.068f)
            ),
            thrusterOuterColor = Color(0xFF10B981),
            thrusterInnerColor = Color(0xFFA7F3D0),
            accentColor = Color(0xFF34D399),
            basePitchDeg = 15f,
            maxBankRollDeg = 28f,
            maxPitchDiveDeg = 14f,
            idleRollAmplitudeDeg = 9.0f,
            idleRollSpeed = 3.0f,
            turnRateDegPerSec = 240f,
            speedScale = 1.08f,
            hpScale = 1.02f,
            fireCadenceScale = 0.92f,
            weaponPattern = Enemy3DWeaponPattern.CYBER_PRECISION_PULSE,
            selectionWeight = 1.24f,
            minLevel = 1,
            turnAgility = 6.2f,
            bankResponsiveness = 7.6f,
            bankAccelGain = 0.088f,
            zSwoopAmplitude = 30f
        ),
        // 9. TITAN CRUISER — Massive heavily armored spacecraft
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.TITAN_CRUISER,
            displayName = "Titan Cruiser",
            assetPath = "models/enemies/titan_cruiser.glb",
            category = EnemyCategory.ARMORED,
            worldScale = 36.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 34f,
                wingHalfDepth = 18f,
                wingOffsetForward = -4f,
                fuselageHalfWidth = 24f,
                fuselageHalfLength = 34f,
                boundingRadius = 42f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.54f, 0.0f, -0.96f, 0.095f),
                Nozzle3DOffset(-0.20f, 0.02f, -0.96f, 0.095f),
                Nozzle3DOffset(0.20f, 0.02f, -0.96f, 0.095f),
                Nozzle3DOffset(0.54f, 0.0f, -0.96f, 0.095f)
            ),
            thrusterOuterColor = Color(0xFF0EA5E9),
            thrusterInnerColor = Color(0xFFBAE6FD),
            accentColor = Color(0xFF38BDF8),
            basePitchDeg = 13f,
            maxBankRollDeg = 14f,
            maxPitchDiveDeg = 9f,
            idleRollAmplitudeDeg = 3.0f,
            idleRollSpeed = 1.2f,
            turnRateDegPerSec = 125f,
            speedScale = 0.94f,
            hpScale = 1.08f,
            fireCadenceScale = 1.0f,
            weaponPattern = Enemy3DWeaponPattern.CRUISER_ARMORED_BARRAGE,
            selectionWeight = 1.02f,
            minLevel = 1,
            turnAgility = 3.1f,
            bankResponsiveness = 4.2f,
            bankAccelGain = 0.056f,
            zSwoopAmplitude = 16f
        ),
        // 10. PHANTOM ELITE — Premium elite enemy aircraft
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.PHANTOM_ELITE,
            displayName = "Phantom Elite",
            assetPath = "models/enemies/phantom_elite.glb",
            category = EnemyCategory.MINI_BOSS,
            worldScale = 44f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 43f,
                wingHalfDepth = 16f,
                wingOffsetForward = -5f,
                fuselageHalfWidth = 14f,
                fuselageHalfLength = 42f,
                boundingRadius = 48f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.44f, 0.04f, -0.92f, 0.08f),
                Nozzle3DOffset(-0.18f, 0.02f, -0.92f, 0.08f),
                Nozzle3DOffset(0.18f, 0.02f, -0.92f, 0.08f),
                Nozzle3DOffset(0.44f, 0.04f, -0.92f, 0.08f)
            ),
            thrusterOuterColor = Color(0xFFF59E0B),
            thrusterInnerColor = Color(0xFFFEF08A),
            accentColor = Color(0xFFFEF08A),
            basePitchDeg = 14f,
            maxBankRollDeg = 22f,
            maxPitchDiveDeg = 12f,
            idleRollAmplitudeDeg = 5.0f,
            idleRollSpeed = 1.8f,
            turnRateDegPerSec = 175f,
            speedScale = 1.0f,
            hpScale = 1.0f,
            fireCadenceScale = 1.0f,
            weaponPattern = Enemy3DWeaponPattern.ELITE_SOVEREIGN_FAN,
            selectionWeight = 0.86f,
            minLevel = 2,
            turnAgility = 4.4f,
            bankResponsiveness = 5.6f,
            bankAccelGain = 0.072f,
            zSwoopAmplitude = 24f
        ),
        // 11. VORTEX VIPER — Forward-swept scarlet interceptor
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.VORTEX_VIPER,
            displayName = "Vortex Viper",
            assetPath = "models/enemies/vortex_viper.glb",
            category = EnemyCategory.FAST,
            worldScale = 24.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 21.5f,
                wingHalfDepth = 10f,
                wingOffsetForward = 1f,
                fuselageHalfWidth = 7f,
                fuselageHalfLength = 23f,
                boundingRadius = 26f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.14f, 0.01f, -0.86f, 0.068f),
                Nozzle3DOffset(0.14f, 0.01f, -0.86f, 0.068f)
            ),
            thrusterOuterColor = Color(0xFFFB923C),
            thrusterInnerColor = Color(0xFFFDE047),
            accentColor = Color(0xFFF43F5E),
            basePitchDeg = 16f,
            maxBankRollDeg = 38f,
            maxPitchDiveDeg = 19f,
            idleRollAmplitudeDeg = 7.5f,
            idleRollSpeed = 2.7f,
            turnRateDegPerSec = 285f,
            speedScale = 1.10f,
            hpScale = 0.94f,
            fireCadenceScale = 0.92f,
            weaponPattern = Enemy3DWeaponPattern.VIPER_CONVERGING_DARTS,
            selectionWeight = 1.24f,
            minLevel = 1,
            turnAgility = 7.6f,
            bankResponsiveness = 8.9f,
            bankAccelGain = 0.098f,
            zSwoopAmplitude = 36f
        ),
        // 12. SPECTRE WRAITH — Faceted obsidian delta stealth fighter
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.SPECTRE_WRAITH,
            displayName = "Spectre Wraith",
            assetPath = "models/enemies/spectre_wraith.glb",
            category = EnemyCategory.ELITE,
            worldScale = 29.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 29.5f,
                wingHalfDepth = 12f,
                wingOffsetForward = -3f,
                fuselageHalfWidth = 11f,
                fuselageHalfLength = 25f,
                boundingRadius = 33f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.18f, 0.01f, -0.75f, 0.065f),
                Nozzle3DOffset(0.18f, 0.01f, -0.75f, 0.065f)
            ),
            thrusterOuterColor = Color(0xFF10B981),
            thrusterInnerColor = Color(0xFFA7F3D0),
            accentColor = Color(0xFF34D399),
            basePitchDeg = 14f,
            maxBankRollDeg = 33f,
            maxPitchDiveDeg = 15f,
            idleRollAmplitudeDeg = 6.5f,
            idleRollSpeed = 2.3f,
            turnRateDegPerSec = 240f,
            speedScale = 1.07f,
            hpScale = 0.98f,
            fireCadenceScale = 0.94f,
            weaponPattern = Enemy3DWeaponPattern.WRAITH_TRI_FANG,
            selectionWeight = 1.08f,
            minLevel = 1,
            turnAgility = 6.6f,
            bankResponsiveness = 8.1f,
            bankAccelGain = 0.092f,
            zSwoopAmplitude = 33f
        ),
        // 13. SOLAR BASTION — Twin-hull heavy siege gunboat
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.SOLAR_BASTION,
            displayName = "Solar Bastion",
            assetPath = "models/enemies/solar_bastion.glb",
            category = EnemyCategory.HEAVY,
            worldScale = 35.0f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 33f,
                wingHalfDepth = 14f,
                wingOffsetForward = -4f,
                fuselageHalfWidth = 20f,
                fuselageHalfLength = 32f,
                boundingRadius = 39f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.46f, 0.0f, -0.88f, 0.088f),
                Nozzle3DOffset(-0.18f, 0.02f, -0.88f, 0.088f),
                Nozzle3DOffset(0.18f, 0.02f, -0.88f, 0.088f),
                Nozzle3DOffset(0.46f, 0.0f, -0.88f, 0.088f)
            ),
            thrusterOuterColor = Color(0xFFF59E0B),
            thrusterInnerColor = Color(0xFFFEF08A),
            accentColor = Color(0xFFFBBF24),
            basePitchDeg = 13f,
            maxBankRollDeg = 18f,
            maxPitchDiveDeg = 10f,
            idleRollAmplitudeDeg = 3.5f,
            idleRollSpeed = 1.35f,
            turnRateDegPerSec = 140f,
            speedScale = 0.96f,
            hpScale = 1.06f,
            fireCadenceScale = 1.0f,
            weaponPattern = Enemy3DWeaponPattern.BASTION_HEAVY_BROADSIDE,
            selectionWeight = 1.10f,
            minLevel = 1,
            turnAgility = 3.5f,
            bankResponsiveness = 4.6f,
            bankAccelGain = 0.062f,
            zSwoopAmplitude = 19f
        ),
        // 14. NEBULA PULSAR — Halo-ring ion strike craft
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.NEBULA_PULSAR,
            displayName = "Nebula Pulsar",
            assetPath = "models/enemies/nebula_pulsar.glb",
            category = EnemyCategory.SPECIAL,
            worldScale = 30.0f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 28f,
                wingHalfDepth = 13f,
                wingOffsetForward = -2f,
                fuselageHalfWidth = 14f,
                fuselageHalfLength = 26f,
                boundingRadius = 32f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.48f, 0.0f, -0.58f, 0.062f),
                Nozzle3DOffset(0.0f, 0.0f, -0.88f, 0.080f),
                Nozzle3DOffset(0.48f, 0.0f, -0.58f, 0.062f)
            ),
            thrusterOuterColor = Color(0xFF3B82F6),
            thrusterInnerColor = Color(0xFFBAE6FD),
            accentColor = Color(0xFF60A5FA),
            basePitchDeg = 14.5f,
            maxBankRollDeg = 24f,
            maxPitchDiveDeg = 13f,
            idleRollAmplitudeDeg = 5.5f,
            idleRollSpeed = 2.0f,
            turnRateDegPerSec = 195f,
            speedScale = 1.02f,
            hpScale = 1.02f,
            fireCadenceScale = 0.96f,
            weaponPattern = Enemy3DWeaponPattern.PULSAR_ION_RING,
            selectionWeight = 1.12f,
            minLevel = 1,
            turnAgility = 5.3f,
            bankResponsiveness = 6.6f,
            bankAccelGain = 0.080f,
            zSwoopAmplitude = 28f
        ),
        // 15. APEX DREADWING — Swept-blade elite tri-engine predator
        Enemy3DModelSpec(
            modelId = Enemy3DModelId.APEX_DREADWING,
            displayName = "Apex Dreadwing",
            assetPath = "models/enemies/apex_dreadwing.glb",
            category = EnemyCategory.ELITE,
            worldScale = 32.5f,
            hitbox3D = EnemyHitbox3D(
                wingHalfWidth = 32f,
                wingHalfDepth = 13f,
                wingOffsetForward = -3f,
                fuselageHalfWidth = 12f,
                fuselageHalfLength = 29f,
                boundingRadius = 36f
            ),
            nozzles = listOf(
                Nozzle3DOffset(-0.26f, 0.03f, -0.88f, 0.070f),
                Nozzle3DOffset(0.0f, 0.01f, -0.92f, 0.082f),
                Nozzle3DOffset(0.26f, 0.03f, -0.88f, 0.070f)
            ),
            thrusterOuterColor = Color(0xFFEC4899),
            thrusterInnerColor = Color(0xFFFBCFE8),
            accentColor = Color(0xFFF472B6),
            basePitchDeg = 15f,
            maxBankRollDeg = 31f,
            maxPitchDiveDeg = 15f,
            idleRollAmplitudeDeg = 6.0f,
            idleRollSpeed = 2.1f,
            turnRateDegPerSec = 230f,
            speedScale = 1.06f,
            hpScale = 1.04f,
            fireCadenceScale = 0.92f,
            weaponPattern = Enemy3DWeaponPattern.DREADWING_TRIPLE_FAN,
            selectionWeight = 1.06f,
            minLevel = 1,
            turnAgility = 6.2f,
            bankResponsiveness = 7.6f,
            bankAccelGain = 0.088f,
            zSwoopAmplitude = 31f
        )
    ) + batch2Enemy3DSpecs

    private val byModelId: Map<Enemy3DModelId, Enemy3DModelSpec> =
        allSpecs.associateBy { it.modelId }

    private val byAssetId: Map<String, Enemy3DModelSpec> =
        allSpecs.associateBy { it.modelId.assetId }

    fun specFor(modelId: Enemy3DModelId): Enemy3DModelSpec =
        byModelId[modelId] ?: allSpecs.first()

    fun specForAssetId(assetId: String): Enemy3DModelSpec? = byAssetId[assetId]

    fun fallbackForCategory(category: EnemyCategory): Enemy3DModelSpec = when (category) {
        EnemyCategory.BASIC -> specFor(Enemy3DModelId.STRIKER)
        EnemyCategory.FAST -> specFor(Enemy3DModelId.SCOUT_FIGHTER)
        EnemyCategory.HEAVY -> specFor(Enemy3DModelId.HEAVY_DESTROYER)
        EnemyCategory.ARMORED -> specFor(Enemy3DModelId.TITAN_CRUISER)
        EnemyCategory.ELITE -> specFor(Enemy3DModelId.SHADOW_STEALTH)
        EnemyCategory.SPECIAL -> specFor(Enemy3DModelId.PLASMA_BOMBER)
        EnemyCategory.MINI_BOSS -> specFor(Enemy3DModelId.PHANTOM_ELITE)
    }
}

/**
 * Oriented dual-box 3D hull collision test transforming circles (projectiles / player ship)
 * into the aircraft's live yaw + roll space so hits match the visible 3D fuselage and wings.
 */
object Enemy3DHitboxTest {

    fun intersectsCircle(
        circleX: Float,
        circleY: Float,
        circleRadius: Float,
        enemyX: Float,
        enemyY: Float,
        headingYawDeg: Float,
        bankRollDeg: Float,
        hitbox: EnemyHitbox3D,
        scaleFactor: Float = 1f
    ): Boolean {
        val dx = circleX - enemyX
        val dy = circleY - enemyY
        val broadR = hitbox.boundingRadius * scaleFactor + circleRadius
        if (dx * dx + dy * dy > broadR * broadR) return false

        // Inverse rotation by headingYawDeg (screen nose points (sin(yaw), cos(yaw)) in +X right, +Y down)
        val yawRad = headingYawDeg * (Math.PI.toFloat() / 180f)
        val cy = cos(yawRad)
        val sy = sin(yawRad)
        val localX = dx * cy - dy * sy
        val localForward = dx * sy + dy * cy

        // Bank roll foreshortens horizontal wing width slightly as the ship tilts sideways
        val rollCos = cos(bankRollDeg * (Math.PI.toFloat() / 180f)).coerceIn(0.65f, 1f)

        // 1. Fuselage oriented box check
        if (circleIntersectsBox(
                px = localX,
                py = localForward,
                r = circleRadius,
                halfW = hitbox.fuselageHalfWidth * scaleFactor * (0.85f + 0.15f * rollCos),
                halfH = hitbox.fuselageHalfLength * scaleFactor
            )
        ) {
            return true
        }

        // 2. Wingspan oriented box check
        return circleIntersectsBox(
            px = localX,
            py = localForward - hitbox.wingOffsetForward * scaleFactor,
            r = circleRadius,
            halfW = hitbox.wingHalfWidth * scaleFactor * rollCos,
            halfH = hitbox.wingHalfDepth * scaleFactor
        )
    }

    private fun circleIntersectsBox(
        px: Float,
        py: Float,
        r: Float,
        halfW: Float,
        halfH: Float
    ): Boolean {
        val clampedX = abs(px).coerceAtMost(halfW)
        val clampedY = abs(py).coerceAtMost(halfH)
        val distX = abs(px) - clampedX
        val distY = abs(py) - clampedY
        return distX * distX + distY * distY <= r * r
    }
}
