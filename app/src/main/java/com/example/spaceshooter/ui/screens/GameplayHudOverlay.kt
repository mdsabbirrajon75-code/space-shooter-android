package com.example.spaceshooter.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.spaceshooter.game.HudSnapshot
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.HullGreen
import com.example.ui.theme.ShieldBlue
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

@Composable
fun GameplayHudOverlay(
    hud: HudSnapshot,
    showTouchHint: Boolean,
    onPauseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top Portrait HUD Bar: Hull/Shield/Lives on left, Score/Sector/Pause on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpaceDeepNavy.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 112.dp, max = 160.dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HudMeterBar(
                            label = "HP",
                            value = hud.health,
                            max = hud.maxHealth,
                            color = if (hud.health / hud.maxHealth.coerceAtLeast(1f) < 0.3f) CrimsonAlert else HullGreen
                        )
                        HudMeterBar(
                            label = "SH",
                            value = hud.shield,
                            max = hud.maxShield,
                            color = ShieldBlue
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "LIVES",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            repeat(hud.lives) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Life",
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SpaceDeepNavy.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (hud.scoreMultiplier > 1) {
                                    Text(
                                        text = "${hud.scoreMultiplier}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldCredit
                                    )
                                }
                                Text(
                                    text = hud.score.toString().padStart(6, '0'),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "LVL ${hud.sector} • S${hud.stageIndex}/${hud.totalStages} • +${hud.creditsEarned}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = SpaceDeepNavy.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.55f))
                    ) {
                        IconButton(
                            onClick = onPauseClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = "Pause Game",
                                tint = TextPrimary
                            )
                        }
                    }
                }
            }

            // Boss Health Bar spanning cleanly below Top HUD
            if (hud.bossName != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpaceDeepNavy.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("boss_health_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = hud.bossName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${hud.bossHealth.toInt().coerceAtLeast(0)}/${hud.bossMaxHealth.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "PHASE ${hud.bossPhase}/3",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1E293B))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(hud.bossHealthRatio.coerceIn(0f, 1f))
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CrimsonAlert)
                            )
                        }
                    }
                }
            }

            // Compact side/top active power-up pills
            if (hud.activePowerUps.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    hud.activePowerUps.take(4).forEach { active ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SpaceSurface.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, active.definition.color.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "${active.definition.shortBadge} ${active.remainingSec.toInt() + 1}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = active.definition.color,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Sector / Event Banner
            AnimatedVisibility(
                visible = hud.bannerMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpaceDeepNavy.copy(alpha = 0.84f),
                    border = BorderStroke(
                        1.dp,
                        if (hud.isBossWarning) CrimsonAlert else CyanHighlight.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = hud.bannerMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hud.isBossWarning) WarningAmber else CyanHighlight,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Brief non-blocking bottom touch hint
        AnimatedVisibility(
            visible = showTouchHint,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SpaceDeepNavy.copy(alpha = 0.74f),
                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.4f))
            ) {
                Text(
                    text = stringResource(R.string.touch_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanHighlight,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun HudMeterBar(
    label: String,
    value: Float,
    max: Float,
    color: Color
) {
    val ratio = if (max > 0f) (value / max).coerceIn(0f, 1f) else 0f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.width(24.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1E293B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}
