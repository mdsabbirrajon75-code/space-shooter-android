package com.example.spaceshooter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.spaceshooter.config.PlayerXpProgress
import com.example.spaceshooter.config.PlayerXpSystem
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.levels.LevelCatalog
import com.example.spaceshooter.game.levels.LevelDefinition
import com.example.spaceshooter.game.levels.MissionDifficulty
import com.example.spaceshooter.ui.components.ArcadeActionButton
import com.example.spaceshooter.ui.components.CreditsChip
import com.example.spaceshooter.ui.components.SpacePanelCard
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.HullGreen
import com.example.ui.theme.SpaceBlue
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun LevelSelectionScreen(
    profile: PlayerProfileEntity,
    selectedLevelNumber: Int,
    onSelectLevel: (Int) -> Unit,
    onPlaySelected: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val xpProgress = PlayerXpSystem.calculateProgress(profile.xp)
    val highestUnlocked = profile.highestUnlockedLevel()
    val previewLockedLevel = if (highestUnlocked < Int.MAX_VALUE) highestUnlocked + 1 else Int.MAX_VALUE
    val displayedLevelNumbers = remember(highestUnlocked) {
        if (highestUnlocked <= 100) {
            (1..maxOf(2, previewLockedLevel)).toList()
        } else {
            val early = (1..5).toList()
            val frontierStart = maxOf(6, highestUnlocked - 25)
            val frontier = (frontierStart..previewLockedLevel).toList()
            (early + frontier).distinct()
        }
    }
    val levels = remember(displayedLevelNumbers) {
        displayedLevelNumbers.map { LevelCatalog.previewForSector(it) }
    }
    val selectedLevel = levels.firstOrNull { it.sectorNumber == selectedLevelNumber }
        ?: LevelCatalog.previewForSector(selectedLevelNumber.coerceAtLeast(1))
    val isSelectedUnlocked = profile.isLevelUnlocked(selectedLevel.sectorNumber)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header with Back button + Credits
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpaceSurfaceElevated,
                    border = BorderStroke(1.dp, SpaceBorder)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Main Menu",
                            tint = TextPrimary
                        )
                    }
                }
                Text(
                    text = "LEVEL SELECT",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
            CreditsChip(credits = profile.credits)
        }

        // Player XP Level & Progress Bar Card
        PlayerXpProgressCard(
            xpProgress = xpProgress,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("level_select_xp_card")
        )

        // Mission Cards List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(levels, key = { it.sectorNumber }) { level ->
                val unlocked = profile.isLevelUnlocked(level.sectorNumber)
                val cleared = profile.isLevelCleared(level.sectorNumber)
                val selected = level.sectorNumber == selectedLevel.sectorNumber
                val bestScore = profile.bestScoreForLevel(level.sectorNumber)

                MissionLevelCard(
                    level = level,
                    isUnlocked = unlocked,
                    isCleared = cleared,
                    isSelected = selected,
                    bestScore = bestScore,
                    onClick = { if (unlocked) onSelectLevel(level.sectorNumber) }
                )
            }
        }

        // Play Selected Level CTA
        ArcadeActionButton(
            text = if (isSelectedUnlocked) {
                "PLAY • LEVEL ${selectedLevel.sectorNumber.toString().padStart(2, '0')}"
            } else {
                "LOCKED"
            },
            onClick = { if (isSelectedUnlocked) onPlaySelected() },
            containerColor = if (isSelectedUnlocked) CyanHighlight else SpaceSurfaceElevated,
            contentColor = if (isSelectedUnlocked) SpaceDeepNavy else TextMuted,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("play_level_button")
        )
    }
}

@Composable
fun PlayerXpProgressCard(
    xpProgress: PlayerXpProgress,
    modifier: Modifier = Modifier,
    xpGainedLabel: String? = null
) {
    SpacePanelCard(
        modifier = modifier,
        borderColor = SpaceBlue.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PLAYER LEVEL ${xpProgress.level}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanHighlight
                    )
                    if (xpGainedLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GoldCredit.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, GoldCredit.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = xpGainedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldCredit,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${xpProgress.xpInCurrentLevel} / ${xpProgress.xpForNextLevel} XP (${xpProgress.progressPercent}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(SpaceSurfaceElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(xpProgress.progressRatio.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(CyanHighlight)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL XP: ${xpProgress.totalXp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = "NEXT LVL: ${xpProgress.xpRemainingForNextLevel} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanHighlight
                )
            }
        }
    }
}

@Composable
private fun MissionLevelCard(
    level: LevelDefinition,
    isUnlocked: Boolean,
    isCleared: Boolean,
    isSelected: Boolean,
    bestScore: Long,
    onClick: () -> Unit
) {
    val difficultyColor = when (level.difficulty) {
        MissionDifficulty.EASY -> HullGreen
        MissionDifficulty.NORMAL -> WarningAmber
        MissionDifficulty.HARD -> GoldCredit
        MissionDifficulty.EXTREME -> CrimsonAlert
    }
    val borderColor = when {
        !isUnlocked -> SpaceBorder
        isSelected -> CyanHighlight
        isCleared -> HullGreen.copy(alpha = 0.55f)
        else -> level.theme.nebulaPrimary.copy(alpha = 0.5f)
    }

    SpacePanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isUnlocked, onClick = onClick)
            .testTag("level_card_${level.sectorNumber}"),
        borderColor = borderColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LEVEL ${level.sectorNumber.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUnlocked) CyanHighlight else TextMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = difficultyColor.copy(alpha = if (isUnlocked) 0.18f else 0.08f),
                        border = BorderStroke(1.dp, difficultyColor.copy(alpha = if (isUnlocked) 0.65f else 0.25f))
                    ) {
                        Text(
                            text = level.difficulty.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnlocked) difficultyColor else TextMuted,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (isCleared) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = HullGreen.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, HullGreen.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "COMPLETED",
                                style = MaterialTheme.typography.labelSmall,
                                color = HullGreen,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = when {
                            !isUnlocked -> Icons.Filled.Lock
                            isCleared -> Icons.Filled.CheckCircle
                            else -> Icons.Filled.PlayArrow
                        },
                        contentDescription = if (isUnlocked) "Unlocked" else "Locked",
                        tint = when {
                            !isUnlocked -> TextMuted
                            isCleared -> HullGreen
                            else -> CyanHighlight
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            !isUnlocked -> "LOCKED"
                            isSelected -> "SELECTED"
                            else -> "UNLOCKED"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            !isUnlocked -> TextMuted
                            isSelected -> CyanHighlight
                            else -> TextSecondary
                        }
                    )
                }
            }

            Text(
                text = level.sectorName,
                style = MaterialTheme.typography.titleLarge,
                color = if (isUnlocked) TextPrimary else TextMuted
            )

            Text(
                text = level.description,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isUnlocked) TextSecondary else TextMuted
            )

            Text(
                text = if (isUnlocked) {
                    "${level.totalStages} STAGES • BOSS: ${level.bossArchetype.bossName}"
                } else {
                    "CLEAR LEVEL ${(level.sectorNumber - 1).toString().padStart(2, '0')} TO UNLOCK • BOSS: ${level.bossArchetype.bossName}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isUnlocked) CyanHighlight else TextMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (bestScore > 0L) "BEST SCORE: $bestScore" else "BEST SCORE: —",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnlocked) TextPrimary else TextMuted
                )
                Text(
                    text = if (isCleared) {
                        "XP CLAIMED"
                    } else {
                        "+${level.clearXpReward} CLEAR • +${level.bossXpReward} BOSS XP"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnlocked) GoldCredit else TextMuted
                )
            }
        }
    }
}
