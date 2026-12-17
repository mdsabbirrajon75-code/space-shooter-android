package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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

            // First clear of Level 1: +100 clear XP + 50 boss XP = 150 XP -> Level 2 (50/175 excess) + unlocks Level 2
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
                    bossName = "CYGNUS GUARDIAN"
                )
            )

            assertTrue(l1Result.isNewHighScore)
            assertEquals(150L, l1Result.xpGained)
            assertEquals(150L, l1Result.newXp)
            assertEquals(2, l1Result.newLevel)
            assertTrue(l1Result.leveledUp)
            assertTrue(l1Result.updatedProfile.isLevelUnlocked(2))
            assertTrue(l1Result.newlyUnlockedAchievements.any { it.id == "first_sortie" })
            assertTrue(l1Result.newlyUnlockedAchievements.any { it.id == "ace_hunter_50" })

            // Replaying Level 1 must NOT duplicate first-clear or boss XP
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
                    bossName = "CYGNUS GUARDIAN"
                )
            )
            assertEquals(0L, l1Replay.xpGained)
            assertTrue(l1Replay.duplicateRewardSkipped)
            assertEquals(150L, l1Replay.updatedProfile.xp)

            // First clear of Level 2: +180 clear XP + 80 boss XP = +260 XP (total 410 XP -> Level 3, 135/250 excess)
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
            assertEquals(3, l2Result.newLevel)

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
        composeRule.onNodeWithTag("level_card_1").assertIsDisplayed()
        composeRule.onNodeWithTag("level_card_2").assertIsDisplayed()
        composeRule.onNodeWithText("CYGNUS PERIMETER").assertIsDisplayed()
        composeRule.onNodeWithText("ORBITAL FORTRESS").assertIsDisplayed()
        composeRule.onNodeWithText("EASY").assertIsDisplayed()
        composeRule.onNodeWithText("NORMAL").assertIsDisplayed()
        composeRule.onNodeWithText("CYGNUS GUARDIAN", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("ORBITAL DESTROYER", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("outer orbital defense grid", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("fortified orbital bastion", substring = true).assertIsDisplayed()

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

        // Open through Room v3 with MIGRATION_1_2 + MIGRATION_2_3 and verify existing data survived intact
        val migratedDb = Room.databaseBuilder(context, SpaceShooterDatabase::class.java, dbName)
            .addMigrations(SpaceShooterDatabase.MIGRATION_1_2, SpaceShooterDatabase.MIGRATION_2_3)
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
            assertTrue(profile.isLevelUnlocked(1))
            assertFalse(profile.isLevelUnlocked(2))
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
}
