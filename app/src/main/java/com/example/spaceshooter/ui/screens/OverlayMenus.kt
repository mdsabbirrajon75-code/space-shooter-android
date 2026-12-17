package com.example.spaceshooter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.spaceshooter.config.PlayerXpSystem
import com.example.spaceshooter.data.repository.MissionPersistenceResult
import com.example.spaceshooter.data.repository.MissionSummary
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.HudSnapshot
import com.example.spaceshooter.game.levels.LevelCatalog
import com.example.spaceshooter.ui.components.ArcadeActionButton
import com.example.spaceshooter.ui.components.SpacePanelCard
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.HullGreen
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PauseOverlay(
    hud: HudSnapshot,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onMainMenu: () -> Unit
) {
    BackHandler(onBack = onResume)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB030611))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        SpacePanelCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pause_overlay"),
            borderColor = CyanHighlight.copy(alpha = 0.6f)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "SECTOR ${hud.sector} • SCORE ${hud.score} • ${hud.creditsEarned} CR",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanHighlight
                )
                Spacer(modifier = Modifier.height(4.dp))
                ArcadeActionButton(
                    text = stringResource(R.string.pause_resume),
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_button")
                )
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("restart_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SpaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text(stringResource(R.string.pause_restart), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_settings_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SpaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text(stringResource(R.string.pause_settings), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("abort_menu_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert)
                ) {
                    Text(stringResource(R.string.pause_main_menu), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun LevelCompleteOverlay(
    hud: HudSnapshot,
    summary: MissionSummary?,
    persistenceResult: MissionPersistenceResult?,
    profile: PlayerProfileEntity,
    onContinueNextLevel: () -> Unit,
    onReplayLevel: () -> Unit,
    onBackToLevelSelect: () -> Unit
) {
    BackHandler(onBack = onBackToLevelSelect)

    val activeProfile = persistenceResult?.updatedProfile ?: profile
    val xpProgress = PlayerXpSystem.calculateProgress(activeProfile.xp)
    val levelDef = LevelCatalog.previewForSector(hud.sector)
    val isFirstClearPending = persistenceResult == null && !profile.isLevelCleared(hud.sector)
    val xpGained = persistenceResult?.xpGained ?: if (isFirstClearPending) {
        (levelDef.clearXpReward + levelDef.bossXpReward).toLong()
    } else {
        0L
    }
    val finalScore = summary?.score ?: hud.score
    val bestScore = maxOf(activeProfile.bestScoreForLevel(hud.sector), finalScore)
    val isNewLevelBest = finalScore > 0L && (
        persistenceResult?.isNewHighScore == true || finalScore > profile.bestScoreForLevel(hud.sector)
    )
    val totalKills = summary?.enemiesDefeated ?: hud.enemiesDefeated
    val creditsGained = persistenceResult?.creditsGained ?: (
        (summary?.creditsEarned ?: hud.creditsEarned) +
            if (isFirstClearPending) levelDef.completionCreditBonus else 0
    )
    val bossLabel = summary?.bossName ?: hud.bossName ?: levelDef.bossArchetype.bossName

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB030714))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        SpacePanelCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mission_complete_overlay"),
            borderColor = HullGreen.copy(alpha = 0.7f)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "LEVEL COMPLETED",
                    style = MaterialTheme.typography.headlineMedium,
                    color = HullGreen
                )
                Text(
                    text = "LEVEL ${hud.sector.toString().padStart(2, '0')} • ${hud.sectorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanHighlight
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HullGreen.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, HullGreen.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("boss_defeated_badge")
                ) {
                    Text(
                        text = "BOSS DEFEATED: $bossLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = HullGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (isNewLevelBest) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CyanHighlight.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("new_best_score_badge")
                    ) {
                        Text(
                            text = "NEW BEST SCORE!",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanHighlight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (persistenceResult?.leveledUp == true) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldCredit.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, GoldCredit),
                        modifier = Modifier.testTag("level_up_banner")
                    ) {
                        Text(
                            text = "PLAYER LEVEL UP! LVL ${persistenceResult.previousLevel} → LVL ${persistenceResult.newLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCredit,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryMetric("FINAL SCORE", finalScore.toString(), CyanHighlight)
                    SummaryMetric("BEST SCORE", bestScore.toString(), GoldCredit)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryMetric("TOTAL KILLS", totalKills.toString(), TextPrimary)
                    SummaryMetric("CREDITS", "+$creditsGained CR", GoldCredit)
                    SummaryMetric("XP EARNED", "+$xpGained XP", HullGreen)
                }

                PlayerXpProgressCard(
                    xpProgress = xpProgress,
                    xpGainedLabel = if (xpGained > 0L) "+$xpGained XP" else "REPLAY • 0 BONUS XP",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(2.dp))
                ArcadeActionButton(
                    text = "CONTINUE",
                    onClick = onContinueNextLevel,
                    containerColor = HullGreen,
                    contentColor = SpaceDeepNavy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mission_complete_continue_button")
                )
                OutlinedButton(
                    onClick = onReplayLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mission_complete_replay_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanHighlight)
                ) {
                    Text("REPLAY LEVEL", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onBackToLevelSelect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mission_complete_level_select_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SpaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text("BACK TO LEVEL SELECT", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ResultsScreen(
    summary: MissionSummary?,
    persistenceResult: MissionPersistenceResult?,
    profile: PlayerProfileEntity,
    onRetry: () -> Unit,
    onLevelSelect: () -> Unit,
    onMainMenu: () -> Unit
) {
    BackHandler(onBack = onMainMenu)

    val victory = summary?.victory == true
    val score = summary?.score ?: 0L
    val bestScore = persistenceResult?.updatedProfile?.highScore ?: score
    val isNewHigh = persistenceResult?.isNewHighScore == true
    val activeProfile = persistenceResult?.updatedProfile ?: profile
    val xpProgress = PlayerXpSystem.calculateProgress(activeProfile.xp)
    val xpGained = persistenceResult?.xpGained ?: 0L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCE040712))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        SpacePanelCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (victory) HullGreen else CrimsonAlert.copy(alpha = 0.7f)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (victory) stringResource(R.string.results_victory) else stringResource(R.string.results_gameover),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (victory) HullGreen else CrimsonAlert
                )
                if (isNewHigh) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldCredit.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, GoldCredit)
                    ) {
                        Text(
                            text = "NEW HIGH SCORE!",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCredit,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryMetric("FINAL SCORE", score.toString(), CyanHighlight)
                    SummaryMetric("BEST SCORE", bestScore.toString(), GoldCredit)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryMetric("LEVEL", (summary?.sectorReached ?: 1).toString(), TextPrimary)
                    SummaryMetric("KILLS", (summary?.enemiesDefeated ?: 0).toString(), TextPrimary)
                    SummaryMetric("REWARD", "+${summary?.creditsEarned ?: 0} CR", GoldCredit)
                }

                if (persistenceResult?.leveledUp == true) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldCredit.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, GoldCredit),
                        modifier = Modifier.testTag("results_level_up_banner")
                    ) {
                        Text(
                            text = "PLAYER LEVEL UP! LVL ${persistenceResult.previousLevel} → LVL ${persistenceResult.newLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldCredit,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                PlayerXpProgressCard(
                    xpProgress = xpProgress,
                    xpGainedLabel = if (xpGained > 0L) "+$xpGained XP" else "+0 XP",
                    modifier = Modifier.fillMaxWidth()
                )

                val unlocked = persistenceResult?.newlyUnlockedAchievements.orEmpty()
                if (unlocked.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SpaceSurfaceElevated,
                        border = BorderStroke(1.dp, GoldCredit.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ACHIEVEMENTS UNLOCKED",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldCredit
                            )
                            unlocked.forEach { ach ->
                                Text(
                                    text = "• ${ach.title} (+${ach.rewardCredits} CR)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                ArcadeActionButton(
                    text = stringResource(R.string.results_retry),
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("results_retry_button")
                )
                OutlinedButton(
                    onClick = onLevelSelect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("results_level_select_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SpaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text("BACK TO LEVEL SELECT", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("results_menu_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SpaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                ) {
                    Text(stringResource(R.string.results_menu), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}
