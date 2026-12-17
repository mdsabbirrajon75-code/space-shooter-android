package com.example.spaceshooter.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.spaceshooter.game.components.GameState
import com.example.spaceshooter.ui.components.SpaceGameplayCanvas
import com.example.spaceshooter.ui.screens.AchievementsScreen
import com.example.spaceshooter.ui.screens.GameplayHudOverlay
import com.example.spaceshooter.ui.screens.LevelCompleteOverlay
import com.example.spaceshooter.ui.screens.LevelSelectionScreen
import com.example.spaceshooter.ui.screens.MainMenuScreen
import com.example.spaceshooter.ui.screens.PauseOverlay
import com.example.spaceshooter.ui.screens.ResultsScreen
import com.example.spaceshooter.ui.screens.SettingsScreen
import com.example.spaceshooter.ui.screens.ShipSelectionScreen
import com.example.spaceshooter.ui.screens.StatisticsScreen
import com.example.spaceshooter.ui.screens.UpgradesScreen
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.SpaceVoid

@Composable
fun SpaceShooterApp(
    viewModel: SpaceShooterViewModel = viewModel(),
    enableFrameLoop: Boolean = true
) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val recentRuns by viewModel.recentRuns.collectAsStateWithLifecycle()
    val hud by viewModel.hudSnapshot.collectAsStateWithLifecycle()
    val lastSummary by viewModel.lastSummary.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastMissionResult.collectAsStateWithLifecycle()
    val selectedLevel by viewModel.selectedLevelNumber.collectAsStateWithLifecycle()
    val frameTick by viewModel.frameTick.collectAsStateWithLifecycle()

    var hintTimerNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(gameState) {
        if (gameState == GameState.PLAYING && hud.sector == 1 && hud.waveIndex == 1 && hud.score == 0L) {
            hintTimerNanos = System.nanoTime() + 4_000_000_000L
        }
    }

    // Real-time 60Hz+ Compose frame loop
    if (enableFrameLoop) {
        LaunchedEffect(Unit) {
            var lastNanos = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                viewModel.stepFrame(dt)
            }
        }
    }

    if (gameState == GameState.PLAYING || gameState == GameState.BOSS_ENCOUNTER) {
        BackHandler {
            viewModel.pauseGame()
        }
    }

    // Full-screen edge-to-edge vertical portrait container (no fixed aspectRatio letterboxing)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .testTag("fullscreen_game_root")
    ) {
        SpaceGameplayCanvas(
            engine = viewModel.engine,
            gameState = gameState,
            visualQuality = settings.visualQuality,
            frameTick = frameTick
        )

        when (gameState) {
            GameState.LOADING -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CyanHighlight)
                }
            }
            GameState.MAIN_MENU -> {
                MainMenuScreen(
                    profile = profile,
                    frameTick = frameTick,
                    onPlayClick = { viewModel.openLevelSelection() },
                    onShipsClick = { viewModel.navigateTo(GameState.SHIP_SELECTION) },
                    onUpgradesClick = { viewModel.navigateTo(GameState.UPGRADES) },
                    onAchievementsClick = { viewModel.navigateTo(GameState.ACHIEVEMENTS) },
                    onStatsClick = { viewModel.navigateTo(GameState.STATISTICS) },
                    onSettingsClick = { viewModel.openSettings(fromPause = false) }
                )
            }
            GameState.LEVEL_SELECTION -> {
                LevelSelectionScreen(
                    profile = profile,
                    selectedLevelNumber = selectedLevel,
                    onSelectLevel = { viewModel.selectLevel(it) },
                    onPlaySelected = { viewModel.startNewMission(selectedLevel) },
                    onBack = { viewModel.navigateTo(GameState.MAIN_MENU) }
                )
            }
            GameState.SHIP_SELECTION -> {
                ShipSelectionScreen(
                    profile = profile,
                    frameTick = frameTick,
                    onSelectOrUnlock = { viewModel.selectOrUnlockShip(it) },
                    onBack = { viewModel.navigateTo(GameState.MAIN_MENU) }
                )
            }
            GameState.UPGRADES -> {
                UpgradesScreen(
                    profile = profile,
                    onPurchaseUpgrade = { viewModel.purchaseUpgrade(it) },
                    onBack = { viewModel.navigateTo(GameState.MAIN_MENU) }
                )
            }
            GameState.ACHIEVEMENTS -> {
                AchievementsScreen(
                    achievements = achievements,
                    credits = profile.credits,
                    onBack = { viewModel.navigateTo(GameState.MAIN_MENU) }
                )
            }
            GameState.STATISTICS -> {
                StatisticsScreen(
                    profile = profile,
                    recentRuns = recentRuns,
                    onBack = { viewModel.navigateTo(GameState.MAIN_MENU) }
                )
            }
            GameState.SETTINGS -> {
                SettingsScreen(
                    settings = settings,
                    onMusicChange = viewModel::updateMusicVolume,
                    onSfxChange = viewModel::updateSfxVolume,
                    onQualityChange = viewModel::updateVisualQuality,
                    onScreenEffectsChange = viewModel::updateScreenEffects,
                    onSensitivityChange = viewModel::updateTouchSensitivity,
                    onHapticsChange = viewModel::updateHaptics,
                    onBack = { viewModel.closeSettings() }
                )
            }
            GameState.PLAYING, GameState.BOSS_ENCOUNTER -> {
                val showHint = System.nanoTime() < hintTimerNanos
                GameplayHudOverlay(
                    hud = hud,
                    showTouchHint = showHint,
                    onPauseClick = { viewModel.pauseGame() }
                )
            }
            GameState.PAUSED -> {
                GameplayHudOverlay(
                    hud = hud,
                    showTouchHint = false,
                    onPauseClick = { viewModel.resumeGame() }
                )
                PauseOverlay(
                    hud = hud,
                    onResume = { viewModel.resumeGame() },
                    onRestart = { viewModel.replayCurrentLevel() },
                    onSettings = { viewModel.openSettings(fromPause = true) },
                    onMainMenu = { viewModel.navigateTo(GameState.MAIN_MENU) }
                )
            }
            GameState.LEVEL_COMPLETE -> {
                GameplayHudOverlay(
                    hud = hud,
                    showTouchHint = false,
                    onPauseClick = {}
                )
                LevelCompleteOverlay(
                    hud = hud,
                    summary = lastSummary,
                    persistenceResult = lastResult,
                    profile = profile,
                    onContinueNextLevel = { viewModel.continueNextSector() },
                    onReplayLevel = { viewModel.replayCurrentLevel() },
                    onBackToLevelSelect = { viewModel.openLevelSelection() }
                )
            }
            GameState.GAME_OVER, GameState.RESULTS -> {
                ResultsScreen(
                    summary = lastSummary,
                    persistenceResult = lastResult,
                    profile = profile,
                    onRetry = { viewModel.replayCurrentLevel() },
                    onLevelSelect = { viewModel.openLevelSelection() },
                    onMainMenu = { viewModel.navigateTo(GameState.MAIN_MENU) }
                )
            }
        }
    }
}
