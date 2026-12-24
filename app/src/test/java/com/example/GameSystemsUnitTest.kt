package com.example

import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.PlayerXpSystem
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.data.storage.GameSettings
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.GameEngine
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.bosses.BossAssetCatalog
import com.example.spaceshooter.game.bosses.BossLifecycleState
import com.example.spaceshooter.game.components.GameState
import com.example.spaceshooter.game.enemies.EnemyBehaviorState
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.input.TouchControlController
import com.example.spaceshooter.game.levels.LevelCatalog
import com.example.spaceshooter.game.levels.MissionDifficulty
import com.example.spaceshooter.game.powerups.PowerUpCatalog
import com.example.spaceshooter.game.powerups.PowerUpId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSystemsUnitTest {

    @Test
    fun `touch controller moves smoothly and clamps within vertical screen bounds`() {
        val controller = TouchControlController()
        controller.resetPosition(360f, 1000f)

        // Touch down does not teleport
        controller.onTouchDown(1L)
        controller.update(0.016f, 720f, 1280f)
        assertEquals(360f, controller.shipX, 0.01f)
        assertEquals(1000f, controller.shipY, 0.01f)

        // Extreme drag stays clamped inside safe playable area
        controller.onTouchDrag(1L, 5000f, 5000f, 720f, 1280f)
        repeat(60) { controller.update(0.016f, 720f, 1280f) }
        assertTrue(controller.isWithinBounds(720f, 1280f))
        assertTrue(controller.shipX <= 720f - controller.config.horizontalPadding + 0.01f)
        assertTrue(controller.shipY <= 1280f - controller.config.bottomPadding + 0.01f)

        // Second pointer should be ignored while primary pointer is active
        val beforeX = controller.shipX
        controller.onTouchDrag(2L, -400f, 0f, 720f, 1280f)
        controller.update(0.016f, 720f, 1280f)
        assertEquals(beforeX, controller.shipX, 0.5f)

        // Touch cancellation clears active state
        controller.onTouchCancelled()
        assertFalse(controller.isActivelyTouching())
    }

    @Test
    fun `auto fire fires continuously during gameplay without button input`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings())
        repeat(20) {
            engine.stepGameplay(0.016f, GameState.PLAYING)
        }
        assertTrue(engine.projectileManager.activeCount(fromPlayer = true) > 0)
    }

    @Test
    fun `gameplay simulation does not advance when paused`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings())
        engine.stepGameplay(0.05f, GameState.PLAYING)
        val xBefore = engine.player.x
        engine.touchController.onTouchDown(1L)
        engine.touchController.onTouchDrag(1L, 200f, 0f, engine.worldWidth, engine.worldHeight)
        engine.stepGameplay(0.05f, GameState.PAUSED)
        assertEquals(xBefore, engine.player.x, 0.001f)
    }

    @Test
    fun `power ups activate stack and expire cleanly`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings())

        engine.applyPowerUp(PowerUpCatalog.get(PowerUpId.SCORE_MULTIPLIER_2X))
        assertEquals(2, engine.powerUpManager.scoreMultiplier())
        engine.applyPowerUp(PowerUpCatalog.get(PowerUpId.SCORE_MULTIPLIER_2X))
        assertEquals(3, engine.powerUpManager.scoreMultiplier())

        // Fast-forward beyond duration so multiplier expires back to 1x
        engine.powerUpManager.update(20f, engine.player.x, engine.player.y, 100f, 1280f)
        assertEquals(1, engine.powerUpManager.scoreMultiplier())

        // Instant power-ups: Nano-Repair & Extra Life
        engine.player.health.damage(50f)
        val hpBeforeHeal = engine.player.health.current
        engine.applyPowerUp(PowerUpCatalog.get(PowerUpId.HULL_NANOBOTS))
        assertTrue(engine.player.health.current > hpBeforeHeal)

        val livesBefore = engine.player.lives
        engine.applyPowerUp(PowerUpCatalog.get(PowerUpId.EXTRA_LIFE_CORE))
        assertEquals(livesBefore + 1, engine.player.lives)
    }

    @Test
    fun `shield absorbs damage before hull and triggers life loss when hull reaches zero`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings())
        engine.player.invulnerableTimer = 0f

        val initialShield = engine.player.shield.current
        val overflow = engine.player.shield.absorbDamage(30f)
        assertEquals(0f, overflow, 0.001f)
        assertEquals(initialShield - 30f, engine.player.shield.current, 0.001f)

        // Heavy damage breaks shield and spills into hull
        val spill = engine.player.shield.absorbDamage(200f)
        assertTrue(spill > 0f)
        assertFalse(engine.player.shield.isActive)
    }

    @Test
    fun `collision prevents duplicate hits from same piercing projectile`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings())
        val enemy = engine.enemyController.spawnEnemy(EnemyCategory.HEAVY, 360f, 220f, 1, 220f, 0f)
        val hpBefore = enemy.health.current

        engine.projectileManager.spawn(
            fromPlayer = true,
            x = 360f,
            y = 220f,
            vx = 0f,
            vy = -500f,
            radius = 8f,
            damage = 25f,
            style = com.example.spaceshooter.game.combat.ProjectileStyle.RAIL_LANCE,
            color = androidx.compose.ui.graphics.Color.Cyan,
            piercingCount = 2
        )

        engine.damageResolver.resolveAll(
            player = engine.player,
            projectileManager = engine.projectileManager,
            enemyController = engine.enemyController,
            bossController = engine.bossController,
            powerUpManager = engine.powerUpManager,
            eventManager = engine.eventManager,
            onEnemyDefeatedDrop = {}
        )
        val hpAfterFirst = enemy.health.current
        assertEquals(hpBefore - 25f, hpAfterFirst, 0.01f)

        // Resolving again while still overlapping should NOT apply damage twice
        engine.damageResolver.resolveAll(
            player = engine.player,
            projectileManager = engine.projectileManager,
            enemyController = engine.enemyController,
            bossController = engine.bossController,
            powerUpManager = engine.powerUpManager,
            eventManager = engine.eventManager,
            onEnemyDefeatedDrop = {}
        )
        assertEquals(hpAfterFirst, enemy.health.current, 0.01f)
    }

    @Test
    fun `boss battles spawn once stop attacking on defeat prevent duplicate rewards pause cleanly and clean up on exit`() {
        val engine = GameEngine()

        // Test Boss 1 (CYGNUS GUARDIAN) in Level 01 and Boss 2 (ORBITAL DESTROYER) in Level 02
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)
        assertEquals(BossLifecycleState.NOT_SPAWNED, engine.bossController.currentState)
        assertNull(engine.buildHudSnapshot(GameState.PLAYING).bossName)

        val boss1 = engine.bossController.spawnBoss(BossArchetype.CYGNUS_GUARDIAN, 1, 720f)
        assertEquals(BossLifecycleState.ENTERING, boss1.state)

        // Advance until boss reaches resting position -> ACTIVE
        repeat(60) {
            engine.bossController.update(0.05f, 720f, 360f, 980f, 1f, engine.projectileManager, engine.eventManager) {}
        }
        assertTrue(boss1.state.isCombatActive)
        val bossHud = engine.buildHudSnapshot(GameState.BOSS_ENCOUNTER)
        assertEquals("CYGNUS GUARDIAN", bossHud.bossName)
        assertEquals(BossArchetype.CYGNUS_GUARDIAN.baseHp, bossHud.bossMaxHealth, 0.01f)
        assertEquals(boss1.health.current, bossHud.bossHealth, 0.01f)
        assertNull(engine.buildHudSnapshot(GameState.PLAYING).bossName)

        // Pause freezes boss position & timers
        val xPaused = boss1.x
        val attackPaused = boss1.attackTimer
        engine.stepGameplay(0.05f, GameState.PAUSED)
        assertEquals(xPaused, boss1.x, 0.001f)
        assertEquals(attackPaused, boss1.attackTimer, 0.001f)

        // Damage triggers DAMAGED state and phase transitions
        assertEquals(1, boss1.phase)
        boss1.health.damage(boss1.health.max * 0.40f)
        engine.bossController.markBossDamaged(boss1)
        assertEquals(BossLifecycleState.DAMAGED, boss1.state)
        engine.bossController.update(0.12f, 720f, 360f, 980f, 1f, engine.projectileManager, engine.eventManager) {}
        assertEquals(2, boss1.phase)

        boss1.health.damage(boss1.health.max * 0.40f)
        engine.bossController.update(0.12f, 720f, 360f, 980f, 1f, engine.projectileManager, engine.eventManager) {}
        assertEquals(3, boss1.phase)

        // Mark defeated -> stops attacks & prevents duplicate defeat/rewards
        engine.projectileManager.clearEnemyProjectiles()
        assertTrue(engine.bossController.markBossDefeated(boss1))
        assertFalse(engine.bossController.markBossDefeated(boss1))
        assertEquals(BossLifecycleState.DEFEATED, boss1.state)
        engine.bossController.update(0.5f, 720f, 360f, 980f, 1f, engine.projectileManager, engine.eventManager) {}
        assertEquals(0, engine.projectileManager.activeCount(fromPlayer = false))

        // Cleanup on mission exit clears boss cleanly
        engine.cleanupMissionEntities()
        assertNull(engine.bossController.activeBoss)
        assertEquals(BossLifecycleState.NOT_SPAWNED, engine.bossController.currentState)

        // Verify Level 02 ORBITAL_DESTROYER is stronger than Boss 1 & plays full battle lifecycle
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 2)
        val boss2 = engine.bossController.spawnBoss(BossArchetype.ORBITAL_DESTROYER, 2, 720f)
        assertTrue(boss2.health.max > boss1.health.max)
        assertTrue(boss2.archetype.scoreReward > boss1.archetype.scoreReward)
        assertTrue(boss2.archetype.creditReward > boss1.archetype.creditReward)

        // Advance boss 2 past entry (~2s) and into active attack cycle (~1.25s) and verify it fires projectiles
        repeat(90) {
            engine.bossController.update(0.05f, 720f, 360f, 980f, 1f, engine.projectileManager, engine.eventManager) {}
        }
        assertTrue(engine.projectileManager.activeCount(fromPlayer = false) > 0)

        // Kill boss 2 with 2 simultaneous piercing shots -> reward must only be counted once
        boss2.health.damage(boss2.health.current - 5f)
        repeat(2) {
            engine.projectileManager.spawn(
                fromPlayer = true,
                x = boss2.x,
                y = boss2.y,
                vx = 0f,
                vy = -500f,
                radius = 12f,
                damage = 40f,
                style = com.example.spaceshooter.game.combat.ProjectileStyle.RAIL_LANCE,
                color = androidx.compose.ui.graphics.Color.Cyan
            )
        }
        val outcome = engine.damageResolver.resolveAll(
            player = engine.player,
            projectileManager = engine.projectileManager,
            enemyController = engine.enemyController,
            bossController = engine.bossController,
            powerUpManager = engine.powerUpManager,
            eventManager = engine.eventManager,
            onEnemyDefeatedDrop = {}
        )
        assertEquals(BossLifecycleState.DEFEATED, boss2.state)
        assertEquals(boss2.archetype.scoreReward.toLong(), outcome.scoreGained)
        assertEquals(boss2.archetype.creditReward, outcome.creditsGained)
    }

    @Test
    fun `touch controls remain responsive across stage transitions without pause or resume`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)

        // Simulate active finger drag during Stage 1 when transition to LEVEL_COMPLETE occurs
        engine.touchController.onTouchDown(10L)
        engine.touchController.onTouchDrag(10L, 120f, -40f, engine.worldWidth, engine.worldHeight)
        engine.stepGameplay(0.016f, GameState.PLAYING)

        // Advance to next sector (simulating stage transition without Pause/Resume)
        engine.advanceToNextSector()
        assertEquals(null, engine.touchController.currentPointerId)

        // New touch pointer ID (Compose monotonically increments pointer IDs) must bind and steer immediately
        val xBefore = engine.player.x
        engine.touchController.onTouchDown(11L)
        engine.touchController.onTouchDrag(11L, -180f, 0f, engine.worldWidth, engine.worldHeight)
        repeat(10) { engine.stepGameplay(0.016f, GameState.PLAYING) }
        assertTrue(engine.player.x < xBefore - 20f)
    }

    @Test
    fun `campaign levels 1 and 2 have 3 stages distinct bosses and player XP carries excess cleanly`() {
        val l1 = LevelCatalog.forSector(1)
        val l2 = LevelCatalog.forSector(2)

        assertEquals("CYGNUS PERIMETER", l1.sectorName)
        assertEquals(MissionDifficulty.EASY, l1.difficulty)
        assertEquals(3, l1.totalStages)
        assertEquals(BossArchetype.CYGNUS_GUARDIAN, l1.bossArchetype)
        assertEquals(100, l1.clearXpReward)
        assertEquals(50, l1.bossXpReward)

        assertEquals("ORBITAL FORTRESS", l2.sectorName)
        assertEquals(MissionDifficulty.NORMAL, l2.difficulty)
        assertEquals(3, l2.totalStages)
        assertEquals(BossArchetype.ORBITAL_DESTROYER, l2.bossArchetype)
        assertTrue(l2.bossArchetype.baseHp > l1.bossArchetype.baseHp)
        assertEquals(180, l2.clearXpReward)
        assertEquals(80, l2.bossXpReward)

        // Excess XP carries over when leveling up (150 XP -> Level 2 with 50/150 excess, 33%)
        val xpAfterL1 = PlayerXpSystem.calculateProgress(150L)
        assertEquals(2, xpAfterL1.level)
        assertEquals(50L, xpAfterL1.xpInCurrentLevel)
        assertEquals(150L, xpAfterL1.xpForNextLevel)
        assertEquals(100L, xpAfterL1.xpRemainingForNextLevel)
        assertEquals(33, xpAfterL1.progressPercent)

        // Stage 2/3 enemy spawning preserves identical stats and hitbox radius as Stage 1
        val controller = com.example.spaceshooter.game.enemies.EnemyCombatController()
        val s1 = controller.spawnEnemy(EnemyCategory.BASIC, 200f, 100f, 1, 200f, 0f, stage = 1)
        val s2 = controller.spawnEnemy(EnemyCategory.BASIC, 300f, 100f, 1, 200f, 0f, stage = 2)
        val s3 = controller.spawnEnemy(EnemyCategory.BASIC, 400f, 100f, 1, 200f, 0f, stage = 3)
        assertEquals(s1.health.max, s2.health.max, 0.001f)
        assertEquals(s1.health.max, s3.health.max, 0.001f)
        assertEquals(s1.category.radius, s2.category.radius, 0.001f)
        assertEquals(1, s1.stage)
        assertEquals(2, s2.stage)
        assertEquals(3, s3.stage)
    }

    @Test
    fun `player XP thresholds support multi-level jump carry-forward and stay independent of mission level`() {
        assertEquals(100L, PlayerXpSystem.xpRequiredForLevel(1))
        assertEquals(150L, PlayerXpSystem.xpRequiredForLevel(2))
        assertEquals(220L, PlayerXpSystem.xpRequiredForLevel(3))
        assertEquals(300L, PlayerXpSystem.xpRequiredForLevel(4))
        assertEquals(400L, PlayerXpSystem.xpRequiredForLevel(5))

        // Single 500 XP reward jumps Level 1 -> Level 4 (100 + 150 + 220 = 470 used, 30 carried over into 300)
        val multiJump = PlayerXpSystem.calculateProgress(500L)
        assertEquals(4, multiJump.level)
        assertEquals(30L, multiJump.xpInCurrentLevel)
        assertEquals(300L, multiJump.xpForNextLevel)
        assertEquals(270L, multiJump.xpRemainingForNextLevel)
        assertEquals(10, multiJump.progressPercent)

        // Player XP level 5 can be reached independently of Mission Level 1
        val level5Progress = PlayerXpSystem.calculateProgress(100L + 150L + 220L + 300L)
        assertEquals(5, level5Progress.level)
        assertEquals(0L, level5Progress.xpInCurrentLevel)
        assertEquals(400L, level5Progress.xpForNextLevel)
        assertEquals(1, LevelCatalog.forSector(1).sectorNumber)
    }

    @Test
    fun `level catalog supports sectors 1 through 6 and endless escalation`() {
        for (sector in 1..8) {
            val level = LevelCatalog.forSector(sector)
            assertEquals(sector, level.sectorNumber)
            assertTrue(level.waves.isNotEmpty())
            assertNotNull(level.bossArchetype)
        }
        assertTrue(CombatBalanceConfiguration.getShip(ShipId.AEGIS_V).unlockCost == 0)
        assertEquals(EnemyBehaviorState.ENTERING, EnemyBehaviorState.entries.first())
    }

    @Test
    fun `viewport scales dynamically to tall full-screen portrait and respects safe insets`() {
        val engine = GameEngine()

        // Standard 9:16 portrait screen
        engine.updateViewport(1080f, 1920f)
        assertTrue(engine.worldHeight > engine.worldWidth)
        assertEquals(720f, engine.worldWidth, 0.1f)
        assertEquals(1280f, engine.worldHeight, 0.1f)

        // Tall 20:9 modern phone (no half-screen letterboxing)
        engine.updateViewport(1080f, 2400f)
        assertTrue(engine.worldHeight > engine.worldWidth)
        assertEquals(720f, engine.worldWidth, 0.1f)
        assertEquals(1600f, engine.worldHeight, 0.1f)

        // Ultra-tall 21:9 phone
        engine.updateViewport(1080f, 2520f)
        assertEquals(720f, engine.worldWidth, 0.1f)
        assertEquals(1680f, engine.worldHeight, 0.1f)

        // Safe insets push playable top/bottom bounds inward for notches and navigation bars
        engine.updateSafeInsets(topWorld = 80f, bottomWorld = 64f, leftWorld = 12f, rightWorld = 12f)
        assertTrue(engine.touchController.config.topPadding >= 195f)
        assertTrue(engine.touchController.config.bottomPadding >= 104f)
        assertTrue(engine.touchController.config.horizontalPadding >= 40f)

        // Touch drag traverses full tall vertical play area within safe inset bounds
        engine.startNewMission(PlayerProfileEntity(), GameSettings())
        engine.touchController.onTouchDown(1L)
        engine.touchController.onTouchDrag(1L, 0f, -1500f, engine.worldWidth, engine.worldHeight)
        repeat(100) { engine.stepGameplay(0.016f, GameState.PLAYING) }
        assertTrue(engine.player.y < engine.worldHeight * 0.25f)
        assertTrue(engine.player.y >= engine.touchController.config.topPadding - 0.1f)
        assertTrue(engine.touchController.isWithinBounds(engine.worldWidth, engine.worldHeight))
    }

    @Test
    fun `boss defeat completion clears enemies and projectiles emits once and never auto-restarts`() {
        val transitions = mutableListOf<GameState>()
        val emittedSummaries = mutableListOf<com.example.spaceshooter.data.repository.MissionSummary>()
        lateinit var engine: GameEngine
        engine = GameEngine(
            onStateTransition = { transitions += it },
            onMissionFinished = { emittedSummaries += it }
        )

        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)
        engine.enemyController.spawnEnemy(EnemyCategory.BASIC, 200f, 220f, 1, 220f, 0f)
        engine.projectileManager.spawn(
            fromPlayer = false,
            x = 360f,
            y = 500f,
            vx = 0f,
            vy = 180f,
            radius = 6f,
            damage = 12f,
            style = com.example.spaceshooter.game.combat.ProjectileStyle.ENEMY_ORB,
            color = androidx.compose.ui.graphics.Color.Red
        )
        val boss = engine.bossController.spawnBoss(BossArchetype.CYGNUS_GUARDIAN, 1, engine.worldWidth)
        assertTrue(engine.bossController.markBossDefeated(boss))

        // Step past the 1.5s boss defeat explosion sequence into LEVEL_COMPLETE
        repeat(40) {
            if (!transitions.contains(GameState.LEVEL_COMPLETE)) {
                engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
            }
        }

        assertEquals(listOf(GameState.LEVEL_COMPLETE), transitions)
        assertEquals(1, emittedSummaries.size)
        assertTrue(emittedSummaries.first().missionRunId > 0L)
        assertEquals(220, emittedSummaries.first().firstClearCreditBonus)

        // All old enemies, bosses, and projectiles must be cleared cleanly
        assertTrue(engine.enemyController.enemies.isEmpty())
        assertEquals(0, engine.projectileManager.activeCount(fromPlayer = true))
        assertEquals(0, engine.projectileManager.activeCount(fromPlayer = false))
        assertNull(engine.bossController.activeBoss)

        // Calling finishMissionAsVictory again does NOT emit duplicate completion event
        engine.finishMissionAsVictory()
        assertEquals(1, emittedSummaries.size)

        // Stepping frames while in LEVEL_COMPLETE does NOT restart gameplay or spawn enemies
        repeat(60) { engine.stepGameplay(0.05f, GameState.LEVEL_COMPLETE) }
        assertEquals(listOf(GameState.LEVEL_COMPLETE), transitions)
        assertTrue(engine.enemyController.enemies.isEmpty())
        assertEquals(0, engine.projectileManager.activeCount(fromPlayer = true))
    }

    @Test
    fun `game over cancels touch input clears enemy projectiles and emits summary only once`() {
        val transitions = mutableListOf<GameState>()
        val emittedSummaries = mutableListOf<com.example.spaceshooter.data.repository.MissionSummary>()
        val engine = GameEngine(
            onStateTransition = { transitions += it },
            onMissionFinished = { emittedSummaries += it }
        )

        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)
        engine.player.lives = 1
        engine.player.invulnerableTimer = 0f
        engine.player.shield.absorbDamage(engine.player.shield.max)
        engine.player.health.damage(engine.player.health.max - 5f)
        engine.touchController.onTouchDown(1L)

        // Spawn lethal enemy projectile overlapping the player
        engine.projectileManager.spawn(
            fromPlayer = false,
            x = engine.player.x,
            y = engine.player.y,
            vx = 0f,
            vy = 0f,
            radius = 12f,
            damage = 40f,
            style = com.example.spaceshooter.game.combat.ProjectileStyle.ENEMY_ORB,
            color = androidx.compose.ui.graphics.Color.Red
        )
        // Plus another stray enemy projectile that should be cleared on game over
        engine.projectileManager.spawn(
            fromPlayer = false,
            x = 100f,
            y = 100f,
            vx = 0f,
            vy = 50f,
            radius = 6f,
            damage = 10f,
            style = com.example.spaceshooter.game.combat.ProjectileStyle.ENEMY_ORB,
            color = androidx.compose.ui.graphics.Color.Red
        )

        engine.stepGameplay(0.016f, GameState.PLAYING)
        assertEquals(listOf(GameState.GAME_OVER), transitions)
        assertEquals(1, emittedSummaries.size)
        assertFalse(emittedSummaries.first().victory)
        assertFalse(engine.touchController.isActivelyTouching())
        assertEquals(0, engine.projectileManager.activeCount(fromPlayer = false))

        // Additional steps cannot emit a second game over summary
        engine.stepGameplay(0.016f, GameState.PLAYING)
        assertEquals(1, emittedSummaries.size)
    }

    @Test
    fun `level 01 and level 02 progress through all 3 stages spawn unique boss once and enforce lives shield HP and scaling`() {
        val transitions = mutableListOf<GameState>()
        val summaries = mutableListOf<com.example.spaceshooter.data.repository.MissionSummary>()
        lateinit var engine: GameEngine
        engine = GameEngine(
            onStateTransition = { transitions += it },
            onMissionFinished = { summaries += it }
        )

        // LEVEL 01
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)
        var currentState = GameState.PLAYING
        val stagesObserved = mutableSetOf<Int>()
        var bossSpawnCountL1 = 0
        var lastBossRef: com.example.spaceshooter.game.bosses.BossEntity? = null

        var steps = 0
        while (bossSpawnCountL1 == 0 && steps++ < 1500) {
            // Clear enemies periodically to advance waves cleanly through Stage 1 -> 2 -> 3 -> Boss
            engine.enemyController.enemies.forEach { it.active = false }
            val hud = engine.stepGameplay(0.05f, currentState)
            stagesObserved.add(hud.stageIndex)
            if (transitions.lastOrNull() == GameState.BOSS_ENCOUNTER) {
                currentState = GameState.BOSS_ENCOUNTER
                bossSpawnCountL1++
                lastBossRef = engine.bossController.activeBoss
            }
        }
        assertEquals(setOf(1, 2, 3), stagesObserved)
        assertEquals(1, bossSpawnCountL1)
        assertEquals(BossArchetype.CYGNUS_GUARDIAN, lastBossRef?.archetype)

        // Shooting fires player projectiles automatically
        repeat(10) { engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER) }
        assertTrue(engine.projectileManager.activeCount(fromPlayer = true) > 0)

        // Verify HP, Shield, and Lives mechanics during combat
        engine.player.invulnerableTimer = 0f
        val startLives = engine.player.lives
        val initialShield = engine.player.shield.current
        engine.player.shield.absorbDamage(20f)
        assertEquals(initialShield - 20f, engine.player.shield.current, 0.01f)
        engine.player.shield.absorbDamage(500f)
        engine.player.health.damage(engine.player.health.max + 10f)
        // Simulate DamageResolver life loss handling via lethal projectile
        engine.player.health.reset()
        engine.player.health.damage(engine.player.health.max - 1f)
        engine.projectileManager.spawn(
            fromPlayer = false,
            x = engine.player.x,
            y = engine.player.y,
            vx = 0f,
            vy = 0f,
            radius = 12f,
            damage = 25f,
            style = com.example.spaceshooter.game.combat.ProjectileStyle.ENEMY_ORB,
            color = androidx.compose.ui.graphics.Color.Red
        )
        engine.stepGameplay(0.016f, GameState.BOSS_ENCOUNTER)
        assertEquals(startLives - 1, engine.player.lives)
        assertTrue(engine.player.health.isAlive)

        // Defeat Level 01 boss & verify single completion transition
        val activeL1Boss = engine.bossController.activeBoss!!
        assertTrue(engine.bossController.markBossDefeated(activeL1Boss))
        repeat(40) {
            if (transitions.lastOrNull() != GameState.LEVEL_COMPLETE) {
                engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
            }
        }
        assertEquals(GameState.LEVEL_COMPLETE, transitions.last())
        assertEquals(1, summaries.size)
        assertEquals(1, summaries.last().sectorReached)

        // LEVEL 02: higher difficulty scaling & stronger unique boss ORBITAL DESTROYER
        assertTrue(
            CombatBalanceConfiguration.enemyHealthMultiplier(2) >
                CombatBalanceConfiguration.enemyHealthMultiplier(1)
        )
        assertTrue(
            CombatBalanceConfiguration.enemySpeedMultiplier(2) >
                CombatBalanceConfiguration.enemySpeedMultiplier(1)
        )
        assertTrue(
            CombatBalanceConfiguration.enemyFireRateMultiplier(2) >
                CombatBalanceConfiguration.enemyFireRateMultiplier(1)
        )

        transitions.clear()
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 2)
        currentState = GameState.PLAYING
        val l2Stages = mutableSetOf<Int>()
        var bossSpawnCountL2 = 0
        steps = 0
        while (bossSpawnCountL2 == 0 && steps++ < 1500) {
            engine.enemyController.enemies.forEach { it.active = false }
            val hud = engine.stepGameplay(0.05f, currentState)
            l2Stages.add(hud.stageIndex)
            if (transitions.lastOrNull() == GameState.BOSS_ENCOUNTER) {
                currentState = GameState.BOSS_ENCOUNTER
                bossSpawnCountL2++
            }
        }
        assertEquals(setOf(1, 2, 3), l2Stages)
        assertEquals(1, bossSpawnCountL2)
        val activeL2Boss = engine.bossController.activeBoss!!
        assertEquals(BossArchetype.ORBITAL_DESTROYER, activeL2Boss.archetype)
        assertTrue(activeL2Boss.health.max > lastBossRef!!.health.max)

        assertTrue(engine.bossController.markBossDefeated(activeL2Boss))
        repeat(40) {
            if (transitions.lastOrNull() != GameState.LEVEL_COMPLETE) {
                engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
            }
        }
        assertEquals(GameState.LEVEL_COMPLETE, transitions.last())
        assertEquals(2, summaries.size)
        assertEquals(2, summaries.last().sectorReached)
    }

    @Test
    fun `player destruction spawns rotating metallic fragments and particles that dissolve cleanly`() {
        val manager = com.example.spaceshooter.game.effects.CombatEffectManager()
        manager.spawnPlayerDestruction(
            x = 360f,
            y = 900f,
            quality = com.example.spaceshooter.data.storage.VisualQuality.HIGH
        )

        val initialFragments = mutableListOf<Pair<Float, Float>>()
        val initialAngles = mutableListOf<Float>()
        manager.forEachActiveDebris { frag ->
            initialFragments += frag.x to frag.y
            initialAngles += frag.angle
        }
        assertTrue("Expected metallic debris fragments on destruction", initialFragments.size >= 10)

        var activeGlows = 0
        manager.forEachActiveGlowBurst { activeGlows++ }
        assertEquals(1, activeGlows)

        var activeParticles = 0
        manager.forEachActiveParticle { activeParticles++ }
        assertTrue("Expected energy particles on destruction", activeParticles >= 20)

        // Advance simulation a short step -> fragments separate outward and rotate
        repeat(10) { manager.update(0.02f, worldHeight = 1280f, scrollMultiplier = 0.45f) }
        var movedAndRotatedCount = 0
        var idx = 0
        manager.forEachActiveDebris { frag ->
            if (idx < initialFragments.size) {
                val (ix, iy) = initialFragments[idx]
                val ia = initialAngles[idx]
                val distMoved = kotlin.math.hypot((frag.x - ix).toDouble(), (frag.y - iy).toDouble())
                if (distMoved > 5.0 && kotlin.math.abs(frag.angle - ia) > 5f) {
                    movedAndRotatedCount++
                }
            }
            idx++
        }
        assertTrue("Fragments must separate outward and rotate", movedAndRotatedCount >= 8)

        // Advance past maximum fragment & particle lifetime -> everything disappears cleanly
        repeat(80) { manager.update(0.025f, worldHeight = 1280f, scrollMultiplier = 0.45f) }
        var remainingDebris = 0
        var remainingParticles = 0
        var remainingGlows = 0
        manager.forEachActiveDebris { remainingDebris++ }
        manager.forEachActiveParticle { remainingParticles++ }
        manager.forEachActiveGlowBurst { remainingGlows++ }
        assertEquals(0, remainingDebris)
        assertEquals(0, remainingParticles)
        assertEquals(0, remainingGlows)
    }

    @Test
    fun `level 1 and level 2 trigger distinct boss warning portals arrival shockwaves flashes and cleanup`() {
        val transitions = mutableListOf<GameState>()
        lateinit var engine: GameEngine
        engine = GameEngine(onStateTransition = { transitions += it })

        // LEVEL 1: Blue/cyan Cyber Titan entrance -> arrival -> fade into combat
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)
        var currentState = GameState.PLAYING
        var warningBannerSeen = false
        var steps = 0
        while (currentState != GameState.BOSS_ENCOUNTER && steps++ < 1500) {
            engine.enemyController.enemies.forEach { it.active = false }
            val hud = engine.stepGameplay(0.05f, currentState)
            if (hud.bannerMessage == "LEVEL 1 — BOSS INCOMING") {
                warningBannerSeen = true
                assertTrue(engine.effectManager.bossEntrance.active)
                assertEquals(
                    com.example.spaceshooter.game.effects.BossEntranceTheme.LEVEL1_CYBER_TITAN,
                    engine.effectManager.bossEntrance.theme
                )
            }
            if (transitions.lastOrNull() == GameState.BOSS_ENCOUNTER) {
                currentState = GameState.BOSS_ENCOUNTER
            }
        }
        assertTrue("Expected LEVEL 1 — BOSS INCOMING warning", warningBannerSeen)
        assertEquals(BossLifecycleState.ENTERING, engine.bossController.activeBoss?.state)
        assertTrue(engine.effectManager.bossEntrance.active)
        assertFalse(engine.effectManager.bossEntrance.fadingOut)

        // Advance through Boss entry until ACTIVE combat begins -> cyan shockwaves + blue flash + portal fadeout
        var activeSteps = 0
        while (engine.bossController.activeBoss?.state == BossLifecycleState.ENTERING && activeSteps++ < 120) {
            engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
        }
        assertTrue(engine.bossController.activeBoss?.state?.isCombatActive == true)
        assertTrue(engine.effectManager.bossEntrance.arrivalTriggered)
        assertTrue(engine.effectManager.bossEntrance.fadingOut)
        assertTrue(engine.effectManager.portalFlashAlpha > 0.1f)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF38BDF8), engine.effectManager.portalFlashColor)

        // Portal fades out naturally after arrival
        repeat(25) { engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER) }
        assertFalse(engine.effectManager.bossEntrance.active)
        assertEquals(0f, engine.effectManager.portalFlashAlpha, 0.001f)

        // LEVEL 2: Red/purple Void Emperor dimensional portal -> arrival -> fade into combat
        transitions.clear()
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 2)
        currentState = GameState.PLAYING
        var warningBannerL2Seen = false
        steps = 0
        while (currentState != GameState.BOSS_ENCOUNTER && steps++ < 1500) {
            engine.enemyController.enemies.forEach { it.active = false }
            val hud = engine.stepGameplay(0.05f, currentState)
            if (hud.bannerMessage == "LEVEL 2 — BOSS INCOMING") {
                warningBannerL2Seen = true
                assertTrue(engine.effectManager.bossEntrance.active)
                assertEquals(
                    com.example.spaceshooter.game.effects.BossEntranceTheme.LEVEL2_VOID_EMPEROR,
                    engine.effectManager.bossEntrance.theme
                )
            }
            if (transitions.lastOrNull() == GameState.BOSS_ENCOUNTER) {
                currentState = GameState.BOSS_ENCOUNTER
            }
        }
        assertTrue("Expected LEVEL 2 — BOSS INCOMING warning", warningBannerL2Seen)
        assertEquals(BossArchetype.ORBITAL_DESTROYER, engine.bossController.activeBoss?.archetype)

        activeSteps = 0
        while (engine.bossController.activeBoss?.state == BossLifecycleState.ENTERING && activeSteps++ < 120) {
            engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
        }
        assertTrue(engine.bossController.activeBoss?.state?.isCombatActive == true)
        assertTrue(engine.effectManager.bossEntrance.arrivalTriggered)
        assertTrue(engine.effectManager.portalFlashAlpha > 0.2f)
        assertEquals(androidx.compose.ui.graphics.Color(0xFFA855F7), engine.effectManager.portalFlashColor)

        // Cleanup mid-portal resets entrance state cleanly
        engine.cleanupMissionEntities()
        assertFalse(engine.effectManager.bossEntrance.active)
        assertEquals(0f, engine.effectManager.portalFlashAlpha, 0.001f)
    }

    @Test
    fun `procedural endless generator supports levels 1 2 3 100 1000 and 10000 plus without caps`() {
        val sampleLevels = listOf(1, 2, 3, 25, 100, 1000, 10_000, 100_000)
        for (sector in sampleLevels) {
            assertTrue("Sector $sector must allow advancing to next level", LevelCatalog.hasNextCampaignLevel(sector))
            val level = LevelCatalog.forSector(sector)
            assertEquals(sector, level.sectorNumber)
            assertTrue("Sector $sector must have name", level.sectorName.isNotBlank())
            assertTrue("Sector $sector must have 3..4 stages", level.totalStages in 3..4)
            assertTrue("Sector $sector must have at least 6 waves", level.waves.size >= 6)
            assertTrue("Sector $sector must select a valid textured boss",
                BossAssetCatalog.hasCustomSprite(level.bossArchetype)
            )
            assertTrue(level.clearXpReward > 0)
            assertTrue(level.bossXpReward > 0)
            assertTrue(level.completionCreditBonus > 0)
            assertTrue(level.waves.all { it.stageNumber in 1..level.totalStages })
            assertTrue(level.waves.all { it.waveCategories.isNotEmpty() && it.count == it.waveCategories.size })
        }
    }

    @Test
    fun `replaying levels produces fresh procedural wave variations and covers all 7 enemy categories and 8 formations`() {
        // Replaying Level 1 across multiple runs yields distinct procedural wave arrangements
        val l1Signatures = (1..8).map {
            val def = LevelCatalog.forSector(1)
            def.waves.joinToString("|") { w ->
                "${w.formation.name}:${w.movementPattern.name}:${w.waveCategories.joinToString(",")}:${w.entryFromSide}"
            }
        }.toSet()
        assertTrue("Replaying Level 1 should produce varied wave configurations across runs", l1Signatures.size >= 4)

        // Across high procedural levels, all 7 enemy categories, all 8 wave formations, and all movement patterns appear
        val observedCategories = mutableSetOf<EnemyCategory>()
        val observedFormations = mutableSetOf<com.example.spaceshooter.game.levels.WaveFormation>()
        val observedPatterns = mutableSetOf<com.example.spaceshooter.game.enemies.EnemyMovementPattern>()
        val observedBosses = mutableSetOf<BossArchetype>()
        var mixedWaveCount = 0

        for (sector in 1..60) {
            val def = LevelCatalog.forSector(sector)
            observedBosses += def.bossArchetype
            for (wave in def.waves) {
                observedCategories.addAll(wave.waveCategories)
                observedFormations += wave.formation
                observedPatterns += wave.movementPattern
                if (wave.waveCategories.toSet().size >= 2) {
                    mixedWaveCount++
                }
            }
        }

        assertEquals(EnemyCategory.entries.toSet(), observedCategories)
        assertEquals(com.example.spaceshooter.game.levels.WaveFormation.entries.toSet(), observedFormations)
        assertTrue("Expected procedural mixed enemy waves", mixedWaveCount >= 20)
        assertTrue("Expected multiple movement patterns", observedPatterns.size >= 5)
        assertEquals(BossAssetCatalog.texturedArchetypes.toSet(), observedBosses)
    }

    @Test
    fun `gradual difficulty scaling increases smoothly and stays bounded at level 10000`() {
        val tiers = listOf(1, 2, 5, 25, 100, 1000, 10_000)
        val enemyHp = tiers.map { CombatBalanceConfiguration.enemyHealthMultiplier(it) }
        val enemySpd = tiers.map { CombatBalanceConfiguration.enemySpeedMultiplier(it) }
        val enemyFire = tiers.map { CombatBalanceConfiguration.enemyFireRateMultiplier(it) }
        val bossHp = tiers.map { CombatBalanceConfiguration.bossHealthMultiplier(it) }
        val bossAggro = tiers.map { CombatBalanceConfiguration.bossAggressionMultiplier(it) }

        for (i in 1 until tiers.size) {
            assertTrue("Enemy HP must scale non-decreasingly", enemyHp[i] >= enemyHp[i - 1])
            assertTrue("Enemy speed must scale non-decreasingly", enemySpd[i] >= enemySpd[i - 1])
            assertTrue("Enemy fire rate must scale non-decreasingly", enemyFire[i] >= enemyFire[i - 1])
            assertTrue("Boss HP must scale non-decreasingly", bossHp[i] >= bossHp[i - 1])
            assertTrue("Boss aggression must scale non-decreasingly", bossAggro[i] >= bossAggro[i - 1])
        }

        // Bounded diminishing-returns caps keep Level 10,000 playable and fair
        assertTrue(enemyHp.last() <= 22.01f)
        assertTrue(enemySpd.last() <= 1.71f)
        assertTrue(enemyFire.last() <= 2.16f)
        assertTrue(bossHp.last() <= 24.01f)
        assertTrue(bossAggro.last() <= 1.63f)

        // Level 3+ Bosses spawn stronger than Level 2 Boss
        val engine = GameEngine()
        val l2Boss = engine.bossController.spawnBoss(BossArchetype.ORBITAL_DESTROYER, 2, 720f)
        engine.bossController.clear()
        val l3Boss = engine.bossController.spawnBoss(BossArchetype.CYGNUS_GUARDIAN, 3, 720f)
        engine.bossController.clear()
        val l100Boss = engine.bossController.spawnBoss(BossArchetype.ORBITAL_DESTROYER, 100, 720f)
        assertTrue("Level 3 Boss must exceed Level 2 Boss HP", l3Boss.health.max > l2Boss.health.max)
        assertTrue("Level 100 Boss must exceed Level 3 Boss HP", l100Boss.health.max > l3Boss.health.max)
    }

    @Test
    fun `procedural waves spawn safely away from player and engine advances levels 1 through 4 and 100 plus cleanly`() {
        val transitions = mutableListOf<GameState>()
        lateinit var engine: GameEngine
        engine = GameEngine(onStateTransition = { transitions += it })

        // Verify all 8 formations keep enemies in upper combat zone safely clear of player ship
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 12)
        val playerStartY = engine.player.y
        repeat(600) {
            val hud = engine.stepGameplay(0.05f, GameState.PLAYING)
            for (e in engine.enemyController.enemies) {
                assertTrue("Enemy X (${e.x}) must remain finite", e.x.isFinite())
                assertTrue("Enemy Y (${e.y}) must remain finite", e.y.isFinite())
                assertTrue("Newly spawned enemy targetY must stay well above player start", e.targetY < playerStartY - 220f)
            }
            if (transitions.lastOrNull() == GameState.BOSS_ENCOUNTER) {
                return@repeat
            }
            // Clear stalled enemies every 25 steps so all waves cycle
            if (it % 25 == 24) {
                engine.enemyController.enemies.forEach { en -> en.active = false }
            }
            assertTrue(hud.sector == 12)
        }

        // Advance cleanly from Level 2 -> 3 -> 4 and Level 100 -> 101
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 2)
        assertEquals(2, engine.currentLevel.sectorNumber)
        engine.advanceToNextSector()
        assertEquals(3, engine.currentLevel.sectorNumber)
        engine.advanceToNextSector()
        assertEquals(4, engine.currentLevel.sectorNumber)

        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 100)
        assertEquals(100, engine.currentLevel.sectorNumber)
        engine.advanceToNextSector()
        assertEquals(101, engine.currentLevel.sectorNumber)
        assertTrue(engine.currentLevel.waves.isNotEmpty())
    }

    @Test
    fun `level range codec and player profile handle 10000 plus endless levels compactly and safely`() {
        var encoded = ""
        for (lvl in 1..10_000) {
            encoded = com.example.spaceshooter.data.storage.LevelRangeCodec.add(encoded, lvl)
        }
        assertEquals("1-10000", encoded)
        assertEquals("1,2", com.example.spaceshooter.data.storage.LevelRangeCodec.add("1", 2))

        val highProfile = PlayerProfileEntity(
            clearedLevelIds = "1-10000",
            defeatedBossLevelIds = "1-10000",
            unlockedLevelIds = "1-10001",
            highestSector = 10_000
        )
        assertTrue(highProfile.isLevelCleared(1))
        assertTrue(highProfile.isLevelCleared(10_000))
        assertFalse(highProfile.isLevelCleared(10_001))
        assertTrue(highProfile.isLevelUnlocked(10_001))
        assertFalse(highProfile.isLevelUnlocked(10_002))
        assertEquals(10_000, highProfile.highestClearedLevel())
        assertEquals(10_001, highProfile.highestUnlockedLevel())

        val nextProfile = highProfile
            .withLevelCleared(10_001)
            .withBossDefeatedForLevel(10_001)
            .withLevelsUnlocked(10_002)
            .withUpdatedLevelBestScore(10_001, 555_000L)
        assertTrue(nextProfile.isLevelCleared(10_001))
        assertTrue(nextProfile.isLevelUnlocked(10_002))
        assertEquals(555_000L, nextProfile.bestScoreForLevel(10_001))
        assertEquals(10_002, nextProfile.highestUnlockedLevel())
    }

    @Test
    fun `enemy asset registry supports 10500 plus assets without loading all and selects varied bounded rosters`() {
        val registry = com.example.spaceshooter.game.procedural.EnemyAssetRegistry(registerDefaults = true)
        val bulkSynthetic = (1..10_500).map { idx ->
            val cat = EnemyCategory.entries[idx % EnemyCategory.entries.size]
            com.example.spaceshooter.game.procedural.EnemyAssetDefinition(
                assetId = "synth_enemy_$idx",
                displayName = "Phantom Unit $idx",
                category = cat,
                textureKey = "img_enemy_${cat.name.lowercase()}",
                drawableResId = null,
                rarity = com.example.spaceshooter.game.procedural.AssetRarity.entries[
                    idx % com.example.spaceshooter.game.procedural.AssetRarity.entries.size
                ],
                selectionWeight = 0.8f + (idx % 5) * 0.1f,
                minLevel = if (cat == EnemyCategory.MINI_BOSS) 2 else 1,
                performanceTier = com.example.spaceshooter.game.procedural.PerformanceTier.entries[
                    idx % com.example.spaceshooter.game.procedural.PerformanceTier.entries.size
                ]
            )
        }
        registry.registerBulk(bulkSynthetic)
        assertTrue("Expected >= 10507 assets in registry", registry.size() >= 10_507)

        val memory = com.example.spaceshooter.game.procedural.PatternMemoryEngine()
        val selector = com.example.spaceshooter.game.procedural.EnemySelectionEngine(registry)
        val controller = com.example.spaceshooter.game.procedural.LevelController(
            enemyRegistry = registry,
            patternMemory = memory
        )

        val rosters = (1..6).map { runIdx ->
            val lvl = controller.createLevel(
                sector = runIdx + 2,
                profile = PlayerProfileEntity(),
                runSeed = 1000L + runIdx * 97L
            )
            assertTrue("Mission roster must stay compact (<= 12)", lvl.activeEnemyAssets.size in 1..12)
            lvl.activeEnemyAssets.map { it.assetId }.toSet()
        }
        // Multiple missions from 10,500+ pool should pick distinct subsets without stalling or repeating identically
        assertTrue(rosters.distinct().size >= 5)

        // Direct selector respects performance tier & minLevel
        val adaptiveL1 = com.example.spaceshooter.game.procedural.AdaptiveDifficultyController.evaluate(
            1,
            PlayerProfileEntity()
        )
        val lowTierL1 = selector.selectMissionRoster(
            levelNumber = 1,
            adaptiveDifficulty = adaptiveL1,
            patternMemory = memory,
            rng = kotlin.random.Random(42L),
            maxPerformanceTier = com.example.spaceshooter.game.procedural.PerformanceTier.LOW
        )
        assertTrue(lowTierL1.none { it.category == EnemyCategory.MINI_BOSS })
    }

    @Test
    fun `pattern memory lowers repeat weights without permanently excluding and survives corrupt serialization`() {
        val memory = com.example.spaceshooter.game.procedural.PatternMemoryEngine()
        val freshWeight = memory.weightMultiplierFor(
            com.example.spaceshooter.game.procedural.PatternMemoryEngine.Channel.FORMATION,
            "V_SHAPE"
        )
        memory.record(com.example.spaceshooter.game.procedural.PatternMemoryEngine.Channel.FORMATION, "V_SHAPE")
        assertTrue(memory.wasImmediateLast(com.example.spaceshooter.game.procedural.PatternMemoryEngine.Channel.FORMATION, "V_SHAPE"))
        val immediateRepeatWeight = memory.weightMultiplierFor(
            com.example.spaceshooter.game.procedural.PatternMemoryEngine.Channel.FORMATION,
            "V_SHAPE"
        )
        assertTrue("Immediate repeat weight must drop significantly", immediateRepeatWeight < freshWeight)
        assertTrue("Asset/pattern must never be permanently excluded (weight > 0)", immediateRepeatWeight > 0f)

        val serialized = memory.serialize()
        val restored = com.example.spaceshooter.game.procedural.PatternMemoryEngine()
        restored.restore(serialized)
        assertTrue(restored.wasImmediateLast(com.example.spaceshooter.game.procedural.PatternMemoryEngine.Channel.FORMATION, "V_SHAPE"))

        // Corrupt strings never crash and safely keep valid state
        restored.restore(null)
        restored.restore("BROKEN_CHANNEL=abc;FORMATION=;!!@#\$%^&*()")
        assertTrue(restored.weightMultiplierFor(com.example.spaceshooter.game.procedural.PatternMemoryEngine.Channel.FORMATION, "V_SHAPE") > 0f)
    }

    @Test
    fun `adaptive difficulty responds to 11 telemetry signals respects bounds and adapts fairly at extreme levels`() {
        val skilledUpgradedProfile = PlayerProfileEntity(
            xp = 50_000L,
            selectedShipId = ShipId.ECLIPSE_WRAITH.storageKey,
            weaponPowerUpgradeLevel = 6,
            fireRateUpgradeLevel = 6,
            hullUpgradeLevel = 5,
            shieldUpgradeLevel = 5
        )
        val skilledTelemetry = com.example.spaceshooter.game.procedural.PlayerPerformanceTelemetry(
            currentHealthRatio = 1.0f,
            currentShieldRatio = 1.0f,
            livesRemaining = 5,
            maxLives = 5,
            recentDamageRatio = 0.0f,
            enemyEliminationSpeedPerSec = 1.8f,
            averageWaveCompletionTimeSec = 3.5f,
            survivalTimeSec = 70f,
            recentVictories = 6,
            recentFailures = 0,
            lastBossPerformance = 0.95f
        )

        val strugglingProfile = PlayerProfileEntity(xp = 0L)
        val strugglingTelemetry = com.example.spaceshooter.game.procedural.PlayerPerformanceTelemetry(
            currentHealthRatio = 0.22f,
            currentShieldRatio = 0.0f,
            livesRemaining = 1,
            maxLives = 3,
            recentDamageRatio = 1.5f,
            enemyEliminationSpeedPerSec = 0.15f,
            averageWaveCompletionTimeSec = 18.0f,
            survivalTimeSec = 5f,
            recentVictories = 0,
            recentFailures = 5,
            lastBossPerformance = 0.20f
        )

        val hardEval = com.example.spaceshooter.game.procedural.AdaptiveDifficultyController.evaluate(
            levelNumber = 5,
            profile = skilledUpgradedProfile,
            telemetry = skilledTelemetry
        )
        val softEval = com.example.spaceshooter.game.procedural.AdaptiveDifficultyController.evaluate(
            levelNumber = 5,
            profile = strugglingProfile,
            telemetry = strugglingTelemetry
        )

        assertTrue("Struggling player must receive lower skillRating", softEval.skillRating < hardEval.skillRating)
        assertTrue("Struggling player must face lower enemy HP multiplier", softEval.enemyHealthMultiplier < hardEval.enemyHealthMultiplier)
        assertTrue("Struggling player must receive calmer enemy fire rate", softEval.enemyFireRateMultiplier < hardEval.enemyFireRateMultiplier)
        assertTrue("Struggling player must receive more spawn breathing room", softEval.spawnIntervalMultiplier > hardEval.spawnIntervalMultiplier)
        assertTrue("Struggling player must face fairer Boss HP", softEval.bossHealthMultiplier < hardEval.bossHealthMultiplier)

        // Hard min/max caps must hold even at extreme Level 100,000 + max telemetry
        val extremeEval = com.example.spaceshooter.game.procedural.AdaptiveDifficultyController.evaluate(
            levelNumber = 100_000,
            profile = skilledUpgradedProfile,
            telemetry = skilledTelemetry
        )
        assertTrue(extremeEval.enemyQuantityMultiplier in
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MIN_QUANTITY_MULT..
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MAX_QUANTITY_MULT)
        assertTrue(extremeEval.enemyHealthMultiplier in
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MIN_ENEMY_HP_MULT..
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MAX_ENEMY_HP_MULT)
        assertTrue(extremeEval.enemySpeedMultiplier in
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MIN_SPEED_MULT..
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MAX_SPEED_MULT)
        assertTrue(extremeEval.enemyFireRateMultiplier in
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MIN_FIRE_RATE_MULT..
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MAX_FIRE_RATE_MULT)
        assertTrue(extremeEval.bossHealthMultiplier in
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MIN_BOSS_HP_MULT..
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MAX_BOSS_HP_MULT)
        assertTrue(extremeEval.bossAggressionMultiplier in
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MIN_BOSS_AGGRO_MULT..
            com.example.spaceshooter.game.procedural.AdaptiveDifficultyProfile.MAX_BOSS_AGGRO_MULT)
    }

    @Test
    fun `xp evolution boosts aircraft stats cleanly within caps and live engine accrues activity xp`() {
        val rank1 = com.example.spaceshooter.game.procedural.XpEvolutionController.computeEvolutionBonuses(0L)
        assertEquals(1, rank1.playerLevel)
        assertEquals(1.0f, rank1.weaponDamageMultiplier, 0.0001f)
        assertEquals(1.0f, rank1.fireRateMultiplier, 0.0001f)
        assertEquals(0f, rank1.maxHealthBonus, 0.0001f)
        assertEquals(0f, rank1.defenseReduction, 0.0001f)
        assertEquals(0f, rank1.maxShieldBonus, 0.0001f)

        val veteranRank = com.example.spaceshooter.game.procedural.XpEvolutionController.computeEvolutionBonuses(25_000L)
        assertTrue(veteranRank.playerLevel >= 10)
        assertTrue(veteranRank.weaponDamageMultiplier in 1.1f..com.example.spaceshooter.game.procedural.XpEvolutionController.MAX_DAMAGE_MULTIPLIER)
        assertTrue(veteranRank.fireRateMultiplier in 1.05f..com.example.spaceshooter.game.procedural.XpEvolutionController.MAX_FIRE_RATE_MULTIPLIER)
        assertTrue(veteranRank.maxHealthBonus in 10f..com.example.spaceshooter.game.procedural.XpEvolutionController.MAX_HEALTH_BONUS)
        assertTrue(veteranRank.defenseReduction in 0.05f..com.example.spaceshooter.game.procedural.XpEvolutionController.MAX_DEFENSE_REDUCTION)
        assertTrue(veteranRank.maxShieldBonus in 10f..com.example.spaceshooter.game.procedural.XpEvolutionController.MAX_SHIELD_BONUS)

        // Live GameEngine accrues activity XP when enemies and waves are cleared
        val summaries = mutableListOf<com.example.spaceshooter.data.repository.MissionSummary>()
        val engine = GameEngine(onMissionFinished = { summaries += it })
        engine.startNewMission(PlayerProfileEntity(xp = 25_000L), GameSettings(), startSector = 1)
        assertEquals(veteranRank.defenseReduction, engine.player.defenseReduction, 0.001f)
        assertEquals(veteranRank.weaponDamageMultiplier, engine.player.evolutionDamageMultiplier, 0.001f)

        val spawned = engine.enemyController.spawnEnemy(EnemyCategory.BASIC, 360f, 300f, 1, 220f, 0f)
        engine.projectileManager.spawn(
            fromPlayer = true,
            x = spawned.x,
            y = spawned.y,
            vx = 0f,
            vy = 0f,
            radius = 25f,
            damage = 5000f,
            style = com.example.spaceshooter.game.combat.ProjectileStyle.PLASMA_BOLT,
            color = androidx.compose.ui.graphics.Color.Cyan
        )
        engine.stepGameplay(0.05f, GameState.PLAYING)
        assertTrue("Defeating an enemy in live play must accrue gameplay XP", engine.gameplayXpEarned > 0L)
    }

    @Test
    fun `visual effect registry supports all 10 categories custom packs and never alters combat physics`() {
        val registry = com.example.spaceshooter.game.procedural.VisualEffectRegistry(registerDefaults = true)
        for (cat in com.example.spaceshooter.game.procedural.VisualEffectCategory.entries) {
            assertTrue("Category $cat must have registered visual effects", registry.byCategory(cat, levelNumber = 5).isNotEmpty())
        }

        // Register future visual effect dynamically without modifying game logic
        val customFx = com.example.spaceshooter.game.procedural.VisualEffectDefinition(
            effectId = "fx_future_hypernova_custom",
            category = com.example.spaceshooter.game.procedural.VisualEffectCategory.EXPLOSION,
            styleTag = com.example.spaceshooter.game.procedural.VisualEffectStyleTag.NOVA_SHATTER,
            primaryColor = androidx.compose.ui.graphics.Color.Magenta,
            secondaryColor = androidx.compose.ui.graphics.Color.Cyan,
            particleCountHint = 14,
            ringCount = 2
        )
        registry.registerEffect(customFx)
        assertNotNull(registry.get("fx_future_hypernova_custom"))

        // Dispatching procedural visual effect never mutates combat HP, shield, or enemy counts
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)
        val hpBefore = engine.player.health.current
        val shieldBefore = engine.player.shield.current
        engine.effectManager.spawnProceduralVisual(customFx, 360f, 400f, com.example.spaceshooter.data.storage.VisualQuality.HIGH)
        assertEquals(hpBefore, engine.player.health.current, 0.001f)
        assertEquals(shieldBefore, engine.player.shield.current, 0.001f)
        assertEquals(0, engine.enemyController.enemies.size)
    }

    @Test
    fun `wave fairness validator repairs overcrowded tight and extreme waves safely`() {
        val adaptive = com.example.spaceshooter.game.procedural.AdaptiveDifficultyController.evaluate(
            levelNumber = 3,
            profile = PlayerProfileEntity()
        )
        val unfairWave = com.example.spaceshooter.game.levels.WaveStep(
            stageNumber = 1,
            enemyCategory = EnemyCategory.MINI_BOSS,
            count = 12,
            formation = com.example.spaceshooter.game.levels.WaveFormation.CIRCULAR,
            delaySec = 0.05f,
            asteroidCount = 99,
            waveCategories = listOf(
                EnemyCategory.MINI_BOSS,
                EnemyCategory.MINI_BOSS,
                EnemyCategory.SPECIAL,
                EnemyCategory.SPECIAL,
                EnemyCategory.ARMORED,
                EnemyCategory.ELITE,
                EnemyCategory.ELITE,
                EnemyCategory.ELITE,
                EnemyCategory.HEAVY,
                EnemyCategory.FAST,
                EnemyCategory.BASIC,
                EnemyCategory.BASIC
            ),
            anchorXRatio = -2.0f,
            entryFromSide = 42
        )
        val validation = com.example.spaceshooter.game.procedural.WaveFairnessValidator.validateAndRepair(
            wave = unfairWave,
            levelNumber = 3,
            adaptive = adaptive
        )
        assertFalse(validation.isValid)
        val repaired = validation.repairedWave
        assertTrue(repaired.count <= com.example.spaceshooter.game.procedural.WaveFairnessValidator.MAX_WAVE_ENEMY_COUNT)
        assertTrue(repaired.delaySec >= 0.75f)
        assertTrue(repaired.asteroidCount <= 1)
        assertTrue(repaired.waveCategories.count { it == EnemyCategory.MINI_BOSS } <= 1)
        assertTrue(repaired.anchorXRatio in 0.28f..0.72f)
        assertTrue(repaired.entryFromSide in -1..1)

        // Extreme / invalid level inputs never crash
        val controller = com.example.spaceshooter.game.procedural.LevelController()
        val zeroLevel = controller.createLevel(sector = -10)
        assertEquals(1, zeroLevel.sectorNumber)
        assertTrue(zeroLevel.waves.isNotEmpty())
        val maxIntLevel = controller.createLevel(sector = Int.MAX_VALUE)
        assertEquals(Int.MAX_VALUE, maxIntLevel.sectorNumber)
        assertTrue(maxIntLevel.waves.isNotEmpty())
    }

    @Test
    fun `all 15 unique boss assets have distinct textures nozzles portals and independent tuning`() {
        val configs = BossAssetCatalog.allConfigs
        assertEquals(15, configs.size)

        val expectedOrder = listOf(
            BossArchetype.CYGNUS_GUARDIAN,
            BossArchetype.ORBITAL_DESTROYER,
            BossArchetype.VOID_REAPER,
            BossArchetype.TITAN_OVERLORD,
            BossArchetype.NEBULA_EMPEROR,
            BossArchetype.ABYSSAL_LEVIATHAN,
            BossArchetype.XENOMORPH_QUEEN,
            BossArchetype.ECLIPSE_SERAPH,
            BossArchetype.RIFT_STALKER,
            BossArchetype.NECRO_COLOSSUS,
            BossArchetype.STAR_EATER,
            BossArchetype.ASTRAL_ARACHNID,
            BossArchetype.CHRONO_CHIMERA,
            BossArchetype.NULL_MATRIARCH,
            BossArchetype.ENTROPY_APEX
        )
        assertEquals(expectedOrder, configs.map { it.archetype })
        assertEquals(15, configs.map { it.drawableResId }.toSet().size)
        assertEquals(15, configs.map { it.textureKey }.toSet().size)
        assertEquals(15, configs.map { it.entranceTheme }.toSet().size)

        for (cfg in configs) {
            assertTrue("${cfg.archetype} must have at least 2 thruster nozzles", cfg.nozzles.size >= 2)
            assertTrue("${cfg.archetype} spriteSpanMultiplier must be positive", cfg.spriteSpanMultiplier > 2.5f)
            assertTrue("${cfg.archetype} baseHP must be positive", cfg.archetype.baseHp > 0f)
            assertTrue("${cfg.archetype} projectileBaseSpeed must be positive", cfg.projectileBaseSpeed > 0f)
            assertTrue("${cfg.archetype} projectileBaseDamage must be positive", cfg.projectileBaseDamage > 0f)
            for (n in cfg.nozzles) {
                assertTrue("Nozzle xNorm ${n.xNorm} out of range for ${cfg.archetype}", n.xNorm in 0f..1f)
                assertTrue("Nozzle yNorm ${n.yNorm} out of range for ${cfg.archetype}", n.yNorm in 0f..1f)
            }
        }
    }

    @Test
    fun `levels 1 through 15 introduce all 15 unique bosses with portals combat phases and clean defeat`() {
        val expectedBosses = listOf(
            1 to BossArchetype.CYGNUS_GUARDIAN,
            2 to BossArchetype.ORBITAL_DESTROYER,
            3 to BossArchetype.VOID_REAPER,
            4 to BossArchetype.TITAN_OVERLORD,
            5 to BossArchetype.NEBULA_EMPEROR,
            6 to BossArchetype.ABYSSAL_LEVIATHAN,
            7 to BossArchetype.XENOMORPH_QUEEN,
            8 to BossArchetype.ECLIPSE_SERAPH,
            9 to BossArchetype.RIFT_STALKER,
            10 to BossArchetype.NECRO_COLOSSUS,
            11 to BossArchetype.STAR_EATER,
            12 to BossArchetype.ASTRAL_ARACHNID,
            13 to BossArchetype.CHRONO_CHIMERA,
            14 to BossArchetype.NULL_MATRIARCH,
            15 to BossArchetype.ENTROPY_APEX
        )
        val seenPortals = mutableSetOf<com.example.spaceshooter.game.effects.BossEntranceTheme>()

        for ((sector, expectedBoss) in expectedBosses) {
            val transitions = mutableListOf<GameState>()
            lateinit var engine: GameEngine
            engine = GameEngine(onStateTransition = { transitions += it })
            engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = sector)
            assertEquals(expectedBoss, engine.currentLevel.bossArchetype)

            var state = GameState.PLAYING
            var guard = 0
            while (state != GameState.BOSS_ENCOUNTER && guard++ < 1800) {
                engine.enemyController.enemies.forEach { it.active = false }
                engine.stepGameplay(0.05f, state)
                if (transitions.lastOrNull() == GameState.BOSS_ENCOUNTER) {
                    state = GameState.BOSS_ENCOUNTER
                }
            }
            assertEquals("Expected BOSS_ENCOUNTER in sector $sector", GameState.BOSS_ENCOUNTER, state)
            val boss = engine.bossController.activeBoss
            assertNotNull(boss)
            assertEquals(expectedBoss, boss!!.archetype)

            val expectedPortal = BossAssetCatalog.configFor(expectedBoss)!!.entranceTheme
            assertTrue("Portal should be active for ${expectedBoss.bossName}", engine.effectManager.bossEntrance.active)
            assertEquals(expectedPortal, engine.effectManager.bossEntrance.theme)
            seenPortals += expectedPortal

            // Advance into active combat & verify boss fires bespoke pattern
            var enterSteps = 0
            while (boss.state == BossLifecycleState.ENTERING && enterSteps++ < 120) {
                engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
            }
            assertTrue("Boss ${expectedBoss.bossName} should enter combat", boss.state.isCombatActive)
            repeat(35) { engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER) }
            assertTrue("Boss ${expectedBoss.bossName} should fire projectiles", engine.projectileManager.activeCount(fromPlayer = false) > 0)

            // Damage boss through phases 1 -> 2 -> 3 and verify defeat triggers LEVEL_COMPLETE
            boss.health.damage(boss.health.max * 0.40f)
            engine.bossController.markBossDamaged(boss)
            engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
            assertTrue("Boss phase should advance at <=66% HP", boss.phase >= 2)

            boss.health.damage(boss.health.max * 0.40f)
            engine.bossController.markBossDamaged(boss)
            engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
            assertEquals(3, boss.phase)

            boss.health.damage(boss.health.max)
            assertTrue(engine.bossController.markBossDefeated(boss))
            assertEquals(BossLifecycleState.DEFEATED, boss.state)

            var defeatSteps = 0
            while (transitions.lastOrNull() != GameState.LEVEL_COMPLETE && defeatSteps++ < 120) {
                engine.stepGameplay(0.05f, GameState.BOSS_ENCOUNTER)
            }
            assertEquals(GameState.LEVEL_COMPLETE, transitions.lastOrNull())
        }

        assertEquals(15, seenPortals.size)
    }

    @Test
    fun `all 35 3D enemy GLB models parse cleanly with LOD0 LOD1 PBR materials and embedded PNG textures`() {
        val specs = com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog.allSpecs
        assertEquals(35, specs.size)
        assertEquals(35, specs.map { it.modelId }.toSet().size)
        assertEquals(35, specs.map { it.assetPath }.toSet().size)
        assertEquals(35, specs.map { it.displayName }.toSet().size)
        assertEquals(35, specs.map { it.weaponPattern }.toSet().size)

        for (spec in specs) {
            val candidates = listOf(
                java.io.File("src/main/assets/${spec.assetPath}"),
                java.io.File("app/src/main/assets/${spec.assetPath}")
            )
            val glbFile = candidates.firstOrNull { it.exists() }
            assertNotNull("Missing 3D model file for ${spec.displayName} at ${spec.assetPath}", glbFile)

            val glbData = com.example.spaceshooter.game.enemies3d.GlbModelLoader.parse(glbFile!!.readBytes())
            assertTrue("${spec.displayName} LOD0 should have detailed 3D triangles", glbData.lod0.triangleCount >= 240)
            assertTrue("${spec.displayName} LOD1 should have mobile-optimized triangles", glbData.lod1.triangleCount >= 180)
            assertTrue(
                "${spec.displayName} LOD1 (${glbData.lod1.triangleCount}) must be lighter than LOD0 (${glbData.lod0.triangleCount})",
                glbData.lod1.triangleCount < glbData.lod0.triangleCount
            )
            assertEquals("${spec.displayName} must include 5 PBR materials", 5, glbData.materials.size)

            val png = glbData.embeddedPngBytes
            assertNotNull("${spec.displayName} must embed hull texture PNG", png)
            assertTrue(png!!.size > 200)
            assertEquals(0x89.toByte(), png[0])
            assertEquals('P'.code.toByte(), png[1])
            assertEquals('N'.code.toByte(), png[2])
            assertEquals('G'.code.toByte(), png[3])

            for (lod in listOf(glbData.lod0, glbData.lod1)) {
                assertTrue(lod.primitives.isNotEmpty())
                for (prim in lod.primitives) {
                    assertTrue(prim.vertexCount > 0)
                    assertTrue(prim.indexCount > 0 && prim.indexCount % 3 == 0)
                    assertEquals(prim.vertexCount * 3, prim.positions.size)
                    assertEquals(prim.vertexCount * 3, prim.normals.size)
                    assertEquals(prim.vertexCount * 2, prim.texCoords.size)
                    assertTrue(prim.positions.all { it.isFinite() })
                    assertTrue(prim.normals.all { it.isFinite() })
                    for (idx in prim.indices) {
                        val uIdx = idx.toInt() and 0xFFFF
                        assertTrue("Index $uIdx out of vertex range ${prim.vertexCount}", uIdx < prim.vertexCount)
                    }
                }
            }
        }
    }

    @Test
    fun `all 35 3D enemy aircraft register spawn animate 3D kinematics fire unique weapons and collide accurately`() {
        val registry = com.example.spaceshooter.game.procedural.EnemyAssetRegistry(registerDefaults = true)
        val specs = com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog.allSpecs
        assertEquals(35, specs.size)
        for (spec in specs) {
            val regEntry = registry.get(spec.modelId.assetId)
            assertNotNull("Registry must contain ${spec.modelId.assetId}", regEntry)
            assertEquals(spec.modelId, regEntry!!.model3dId)
            assertNull("3D enemy must not fall back to 2D bitmap", regEntry.drawableResId)
        }

        val level1Batch2 = setOf(
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.AETHER_RAZOR,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.PULSE_HORNET,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.MIRAGE_LANCER,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.KESTREL_RECON,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.ECLIPSE_WISP,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.CHRONO_NEEDLE,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.CRYO_FALCON,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.MANTIS_FANG,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.SCARAB_DRONE,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.HIVE_WASP,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.KRAKEN_MAW,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.SERAPH_SPORE,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.VIPER_HYDRA,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.BLIGHT_NAUTILUS,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.IRONCLAD_HAMMER,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.AEGIS_BULWARK,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.OBSIDIAN_MORTAR,
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.TEMPEST_CARRIER
        )
        for (id in level1Batch2) {
            assertEquals("$id must be available starting from Level 1", 1, com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog.specFor(id).minLevel)
        }

        // Verify Level 1 can roll new Batch 2 3D aircraft and Sectors 2..45 cover all 35 3D enemy aircraft
        val controller = com.example.spaceshooter.game.procedural.LevelController(enemyRegistry = registry)
        val l1Seen = mutableSetOf<com.example.spaceshooter.game.enemies3d.Enemy3DModelId>()
        for (seedIdx in 1..20) {
            val l1 = controller.createLevel(sector = 1, runSeed = 100L + seedIdx * 41L)
            l1.activeEnemyAssets.mapNotNullTo(l1Seen) { it.model3dId }
        }
        assertTrue("Level 1 rosters must mix in new Batch 2 aircraft", l1Seen.intersect(level1Batch2).size >= 10)

        val seenModels = mutableSetOf<com.example.spaceshooter.game.enemies3d.Enemy3DModelId>()
        for (sector in 2..45) {
            val level = controller.createLevel(sector = sector, runSeed = 700L + sector * 31L)
            level.activeEnemyAssets.mapNotNullTo(seenModels) { it.model3dId }
        }
        assertEquals(com.example.spaceshooter.game.enemies3d.Enemy3DModelId.entries.toSet(), seenModels)

        // Verify spawning, 3D yaw/roll/pitch kinematics, and distinct weapon firing for every 3D aircraft
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 3)
        for (spec in specs) {
            engine.enemyController.clear()
            engine.projectileManager.clearAll()

            val enemy = engine.enemyController.spawnEnemy(
                category = spec.category,
                x = 280f,
                y = 200f,
                sector = 3,
                targetY = 230f,
                phaseOffset = 0.25f,
                movementPattern = com.example.spaceshooter.game.enemies.EnemyMovementPattern.SWOOP_SINE,
                targetX = 420f,
                assetId = spec.modelId.assetId,
                model3dId = spec.modelId
            )
            assertEquals(spec.modelId, enemy.model3dId)

            var maxYawOrBank = 0f
            var firedProjectiles = false
            // Step through entry + lateral flight + attack state (~3.6s)
            repeat(120) {
                engine.enemyController.update(
                    dt = 0.03f,
                    worldWidth = engine.worldWidth,
                    worldHeight = engine.worldHeight,
                    sector = 3,
                    playerX = engine.player.x,
                    playerY = engine.player.y,
                    enemyTimeScale = 1f,
                    projectileManager = engine.projectileManager
                )
                engine.projectileManager.update(
                    dt = 0.03f,
                    worldWidth = engine.worldWidth,
                    worldHeight = engine.worldHeight,
                    enemyTimeScale = 1f
                )
                maxYawOrBank = maxOf(
                    maxYawOrBank,
                    kotlin.math.abs(enemy.headingYawDeg),
                    kotlin.math.abs(enemy.bankRollDeg)
                )
                if (engine.projectileManager.activeCount(fromPlayer = false) > 0) {
                    firedProjectiles = true
                }
            }
            assertTrue("${spec.displayName} must stay finite in X/Y", enemy.x.isFinite() && enemy.y.isFinite())
            assertTrue("${spec.displayName} must animate 3D yaw/roll/pitch smoothly", maxYawOrBank > 1.0f)
            assertTrue("${spec.displayName} should fire projectiles via ${spec.weaponPattern}", firedProjectiles)
        }

        // Verify oriented 3D hitbox geometry checks fuselage + wingspan accurately
        val heavySpec = com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog.specFor(
            com.example.spaceshooter.game.enemies3d.Enemy3DModelId.TITAN_CRUISER
        )
        // Wing hit at +28px X when yaw = 0 should hit
        assertTrue(
            com.example.spaceshooter.game.enemies3d.Enemy3DHitboxTest.intersectsCircle(
                circleX = 388f, circleY = 300f, circleRadius = 4f,
                enemyX = 360f, enemyY = 300f, headingYawDeg = 0f, bankRollDeg = 0f,
                hitbox = heavySpec.hitbox3D
            )
        )
        // Far clear shot at +70px X must miss cleanly
        assertFalse(
            com.example.spaceshooter.game.enemies3d.Enemy3DHitboxTest.intersectsCircle(
                circleX = 430f, circleY = 300f, circleRadius = 4f,
                enemyX = 360f, enemyY = 300f, headingYawDeg = 0f, bankRollDeg = 0f,
                hitbox = heavySpec.hitbox3D
            )
        )
        // Yawed 90deg nose points right (+X), so fuselage nose at +28px X hits
        assertTrue(
            com.example.spaceshooter.game.enemies3d.Enemy3DHitboxTest.intersectsCircle(
                circleX = 388f, circleY = 300f, circleRadius = 4f,
                enemyX = 360f, enemyY = 300f, headingYawDeg = 90f, bankRollDeg = 0f,
                hitbox = heavySpec.hitbox3D
            )
        )
    }

    @Test
    fun `aerodynamic 3D enemy flight preserves entry velocity continuity zDepth swoops and smooth banking inertia`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)

        val viper = engine.enemyController.spawnEnemy(
            category = EnemyCategory.FAST,
            x = 120f,
            y = -60f,
            sector = 1,
            targetY = 220f,
            phaseOffset = 0.2f,
            movementPattern = com.example.spaceshooter.game.enemies.EnemyMovementPattern.ZIGZAG_DIVE,
            targetX = 380f,
            model3dId = com.example.spaceshooter.game.enemies3d.Enemy3DModelId.VORTEX_VIPER
        )
        val bastion = engine.enemyController.spawnEnemy(
            category = EnemyCategory.HEAVY,
            x = 580f,
            y = -60f,
            sector = 1,
            targetY = 240f,
            phaseOffset = 0.2f,
            movementPattern = com.example.spaceshooter.game.enemies.EnemyMovementPattern.ZIGZAG_DIVE,
            targetX = 480f,
            model3dId = com.example.spaceshooter.game.enemies3d.Enemy3DModelId.SOLAR_BASTION
        )

        var prevViperRoll = viper.bankRollDeg
        var maxRollJump = 0f
        var minZ = Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        var enteredMovingSmoothly = false

        repeat(160) {
            val prevState = viper.state
            val prevVx = viper.vx
            val prevVy = viper.vy

            engine.enemyController.update(
                dt = 0.025f,
                worldWidth = engine.worldWidth,
                worldHeight = engine.worldHeight,
                sector = 1,
                playerX = engine.player.x,
                playerY = engine.player.y,
                enemyTimeScale = 1f,
                projectileManager = engine.projectileManager
            )

            assertTrue(viper.x.isFinite() && viper.y.isFinite() && viper.zDepth.isFinite())
            assertTrue("zDepth must stay bounded inside [-55, 42]", viper.zDepth in -55f..42f)
            assertTrue("Bastion zDepth must stay bounded inside [-55, 42]", bastion.zDepth in -55f..42f)
            minZ = minOf(minZ, viper.zDepth)
            maxZ = maxOf(maxZ, viper.zDepth)

            val rollJump = kotlin.math.abs(viper.bankRollDeg - prevViperRoll)
            maxRollJump = maxOf(maxRollJump, rollJump)
            prevViperRoll = viper.bankRollDeg

            if (prevState == com.example.spaceshooter.game.enemies.EnemyBehaviorState.ENTERING &&
                viper.state == com.example.spaceshooter.game.enemies.EnemyBehaviorState.MOVING
            ) {
                val dvx = kotlin.math.abs(viper.vx - prevVx)
                val dvy = kotlin.math.abs(viper.vy - prevVy)
                assertTrue("Entry handoff dvx ($dvx) should be smooth", dvx < 160f)
                assertTrue("Entry handoff dvy ($dvy) should be smooth", dvy < 160f)
                enteredMovingSmoothly = true
            }
        }

        assertTrue("Enemy must smoothly complete Bezier entry into MOVING", enteredMovingSmoothly)
        assertTrue("Enemy must exhibit visible 3D Z-depth swoops", (maxZ - minZ) > 25f)
        assertTrue("Per-frame roll delta ($maxRollJump deg) must remain smooth without snappy jumps", maxRollJump < 12f)
    }

    @Test
    fun `predictive evasion wingman separation and curved attack dives behave smoothly and stay bounded`() {
        val engine = GameEngine()
        engine.startNewMission(PlayerProfileEntity(), GameSettings(), startSector = 1)
        engine.enemyController.clear()
        engine.projectileManager.clearAll()

        // 1. Predictive evasion: agile Aether Razor dodges an incoming player shot
        val razor = engine.enemyController.spawnEnemy(
            category = EnemyCategory.FAST,
            x = 360f,
            y = 220f,
            sector = 1,
            targetY = 220f,
            phaseOffset = 0f,
            movementPattern = com.example.spaceshooter.game.enemies.EnemyMovementPattern.STEADY_ADVANCE,
            targetX = 360f,
            model3dId = com.example.spaceshooter.game.enemies3d.Enemy3DModelId.AETHER_RAZOR
        )
        razor.state = com.example.spaceshooter.game.enemies.EnemyBehaviorState.MOVING
        razor.entryProgress = 1f
        razor.evasionCooldownTimer = 0f
        razor.diveCooldownTimer = 10f
        engine.projectileManager.spawn(
            fromPlayer = true, x = 360f, y = 420f, vx = 0f, vy = -650f,
            radius = 6f, damage = 15f,
            style = com.example.spaceshooter.game.combat.ProjectileStyle.PLASMA_BOLT,
            color = androidx.compose.ui.graphics.Color.Cyan
        )
        repeat(8) {
            engine.enemyController.update(0.025f, engine.worldWidth, engine.worldHeight, 1, 360f, 1100f, 1f, engine.projectileManager)
            engine.projectileManager.update(0.025f, engine.worldWidth, engine.worldHeight)
        }
        assertTrue("Agile ship must trigger predictive evasion cooldown", razor.evasionCooldownTimer > 0f)
        assertTrue("Agile ship must juke laterally away from incoming shot", kotlin.math.abs(razor.x - 360f) > 3f)

        // 2. Wingmen separation: two overlapping ships push cleanly apart
        engine.enemyController.clear()
        engine.projectileManager.clearAll()
        val w1 = engine.enemyController.spawnEnemy(
            category = EnemyCategory.BASIC, x = 350f, y = 220f, sector = 1, targetY = 220f, phaseOffset = 0f,
            movementPattern = com.example.spaceshooter.game.enemies.EnemyMovementPattern.STEADY_ADVANCE, targetX = 350f,
            model3dId = com.example.spaceshooter.game.enemies3d.Enemy3DModelId.PULSE_HORNET
        ).also { it.state = com.example.spaceshooter.game.enemies.EnemyBehaviorState.MOVING; it.entryProgress = 1f; it.diveCooldownTimer = 10f }
        val w2 = engine.enemyController.spawnEnemy(
            category = EnemyCategory.BASIC, x = 364f, y = 220f, sector = 1, targetY = 220f, phaseOffset = 0f,
            movementPattern = com.example.spaceshooter.game.enemies.EnemyMovementPattern.STEADY_ADVANCE, targetX = 364f,
            model3dId = com.example.spaceshooter.game.enemies3d.Enemy3DModelId.HIVE_WASP
        ).also { it.state = com.example.spaceshooter.game.enemies.EnemyBehaviorState.MOVING; it.entryProgress = 1f; it.diveCooldownTimer = 10f }
        val startGap = kotlin.math.abs(w2.x - w1.x)
        repeat(20) {
            engine.enemyController.update(0.025f, engine.worldWidth, engine.worldHeight, 1, 360f, 1100f, 1f, engine.projectileManager)
        }
        assertTrue("Overlapping wingmen must separate smoothly", kotlin.math.abs(w2.x - w1.x) > startGap + 15f)

        // 3. Curved attack dive: transitions ANTICIPATION -> DIVING -> PULL_UP -> NONE while staying above player
        engine.enemyController.clear()
        val diver = engine.enemyController.spawnEnemy(
            category = EnemyCategory.FAST, x = 260f, y = 200f, sector = 1, targetY = 200f, phaseOffset = 0.4f,
            movementPattern = com.example.spaceshooter.game.enemies.EnemyMovementPattern.SWOOP_SINE, targetX = 260f,
            model3dId = com.example.spaceshooter.game.enemies3d.Enemy3DModelId.MANTIS_FANG
        ).also { it.state = com.example.spaceshooter.game.enemies.EnemyBehaviorState.MOVING; it.entryProgress = 1f; it.diveCooldownTimer = 0f }
        val seenPhases = mutableSetOf<com.example.spaceshooter.game.enemies.EnemyDivePhase>()
        repeat(120) {
            engine.enemyController.update(0.025f, engine.worldWidth, engine.worldHeight, 1, 480f, 1100f, 1f, engine.projectileManager)
            seenPhases += diver.divePhase
            assertTrue("Diver position must stay finite", diver.x.isFinite() && diver.y.isFinite())
            assertTrue("Diver must stay safely above player", diver.y <= 990f)
        }
        assertTrue("Expected ANTICIPATION telegraph phase", seenPhases.contains(com.example.spaceshooter.game.enemies.EnemyDivePhase.ANTICIPATION))
        assertTrue("Expected DIVING phase", seenPhases.contains(com.example.spaceshooter.game.enemies.EnemyDivePhase.DIVING))
        assertTrue("Expected PULL_UP recovery phase", seenPhases.contains(com.example.spaceshooter.game.enemies.EnemyDivePhase.PULL_UP))
    }
}
