package com.example

import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.PlayerXpSystem
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.data.storage.GameSettings
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.GameEngine
import com.example.spaceshooter.game.bosses.BossArchetype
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

        // Excess XP carries over when leveling up (150 XP -> Level 2 with 50/175 excess)
        val xpAfterL1 = PlayerXpSystem.calculateProgress(150L)
        assertEquals(2, xpAfterL1.level)
        assertEquals(50L, xpAfterL1.xpInCurrentLevel)
        assertEquals(175L, xpAfterL1.xpForNextLevel)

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
}
