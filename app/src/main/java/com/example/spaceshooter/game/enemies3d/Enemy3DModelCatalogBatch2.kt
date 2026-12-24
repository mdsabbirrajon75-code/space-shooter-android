package com.example.spaceshooter.game.enemies3d

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.game.enemies.EnemyCategory

/**
 * Batch 2 specifications for the 20 new 3D enemy aircraft across Sci-Fi/Stealth,
 * Bio-Alien, and Heavy/Elite classes (bringing the full fleet from 15 to 35).
 */
internal val batch2Enemy3DSpecs: List<Enemy3DModelSpec> = listOf(
    // 1. AETHER RAZOR — Sci-Fi twin-boom silver-cyan dart interceptor
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.AETHER_RAZOR,
        displayName = "Aether Razor",
        assetPath = "models/enemies/aether_razor.glb",
        category = EnemyCategory.FAST,
        worldScale = 23.5f,
        hitbox3D = EnemyHitbox3D(20f, 8f, -2f, 6.5f, 22f, 25f),
        nozzles = listOf(
            Nozzle3DOffset(-0.13f, 0f, -0.96f, 0.06f),
            Nozzle3DOffset(0.13f, 0f, -0.96f, 0.06f),
            Nozzle3DOffset(-0.42f, 0f, -0.88f, 0.045f),
            Nozzle3DOffset(0.42f, 0f, -0.88f, 0.045f)
        ),
        thrusterOuterColor = Color(0xFF0EA5E9),
        thrusterInnerColor = Color(0xFFE0F2FE),
        accentColor = Color(0xFF22D3EE),
        basePitchDeg = 14f, maxBankRollDeg = 52f, maxPitchDiveDeg = 28f,
        idleRollAmplitudeDeg = 5f, idleRollSpeed = 1.6f, turnRateDegPerSec = 240f,
        speedScale = 1.14f, hpScale = 0.96f, fireCadenceScale = 0.94f,
        weaponPattern = Enemy3DWeaponPattern.AETHER_NEEDLE_PAIR,
        selectionWeight = 1.05f, minLevel = 1,
        turnAgility = 6.8f, bankResponsiveness = 7.8f, bankAccelGain = 0.092f, zSwoopAmplitude = 30f,
        evasionStrength = 1.20f, evasionCooldownSec = 1.85f, canDive = true, cohesionStrength = 0.55f
    ),
    // 2. PULSE HORNET — Sci-Fi compact quad-fin cobalt-amber swarm fighter
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.PULSE_HORNET,
        displayName = "Pulse Hornet",
        assetPath = "models/enemies/pulse_hornet.glb",
        category = EnemyCategory.BASIC,
        worldScale = 23f,
        hitbox3D = EnemyHitbox3D(18f, 8f, -1f, 7f, 20f, 23f),
        nozzles = listOf(
            Nozzle3DOffset(-0.16f, 0f, -0.84f, 0.065f),
            Nozzle3DOffset(0.16f, 0f, -0.84f, 0.065f)
        ),
        thrusterOuterColor = Color(0xFFF59E0B),
        thrusterInnerColor = Color(0xFFFEF3C7),
        accentColor = Color(0xFFFBBF24),
        basePitchDeg = 13f, maxBankRollDeg = 46f, maxPitchDiveDeg = 24f,
        idleRollAmplitudeDeg = 4.5f, idleRollSpeed = 1.5f, turnRateDegPerSec = 215f,
        speedScale = 1.05f, hpScale = 1.00f, fireCadenceScale = 1.00f,
        weaponPattern = Enemy3DWeaponPattern.HORNET_QUAD_STING,
        selectionWeight = 1.10f, minLevel = 1,
        turnAgility = 6.0f, bankResponsiveness = 7.0f, bankAccelGain = 0.085f, zSwoopAmplitude = 26f,
        evasionStrength = 0.92f, evasionCooldownSec = 2.25f, canDive = true, cohesionStrength = 0.72f
    ),
    // 3. MIRAGE LANCER — Forward-swept pearl-indigo skirmisher
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.MIRAGE_LANCER,
        displayName = "Mirage Lancer",
        assetPath = "models/enemies/mirage_lancer.glb",
        category = EnemyCategory.FAST,
        worldScale = 24f,
        hitbox3D = EnemyHitbox3D(21f, 9f, 2f, 6.5f, 22f, 25f),
        nozzles = listOf(
            Nozzle3DOffset(-0.24f, -0.04f, -0.92f, 0.06f),
            Nozzle3DOffset(0.24f, -0.04f, -0.92f, 0.06f)
        ),
        thrusterOuterColor = Color(0xFF6366F1),
        thrusterInnerColor = Color(0xFFE0E7FF),
        accentColor = Color(0xFF818CF8),
        basePitchDeg = 15f, maxBankRollDeg = 54f, maxPitchDiveDeg = 30f,
        idleRollAmplitudeDeg = 5.5f, idleRollSpeed = 1.7f, turnRateDegPerSec = 250f,
        speedScale = 1.16f, hpScale = 1.02f, fireCadenceScale = 0.92f,
        weaponPattern = Enemy3DWeaponPattern.MIRAGE_SWEEP_DARTS,
        selectionWeight = 1.02f, minLevel = 1,
        turnAgility = 7.1f, bankResponsiveness = 8.0f, bankAccelGain = 0.094f, zSwoopAmplitude = 32f,
        evasionStrength = 1.25f, evasionCooldownSec = 1.80f, canDive = true, cohesionStrength = 0.50f
    ),
    // 4. KESTREL RECON — Brushed-titanium delta patrol craft
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.KESTREL_RECON,
        displayName = "Kestrel Recon",
        assetPath = "models/enemies/kestrel_recon.glb",
        category = EnemyCategory.BASIC,
        worldScale = 24f,
        hitbox3D = EnemyHitbox3D(20f, 9f, -2f, 7f, 21f, 24f),
        nozzles = listOf(
            Nozzle3DOffset(-0.14f, 0f, -0.88f, 0.06f),
            Nozzle3DOffset(0.14f, 0f, -0.88f, 0.06f)
        ),
        thrusterOuterColor = Color(0xFF38BDF8),
        thrusterInnerColor = Color(0xFFE0F2FE),
        accentColor = Color(0xFF7DD3FC),
        basePitchDeg = 12f, maxBankRollDeg = 44f, maxPitchDiveDeg = 22f,
        idleRollAmplitudeDeg = 4f, idleRollSpeed = 1.35f, turnRateDegPerSec = 205f,
        speedScale = 1.00f, hpScale = 1.04f, fireCadenceScale = 1.02f,
        weaponPattern = Enemy3DWeaponPattern.KESTREL_SCOUT_BURST,
        selectionWeight = 1.12f, minLevel = 1,
        turnAgility = 5.8f, bankResponsiveness = 6.8f, bankAccelGain = 0.082f, zSwoopAmplitude = 25f,
        evasionStrength = 0.85f, evasionCooldownSec = 2.40f, canDive = true, cohesionStrength = 0.68f
    ),
    // 5. ECLIPSE WISP — Matte-obsidian stealth flying wing with violet edges
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.ECLIPSE_WISP,
        displayName = "Eclipse Wisp",
        assetPath = "models/enemies/eclipse_wisp.glb",
        category = EnemyCategory.ELITE,
        worldScale = 26f,
        hitbox3D = EnemyHitbox3D(25f, 9f, -2f, 9f, 21f, 28f),
        nozzles = listOf(
            Nozzle3DOffset(-0.18f, 0f, -0.76f, 0.055f),
            Nozzle3DOffset(0f, 0f, -0.76f, 0.065f),
            Nozzle3DOffset(0.18f, 0f, -0.76f, 0.055f)
        ),
        thrusterOuterColor = Color(0xFFA855F7),
        thrusterInnerColor = Color(0xFFF3E8FF),
        accentColor = Color(0xFFC084FC),
        basePitchDeg = 12f, maxBankRollDeg = 50f, maxPitchDiveDeg = 26f,
        idleRollAmplitudeDeg = 5f, idleRollSpeed = 1.55f, turnRateDegPerSec = 230f,
        speedScale = 1.08f, hpScale = 1.12f, fireCadenceScale = 0.90f,
        weaponPattern = Enemy3DWeaponPattern.ECLIPSE_PHANTOM_ARC,
        selectionWeight = 0.88f, minLevel = 1,
        turnAgility = 6.7f, bankResponsiveness = 7.6f, bankAccelGain = 0.090f, zSwoopAmplitude = 34f,
        evasionStrength = 1.32f, evasionCooldownSec = 1.75f, canDive = true, cohesionStrength = 0.42f
    ),
    // 6. CHRONO NEEDLE — Asymmetrical teal-gold phase-recon blade
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.CHRONO_NEEDLE,
        displayName = "Chrono Needle",
        assetPath = "models/enemies/chrono_needle.glb",
        category = EnemyCategory.SPECIAL,
        worldScale = 25.5f,
        hitbox3D = EnemyHitbox3D(22f, 8f, -2f, 8f, 24f, 27f),
        nozzles = listOf(
            Nozzle3DOffset(-0.12f, 0f, -0.96f, 0.06f),
            Nozzle3DOffset(0.12f, 0f, -0.96f, 0.06f)
        ),
        thrusterOuterColor = Color(0xFF14B8A6),
        thrusterInnerColor = Color(0xFFFEF08A),
        accentColor = Color(0xFFFACC15),
        basePitchDeg = 13f, maxBankRollDeg = 46f, maxPitchDiveDeg = 24f,
        idleRollAmplitudeDeg = 6f, idleRollSpeed = 1.65f, turnRateDegPerSec = 220f,
        speedScale = 1.02f, hpScale = 1.08f, fireCadenceScale = 0.94f,
        weaponPattern = Enemy3DWeaponPattern.CHRONO_PHASE_TRIAD,
        selectionWeight = 0.86f, minLevel = 1,
        turnAgility = 6.3f, bankResponsiveness = 7.2f, bankAccelGain = 0.088f, zSwoopAmplitude = 30f,
        evasionStrength = 1.15f, evasionCooldownSec = 2.00f, canDive = true, cohesionStrength = 0.48f
    ),
    // 7. CRYO FALCON — Gull-wing frost-white & glacial-blue interceptor
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.CRYO_FALCON,
        displayName = "Cryo Falcon",
        assetPath = "models/enemies/cryo_falcon.glb",
        category = EnemyCategory.FAST,
        worldScale = 24f,
        hitbox3D = EnemyHitbox3D(22f, 9f, -2f, 7f, 22f, 26f),
        nozzles = listOf(
            Nozzle3DOffset(-0.14f, 0f, -0.94f, 0.06f),
            Nozzle3DOffset(0.14f, 0f, -0.94f, 0.06f),
            Nozzle3DOffset(-0.56f, 0.06f, -0.50f, 0.04f),
            Nozzle3DOffset(0.56f, 0.06f, -0.50f, 0.04f)
        ),
        thrusterOuterColor = Color(0xFF3B82F6),
        thrusterInnerColor = Color(0xFFE0F2FE),
        accentColor = Color(0xFF7DD3FC),
        basePitchDeg = 14f, maxBankRollDeg = 50f, maxPitchDiveDeg = 28f,
        idleRollAmplitudeDeg = 5f, idleRollSpeed = 1.6f, turnRateDegPerSec = 238f,
        speedScale = 1.12f, hpScale = 0.98f, fireCadenceScale = 0.95f,
        weaponPattern = Enemy3DWeaponPattern.CRYO_FROST_LANCE,
        selectionWeight = 1.04f, minLevel = 1,
        turnAgility = 6.9f, bankResponsiveness = 7.7f, bankAccelGain = 0.090f, zSwoopAmplitude = 31f,
        evasionStrength = 1.18f, evasionCooldownSec = 1.90f, canDive = true, cohesionStrength = 0.58f
    ),
    // 8. MANTIS FANG — Bio-alien scythe-winged emerald hunter
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.MANTIS_FANG,
        displayName = "Mantis Fang",
        assetPath = "models/enemies/mantis_fang.glb",
        category = EnemyCategory.FAST,
        worldScale = 24f,
        hitbox3D = EnemyHitbox3D(21f, 9f, 3f, 7f, 22f, 25f),
        nozzles = listOf(
            Nozzle3DOffset(-0.11f, 0f, -0.92f, 0.055f),
            Nozzle3DOffset(0.11f, 0f, -0.92f, 0.055f)
        ),
        thrusterOuterColor = Color(0xFF22C55E),
        thrusterInnerColor = Color(0xFFD9F99D),
        accentColor = Color(0xFFA3E635),
        basePitchDeg = 15f, maxBankRollDeg = 52f, maxPitchDiveDeg = 30f,
        idleRollAmplitudeDeg = 6f, idleRollSpeed = 1.8f, turnRateDegPerSec = 252f,
        speedScale = 1.15f, hpScale = 0.96f, fireCadenceScale = 0.93f,
        weaponPattern = Enemy3DWeaponPattern.MANTIS_SCYTHE_DUO,
        selectionWeight = 1.05f, minLevel = 1,
        turnAgility = 7.2f, bankResponsiveness = 8.1f, bankAccelGain = 0.095f, zSwoopAmplitude = 32f,
        evasionStrength = 1.24f, evasionCooldownSec = 1.85f, canDive = true, cohesionStrength = 0.65f
    ),
    // 9. SCARAB DRONE — Rounded bronze-teal bio-beetle fighter
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.SCARAB_DRONE,
        displayName = "Scarab Drone",
        assetPath = "models/enemies/scarab_drone.glb",
        category = EnemyCategory.BASIC,
        worldScale = 24.5f,
        hitbox3D = EnemyHitbox3D(19f, 9f, -1f, 10f, 21f, 24f),
        nozzles = listOf(
            Nozzle3DOffset(-0.18f, 0f, -0.82f, 0.068f),
            Nozzle3DOffset(0.18f, 0f, -0.82f, 0.068f)
        ),
        thrusterOuterColor = Color(0xFF2DD4BF),
        thrusterInnerColor = Color(0xFFCCFBF1),
        accentColor = Color(0xFF5EEAD4),
        basePitchDeg = 11f, maxBankRollDeg = 40f, maxPitchDiveDeg = 20f,
        idleRollAmplitudeDeg = 4f, idleRollSpeed = 1.3f, turnRateDegPerSec = 195f,
        speedScale = 0.96f, hpScale = 1.10f, fireCadenceScale = 1.04f,
        weaponPattern = Enemy3DWeaponPattern.SCARAB_ACID_ORB,
        selectionWeight = 1.08f, minLevel = 1,
        turnAgility = 5.4f, bankResponsiveness = 6.3f, bankAccelGain = 0.078f, zSwoopAmplitude = 23f,
        evasionStrength = 0.72f, evasionCooldownSec = 2.60f, canDive = true, cohesionStrength = 0.78f
    ),
    // 10. HIVE WASP — Segmented obsidian-chartreuse bio-stinger
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.HIVE_WASP,
        displayName = "Hive Wasp",
        assetPath = "models/enemies/hive_wasp.glb",
        category = EnemyCategory.BASIC,
        worldScale = 24f,
        hitbox3D = EnemyHitbox3D(20f, 7f, 1f, 7f, 23f, 25f),
        nozzles = listOf(
            Nozzle3DOffset(-0.12f, 0f, -0.68f, 0.05f),
            Nozzle3DOffset(0.12f, 0f, -0.68f, 0.05f)
        ),
        thrusterOuterColor = Color(0xFF84CC16),
        thrusterInnerColor = Color(0xFFECFCCB),
        accentColor = Color(0xFFBEF264),
        basePitchDeg = 14f, maxBankRollDeg = 48f, maxPitchDiveDeg = 26f,
        idleRollAmplitudeDeg = 5.5f, idleRollSpeed = 1.9f, turnRateDegPerSec = 225f,
        speedScale = 1.08f, hpScale = 0.94f, fireCadenceScale = 0.96f,
        weaponPattern = Enemy3DWeaponPattern.WASP_BIO_SPURT,
        selectionWeight = 1.08f, minLevel = 1,
        turnAgility = 6.4f, bankResponsiveness = 7.4f, bankAccelGain = 0.088f, zSwoopAmplitude = 28f,
        evasionStrength = 1.05f, evasionCooldownSec = 2.05f, canDive = true, cohesionStrength = 0.85f
    ),
    // 11. KRAKEN MAW — Broad tentacle-fin abyssal-purple assault organism
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.KRAKEN_MAW,
        displayName = "Kraken Maw",
        assetPath = "models/enemies/kraken_maw.glb",
        category = EnemyCategory.HEAVY,
        worldScale = 29f,
        hitbox3D = EnemyHitbox3D(28f, 12f, -1f, 13f, 26f, 32f),
        nozzles = listOf(
            Nozzle3DOffset(-0.24f, 0f, -0.94f, 0.085f),
            Nozzle3DOffset(0f, 0f, -0.96f, 0.095f),
            Nozzle3DOffset(0.24f, 0f, -0.94f, 0.085f)
        ),
        thrusterOuterColor = Color(0xFFC026D3),
        thrusterInnerColor = Color(0xFFFAE8FF),
        accentColor = Color(0xFFE879F9),
        basePitchDeg = 10f, maxBankRollDeg = 32f, maxPitchDiveDeg = 16f,
        idleRollAmplitudeDeg = 3.5f, idleRollSpeed = 1.05f, turnRateDegPerSec = 148f,
        speedScale = 0.94f, hpScale = 1.15f, fireCadenceScale = 1.02f,
        weaponPattern = Enemy3DWeaponPattern.KRAKEN_MAW_VOLLEY,
        selectionWeight = 0.92f, minLevel = 1,
        turnAgility = 4.2f, bankResponsiveness = 5.0f, bankAccelGain = 0.068f, zSwoopAmplitude = 21f,
        evasionStrength = 0.36f, evasionCooldownSec = 3.40f, canDive = false, cohesionStrength = 0.36f
    ),
    // 12. SERAPH SPORE — Floating crescent pearl-rose bio-relay cruiser
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.SERAPH_SPORE,
        displayName = "Seraph Spore",
        assetPath = "models/enemies/seraph_spore.glb",
        category = EnemyCategory.SPECIAL,
        worldScale = 27f,
        hitbox3D = EnemyHitbox3D(24f, 14f, 0f, 12f, 20f, 28f),
        nozzles = listOf(
            Nozzle3DOffset(-0.16f, 0f, -0.76f, 0.06f),
            Nozzle3DOffset(0.16f, 0f, -0.76f, 0.06f)
        ),
        thrusterOuterColor = Color(0xFFF472B6),
        thrusterInnerColor = Color(0xFFFCE7F3),
        accentColor = Color(0xFFF9A8D4),
        basePitchDeg = 11f, maxBankRollDeg = 38f, maxPitchDiveDeg = 20f,
        idleRollAmplitudeDeg = 5f, idleRollSpeed = 1.25f, turnRateDegPerSec = 178f,
        speedScale = 0.98f, hpScale = 1.08f, fireCadenceScale = 0.98f,
        weaponPattern = Enemy3DWeaponPattern.SERAPH_SPORE_BLOOM,
        selectionWeight = 0.88f, minLevel = 1,
        turnAgility = 5.2f, bankResponsiveness = 6.0f, bankAccelGain = 0.075f, zSwoopAmplitude = 28f,
        evasionStrength = 0.78f, evasionCooldownSec = 2.45f, canDive = true, cohesionStrength = 0.50f
    ),
    // 13. VIPER HYDRA — Twin-prow crimson-chitin venomous interceptor
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.VIPER_HYDRA,
        displayName = "Viper Hydra",
        assetPath = "models/enemies/viper_hydra.glb",
        category = EnemyCategory.ELITE,
        worldScale = 26.5f,
        hitbox3D = EnemyHitbox3D(25f, 10f, 1f, 11f, 25f, 29f),
        nozzles = listOf(
            Nozzle3DOffset(-0.34f, 0.02f, -0.92f, 0.075f),
            Nozzle3DOffset(0.34f, 0.02f, -0.92f, 0.075f)
        ),
        thrusterOuterColor = Color(0xFFE11D48),
        thrusterInnerColor = Color(0xFFFEF08A),
        accentColor = Color(0xFFFACC15),
        basePitchDeg = 13f, maxBankRollDeg = 46f, maxPitchDiveDeg = 26f,
        idleRollAmplitudeDeg = 5f, idleRollSpeed = 1.55f, turnRateDegPerSec = 222f,
        speedScale = 1.06f, hpScale = 1.14f, fireCadenceScale = 0.90f,
        weaponPattern = Enemy3DWeaponPattern.HYDRA_TWIN_FANG,
        selectionWeight = 0.85f, minLevel = 1,
        turnAgility = 6.4f, bankResponsiveness = 7.3f, bankAccelGain = 0.086f, zSwoopAmplitude = 30f,
        evasionStrength = 1.12f, evasionCooldownSec = 1.95f, canDive = true, cohesionStrength = 0.45f
    ),
    // 14. BLIGHT NAUTILUS — Thick ribbed bone-and-lime armored bio-shell
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.BLIGHT_NAUTILUS,
        displayName = "Blight Nautilus",
        assetPath = "models/enemies/blight_nautilus.glb",
        category = EnemyCategory.ARMORED,
        worldScale = 28.5f,
        hitbox3D = EnemyHitbox3D(24f, 12f, 0f, 13f, 25f, 30f),
        nozzles = listOf(
            Nozzle3DOffset(-0.24f, 0f, -0.90f, 0.08f),
            Nozzle3DOffset(0.24f, 0f, -0.90f, 0.08f)
        ),
        thrusterOuterColor = Color(0xFF84CC16),
        thrusterInnerColor = Color(0xFFECFCCB),
        accentColor = Color(0xFFA3E635),
        basePitchDeg = 10f, maxBankRollDeg = 28f, maxPitchDiveDeg = 15f,
        idleRollAmplitudeDeg = 3f, idleRollSpeed = 1.0f, turnRateDegPerSec = 142f,
        speedScale = 0.92f, hpScale = 1.18f, fireCadenceScale = 1.04f,
        weaponPattern = Enemy3DWeaponPattern.NAUTILUS_SHELL_BURST,
        selectionWeight = 0.90f, minLevel = 1,
        turnAgility = 4.0f, bankResponsiveness = 4.8f, bankAccelGain = 0.064f, zSwoopAmplitude = 19f,
        evasionStrength = 0.30f, evasionCooldownSec = 3.80f, canDive = false, cohesionStrength = 0.34f
    ),
    // 15. IRONCLAD HAMMER — Twin-hull gunmetal-orange siege rammer
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.IRONCLAD_HAMMER,
        displayName = "Ironclad Hammer",
        assetPath = "models/enemies/ironclad_hammer.glb",
        category = EnemyCategory.HEAVY,
        worldScale = 29f,
        hitbox3D = EnemyHitbox3D(24f, 14f, 3f, 15f, 25f, 31f),
        nozzles = listOf(
            Nozzle3DOffset(-0.42f, 0.02f, -0.66f, 0.10f),
            Nozzle3DOffset(0f, 0.02f, -0.56f, 0.11f),
            Nozzle3DOffset(0.42f, 0.02f, -0.66f, 0.10f)
        ),
        thrusterOuterColor = Color(0xFFF97316),
        thrusterInnerColor = Color(0xFFFEF08A),
        accentColor = Color(0xFFFB923C),
        basePitchDeg = 10f, maxBankRollDeg = 30f, maxPitchDiveDeg = 18f,
        idleRollAmplitudeDeg = 2.8f, idleRollSpeed = 0.95f, turnRateDegPerSec = 140f,
        speedScale = 0.95f, hpScale = 1.16f, fireCadenceScale = 1.00f,
        weaponPattern = Enemy3DWeaponPattern.HAMMER_SIEGE_SLAM,
        selectionWeight = 0.92f, minLevel = 1,
        turnAgility = 4.1f, bankResponsiveness = 4.9f, bankAccelGain = 0.065f, zSwoopAmplitude = 18f,
        evasionStrength = 0.25f, evasionCooldownSec = 4.00f, canDive = true, cohesionStrength = 0.30f
    ),
    // 16. AEGIS BULWARK — Wide hex-plated steel-cyan shield frigate
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.AEGIS_BULWARK,
        displayName = "Aegis Bulwark",
        assetPath = "models/enemies/aegis_bulwark.glb",
        category = EnemyCategory.ARMORED,
        worldScale = 29f,
        hitbox3D = EnemyHitbox3D(27f, 13f, 2f, 14f, 24f, 32f),
        nozzles = listOf(
            Nozzle3DOffset(-0.66f, 0f, -0.52f, 0.08f),
            Nozzle3DOffset(-0.26f, 0f, -0.92f, 0.09f),
            Nozzle3DOffset(0.26f, 0f, -0.92f, 0.09f),
            Nozzle3DOffset(0.66f, 0f, -0.52f, 0.08f)
        ),
        thrusterOuterColor = Color(0xFF0EA5E9),
        thrusterInnerColor = Color(0xFFE0F2FE),
        accentColor = Color(0xFF38BDF8),
        basePitchDeg = 9f, maxBankRollDeg = 28f, maxPitchDiveDeg = 14f,
        idleRollAmplitudeDeg = 2.6f, idleRollSpeed = 0.92f, turnRateDegPerSec = 136f,
        speedScale = 0.90f, hpScale = 1.20f, fireCadenceScale = 1.05f,
        weaponPattern = Enemy3DWeaponPattern.BULWARK_SHIELD_FAN,
        selectionWeight = 0.88f, minLevel = 1,
        turnAgility = 3.9f, bankResponsiveness = 4.7f, bankAccelGain = 0.062f, zSwoopAmplitude = 17f,
        evasionStrength = 0.22f, evasionCooldownSec = 4.20f, canDive = false, cohesionStrength = 0.36f
    ),
    // 17. OBSIDIAN MORTAR — Flat-deck matte-slate twin-cannon artillery barge
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.OBSIDIAN_MORTAR,
        displayName = "Obsidian Mortar",
        assetPath = "models/enemies/obsidian_mortar.glb",
        category = EnemyCategory.HEAVY,
        worldScale = 29.5f,
        hitbox3D = EnemyHitbox3D(28f, 12f, -1f, 14f, 24f, 32f),
        nozzles = listOf(
            Nozzle3DOffset(-0.32f, 0f, -0.78f, 0.095f),
            Nozzle3DOffset(0.32f, 0f, -0.78f, 0.095f)
        ),
        thrusterOuterColor = Color(0xFFE11D48),
        thrusterInnerColor = Color(0xFFFEE2E2),
        accentColor = Color(0xFFFB7185),
        basePitchDeg = 9f, maxBankRollDeg = 26f, maxPitchDiveDeg = 13f,
        idleRollAmplitudeDeg = 2.4f, idleRollSpeed = 0.85f, turnRateDegPerSec = 128f,
        speedScale = 0.88f, hpScale = 1.18f, fireCadenceScale = 1.04f,
        weaponPattern = Enemy3DWeaponPattern.MORTAR_HEAVY_TWINS,
        selectionWeight = 0.90f, minLevel = 1,
        turnAgility = 3.8f, bankResponsiveness = 4.5f, bankAccelGain = 0.060f, zSwoopAmplitude = 16f,
        evasionStrength = 0.20f, evasionCooldownSec = 4.20f, canDive = false, cohesionStrength = 0.28f
    ),
    // 18. TEMPEST CARRIER — Dual-outrigger industrial blue-gold drone carrier
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.TEMPEST_CARRIER,
        displayName = "Tempest Carrier",
        assetPath = "models/enemies/tempest_carrier.glb",
        category = EnemyCategory.SPECIAL,
        worldScale = 29f,
        hitbox3D = EnemyHitbox3D(27f, 15f, -1f, 11f, 26f, 32f),
        nozzles = listOf(
            Nozzle3DOffset(-0.72f, 0f, -0.80f, 0.09f),
            Nozzle3DOffset(-0.18f, 0f, -0.96f, 0.085f),
            Nozzle3DOffset(0.18f, 0f, -0.96f, 0.085f),
            Nozzle3DOffset(0.72f, 0f, -0.80f, 0.09f)
        ),
        thrusterOuterColor = Color(0xFFEAB308),
        thrusterInnerColor = Color(0xFFFEF9C3),
        accentColor = Color(0xFFFDE047),
        basePitchDeg = 10f, maxBankRollDeg = 32f, maxPitchDiveDeg = 16f,
        idleRollAmplitudeDeg = 3f, idleRollSpeed = 1.0f, turnRateDegPerSec = 148f,
        speedScale = 0.94f, hpScale = 1.14f, fireCadenceScale = 0.98f,
        weaponPattern = Enemy3DWeaponPattern.CARRIER_DRONE_PULSE,
        selectionWeight = 0.86f, minLevel = 1,
        turnAgility = 4.3f, bankResponsiveness = 5.1f, bankAccelGain = 0.068f, zSwoopAmplitude = 20f,
        evasionStrength = 0.35f, evasionCooldownSec = 3.60f, canDive = false, cohesionStrength = 0.40f
    ),
    // 19. VALKYRIE SOVEREIGN — Ornate white-gold-crimson command corvette
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.VALKYRIE_SOVEREIGN,
        displayName = "Valkyrie Sovereign",
        assetPath = "models/enemies/valkyrie_sovereign.glb",
        category = EnemyCategory.MINI_BOSS,
        worldScale = 35f,
        hitbox3D = EnemyHitbox3D(36f, 14f, 0f, 15f, 34f, 40f),
        nozzles = listOf(
            Nozzle3DOffset(-0.56f, 0.02f, -0.78f, 0.075f),
            Nozzle3DOffset(-0.22f, 0f, -1.04f, 0.09f),
            Nozzle3DOffset(0.22f, 0f, -1.04f, 0.09f),
            Nozzle3DOffset(0.56f, 0.02f, -0.78f, 0.075f)
        ),
        thrusterOuterColor = Color(0xFFE11D48),
        thrusterInnerColor = Color(0xFFFEF08A),
        accentColor = Color(0xFFFACC15),
        basePitchDeg = 10f, maxBankRollDeg = 32f, maxPitchDiveDeg = 18f,
        idleRollAmplitudeDeg = 3.2f, idleRollSpeed = 0.95f, turnRateDegPerSec = 145f,
        speedScale = 0.96f, hpScale = 1.08f, fireCadenceScale = 0.92f,
        weaponPattern = Enemy3DWeaponPattern.VALKYRIE_ROYAL_FAN,
        selectionWeight = 0.62f, minLevel = 2,
        turnAgility = 4.4f, bankResponsiveness = 5.4f, bankAccelGain = 0.070f, zSwoopAmplitude = 24f,
        evasionStrength = 0.45f, evasionCooldownSec = 3.20f, canDive = true, cohesionStrength = 0.22f
    ),
    // 20. GOLIATH CITADEL — Massive triple-nacelle charcoal-amber dreadnought cruiser
    Enemy3DModelSpec(
        modelId = Enemy3DModelId.GOLIATH_CITADEL,
        displayName = "Goliath Citadel",
        assetPath = "models/enemies/goliath_citadel.glb",
        category = EnemyCategory.MINI_BOSS,
        worldScale = 37f,
        hitbox3D = EnemyHitbox3D(39f, 16f, 0f, 18f, 34f, 43f),
        nozzles = listOf(
            Nozzle3DOffset(-0.78f, 0.02f, -1.04f, 0.14f),
            Nozzle3DOffset(0f, 0.02f, -0.98f, 0.15f),
            Nozzle3DOffset(0.78f, 0.02f, -1.04f, 0.14f)
        ),
        thrusterOuterColor = Color(0xFFF59E0B),
        thrusterInnerColor = Color(0xFFFEF08A),
        accentColor = Color(0xFFFBBF24),
        basePitchDeg = 8f, maxBankRollDeg = 22f, maxPitchDiveDeg = 12f,
        idleRollAmplitudeDeg = 2.2f, idleRollSpeed = 0.78f, turnRateDegPerSec = 112f,
        speedScale = 0.88f, hpScale = 1.18f, fireCadenceScale = 0.96f,
        weaponPattern = Enemy3DWeaponPattern.GOLIATH_CITADEL_SALVO,
        selectionWeight = 0.56f, minLevel = 2,
        turnAgility = 3.4f, bankResponsiveness = 4.2f, bankAccelGain = 0.056f, zSwoopAmplitude = 18f,
        evasionStrength = 0.15f, evasionCooldownSec = 4.80f, canDive = false, cohesionStrength = 0.18f
    )
)
