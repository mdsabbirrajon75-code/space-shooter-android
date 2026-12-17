package com.example.spaceshooter.game

import androidx.compose.ui.graphics.Color
import com.example.spaceshooter.audio.SoundEffect
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.data.repository.MissionSummary
import com.example.spaceshooter.data.storage.GameSettings
import com.example.spaceshooter.data.storage.PersistedProceduralState
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.bosses.BossAssetCatalog
import com.example.spaceshooter.game.bosses.BossEncounterController
import com.example.spaceshooter.game.bosses.BossEntity
import com.example.spaceshooter.game.bosses.BossLifecycleState
import com.example.spaceshooter.game.combat.AutoFireController
import com.example.spaceshooter.game.combat.CombatEvent
import com.example.spaceshooter.game.combat.CombatEventManager
import com.example.spaceshooter.game.combat.DamageResolver
import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.components.GameState
import com.example.spaceshooter.game.effects.BossEntranceTheme
import com.example.spaceshooter.game.effects.CombatEffectManager
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.enemies.EnemyCombatController
import com.example.spaceshooter.game.enemies.EnemyEntity
import com.example.spaceshooter.game.input.TouchControlConfig
import com.example.spaceshooter.game.input.TouchControlController
import com.example.spaceshooter.game.levels.LevelCatalog
import com.example.spaceshooter.game.levels.LevelDefinition
import com.example.spaceshooter.game.levels.ProceduralLevelGenerator
import com.example.spaceshooter.game.levels.SpecialSequenceType
import com.example.spaceshooter.game.levels.WaveFormation
import com.example.spaceshooter.game.levels.WaveStep
import com.example.spaceshooter.game.player.PlayerShipState
import com.example.spaceshooter.game.powerups.ActivePowerUp
import com.example.spaceshooter.game.powerups.PowerUpCatalog
import com.example.spaceshooter.game.powerups.PowerUpDefinition
import com.example.spaceshooter.game.powerups.PowerUpId
import com.example.spaceshooter.game.powerups.PowerUpManager
import com.example.spaceshooter.game.procedural.AdaptiveDifficultyController
import com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile
import com.example.spaceshooter.game.procedural.AdaptiveTelemetryTracker
import com.example.spaceshooter.game.procedural.LevelController
import com.example.spaceshooter.game.procedural.VisualEffectRegistry
import com.example.spaceshooter.game.procedural.XpEvolutionController
import com.example.spaceshooter.game.projectiles.ProjectileManager
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class HudSnapshot(
    val score: Long = 0L,
    val creditsEarned: Int = 0,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val shield: Float = 60f,
    val maxShield: Float = 60f,
    val lives: Int = 3,
    val sector: Int = 1,
    val sectorName: String = "CYGNUS PERIMETER",
    val stageIndex: Int = 1,
    val totalStages: Int = 3,
    val waveIndex: Int = 1,
    val totalWaves: Int = 6,
    val enemiesDefeated: Int = 0,
    val bossesDefeated: Int = 0,
    val powerUpsCollected: Int = 0,
    val scoreMultiplier: Int = 1,
    val activePowerUps: List<ActivePowerUp> = emptyList(),
    val bossName: String? = null,
    val bossHealth: Float = 0f,
    val bossMaxHealth: Float = 0f,
    val bossHealthRatio: Float = 0f,
    val bossPhase: Int = 1,
    val bannerMessage: String? = null,
    val isBossWarning: Boolean = false
)

class GameEngine(
    private val onPlaySound: (SoundEffect) -> Unit = {},
    private val onHapticPulse: () -> Unit = {},
    private val onStateTransition: (GameState) -> Unit = {},
    private val onMissionFinished: (MissionSummary) -> Unit = {}
) {
    val touchController = TouchControlController()
    val autoFireController = AutoFireController()
    val projectileManager = ProjectileManager()
    val enemyController = EnemyCombatController()
    val bossController = BossEncounterController()
    val powerUpManager = PowerUpManager()
    val effectManager = CombatEffectManager()
    val eventManager = CombatEventManager()
    val damageResolver = DamageResolver()
    val levelController = LevelController()
    val telemetryTracker = AdaptiveTelemetryTracker()

    var worldWidth: Float = 720f
        private set
    var worldHeight: Float = 1280f
        private set

    var player: PlayerShipState = PlayerShipState.fromProfile(
        PlayerProfileEntity(),
        CombatBalanceConfiguration.getShip(ShipId.AEGIS_V)
    )
        private set

    var currentLevel: LevelDefinition = LevelCatalog.forSector(1)
        private set

    var currentAdaptiveProfile: AdaptiveDifficultyProfile =
        AdaptiveDifficultyController.evaluate(1, PlayerProfileEntity())
        private set

    private var profile: PlayerProfileEntity = PlayerProfileEntity()
    private var settings: GameSettings = GameSettings()

    private var currentWaveIdx: Int = 0
    private var currentStageIdx: Int = 1
    private var lastDefeatedBossName: String? = null
    private var waveDelayTimer: Float = 0.8f
    private var bossSpawnPending: Boolean = false
    private var bossSpawnedThisSector: Boolean = false
    private var bossDefeatRewardGranted: Boolean = false
    private var victorySummaryEmitted: Boolean = false
    private var gameOverSummaryEmitted: Boolean = false
    private var lastVictorySummary: MissionSummary? = null
    private var nextMissionRunId: Long = 1L
    private var currentMissionRunId: Long = 0L
    private var bossWarningTimer: Float = 0f
    private var bannerTimer: Float = 0f
    private var bannerText: String? = null
    private var levelCompleteTimer: Float = 0f

    var score: Long = 0L
        private set
    var creditsEarned: Int = 0
        private set
    var enemiesDefeatedCount: Int = 0
        private set
    var bossesDefeatedCount: Int = 0
        private set
    var powerUpsCollectedCount: Int = 0
        private set
    var gameplayXpEarned: Long = 0L
        private set
    var wavesCompletedCount: Int = 0
        private set

    private var random = Random(System.currentTimeMillis())

    private var safeTopWorld: Float = 0f

    fun restoreProceduralState(state: PersistedProceduralState) {
        telemetryTracker.seedFromHistory(
            victories = state.recentVictories,
            failures = state.recentFailures,
            bossPerf = state.lastBossPerformance
        )
        if (state.patternMemorySerialized.isNotBlank()) {
            levelController.patternMemory.restore(state.patternMemorySerialized)
        }
    }

    fun exportProceduralState(): PersistedProceduralState = PersistedProceduralState(
        recentVictories = telemetryTracker.recentVictories,
        recentFailures = telemetryTracker.recentFailures,
        lastBossPerformance = telemetryTracker.lastBossPerformance,
        patternMemorySerialized = levelController.patternMemory.serialize()
    )

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
        touchController.config = touchController.config.copy(sensitivity = newSettings.touchSensitivity)
    }

    fun updateSafeInsets(
        topWorld: Float,
        bottomWorld: Float,
        leftWorld: Float,
        rightWorld: Float
    ) {
        safeTopWorld = topWorld.coerceAtLeast(0f)
        val horizPad = maxOf(34f, maxOf(leftWorld, rightWorld) + 28f)
        val topPad = maxOf(140f, safeTopWorld + 115f)
        val bottomPad = maxOf(52f, bottomWorld + 40f)
        touchController.config = touchController.config.copy(
            horizontalPadding = horizPad,
            topPadding = topPad,
            bottomPadding = bottomPad
        )
        clampPlayerToSafeBounds()
    }

    fun updateViewport(widthPx: Float, heightPx: Float) {
        if (widthPx <= 10f || heightPx <= 10f) return
        val portraitW = minOf(widthPx, heightPx)
        val portraitH = maxOf(widthPx, heightPx)
        val aspectHOverW = (portraitH / portraitW).coerceIn(1.33f, 2.75f)
        worldWidth = 720f
        worldHeight = 720f * aspectHOverW
        clampPlayerToSafeBounds()
    }

    private fun clampPlayerToSafeBounds() {
        val minX = touchController.config.horizontalPadding
        val maxX = (worldWidth - touchController.config.horizontalPadding).coerceAtLeast(minX)
        val minY = touchController.config.topPadding
        val maxY = (worldHeight - touchController.config.bottomPadding).coerceAtLeast(minY)
        val clampedX = player.x.coerceIn(minX, maxX)
        val clampedY = player.y.coerceIn(minY, maxY)
        if (clampedX != player.x || clampedY != player.y) {
            touchController.resetPosition(clampedX, clampedY)
            player.x = clampedX
            player.y = clampedY
        }
    }

    fun startNewMission(
        playerProfile: PlayerProfileEntity,
        gameSettings: GameSettings,
        startSector: Int = 1
    ) {
        profile = playerProfile
        updateSettings(gameSettings)
        val shipSpec = CombatBalanceConfiguration.getShip(ShipId.fromKey(playerProfile.selectedShipId))
        player = PlayerShipState.fromProfile(playerProfile, shipSpec)
        val startX = worldWidth * 0.5f
        val startY = worldHeight * 0.78f
        player.x = startX
        player.y = startY
        touchController.resetPosition(startX, startY)

        score = 0L
        creditsEarned = 0
        enemiesDefeatedCount = 0
        bossesDefeatedCount = 0
        powerUpsCollectedCount = 0
        gameplayXpEarned = 0L
        wavesCompletedCount = 0
        lastDefeatedBossName = null
        currentMissionRunId = nextMissionRunId++
        telemetryTracker.startMission()

        clearAllEntities()
        loadSector(startSector)
        autoFireController.reset()
    }

    fun advanceToNextSector() {
        touchController.onTouchCancelled()
        currentMissionRunId = nextMissionRunId++
        gameplayXpEarned = 0L
        wavesCompletedCount = 0
        telemetryTracker.startMission()
        clearAllEntities()
        loadSector(currentLevel.sectorNumber + 1)
        player.shield.recharge(player.shield.max * 0.5f)
        player.invulnerableTimer = 1.5f
        autoFireController.reset()
        onStateTransition(GameState.PLAYING)
    }

    fun cleanupMissionEntities() {
        touchController.onTouchCancelled()
        clearAllEntities()
        bossSpawnPending = false
        bossSpawnedThisSector = false
        bossWarningTimer = 0f
        bannerTimer = 0f
        bannerText = null
    }

    private fun clearAllEntities() {
        projectileManager.clearAll()
        enemyController.clear()
        bossController.clear()
        powerUpManager.clear()
        effectManager.clearCombatEffects()
        eventManager.clear()
    }

    private fun loadSector(sector: Int, runSeed: Long = ProceduralLevelGenerator.nextRunSeed(sector)) {
        val telemetry = telemetryTracker.snapshot(
            healthRatio = player.health.ratio,
            shieldRatio = player.shield.ratio,
            lives = player.lives,
            maxLives = player.maxLives
        )
        currentLevel = levelController.createLevel(
            sector = sector,
            profile = profile,
            telemetry = telemetry,
            visualQuality = settings.visualQuality,
            runSeed = runSeed
        )
        currentAdaptiveProfile = currentLevel.adaptiveDifficulty
            ?: AdaptiveDifficultyController.evaluate(sector, profile, telemetry)
        currentWaveIdx = 0
        currentStageIdx = currentLevel.waves.firstOrNull()?.stageNumber ?: 1
        lastDefeatedBossName = null
        waveDelayTimer = 0.9f
        bossSpawnPending = false
        bossSpawnedThisSector = false
        bossDefeatRewardGranted = false
        victorySummaryEmitted = false
        gameOverSummaryEmitted = false
        lastVictorySummary = null
        bossWarningTimer = 0f
        levelCompleteTimer = 0f
        showBanner("LEVEL ${sector.toString().padStart(2, '0')} • STAGE 1/${currentLevel.totalStages}", 2.6f)
    }

    fun stepMenuBackground(dt: Float) {
        effectManager.update(dt, worldHeight, scrollMultiplier = 0.6f)
    }

    fun stepDestructionEffects(dt: Float) {
        if (dt <= 0f) return
        val safeDt = dt.coerceAtMost(0.05f)
        effectManager.update(safeDt, worldHeight, scrollMultiplier = 0.45f)
    }

    fun stepGameplay(dt: Float, gameState: GameState): HudSnapshot {
        if (dt <= 0f) return buildHudSnapshot(gameState)
        val safeDt = dt.coerceAtMost(0.05f)

        if (gameState == GameState.LEVEL_COMPLETE) {
            effectManager.update(safeDt, worldHeight, 0.7f)
            levelCompleteTimer -= safeDt
            return buildHudSnapshot(gameState)
        }

        if (gameState != GameState.PLAYING && gameState != GameState.BOSS_ENCOUNTER) {
            return buildHudSnapshot(gameState)
        }

        telemetryTracker.step(safeDt)

        // 1. Background & Effects
        val scrollMult = if (powerUpManager.isActive(PowerUpId.OVERDRIVE_THRUST)) 1.35f else 1f
        effectManager.update(safeDt, worldHeight, scrollMult)
        if (bannerTimer > 0f) {
            bannerTimer -= safeDt
            if (bannerTimer <= 0f) bannerText = null
        }

        // 2. Player Movement via Touch Controller
        val overdriveMult = if (powerUpManager.isActive(PowerUpId.OVERDRIVE_THRUST)) 1.35f else 1f
        touchController.update(
            dt = safeDt,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            agilityMultiplier = player.agilityMultiplier * overdriveMult
        )
        player.x = touchController.shipX
        player.y = touchController.shipY
        player.bankAngleRatio = touchController.bankAngleRatio
        player.updateTimers(safeDt, powerUpManager.isActive(PowerUpId.SHIELD_RECHARGE))

        // 3. Auto-Fire Subsystem
        autoFireController.update(
            dt = safeDt,
            player = player,
            fireRateUpgradeLevel = profile.fireRateUpgradeLevel,
            weaponPowerUpgradeLevel = profile.weaponPowerUpgradeLevel,
            powerUpManager = powerUpManager,
            projectileManager = projectileManager,
            eventManager = eventManager
        )

        // 4. Power-ups & Magnet
        powerUpManager.update(
            dt = safeDt,
            playerX = player.x,
            playerY = player.y,
            magnetRadius = player.magnetRadius,
            worldHeight = worldHeight
        )

        // 5. Projectiles
        val timeScale = powerUpManager.enemyTimeScale()
        projectileManager.update(
            dt = safeDt,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            enemyTimeScale = timeScale,
            nearestEnemyProvider = { px, py ->
                bossController.activeBoss?.let { if (it.state.isCombatActive) it.x to it.y else null }
                    ?: enemyController.nearestEnemyPosition(px, py)
            }
        )

        // 6. Enemies & Wave Spawner
        enemyController.update(
            dt = safeDt,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            sector = currentLevel.sectorNumber,
            playerX = player.x,
            playerY = player.y,
            enemyTimeScale = timeScale,
            projectileManager = projectileManager,
            speedMultiplierOverride = currentAdaptiveProfile.enemySpeedMultiplier,
            fireRateMultiplierOverride = currentAdaptiveProfile.enemyFireRateMultiplier
        )

        updateWaveProgression(safeDt, gameState)

        // 7. Boss Encounter
        val bossRestingY = maxOf(215f, safeTopWorld + 175f)
        val bossWasEntering = bossController.activeBoss?.state == BossLifecycleState.ENTERING
        var transitionedToComplete = false
        bossController.update(
            dt = safeDt,
            worldWidth = worldWidth,
            playerX = player.x,
            playerY = player.y,
            enemyTimeScale = timeScale,
            projectileManager = projectileManager,
            eventManager = eventManager,
            restingY = bossRestingY,
            aggressionMultiplierOverride = currentAdaptiveProfile.bossAggressionMultiplier,
            onDefeatSequenceFinished = { defeatedBoss ->
                if (!bossDefeatRewardGranted) {
                    bossDefeatRewardGranted = true
                    transitionedToComplete = true
                    bossesDefeatedCount++
                    lastDefeatedBossName = defeatedBoss.archetype.bossName
                    telemetryTracker.recordMissionOutcome(
                        victory = true,
                        remainingHpRatio = player.health.ratio,
                        remainingLives = player.lives
                    )
                    onPlaySound(SoundEffect.LEVEL_CLEAR)
                    // Clear active projectiles, enemies, and pickups cleanly so no residual entities remain
                    projectileManager.clearAll()
                    enemyController.clear()
                    powerUpManager.clear()
                    bossController.clear()
                    bossSpawnPending = false
                    effectManager.spawnExplosion(
                        defeatedBoss.x,
                        defeatedBoss.y,
                        defeatedBoss.archetype.accentColor,
                        count = 46,
                        speedRange = 360f,
                        quality = settings.visualQuality
                    )
                    effectManager.spawnShockwave(defeatedBoss.x, defeatedBoss.y, 260f, Color(0xFF67E8F9), 0.7f)
                    eventManager.emit(CombatEvent.LevelCompleted(currentLevel.sectorNumber))
                    touchController.onTouchCancelled()
                    finishMissionAsVictory()
                    drainCombatEvents()
                    onStateTransition(GameState.LEVEL_COMPLETE)
                }
            }
        )
        if (transitionedToComplete) {
            return buildHudSnapshot(GameState.LEVEL_COMPLETE)
        }
        bossController.activeBoss?.let { boss ->
            if (bossWasEntering && boss.state.isCombatActive) {
                effectManager.triggerBossArrival(
                    x = boss.x,
                    y = boss.y,
                    sector = boss.sector,
                    quality = settings.visualQuality,
                    screenEffectsEnabled = settings.screenEffectsEnabled
                )
            }
        }

        // Boss defeat chain explosions while BossLifecycleState.DEFEATED plays out
        bossController.activeBoss?.let { boss ->
            if (boss.state == BossLifecycleState.DEFEATED && random.nextFloat() < 0.32f) {
                val ox = (random.nextFloat() - 0.5f) * boss.archetype.radius * 1.4f
                val oy = (random.nextFloat() - 0.5f) * boss.archetype.radius * 1.2f
                effectManager.spawnExplosion(
                    boss.x + ox,
                    boss.y + oy,
                    boss.archetype.accentColor,
                    count = 14,
                    speedRange = 240f,
                    quality = settings.visualQuality
                )
            }
        }

        // 8. Centralized Collision & Damage Resolution
        val outcome = damageResolver.resolveAll(
            player = player,
            projectileManager = projectileManager,
            enemyController = enemyController,
            bossController = bossController,
            powerUpManager = powerUpManager,
            eventManager = eventManager,
            sector = currentLevel.sectorNumber,
            onEnemyDefeatedDrop = { enemy -> maybeDropPowerUp(enemy) }
        )

        score += outcome.scoreGained
        creditsEarned += outcome.creditsGained
        enemiesDefeatedCount += outcome.enemiesDefeated
        gameplayXpEarned += outcome.activityXpGained
        if (outcome.enemiesDefeated > 0) {
            telemetryTracker.recordKills(outcome.enemiesDefeated)
        }
        if (outcome.damageTaken > 0f) {
            telemetryTracker.recordDamageTaken(
                damage = outcome.damageTaken,
                totalVitality = player.health.max + player.shield.max
            )
        }

        for (def in outcome.powerUpsCollected) {
            applyPowerUp(def)
        }

        if (outcome.playerLostLife) {
            telemetryTracker.recordLifeLost()
            projectileManager.clearEnemyProjectiles()
            effectManager.spawnShockwave(player.x, player.y, 180f, Color(0xFF38BDF8), 0.5f)
            showBanner("EMERGENCY RESTORE • ${player.lives} LIVES LEFT", 2.0f)
        }

        if (outcome.gameOver && !gameOverSummaryEmitted) {
            gameOverSummaryEmitted = true
            telemetryTracker.recordMissionOutcome(
                victory = false,
                remainingHpRatio = 0f,
                remainingLives = 0
            )
            touchController.onTouchCancelled()
            bossSpawnPending = false
            projectileManager.clearEnemyProjectiles()
            effectManager.spawnPlayerDestruction(
                x = player.x,
                y = player.y,
                quality = settings.visualQuality
            )
            effectManager.triggerShake(11f, 0.32f, settings.screenEffectsEnabled)
            onPlaySound(SoundEffect.EXPLOSION_BOSS)
            onHapticPulse()
            drainCombatEvents()
            onMissionFinished(
                MissionSummary(
                    score = score,
                    sectorReached = currentLevel.sectorNumber,
                    enemiesDefeated = enemiesDefeatedCount,
                    bossesDefeated = bossesDefeatedCount,
                    powerUpsCollected = powerUpsCollectedCount,
                    creditsEarned = creditsEarned,
                    shipId = player.spec.id,
                    victory = false,
                    missionRunId = currentMissionRunId,
                    gameplayXpEarned = gameplayXpEarned,
                    wavesCompleted = wavesCompletedCount,
                    includeActivityXp = true
                )
            )
            onStateTransition(GameState.GAME_OVER)
            return buildHudSnapshot(GameState.GAME_OVER)
        }

        drainCombatEvents()
        return buildHudSnapshot(gameState)
    }

    private fun recordWaveClearedAndRefreshAdaptive() {
        telemetryTracker.recordWaveCompleted()
        wavesCompletedCount++
        gameplayXpEarned += XpEvolutionController.xpForWaveCompleted(
            stageNumber = currentStageIdx,
            sectorNumber = currentLevel.sectorNumber
        )
        currentAdaptiveProfile = AdaptiveDifficultyController.evaluate(
            levelNumber = currentLevel.sectorNumber,
            profile = profile,
            telemetry = telemetryTracker.snapshot(
                healthRatio = player.health.ratio,
                shieldRatio = player.shield.ratio,
                lives = player.lives,
                maxLives = player.maxLives
            )
        )
    }

    private fun updateWaveProgression(dt: Float, gameState: GameState) {
        if (gameState == GameState.BOSS_ENCOUNTER) return

        if (bossSpawnPending) {
            bossWarningTimer -= dt
            if (bossWarningTimer <= 0f) {
                bossSpawnPending = false
                if (!bossSpawnedThisSector && bossController.activeBoss == null) {
                    bossSpawnedThisSector = true
                    val boss = bossController.spawnBoss(
                        archetype = currentLevel.bossArchetype,
                        sector = currentLevel.sectorNumber,
                        worldWidth = worldWidth,
                        healthMultiplierOverride = currentAdaptiveProfile.bossHealthMultiplier
                    )
                    showBanner("${boss.archetype.bossName} • ${boss.archetype.title}", 2.8f)
                    onStateTransition(GameState.BOSS_ENCOUNTER)
                }
            }
            return
        }

        if (currentWaveIdx < currentLevel.waves.size) {
            waveDelayTimer -= dt
            if (waveDelayTimer <= 0f && enemyController.enemies.size < 11) {
                if (currentWaveIdx > 0) {
                    recordWaveClearedAndRefreshAdaptive()
                }
                val wave = currentLevel.waves[currentWaveIdx]
                if (wave.stageNumber != currentStageIdx) {
                    currentStageIdx = wave.stageNumber
                    showBanner("STAGE $currentStageIdx / ${currentLevel.totalStages}", 2.1f)
                }
                spawnWave(wave)
                currentWaveIdx++
                waveDelayTimer = if (currentWaveIdx < currentLevel.waves.size) {
                    currentLevel.waves[currentWaveIdx].delaySec
                } else {
                    4.2f
                }
            }
        } else if (!bossSpawnedThisSector && enemyController.enemies.isEmpty() && bossController.activeBoss == null) {
            if (wavesCompletedCount < currentLevel.waves.size) {
                recordWaveClearedAndRefreshAdaptive()
            }
            bossSpawnPending = true
            bossWarningTimer = 2.4f
            onPlaySound(SoundEffect.BOSS_WARNING)
            val warningText = "LEVEL ${currentLevel.sectorNumber} — BOSS INCOMING"
            showBanner(warningText, 2.4f)
            val portalTheme = BossAssetCatalog.configFor(currentLevel.bossArchetype)?.entranceTheme
                ?: BossEntranceTheme.LEVEL1_CYBER_TITAN
            effectManager.startBossEntrance(
                x = worldWidth * 0.5f,
                y = maxOf(215f, safeTopWorld + 175f),
                sector = currentLevel.sectorNumber,
                quality = settings.visualQuality,
                themeOverride = portalTheme
            )
        }
    }

    private fun spawnWave(wave: WaveStep) {
        if (wave.specialEvent != SpecialSequenceType.NONE) {
            showBanner(wave.specialEvent.bannerText, 2.2f)
        }

        val categories = if (wave.waveCategories.isNotEmpty()) {
            wave.waveCategories
        } else {
            List(wave.count.coerceAtLeast(1)) { wave.enemyCategory }
        }
        val n = categories.size
        val leftEdge = 58f
        val rightEdge = (worldWidth - 58f).coerceAtLeast(leftEdge + 120f)
        val usableWidth = (rightEdge - leftEdge).coerceAtLeast(180f)
        val topBaseY = maxOf(172f, safeTopWorld + 132f)
        val maxSafeTargetY = (worldHeight * 0.38f).coerceAtLeast(topBaseY + 40f)
        val anchorX = (worldWidth * wave.anchorXRatio).coerceIn(leftEdge + 90f, rightEdge - 90f)

        for (i in 0 until n) {
            val cat = categories[i]
            val t = if (n <= 1) 0.5f else i.toFloat() / (n - 1).toFloat()
            val rawTarget: Pair<Float, Float> = when (wave.formation) {
                WaveFormation.LINE -> {
                    (leftEdge + usableWidth * t) to (topBaseY + (i % 2) * 16f)
                }
                WaveFormation.V_SHAPE -> {
                    val tx = anchorX + (t - 0.5f) * usableWidth * 0.78f
                    val ty = topBaseY + kotlin.math.abs(t - 0.5f) * 130f
                    tx to ty
                }
                WaveFormation.STAGGERED -> {
                    val tx = leftEdge + usableWidth * ((t + 0.14f * (i % 2)) % 1f)
                    val ty = topBaseY + (i % 2) * 62f + (i % 3) * 14f
                    tx to ty
                }
                WaveFormation.FLANK_PINCER -> {
                    val pairIdx = i / 2
                    val tx = if (i % 2 == 0) leftEdge + pairIdx * 56f else rightEdge - pairIdx * 56f
                    val ty = topBaseY + pairIdx * 46f
                    tx to ty
                }
                WaveFormation.DIAMOND -> {
                    val cy = topBaseY + 68f
                    val offsets = arrayOf(
                        0f to -54f,
                        -96f to 0f,
                        96f to 0f,
                        0f to 54f,
                        0f to 0f,
                        -58f to -28f,
                        58f to -28f,
                        -58f to 28f
                    )
                    val (ox, oy) = offsets[i % offsets.size]
                    (anchorX + ox) to (cy + oy)
                }
                WaveFormation.CIRCULAR -> {
                    val cy = topBaseY + 72f
                    val angle = i * ((Math.PI.toFloat() * 2f) / n.coerceAtLeast(1))
                    val tx = anchorX + cos(angle) * 116f
                    val ty = cy + sin(angle) * 58f
                    tx to ty
                }
                WaveFormation.MULTI_LANE -> {
                    val laneCount = 4
                    val lane = i % laneCount
                    val row = i / laneCount
                    val tx = leftEdge + usableWidth * ((lane + 0.5f) / laneCount.toFloat())
                    val ty = topBaseY + row * 68f
                    tx to ty
                }
                WaveFormation.MIXED_SQUAD -> {
                    val row = i / 3
                    val col = (i % 3) - 1
                    val tx = anchorX + col * 92f + (if (row % 2 == 1) 34f else 0f)
                    val ty = topBaseY + row * 64f
                    tx to ty
                }
            }

            val margin = maxOf(54f, cat.radius + 26f)
            val targetX = rawTarget.first.coerceIn(margin, (worldWidth - margin).coerceAtLeast(margin))
            val targetY = rawTarget.second.coerceIn(topBaseY, maxSafeTargetY)

            val sideDir = when {
                wave.formation == WaveFormation.FLANK_PINCER -> if (i % 2 == 0) -1 else 1
                wave.entryFromSide != 0 -> wave.entryFromSide
                else -> 0
            }
            val spawnX: Float
            val spawnY: Float
            if (sideDir != 0) {
                spawnX = if (sideDir < 0) -36f - (i / 2) * 28f else worldWidth + 36f + (i / 2) * 28f
                spawnY = (topBaseY - 44f + (i % 3) * 28f).coerceAtMost(worldHeight * 0.24f)
            } else {
                spawnX = targetX
                spawnY = -36f - (i % 3) * 42f - (targetY - topBaseY) * 0.35f
            }

            val assetId = wave.assetIds.getOrNull(i) ?: ""
            val resolvedAsset = if (assetId.isNotEmpty()) {
                levelController.enemyRegistry.get(assetId)
            } else {
                null
            } ?: levelController.enemyRegistry.defaultForCategory(cat)

            enemyController.spawnEnemy(
                category = cat,
                x = spawnX,
                y = spawnY,
                sector = currentLevel.sectorNumber,
                targetY = targetY,
                phaseOffset = i * 0.8f,
                stage = wave.stageNumber,
                movementPattern = wave.movementPattern,
                targetX = targetX,
                assetId = resolvedAsset.assetId,
                drawableResId = resolvedAsset.drawableResId,
                explosionEffectId = wave.explosionEffectId,
                model3dId = resolvedAsset.model3dId,
                healthMultiplierOverride = currentAdaptiveProfile.enemyHealthMultiplier,
                fireRateMultiplierOverride = currentAdaptiveProfile.enemyFireRateMultiplier
            )
        }

        if (wave.spawnEffectId.isNotEmpty()) {
            val spawnFx = VisualEffectRegistry.shared.get(wave.spawnEffectId)
            effectManager.spawnProceduralVisual(spawnFx, anchorX, topBaseY + 12f, settings.visualQuality)
        }

        repeat(wave.asteroidCount) { idx ->
            val ax = 60f + random.nextFloat() * (worldWidth - 120f)
            val avx = (random.nextFloat() - 0.5f) * 70f
            val avy = 115f + random.nextFloat() * 75f
            val radius = 18f + random.nextFloat() * 14f
            enemyController.spawnAsteroid(
                x = ax,
                y = -45f - idx * 65f,
                vx = avx,
                vy = avy,
                radius = radius,
                sector = currentLevel.sectorNumber
            )
        }
    }

    private fun maybeDropPowerUp(enemy: EnemyEntity) {
        val chance = when (enemy.category) {
            EnemyCategory.MINI_BOSS, EnemyCategory.SPECIAL -> 0.85f
            EnemyCategory.ELITE, EnemyCategory.ARMORED -> CombatBalanceConfiguration.ELITE_POWERUP_DROP_CHANCE
            else -> CombatBalanceConfiguration.BASE_POWERUP_DROP_CHANCE
        }
        if (random.nextFloat() <= chance) {
            val def = PowerUpCatalog.pickRandom(random.nextFloat())
            powerUpManager.spawnPickup(enemy.x, enemy.y, def)
        }
    }

    fun applyPowerUp(def: PowerUpDefinition) {
        powerUpsCollectedCount++
        powerUpManager.activate(def.id)
        onPlaySound(SoundEffect.POWERUP)
        effectManager.spawnPopup(player.x, player.y - 34f, def.displayName.uppercase(), def.color)
        effectManager.spawnShockwave(player.x, player.y, 75f, def.color, 0.35f)

        when (def.id) {
            PowerUpId.SHIELD_RECHARGE -> {
                player.shield.recharge(player.shield.max * 0.5f)
                eventManager.emit(CombatEvent.ShieldActivated)
            }
            PowerUpId.HULL_NANOBOTS -> {
                player.health.heal(35f)
            }
            PowerUpId.EXTRA_LIFE_CORE -> {
                if (player.lives < player.maxLives) {
                    player.lives++
                } else {
                    score += 500L * powerUpManager.scoreMultiplier()
                }
            }
            PowerUpId.EMP_SHOCKWAVE -> {
                projectileManager.clearEnemyProjectiles()
                for (enemy in enemyController.enemies) {
                    if (enemy.active) {
                        enemy.health.damage(75f)
                        enemy.damagedFlashTimer = 0.18f
                        if (!enemy.health.isAlive) {
                            enemy.active = false
                            enemiesDefeatedCount++
                            score += enemy.category.scoreReward
                            gameplayXpEarned += XpEvolutionController.xpForEnemyDefeat(
                                enemy.category,
                                currentLevel.sectorNumber
                            )
                        }
                    }
                }
                bossController.activeBoss?.let { boss ->
                    if (boss.state.isCombatActive) {
                        boss.health.damage(120f)
                        bossController.markBossDamaged(boss)
                        if (!boss.health.isAlive && bossController.markBossDefeated(boss)) {
                            if (!boss.rewardsGranted) {
                                boss.rewardsGranted = true
                                score += boss.archetype.scoreReward * powerUpManager.scoreMultiplier().toLong()
                                creditsEarned += (boss.archetype.creditReward * powerUpManager.creditMultiplier()).toInt()
                            }
                            eventManager.emit(
                                CombatEvent.EnemyDefeated(
                                    boss.x,
                                    boss.y,
                                    boss.archetype.scoreReward,
                                    isBoss = true,
                                    color = boss.archetype.primaryColor
                                )
                            )
                        }
                    }
                }
                effectManager.spawnShockwave(player.x, player.y, worldWidth * 0.55f, Color(0xFF67E8F9), 0.65f)
                effectManager.triggerEmpFlash(settings.screenEffectsEnabled)
                effectManager.triggerShake(10f, 0.28f, settings.screenEffectsEnabled)
                eventManager.emit(CombatEvent.EmpDetonated)
            }
            PowerUpId.NOVA_BURST -> {
                val bolts = 16
                for (i in 0 until bolts) {
                    val a = i * (Math.PI.toFloat() * 2f / bolts)
                    projectileManager.spawn(
                        fromPlayer = true,
                        x = player.x,
                        y = player.y,
                        vx = cos(a) * 760f,
                        vy = sin(a) * 760f,
                        radius = 7f,
                        damage = 38f,
                        style = ProjectileStyle.PLASMA_BOLT,
                        color = Color(0xFFFB7185)
                    )
                }
            }
            else -> Unit
        }
    }

    private fun drainCombatEvents() {
        eventManager.drain { ev ->
            when (ev) {
                is CombatEvent.PlayerFired -> {
                    onPlaySound(if (ev.isRail) SoundEffect.RAIL_LASER else SoundEffect.LASER)
                }
                is CombatEvent.EnemyDamaged -> {
                    effectManager.spawnExplosion(
                        ev.x,
                        ev.y,
                        ev.color,
                        count = 4,
                        speedRange = 110f,
                        quality = settings.visualQuality
                    )
                }
                is CombatEvent.EnemyDefeated -> {
                    onPlaySound(if (ev.isBoss) SoundEffect.EXPLOSION_BOSS else SoundEffect.EXPLOSION_SMALL)
                    effectManager.spawnExplosion(
                        ev.x,
                        ev.y,
                        ev.color,
                        count = if (ev.isBoss) 38 else 18,
                        speedRange = if (ev.isBoss) 320f else 190f,
                        quality = settings.visualQuality
                    )
                    if (!ev.isBoss && ev.explosionEffectId.isNotEmpty()) {
                        val procFx = VisualEffectRegistry.shared.get(ev.explosionEffectId)
                        effectManager.spawnProceduralVisual(procFx, ev.x, ev.y, settings.visualQuality)
                    }
                    if (ev.scoreAwarded > 0) {
                        effectManager.spawnPopup(ev.x, ev.y - 12f, "+${ev.scoreAwarded}", Color(0xFFFBBF24))
                    }
                    if (ev.isBoss) {
                        effectManager.triggerShake(14f, 0.45f, settings.screenEffectsEnabled)
                    }
                }
                is CombatEvent.PlayerDamaged -> {
                    if (ev.absorbedByShield) {
                        onPlaySound(SoundEffect.SHIELD_HIT)
                        effectManager.spawnShockwave(ev.x, ev.y, 48f, Color(0xFF38BDF8), 0.25f)
                    } else {
                        onPlaySound(SoundEffect.HULL_HIT)
                        onHapticPulse()
                        effectManager.triggerShake(9f, 0.22f, settings.screenEffectsEnabled)
                        effectManager.spawnExplosion(ev.x, ev.y, Color(0xFFEF4444), 10, 180f, settings.visualQuality)
                    }
                }
                CombatEvent.ShieldBroken -> {
                    onPlaySound(SoundEffect.SHIELD_BREAK)
                    showBanner("SHIELD DEPLETED!", 1.4f)
                }
                CombatEvent.ShieldActivated -> {
                    onPlaySound(SoundEffect.POWERUP)
                }
                is CombatEvent.PowerUpCollected -> {
                    // Already emitted popup & sound
                }
                is CombatEvent.BossPhaseChanged -> {
                    onPlaySound(SoundEffect.BOSS_WARNING)
                    bossController.activeBoss?.let { b ->
                        effectManager.spawnShockwave(b.x, b.y, 175f, b.archetype.accentColor, 0.55f)
                    }
                    effectManager.triggerShake(11f, 0.35f, settings.screenEffectsEnabled)
                    showBanner("${ev.bossName} — PHASE ${ev.phase}!", 2.2f)
                }
                is CombatEvent.LevelCompleted -> {
                    showBanner("SECTOR ${ev.sector} CLEARED!", 2.5f)
                }
                CombatEvent.EmpDetonated -> {
                    onPlaySound(SoundEffect.EMP_WAVE)
                }
            }
        }
    }

    fun finishMissionAsVictory(): MissionSummary {
        touchController.onTouchCancelled()
        lastVictorySummary?.let { return it }
        val summary = MissionSummary(
            score = score,
            sectorReached = currentLevel.sectorNumber,
            enemiesDefeated = enemiesDefeatedCount,
            bossesDefeated = bossesDefeatedCount,
            powerUpsCollected = powerUpsCollectedCount,
            creditsEarned = creditsEarned,
            shipId = player.spec.id,
            victory = true,
            bossName = lastDefeatedBossName ?: currentLevel.bossArchetype.bossName,
            firstClearCreditBonus = currentLevel.completionCreditBonus,
            missionRunId = currentMissionRunId,
            gameplayXpEarned = gameplayXpEarned,
            wavesCompleted = wavesCompletedCount,
            includeActivityXp = true
        )
        if (!victorySummaryEmitted) {
            victorySummaryEmitted = true
            lastVictorySummary = summary
            onMissionFinished(summary)
        }
        return summary
    }

    private fun showBanner(text: String, duration: Float) {
        bannerText = text
        bannerTimer = duration
    }

    fun buildHudSnapshot(gameState: GameState): HudSnapshot {
        val boss: BossEntity? = bossController.activeBoss
        val showBossBar = gameState == GameState.BOSS_ENCOUNTER &&
            boss != null &&
            boss.state != BossLifecycleState.NOT_SPAWNED &&
            boss.state != BossLifecycleState.DEFEATED
        return HudSnapshot(
            score = score,
            creditsEarned = creditsEarned,
            health = player.health.current,
            maxHealth = player.health.max,
            shield = player.shield.current,
            maxShield = player.shield.max,
            lives = player.lives,
            sector = currentLevel.sectorNumber,
            sectorName = currentLevel.sectorName,
            stageIndex = currentStageIdx,
            totalStages = currentLevel.totalStages,
            waveIndex = (currentWaveIdx + 1).coerceAtMost(currentLevel.waves.size),
            totalWaves = currentLevel.waves.size,
            enemiesDefeated = enemiesDefeatedCount,
            bossesDefeated = bossesDefeatedCount,
            powerUpsCollected = powerUpsCollectedCount,
            scoreMultiplier = powerUpManager.scoreMultiplier(),
            activePowerUps = powerUpManager.activeList(),
            bossName = if (showBossBar) boss.archetype.bossName else null,
            bossHealth = if (showBossBar) boss.health.current else 0f,
            bossMaxHealth = if (showBossBar) boss.health.max else 0f,
            bossHealthRatio = if (showBossBar) boss.health.ratio else 0f,
            bossPhase = boss?.phase ?: 1,
            bannerMessage = bannerText,
            isBossWarning = bossSpawnPending || gameState == GameState.BOSS_ENCOUNTER
        )
    }
}
