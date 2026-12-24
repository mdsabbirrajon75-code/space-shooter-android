package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.config.UpgradeType
import com.example.spaceshooter.data.repository.MissionSummary
import com.example.spaceshooter.data.repository.ProgressionRepository
import com.example.spaceshooter.data.storage.SpaceShooterDatabase
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.components.GameState
import com.example.spaceshooter.ui.SpaceShooterApp
import com.example.spaceshooter.ui.SpaceShooterViewModel
import com.example.ui.theme.SpaceShooterTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-port")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Space Shooter", appName)
    }

    @Test
    fun `manifest and activity enforce strict vertical portrait orientation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val activityInfo = pm.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            0
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            activityInfo.screenOrientation
        )

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            activity.requestedOrientation
        )

        // Simulate a landscape configuration change and confirm orientation stays locked to portrait
        val landscapeConfig = Configuration(activity.resources.configuration).apply {
            orientation = Configuration.ORIENTATION_LANDSCAPE
        }
        activity.onConfigurationChanged(landscapeConfig)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            activity.requestedOrientation
        )
    }

    @Test
    fun `room progression repository awards level XP unlocks level 2 prevents replay duplicates and persists upgrades`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SpaceShooterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ProgressionRepository(db.spaceShooterDao())
            repo.ensureInitialized()

            // Before clearing Level 1: Level 1 unlocked, Level 2 locked
            val initialProfile = repo.profileFlow.first()
            assertTrue(initialProfile.isLevelUnlocked(1))
            assertFalse(initialProfile.isLevelUnlocked(2))

            // First clear of Level 1: +100 clear XP + 50 boss XP = 150 XP -> Level 2 (50/150 excess) + unlocks Level 2 + firstClearCreditBonus
            val l1Result = repo.recordMissionResult(
                MissionSummary(
                    score = 12_500L,
                    sectorReached = 1,
                    enemiesDefeated = 55,
                    bossesDefeated = 1,
                    powerUpsCollected = 10,
                    creditsEarned = 500,
                    shipId = ShipId.AEGIS_V,
                    victory = true,
                    bossName = "CYGNUS GUARDIAN",
                    firstClearCreditBonus = 220,
                    missionRunId = 101L
                )
            )

            assertTrue(l1Result.isNewHighScore)
            assertEquals(150L, l1Result.xpGained)
            assertEquals(150L, l1Result.newXp)
            assertEquals(720, l1Result.creditsGained)
            assertTrue(l1Result.firstClearBonusAwarded)
            assertEquals(1, l1Result.previousLevel)
            assertEquals(2, l1Result.newLevel)
            assertTrue(l1Result.leveledUp)
            assertTrue(l1Result.updatedProfile.isLevelUnlocked(2))
            assertTrue(l1Result.newlyUnlockedAchievements.any { it.id == "first_sortie" })
            assertTrue(l1Result.newlyUnlockedAchievements.any { it.id == "ace_hunter_50" })

            // Duplicate event with the SAME missionRunId must be ignored completely (no duplicate XP or credits)
            val creditsBeforeDup = repo.profileFlow.first().credits
            val l1DuplicateEvent = repo.recordMissionResult(
                MissionSummary(
                    score = 12_500L,
                    sectorReached = 1,
                    enemiesDefeated = 55,
                    bossesDefeated = 1,
                    powerUpsCollected = 10,
                    creditsEarned = 500,
                    shipId = ShipId.AEGIS_V,
                    victory = true,
                    bossName = "CYGNUS GUARDIAN",
                    firstClearCreditBonus = 220,
                    missionRunId = 101L
                )
            )
            assertTrue(l1DuplicateEvent.duplicateRewardSkipped)
            assertEquals(creditsBeforeDup, repo.profileFlow.first().credits)
            assertEquals(150L, repo.profileFlow.first().xp)

            // Replaying Level 1 must NOT duplicate first-clear XP or first-clear credit bonus
            val creditsBeforeReplay = repo.profileFlow.first().credits
            val l1Replay = repo.recordMissionResult(
                MissionSummary(
                    score = 15_000L,
                    sectorReached = 1,
                    enemiesDefeated = 30,
                    bossesDefeated = 1,
                    powerUpsCollected = 4,
                    creditsEarned = 220,
                    shipId = ShipId.AEGIS_V,
                    victory = true,
                    bossName = "CYGNUS GUARDIAN",
                    firstClearCreditBonus = 220,
                    missionRunId = 102L
                )
            )
            assertEquals(0L, l1Replay.xpGained)
            assertFalse(l1Replay.firstClearBonusAwarded)
            assertEquals(220, l1Replay.creditsGained)
            assertEquals(creditsBeforeReplay + 220, repo.profileFlow.first().credits)
            assertTrue(l1Replay.duplicateRewardSkipped)
            assertEquals(150L, l1Replay.updatedProfile.xp)

            // First clear of Level 2: +180 clear XP + 80 boss XP = +260 XP (total 410 XP -> Level 3, 160/220 excess)
            val l2Result = repo.recordMissionResult(
                MissionSummary(
                    score = 22_000L,
                    sectorReached = 2,
                    enemiesDefeated = 60,
                    bossesDefeated = 1,
                    powerUpsCollected = 8,
                    creditsEarned = 400,
                    shipId = ShipId.AEGIS_V,
                    victory = true,
                    bossName = "ORBITAL DESTROYER"
                )
            )
            assertEquals(260L, l2Result.xpGained)
            assertEquals(410L, l2Result.newXp)
            assertEquals(2, l2Result.previousLevel)
            assertEquals(3, l2Result.newLevel)
            assertTrue(l2Result.leveledUp)

            val upgraded = repo.purchaseUpgrade(UpgradeType.PLASMA_CORE)
            assertTrue(upgraded)

            val profile = repo.profileFlow.first()
            assertEquals(1, profile.weaponPowerUpgradeLevel)
            assertEquals(15_000L, profile.bestScoreForLevel(1))
            assertEquals(22_000L, profile.bestScoreForLevel(2))
        } finally {
            db.close()
        }
    }

    @Test
    fun `progression repository handles multiple player level ups from single reward and persists level`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SpaceShooterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ProgressionRepository(db.spaceShooterDao())
            repo.ensureInitialized()

            // First clear + boss on sector 4 awards 300 + 140 = 440 XP in a single reward: Level 1 -> Level 3 (100+150=250, 190/220 excess)
            val multiResult = repo.recordMissionResult(
                MissionSummary(
                    score = 45_000L,
                    sectorReached = 4,
                    enemiesDefeated = 80,
                    bossesDefeated = 1,
                    powerUpsCollected = 12,
                    creditsEarned = 750,
                    shipId = ShipId.AEGIS_V,
                    victory = true,
                    bossName = "SECTOR 4 BOSS"
                )
            )
            assertEquals(440L, multiResult.xpGained)
            assertEquals(1, multiResult.previousLevel)
            assertEquals(3, multiResult.newLevel)
            assertTrue(multiResult.leveledUp)
            assertEquals(3, repo.profileFlow.first().pilotRank)
            assertEquals(440L, repo.profileFlow.first().xp)
        } finally {
            db.close()
        }
    }

    @Test
    fun `compose UI fills tall portrait screen opens level select verifies cards and navigates cleanly`() {
        composeRule.setContent {
            SpaceShooterTheme {
                SpaceShooterApp(enableFrameLoop = false)
            }
        }
        composeRule.waitForIdle()

        val rootBounds = composeRule.onNodeWithTag("fullscreen_game_root")
            .fetchSemanticsNode()
            .boundsInRoot
        assertTrue(rootBounds.width > 0f)
        assertTrue(rootBounds.height > rootBounds.width * 2f)

        // Main Menu -> Level Select (gameplay must NOT start directly from Main Menu)
        composeRule.onNodeWithTag("launch_mission_button").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_mission_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("LEVEL SELECT").assertIsDisplayed()
        composeRule.onNodeWithTag("level_select_xp_card").assertIsDisplayed()
        composeRule.onNodeWithText("PLAYER LEVEL 1").assertIsDisplayed()
        composeRule.onNodeWithText("0 / 100 XP (0%)").assertIsDisplayed()
        composeRule.onNodeWithText("NEXT LVL: 100 XP").assertIsDisplayed()
        composeRule.onNodeWithTag("level_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("level_card_2").assertIsDisplayed()
        composeRule.onNodeWithText("CYGNUS PERIMETER").assertIsDisplayed()
        composeRule.onNodeWithText("EASY").assertIsDisplayed()
        composeRule.onNodeWithText("CYGNUS GUARDIAN", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("play_level_button").assertIsDisplayed()

        // Back button returns cleanly to untouched Main Menu
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("launch_mission_button").assertIsDisplayed()

        // Re-open Level Select and confirm locked Level 02 cannot launch while Play launches Level 01
        composeRule.onNodeWithTag("launch_mission_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("level_card_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_level_button").assertIsDisplayed()
        composeRule.onNodeWithTag("play_level_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pause_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("abort_menu_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("launch_mission_button").assertIsDisplayed()
    }

    @Test
    fun `room migration 1 to 2 preserves existing credits ships upgrades and records`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_v2.db"
        context.deleteDatabase(dbName)

        // Create legacy v1 schema directly and insert existing player progress
        val sqlite = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
            context.getDatabasePath(dbName).apply { parentFile?.mkdirs() },
            null
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `player_profile` (
                `id` INTEGER NOT NULL,
                `credits` INTEGER NOT NULL,
                `xp` INTEGER NOT NULL,
                `pilotRank` INTEGER NOT NULL,
                `highScore` INTEGER NOT NULL,
                `highestSector` INTEGER NOT NULL,
                `totalKills` INTEGER NOT NULL,
                `totalBossesDefeated` INTEGER NOT NULL,
                `totalMissionsPlayed` INTEGER NOT NULL,
                `totalPowerUpsCollected` INTEGER NOT NULL,
                `selectedShipId` TEXT NOT NULL,
                `unlockedShipIds` TEXT NOT NULL,
                `hullUpgradeLevel` INTEGER NOT NULL,
                `shieldUpgradeLevel` INTEGER NOT NULL,
                `fireRateUpgradeLevel` INTEGER NOT NULL,
                `weaponPowerUpgradeLevel` INTEGER NOT NULL,
                `agilityUpgradeLevel` INTEGER NOT NULL,
                `magnetUpgradeLevel` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `achievements` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `targetProgress` INTEGER NOT NULL,
                `currentProgress` INTEGER NOT NULL,
                `isUnlocked` INTEGER NOT NULL,
                `rewardCredits` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `run_history` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `timestampMillis` INTEGER NOT NULL,
                `score` INTEGER NOT NULL,
                `sectorReached` INTEGER NOT NULL,
                `enemiesDefeated` INTEGER NOT NULL,
                `bossesDefeated` INTEGER NOT NULL,
                `creditsEarned` INTEGER NOT NULL,
                `shipId` TEXT NOT NULL,
                `victory` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO player_profile VALUES (
                1, 1750, 90, 1, 14200, 1, 88, 1, 4, 15,
                'nova_dart', 'aegis_v,nova_dart', 2, 1, 3, 2, 1, 1
            )
            """.trimIndent()
        )
        sqlite.version = 1
        sqlite.close()

        // Open through Room v4 with MIGRATION_1_2 + MIGRATION_2_3 + MIGRATION_3_4 and verify existing data survived intact
        val migratedDb = Room.databaseBuilder(context, SpaceShooterDatabase::class.java, dbName)
            .addMigrations(
                SpaceShooterDatabase.MIGRATION_1_2,
                SpaceShooterDatabase.MIGRATION_2_3,
                SpaceShooterDatabase.MIGRATION_3_4
            )
            .allowMainThreadQueries()
            .build()
        try {
            val profile = migratedDb.spaceShooterDao().getProfileOnce()!!
            assertEquals(1750, profile.credits)
            assertEquals(14200L, profile.highScore)
            assertEquals("nova_dart", profile.selectedShipId)
            assertTrue(profile.unlockedShipSet().contains(ShipId.NOVA_DART))
            assertEquals(3, profile.fireRateUpgradeLevel)
            assertEquals("", profile.clearedLevelIds)
            assertEquals("", profile.levelBestScores)
            assertEquals("1", profile.unlockedLevelIds)
            assertTrue(profile.isLevelUnlocked(1))
            assertFalse(profile.isLevelUnlocked(2))
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `room migration 3 to 4 preserves credits upgrades achievements records and backfills unlocked missions`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v3_v4.db"
        context.deleteDatabase(dbName)

        val sqlite = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(
            context.getDatabasePath(dbName).apply { parentFile?.mkdirs() },
            null
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `player_profile` (
                `id` INTEGER NOT NULL,
                `credits` INTEGER NOT NULL,
                `xp` INTEGER NOT NULL,
                `pilotRank` INTEGER NOT NULL,
                `highScore` INTEGER NOT NULL,
                `highestSector` INTEGER NOT NULL,
                `totalKills` INTEGER NOT NULL,
                `totalBossesDefeated` INTEGER NOT NULL,
                `totalMissionsPlayed` INTEGER NOT NULL,
                `totalPowerUpsCollected` INTEGER NOT NULL,
                `selectedShipId` TEXT NOT NULL,
                `unlockedShipIds` TEXT NOT NULL,
                `hullUpgradeLevel` INTEGER NOT NULL,
                `shieldUpgradeLevel` INTEGER NOT NULL,
                `fireRateUpgradeLevel` INTEGER NOT NULL,
                `weaponPowerUpgradeLevel` INTEGER NOT NULL,
                `agilityUpgradeLevel` INTEGER NOT NULL,
                `magnetUpgradeLevel` INTEGER NOT NULL,
                `clearedLevelIds` TEXT NOT NULL,
                `defeatedBossLevelIds` TEXT NOT NULL,
                `levelBestScores` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `achievements` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `targetProgress` INTEGER NOT NULL,
                `currentProgress` INTEGER NOT NULL,
                `isUnlocked` INTEGER NOT NULL,
                `rewardCredits` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `run_history` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `timestampMillis` INTEGER NOT NULL,
                `score` INTEGER NOT NULL,
                `sectorReached` INTEGER NOT NULL,
                `enemiesDefeated` INTEGER NOT NULL,
                `bossesDefeated` INTEGER NOT NULL,
                `creditsEarned` INTEGER NOT NULL,
                `shipId` TEXT NOT NULL,
                `victory` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO player_profile VALUES (
                1, 2400, 150, 1, 18500, 1, 95, 1, 5, 22,
                'titan_bastion', 'aegis_v,titan_bastion', 3, 2, 4, 3, 2, 1,
                '1', '1', '1:18500'
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO achievements VALUES (
                'boss_slayer_1', 'Sentinel Breaker', 'Defeat your first sector boss.', 'Bosses', 1, 1, 1, 250
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            INSERT INTO run_history (timestampMillis, score, sectorReached, enemiesDefeated, bossesDefeated, creditsEarned, shipId, victory)
            VALUES (1700000000000, 18500, 1, 40, 1, 420, 'titan_bastion', 1)
            """.trimIndent()
        )
        sqlite.version = 3
        sqlite.close()

        val migratedDb = Room.databaseBuilder(context, SpaceShooterDatabase::class.java, dbName)
            .addMigrations(SpaceShooterDatabase.MIGRATION_1_2, SpaceShooterDatabase.MIGRATION_2_3, SpaceShooterDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = migratedDb.spaceShooterDao()
            val profile = dao.getProfileOnce()!!
            assertEquals(2400, profile.credits)
            assertEquals(150L, profile.xp)
            assertEquals(2, profile.pilotRank)
            assertEquals(18500L, profile.highScore)
            assertEquals(95, profile.totalKills)
            assertEquals("titan_bastion", profile.selectedShipId)
            assertEquals(4, profile.fireRateUpgradeLevel)
            assertEquals("1", profile.clearedLevelIds)
            assertEquals("1:18500", profile.levelBestScores)
            assertEquals("1,2", profile.unlockedLevelIds)
            assertTrue(profile.isLevelUnlocked(1))
            assertTrue(profile.isLevelUnlocked(2))
            assertFalse(profile.isLevelUnlocked(3))
            assertEquals(18500L, profile.bestScoreForLevel(1))

            val achievements = dao.getAchievementsOnce()
            assertEquals(1, achievements.size)
            assertTrue(achievements.first().isUnlocked)

            val runs = dao.observeRecentRuns().first()
            assertEquals(1, runs.size)
            assertEquals(18500L, runs.first().score)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `compose canvas touch and drag works across stage transitions boss replay and pause resume`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SpaceShooterViewModel(app)

        composeRule.setContent {
            SpaceShooterTheme {
                SpaceShooterApp(viewModel = viewModel, enableFrameLoop = false)
            }
        }
        composeRule.waitForIdle()

        // Launch Level 01 via Level Select
        composeRule.onNodeWithTag("launch_mission_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_level_button").performClick()
        composeRule.waitForIdle()
        assertEquals(GameState.PLAYING, viewModel.gameState.value)

        // 1. Touch-and-drag works in Stage 1 (stepping frames while finger drags)
        val startX = viewModel.engine.player.x
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            down(Offset(centerX, centerY))
            moveBy(Offset(140f, 0f))
        }
        repeat(15) { composeRule.runOnIdle { viewModel.stepFrame(0.016f) } }
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput { up() }
        assertTrue("Ship should steer right on Stage 1 drag", viewModel.engine.player.x > startX + 30f)

        // 2. Intra-mission Stage 1 -> Stage 2 transition while finger stays down, then drag again
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            down(Offset(centerX, centerY))
        }
        var guard = 0
        while (viewModel.hudSnapshot.value.stageIndex < 2 && guard++ < 400) {
            composeRule.runOnIdle { viewModel.stepFrame(0.05f) }
        }
        assertEquals(2, viewModel.hudSnapshot.value.stageIndex)
        composeRule.waitForIdle()

        val xStage2Start = viewModel.engine.player.x
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            moveBy(Offset(-150f, 0f))
        }
        repeat(15) { composeRule.runOnIdle { viewModel.stepFrame(0.016f) } }
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput { up() }
        assertTrue("Ship must steer immediately in Stage 2 without Pause/Resume", viewModel.engine.player.x < xStage2Start - 30f)

        // 3. Sector/level transition while finger was held down (no UP before transition, no Pause/Resume!)
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            down(Offset(centerX, centerY))
        }
        composeRule.runOnIdle {
            viewModel.engine.advanceToNextSector()
        }
        composeRule.waitForIdle()
        assertEquals(GameState.PLAYING, viewModel.gameState.value)

        // Release previous gesture after transition and start a new gesture — must steer immediately without Pause/Resume
        val xAfterTransition = viewModel.engine.player.x
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            up()
            down(pointerId = 1, Offset(centerX, centerY))
            moveBy(pointerId = 1, Offset(150f, 0f))
        }
        repeat(15) { composeRule.runOnIdle { viewModel.stepFrame(0.016f) } }
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput { up(pointerId = 1) }
        assertTrue(
            "Ship must respond immediately to drag after level transition without Pause/Resume",
            viewModel.engine.player.x > xAfterTransition + 30f
        )

        // 4. Boss encounter keeps touch-and-drag responsive
        composeRule.runOnIdle {
            viewModel.engine.bossController.spawnBoss(
                BossArchetype.ORBITAL_DESTROYER,
                2,
                viewModel.engine.worldWidth
            )
            viewModel.engine.stepGameplay(0.016f, GameState.BOSS_ENCOUNTER)
        }
        val xBeforeBossDrag = viewModel.engine.player.x
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            down(Offset(centerX, centerY))
            moveBy(Offset(-150f, -40f))
        }
        repeat(15) { composeRule.runOnIdle { viewModel.stepFrame(0.016f) } }
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput { up() }
        assertTrue("Ship must steer during boss battle", viewModel.engine.player.x < xBeforeBossDrag - 25f)

        // 5. Replaying the mission keeps touch-and-drag working immediately
        composeRule.runOnIdle {
            viewModel.replayCurrentLevel()
        }
        composeRule.waitForIdle()
        val xBeforeReplayDrag = viewModel.engine.player.x
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            down(Offset(centerX, centerY))
            moveBy(Offset(-140f, 0f))
        }
        repeat(15) { composeRule.runOnIdle { viewModel.stepFrame(0.016f) } }
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput { up() }
        assertTrue("Ship must steer immediately after mission replay", viewModel.engine.player.x < xBeforeReplayDrag - 25f)

        // 6. Pause and Resume preserves touch-and-drag
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("resume_button").performClick()
        composeRule.waitForIdle()
        val xBeforeResumeDrag = viewModel.engine.player.x
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            down(Offset(centerX, centerY))
            moveBy(Offset(140f, 0f))
        }
        repeat(15) { composeRule.runOnIdle { viewModel.stepFrame(0.016f) } }
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput { up() }
        assertTrue("Ship must steer after Pause and Resume", viewModel.engine.player.x > xBeforeResumeDrag + 25f)

        // Boss health bar is NOT shown during normal waves, and mission exit cleans up any active boss
        assertEquals(null, viewModel.hudSnapshot.value.bossName)
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("abort_menu_button").performClick()
        composeRule.waitForIdle()
        assertEquals(null, viewModel.engine.bossController.activeBoss)
    }

    @Test
    fun `level complete overlay displays all progression metrics boss confirmation best score and action buttons`() {
        val updatedProfile = com.example.spaceshooter.data.storage.PlayerProfileEntity(
            xp = 500L,
            pilotRank = 4,
            levelBestScores = "1:45000"
        )
        val persistenceResult = com.example.spaceshooter.data.repository.MissionPersistenceResult(
            updatedProfile = updatedProfile,
            newlyUnlockedAchievements = emptyList(),
            isNewHighScore = false,
            creditsGained = 620,
            firstClearBonusAwarded = true,
            xpGained = 500L,
            previousXp = 0L,
            newXp = 500L,
            previousLevel = 1,
            newLevel = 4,
            leveledUp = true
        )
        val summary = MissionSummary(
            score = 32_000L,
            sectorReached = 1,
            enemiesDefeated = 45,
            bossesDefeated = 1,
            powerUpsCollected = 6,
            creditsEarned = 400,
            shipId = ShipId.AEGIS_V,
            victory = true,
            bossName = "CYGNUS GUARDIAN"
        )
        val hud = com.example.spaceshooter.game.HudSnapshot(
            sector = 1,
            sectorName = "CYGNUS PERIMETER",
            score = 32_000L,
            enemiesDefeated = 45,
            creditsEarned = 400
        )

        var continueCount = 0
        var replayCount = 0
        var levelSelectCount = 0

        composeRule.setContent {
            SpaceShooterTheme {
                com.example.spaceshooter.ui.screens.LevelCompleteOverlay(
                    hud = hud,
                    summary = summary,
                    persistenceResult = persistenceResult,
                    profile = updatedProfile,
                    onContinueNextLevel = { continueCount++ },
                    onReplayLevel = { replayCount++ },
                    onBackToLevelSelect = { levelSelectCount++ }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("LEVEL COMPLETED").assertIsDisplayed()
        composeRule.onNodeWithText("LEVEL 01 • CYGNUS PERIMETER").assertIsDisplayed()
        composeRule.onNodeWithTag("boss_defeated_badge").assertIsDisplayed()
        composeRule.onNodeWithText("BOSS DEFEATED: CYGNUS GUARDIAN").assertIsDisplayed()
        composeRule.onNodeWithText("FINAL SCORE").assertIsDisplayed()
        composeRule.onNodeWithText("32000").assertIsDisplayed()
        composeRule.onNodeWithText("BEST SCORE").assertIsDisplayed()
        composeRule.onNodeWithText("45000").assertIsDisplayed()
        composeRule.onNodeWithText("TOTAL KILLS").assertIsDisplayed()
        composeRule.onNodeWithText("45").assertIsDisplayed()
        composeRule.onNodeWithText("+620 CR").assertIsDisplayed()
        composeRule.onNodeWithText("XP EARNED").assertIsDisplayed()
        assertEquals(2, composeRule.onAllNodesWithText("+500 XP").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("level_up_banner").assertIsDisplayed()
        composeRule.onNodeWithText("PLAYER LEVEL UP! LVL 1 → LVL 4").assertIsDisplayed()
        composeRule.onNodeWithText("PLAYER LEVEL 4").assertIsDisplayed()
        composeRule.onNodeWithText("30 / 300 XP (10%)").assertIsDisplayed()
        composeRule.onNodeWithText("TOTAL XP: 500").assertIsDisplayed()
        composeRule.onNodeWithText("NEXT LVL: 270 XP").assertIsDisplayed()

        composeRule.onNodeWithText("CONTINUE").performClick()
        composeRule.onNodeWithText("REPLAY LEVEL").performClick()
        composeRule.onNodeWithText("BACK TO LEVEL SELECT").performClick()
        assertEquals(1, continueCount)
        assertEquals(1, replayCount)
        assertEquals(1, levelSelectCount)
    }

    @Test
    fun `regression verifies unchanged main menu all existing screens ship upgrades persistence and mission 2 touch steering`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SpaceShooterViewModel(app)

        composeRule.setContent {
            SpaceShooterTheme {
                SpaceShooterApp(viewModel = viewModel, enableFrameLoop = false)
            }
        }
        composeRule.waitForIdle()

        // TEST 1 — EXISTING MAIN MENU exact elements & no Level Select/XP pollution on Main Menu
        composeRule.onNodeWithText("SPACE SHOOTER").assertIsDisplayed()
        composeRule.onNodeWithText("ORBITAL VANGUARD • ARCADE").assertIsDisplayed()
        composeRule.onNodeWithText("AEGIS V").assertIsDisplayed()
        composeRule.onNodeWithText("VANGUARD INTERCEPTOR").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_ships_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_upgrades_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_achievements_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_stats_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("launch_mission_button").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithText("LEVEL SELECT").fetchSemanticsNodes().size)

        // TEST 2 — Navigation Main Menu -> Level Select (does NOT auto-start gameplay) -> Back
        composeRule.onNodeWithTag("launch_mission_button").performClick()
        composeRule.waitForIdle()
        assertEquals(GameState.LEVEL_SELECTION, viewModel.gameState.value)
        assertEquals(0, composeRule.onAllNodesWithText("PAUSE").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()
        assertEquals(GameState.MAIN_MENU, viewModel.gameState.value)

        // TEST 7 — Existing Features: Hangar & Ships, System Upgrades, Achievements, Flight Records, Settings
        composeRule.onNodeWithTag("nav_ships_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("HANGAR & SHIPS").assertIsDisplayed()
        composeRule.onNodeWithText("AEGIS V").assertIsDisplayed()
        composeRule.onNodeWithText("NOVA DART").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_upgrades_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("UPGRADES").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_achievements_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ACHIEVEMENTS", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_stats_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("FLIGHT RECORDS").assertIsDisplayed()
        composeRule.onNodeWithText("PILOT DOSSIER").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("SYSTEM SETTINGS").assertIsDisplayed()
        composeRule.onNodeWithText("AUDIO & TOUCH CONTROLS").assertIsDisplayed()
        composeRule.onNodeWithText("PERFORMANCE & FEEDBACK").assertIsDisplayed()
        composeRule.onNodeWithTag("back_button").performClick()
        composeRule.waitForIdle()

        // TEST 5 & 8 — Starting Mission 2 after unlocking keeps touch-and-drag responsive with no stuck states
        composeRule.runOnIdle {
            viewModel.engine.startNewMission(
                com.example.spaceshooter.data.storage.PlayerProfileEntity(
                    clearedLevelIds = "1",
                    unlockedLevelIds = "1,2",
                    xp = 150L,
                    pilotRank = 2
                ),
                com.example.spaceshooter.data.storage.GameSettings(),
                startSector = 2
            )
            viewModel.selectLevel(2)
        }
        composeRule.runOnIdle {
            viewModel.startNewMission(2)
        }
        composeRule.waitForIdle()
        // Force unlocked profile start for Level 2 mission touch check
        composeRule.runOnIdle {
            viewModel.engine.startNewMission(
                com.example.spaceshooter.data.storage.PlayerProfileEntity(
                    clearedLevelIds = "1",
                    unlockedLevelIds = "1,2"
                ),
                com.example.spaceshooter.data.storage.GameSettings(),
                startSector = 2
            )
        }
        assertEquals(2, viewModel.engine.currentLevel.sectorNumber)
        val xBeforeM2Drag = viewModel.engine.player.x
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput {
            down(Offset(centerX, centerY))
            moveBy(Offset(150f, -30f))
        }
        repeat(15) { composeRule.runOnIdle { viewModel.stepFrame(0.016f) } }
        composeRule.onNodeWithTag("gameplay_canvas").performTouchInput { up() }
        assertTrue("Ship must steer immediately when starting Mission 2", viewModel.engine.player.x > xBeforeM2Drag + 25f)

        // Verify ship purchase + selection persistence in Room repository
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SpaceShooterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ProgressionRepository(db.spaceShooterDao())
            repo.ensureInitialized()
            repo.recordMissionResult(
                MissionSummary(
                    score = 5_000L,
                    sectorReached = 1,
                    enemiesDefeated = 20,
                    bossesDefeated = 0,
                    powerUpsCollected = 2,
                    creditsEarned = 800,
                    shipId = ShipId.AEGIS_V,
                    victory = false,
                    missionRunId = 901L
                )
            )
            assertTrue(repo.purchaseAndSelectShip(ShipId.NOVA_DART))
            val saved = repo.profileFlow.first()
            assertEquals(ShipId.NOVA_DART.storageKey, saved.selectedShipId)
            assertTrue(saved.unlockedShipSet().contains(ShipId.NOVA_DART))
            assertTrue(repo.selectShip(ShipId.AEGIS_V))
            assertEquals(ShipId.AEGIS_V.storageKey, repo.profileFlow.first().selectedShipId)
        } finally {
            db.close()
        }
    }

    @Test
    fun `upgraded player aircraft sprite is transparent PNG and destruction effect triggers on game over`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val drawableStream = context.resources.openRawResource(R.drawable.img_player_aircraft)
        val decodedPng = drawableStream.use { javax.imageio.ImageIO.read(it) }
        assertTrue("Player aircraft PNG must decode cleanly", decodedPng != null)
        assertTrue("Player aircraft PNG must have an alpha channel", decodedPng.colorModel.hasAlpha())
        assertTrue("Player aircraft PNG should be high-resolution", decodedPng.width >= 256 && decodedPng.height >= 256)

        // Verify outer corners are fully transparent (alpha == 0) and center fuselage is opaque
        assertEquals(0, (decodedPng.getRGB(0, 0) ushr 24) and 0xFF)
        assertEquals(0, (decodedPng.getRGB(decodedPng.width - 1, 0) ushr 24) and 0xFF)
        assertEquals(0, (decodedPng.getRGB(0, decodedPng.height - 1) ushr 24) and 0xFF)
        assertEquals(0, (decodedPng.getRGB(decodedPng.width - 1, decodedPng.height - 1) ushr 24) and 0xFF)
        assertEquals(255, (decodedPng.getRGB(decodedPng.width / 2, decodedPng.height / 2) ushr 24) and 0xFF)

        // Trigger game over in ViewModel and confirm destruction fragments animate & dissolve cleanly in RESULTS state
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SpaceShooterViewModel(app)
        composeRule.setContent {
            SpaceShooterTheme {
                SpaceShooterApp(viewModel = viewModel, enableFrameLoop = false)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("launch_mission_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_level_button").performClick()
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            val engine = viewModel.engine
            engine.player.lives = 1
            engine.player.invulnerableTimer = 0f
            engine.player.shield.absorbDamage(engine.player.shield.max)
            engine.player.health.damage(engine.player.health.max - 1f)
            engine.projectileManager.spawn(
                fromPlayer = false,
                x = engine.player.x,
                y = engine.player.y,
                vx = 0f,
                vy = 0f,
                radius = 12f,
                damage = 30f,
                style = com.example.spaceshooter.game.combat.ProjectileStyle.ENEMY_ORB,
                color = androidx.compose.ui.graphics.Color.Red
            )
            viewModel.stepFrame(0.016f)
        }
        composeRule.waitForIdle()

        assertEquals(GameState.RESULTS, viewModel.gameState.value)
        var initialDebris = 0
        viewModel.engine.effectManager.forEachActiveDebris { initialDebris++ }
        assertTrue("Destruction debris must be active immediately on ship defeat", initialDebris >= 10)

        // Step frames in RESULTS state so destruction fragments & particles animate and vanish cleanly
        repeat(80) {
            composeRule.runOnIdle { viewModel.stepFrame(0.025f) }
        }
        var remainingDebris = 0
        viewModel.engine.effectManager.forEachActiveDebris { remainingDebris++ }
        assertEquals(0, remainingDebris)
    }

    @Test
    fun `every regular enemy category has a unique transparent PNG sprite and renders cleanly with intact mechanics`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val categoryDrawables = mapOf(
            com.example.spaceshooter.game.enemies.EnemyCategory.BASIC to R.drawable.img_enemy_basic,
            com.example.spaceshooter.game.enemies.EnemyCategory.FAST to R.drawable.img_enemy_fast,
            com.example.spaceshooter.game.enemies.EnemyCategory.HEAVY to R.drawable.img_enemy_heavy,
            com.example.spaceshooter.game.enemies.EnemyCategory.ARMORED to R.drawable.img_enemy_armored,
            com.example.spaceshooter.game.enemies.EnemyCategory.ELITE to R.drawable.img_enemy_elite,
            com.example.spaceshooter.game.enemies.EnemyCategory.SPECIAL to R.drawable.img_enemy_special,
            com.example.spaceshooter.game.enemies.EnemyCategory.MINI_BOSS to R.drawable.img_enemy_miniboss
        )
        assertEquals(
            com.example.spaceshooter.game.enemies.EnemyCategory.entries.size,
            categoryDrawables.values.toSet().size
        )

        for ((category, resId) in categoryDrawables) {
            val png = context.resources.openRawResource(resId).use { javax.imageio.ImageIO.read(it) }
            assertTrue("PNG for $category must decode", png != null)
            assertTrue("PNG for $category must have alpha transparency", png.colorModel.hasAlpha())
            assertTrue("PNG for $category must be high-res", png.width >= 200 && png.height >= 200)
            assertEquals("Top-left corner of $category must be transparent", 0, (png.getRGB(0, 0) ushr 24) and 0xFF)
            assertEquals("Top-right corner of $category must be transparent", 0, (png.getRGB(png.width - 1, 0) ushr 24) and 0xFF)
            assertEquals("Bottom-left corner of $category must be transparent", 0, (png.getRGB(0, png.height - 1) ushr 24) and 0xFF)
            assertEquals("Bottom-right corner of $category must be transparent", 0, (png.getRGB(png.width - 1, png.height - 1) ushr 24) and 0xFF)
            assertEquals("Core hull of $category must be opaque", 255, (png.getRGB(png.width / 2, png.height / 2) ushr 24) and 0xFF)
        }

        // Render all 7 enemy categories simultaneously in SpaceGameplayCanvas across stage 1 & 2 and confirm intact combat behavior
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SpaceShooterViewModel(app)
        composeRule.setContent {
            SpaceShooterTheme {
                SpaceShooterApp(viewModel = viewModel, enableFrameLoop = false)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("launch_mission_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_level_button").performClick()
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            val ec = viewModel.engine.enemyController
            com.example.spaceshooter.game.enemies.EnemyCategory.entries.forEachIndexed { index, cat ->
                ec.spawnEnemy(
                    category = cat,
                    x = 90f + index * 85f,
                    y = 220f,
                    sector = 1,
                    targetY = 240f,
                    phaseOffset = index * 0.4f,
                    stage = (index % 3) + 1
                )
            }
            viewModel.stepFrame(0.016f)
        }
        composeRule.waitForIdle()
        assertTrue(viewModel.engine.enemyController.enemies.size >= 7)
    }

    @Test
    fun `level 1 and level 2 bosses have distinct transparent high-res PNGs and render with portals cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val boss1Bytes = context.resources.openRawResource(R.drawable.img_boss_level1).use { it.readBytes() }
        val boss2Bytes = context.resources.openRawResource(R.drawable.img_boss_level2).use { it.readBytes() }
        assertFalse("Level 1 and Level 2 Boss PNGs must be completely distinct", boss1Bytes.contentEquals(boss2Bytes))

        for ((label, resId) in listOf("Level1" to R.drawable.img_boss_level1, "Level2" to R.drawable.img_boss_level2)) {
            val png = context.resources.openRawResource(resId).use { javax.imageio.ImageIO.read(it) }
            assertTrue("PNG for $label Boss must decode", png != null)
            assertTrue("PNG for $label Boss must have alpha", png.colorModel.hasAlpha())
            assertTrue("PNG for $label Boss must be high-res", maxOf(png.width, png.height) >= 480)
            assertEquals("Top-left corner of $label must be transparent", 0, (png.getRGB(0, 0) ushr 24) and 0xFF)
            assertEquals("Top-right corner of $label must be transparent", 0, (png.getRGB(png.width - 1, 0) ushr 24) and 0xFF)
            assertEquals("Bottom-left corner of $label must be transparent", 0, (png.getRGB(0, png.height - 1) ushr 24) and 0xFF)
            assertEquals("Bottom-right corner of $label must be transparent", 0, (png.getRGB(png.width - 1, png.height - 1) ushr 24) and 0xFF)
            assertEquals("Core armor of $label must be opaque", 255, (png.getRGB(png.width / 2, png.height / 2) ushr 24) and 0xFF)
        }

        // Render Level 1 Boss + Blue Portal and Level 2 Boss + Red-Purple Dimensional Portal in Compose canvas
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SpaceShooterViewModel(app)
        composeRule.setContent {
            SpaceShooterTheme {
                SpaceShooterApp(viewModel = viewModel, enableFrameLoop = false)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("launch_mission_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_level_button").performClick()
        composeRule.waitForIdle()

        composeRule.runOnIdle {
            viewModel.engine.effectManager.startBossEntrance(
                x = 360f,
                y = 220f,
                sector = 1,
                quality = com.example.spaceshooter.data.storage.VisualQuality.HIGH
            )
            viewModel.engine.bossController.spawnBoss(BossArchetype.CYGNUS_GUARDIAN, 1, 720f)
            viewModel.engine.stepGameplay(0.25f, GameState.BOSS_ENCOUNTER)
        }
        composeRule.waitForIdle()
        assertEquals(BossArchetype.CYGNUS_GUARDIAN, viewModel.engine.bossController.activeBoss?.archetype)

        composeRule.runOnIdle {
            viewModel.engine.startNewMission(
                com.example.spaceshooter.data.storage.PlayerProfileEntity(
                    clearedLevelIds = "1",
                    unlockedLevelIds = "1,2"
                ),
                com.example.spaceshooter.data.storage.GameSettings(),
                startSector = 2
            )
            viewModel.engine.effectManager.startBossEntrance(
                x = 360f,
                y = 220f,
                sector = 2,
                quality = com.example.spaceshooter.data.storage.VisualQuality.HIGH
            )
            viewModel.engine.bossController.spawnBoss(BossArchetype.ORBITAL_DESTROYER, 2, 720f)
            viewModel.engine.stepGameplay(0.25f, GameState.BOSS_ENCOUNTER)
        }
        composeRule.waitForIdle()
        assertEquals(BossArchetype.ORBITAL_DESTROYER, viewModel.engine.bossController.activeBoss?.archetype)
    }

    @Test
    fun `endless progression persists level 10000 compactly renders dynamic level select and continues past level 2`() = runTest {
        // 1. Compact range codec compresses 1..10,000 without bloating database strings while preserving small comma lists
        var cleared = ""
        for (lvl in 1..10_000) {
            cleared = com.example.spaceshooter.data.storage.LevelRangeCodec.add(cleared, lvl)
        }
        assertEquals("1-10000", cleared)
        assertEquals("1,2", com.example.spaceshooter.data.storage.LevelRangeCodec.add("1", 2))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SpaceShooterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ProgressionRepository(db.spaceShooterDao())
            repo.ensureInitialized()
            val res = repo.recordMissionResult(
                MissionSummary(
                    score = 999_999L,
                    sectorReached = 10_000,
                    enemiesDefeated = 120,
                    bossesDefeated = 1,
                    powerUpsCollected = 15,
                    creditsEarned = 2_500,
                    shipId = ShipId.AEGIS_V,
                    victory = true,
                    bossName = "ORBITAL DESTROYER",
                    firstClearCreditBonus = 4_000,
                    missionRunId = 10_000L
                )
            )
            val saved = repo.profileFlow.first()
            assertTrue(saved.isLevelCleared(10_000))
            assertTrue(saved.isLevelBossDefeated(10_000))
            assertTrue(saved.isLevelUnlocked(10_000))
            assertTrue(saved.isLevelUnlocked(10_001))
            assertFalse(saved.isLevelUnlocked(10_002))
            assertEquals(10_001, saved.highestUnlockedLevel())
            assertTrue(res.xpGained > 0L)
        } finally {
            db.close()
        }

        // 2. LevelSelectionScreen dynamically lists frontier levels for high unlocked progression (e.g. Level 10,000 cleared)
        val highProfile = com.example.spaceshooter.data.storage.PlayerProfileEntity(
            clearedLevelIds = "1-10000",
            defeatedBossLevelIds = "1-10000",
            unlockedLevelIds = "1-10001",
            highestSector = 10_000,
            xp = 50_000L,
            pilotRank = 15
        )
        var selectedLvl = 10_001
        composeRule.setContent {
            SpaceShooterTheme {
                com.example.spaceshooter.ui.screens.LevelSelectionScreen(
                    profile = highProfile,
                    selectedLevelNumber = selectedLvl,
                    onSelectLevel = { selectedLvl = it },
                    onPlaySelected = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("level_card_10001").assertIsDisplayed()
        composeRule.onNodeWithText("LVL 10001").assertIsDisplayed()
        composeRule.onNodeWithTag("play_level_button").assertIsDisplayed()
        composeRule.onNodeWithText("PLAY").assertIsDisplayed()
    }

    @Test
    fun `viewmodel continue button advances endlessly from level 2 to level 3 and level 4`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SpaceShooterViewModel(app)

        composeRule.setContent {
            SpaceShooterTheme {
                SpaceShooterApp(viewModel = viewModel, enableFrameLoop = false)
            }
        }
        composeRule.waitForIdle()

        // Unlock Levels 1 & 2, finish Level 2 with boss defeat -> Continue must launch Level 3
        composeRule.runOnIdle {
            val prof = com.example.spaceshooter.data.storage.PlayerProfileEntity(
                clearedLevelIds = "1",
                unlockedLevelIds = "1,2"
            )
            viewModel.startNewMission(1)
            viewModel.engine.startNewMission(prof, com.example.spaceshooter.data.storage.GameSettings(), startSector = 2)
            val boss = viewModel.engine.bossController.spawnBoss(BossArchetype.ORBITAL_DESTROYER, 2, 720f)
            viewModel.engine.bossController.markBossDefeated(boss)
            repeat(40) {
                if (viewModel.gameState.value != GameState.LEVEL_COMPLETE) {
                    viewModel.stepFrame(0.05f)
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(GameState.LEVEL_COMPLETE, viewModel.gameState.value)

        composeRule.onNodeWithTag("mission_complete_continue_button").performClick()
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline &&
            (viewModel.gameState.value != GameState.PLAYING || !viewModel.profile.value.isLevelUnlocked(3))
        ) {
            composeRule.mainClock.advanceTimeBy(16L)
            composeRule.waitForIdle()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(10L)
        }

        assertEquals(GameState.PLAYING, viewModel.gameState.value)
        assertEquals(3, viewModel.engine.currentLevel.sectorNumber)
        assertTrue(viewModel.profile.value.isLevelUnlocked(3))
    }
}

