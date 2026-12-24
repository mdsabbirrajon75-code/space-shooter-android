package com.example.spaceshooter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.spaceshooter.config.PlayerXpProgress
import com.example.spaceshooter.config.PlayerXpSystem
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.game.levels.LevelCatalog
import com.example.spaceshooter.ui.components.CreditsChip
import com.example.spaceshooter.ui.components.SpacePanelCard
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.SpaceBlue
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
    val previewLockedEnd = if (highestUnlocked <= Int.MAX_VALUE - 6) highestUnlocked + 6 else Int.MAX_VALUE
    val displayedLevelNumbers = remember(highestUnlocked) {
        if (highestUnlocked <= 100) {
            (1..maxOf(8, previewLockedEnd)).toList()
        } else {
            val early = (1..5).toList()
            val frontierStart = maxOf(6, highestUnlocked - 20)
            val frontier = (frontierStart..previewLockedEnd).toList()
            (early + frontier).distinct()
        }
    }
    val levels = remember(displayedLevelNumbers) {
        displayedLevelNumbers.map { LevelCatalog.previewForSector(it) }
    }
    val selectedIndex = remember(levels, selectedLevelNumber) {
        levels.indexOfFirst { it.sectorNumber == selectedLevelNumber }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    var lockedHintLevel by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex > 1) {
            listState.scrollToItem(index = (selectedIndex - 1).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SpaceVoid, SpaceDeepNavy, Color(0xFF0A1228))
                )
            )
    ) {
        // Full-bleed winding cosmic nebula star-lane map
        LazyColumn(
            state = listState,
            reverseLayout = true,
            contentPadding = PaddingValues(top = 196.dp, bottom = 36.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("level_map_list")
        ) {
            itemsIndexed(levels, key = { _, lvl -> lvl.sectorNumber }) { index, level ->
                val unlocked = profile.isLevelUnlocked(level.sectorNumber)
                val cleared = profile.isLevelCleared(level.sectorNumber)
                val selected = level.sectorNumber == selectedLevelNumber && unlocked
                val bestScore = profile.bestScoreForLevel(level.sectorNumber)
                val hasPrev = index > 0
                val hasNext = index < levels.lastIndex
                val isPrevCleared = hasPrev && profile.isLevelCleared(levels[index - 1].sectorNumber)
                val isNextUnlocked = hasNext && profile.isLevelUnlocked(levels[index + 1].sectorNumber)

                val rowHeight = if (selected) 186.dp else 132.dp
                val xFrac = nodeHorizontalFraction(level.sectorNumber)
                val placePopupOnRight = xFrac <= 0.56f

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .zIndex(if (selected) 10f else 1f)
                ) {
                    val containerW = maxWidth
                    val centeredContainerW = minOf(containerW, 560.dp)
                    val horizontalPadding = (containerW - centeredContainerW) * 0.5f
                    val orbContainerSize = 86.dp
                    val nodeCenterX = horizontalPadding + centeredContainerW * xFrac
                    val orbOffsetX = (nodeCenterX - orbContainerSize * 0.5f)
                        .coerceIn(horizontalPadding + 6.dp, containerW - horizontalPadding - orbContainerSize - 6.dp)

                    // Deep cosmic nebula backdrop & continuous Bézier star-lane path
                    StarLaneRowBackdrop(
                        levelNumber = level.sectorNumber,
                        hasPrev = hasPrev,
                        hasNext = hasNext,
                        isCurrentUnlocked = unlocked,
                        isPrevCleared = isPrevCleared,
                        isNextUnlocked = isNextUnlocked
                    )

                    // Minimal orbital level node (number or lock icon ONLY)
                    CosmicLevelNodeOrb(
                        levelNumber = level.sectorNumber,
                        isUnlocked = unlocked,
                        isCleared = cleared,
                        isSelected = selected,
                        onClick = {
                            if (unlocked) {
                                lockedHintLevel = null
                                onSelectLevel(level.sectorNumber)
                            } else {
                                lockedHintLevel = level.sectorNumber
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = orbOffsetX)
                            .zIndex(2f)
                    )

                    // Compact floating preview popup anchored right beside the active node
                    if (selected) {
                        val popupOffsetModifier = if (placePopupOnRight) {
                            Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = (orbOffsetX + orbContainerSize - 4.dp).coerceAtMost(containerW - 208.dp))
                        } else {
                            Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = (containerW - orbOffsetX + 2.dp).coerceAtLeast(10.dp))
                        }
                        FloatingNodePreviewPopup(
                            visible = true,
                            level = level,
                            isUnlocked = unlocked,
                            isCleared = cleared,
                            bestScore = bestScore,
                            onPlayClick = onPlaySelected,
                            modifier = popupOffsetModifier.zIndex(5f)
                        )
                    }
                }
            }
        }

        // Top floating header + preserved XP Progress Card (settings/other chrome untouched)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SpaceVoid.copy(alpha = 0.96f),
                            SpaceDeepNavy.copy(alpha = 0.88f),
                            Color.Transparent
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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

            PlayerXpProgressCard(
                xpProgress = xpProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("level_select_xp_card")
            )

            AnimatedVisibility(
                visible = lockedHintLevel != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val target = lockedHintLevel ?: 2
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpaceSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, SpaceBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Clear Level ${(target - 1).coerceAtLeast(1)} to unlock Level $target",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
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
