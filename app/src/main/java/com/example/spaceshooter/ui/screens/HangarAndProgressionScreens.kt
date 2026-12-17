package com.example.spaceshooter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.config.UpgradeType
import com.example.spaceshooter.data.storage.AchievementEntity
import com.example.spaceshooter.data.storage.GameSettings
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.data.storage.RunHistoryEntity
import com.example.spaceshooter.data.storage.VisualQuality
import com.example.spaceshooter.ui.components.ArcadeActionButton
import com.example.spaceshooter.ui.components.CreditsChip
import com.example.spaceshooter.ui.components.ShipPreviewCanvas
import com.example.spaceshooter.ui.components.SpacePanelCard
import com.example.spaceshooter.ui.components.StatProgressBar
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.HullGreen
import com.example.ui.theme.ShieldBlue
import com.example.ui.theme.SpaceBlue
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
private fun ScreenTopHeader(
    title: String,
    credits: Int? = null,
    onBack: () -> Unit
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
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1
            )
        }
        if (credits != null) {
            CreditsChip(credits = credits)
        }
    }
}

@Composable
fun ShipSelectionScreen(
    profile: PlayerProfileEntity,
    frameTick: Long,
    onSelectOrUnlock: (ShipId) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val unlocked = profile.unlockedShipSet()
    val selectedId = ShipId.fromKey(profile.selectedShipId)
    val thrusterPhase = (frameTick % 360L) * 0.25f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader(title = "HANGAR & SHIPS", credits = profile.credits, onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(CombatBalanceConfiguration.ships, key = { it.id.storageKey }) { ship ->
                val isUnlocked = unlocked.contains(ship.id)
                val isSelected = ship.id == selectedId
                val canAfford = profile.credits >= ship.unlockCost

                SpacePanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = when {
                        isSelected -> CyanHighlight
                        isUnlocked -> ship.primaryColor.copy(alpha = 0.5f)
                        else -> SpaceBorder
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShipPreviewCanvas(
                                spec = ship,
                                thrusterPhase = thrusterPhase,
                                modifier = Modifier.size(64.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ship.displayName.uppercase(), style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) CyanHighlight.copy(alpha = 0.18f) else SpaceSurfaceElevated
                                    ) {
                                        Text(
                                            text = when {
                                                isSelected -> "EQUIPPED"
                                                isUnlocked -> "OWNED"
                                                else -> "${ship.unlockCost} CR"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isSelected -> CyanHighlight
                                                isUnlocked -> HullGreen
                                                else -> GoldCredit
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(ship.roleTag, style = MaterialTheme.typography.labelSmall, color = ship.primaryColor)
                                Text(ship.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatProgressBar(
                                "HULL",
                                ship.baseMaxHealth / 150f,
                                HullGreen,
                                ship.baseMaxHealth.toInt().toString(),
                                modifier = Modifier.weight(1f)
                            )
                            StatProgressBar(
                                "SHIELD",
                                ship.baseMaxShield / 100f,
                                ShieldBlue,
                                ship.baseMaxShield.toInt().toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatProgressBar(
                                "POWER",
                                ship.baseDamage / 26f,
                                GoldCredit,
                                ship.baseDamage.toInt().toString(),
                                modifier = Modifier.weight(1f)
                            )
                            StatProgressBar(
                                "AGILITY",
                                ship.speedMultiplier / 1.3f,
                                CyanHighlight,
                                "${(ship.speedMultiplier * 100).toInt()}%",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        ArcadeActionButton(
                            text = when {
                                isSelected -> "ACTIVE"
                                isUnlocked -> "EQUIP SHIP"
                                canAfford -> "UNLOCK (${ship.unlockCost} CR)"
                                else -> "NEED ${ship.unlockCost} CR"
                            },
                            onClick = { if (!isSelected && (isUnlocked || canAfford)) onSelectOrUnlock(ship.id) },
                            containerColor = when {
                                isSelected -> SpaceSurfaceElevated
                                isUnlocked -> CyanHighlight
                                canAfford -> GoldCredit
                                else -> SpaceSurfaceElevated
                            },
                            contentColor = if (isSelected || (!isUnlocked && !canAfford)) TextMuted else SpaceDeepNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ship_action_${ship.id.storageKey}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UpgradesScreen(
    profile: PlayerProfileEntity,
    onPurchaseUpgrade: (UpgradeType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader(title = "UPGRADES", credits = profile.credits, onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(UpgradeType.entries) { type ->
                val level = profile.upgradeLevel(type)
                val maxed = level >= type.maxLevel
                val cost = CombatBalanceConfiguration.upgradeCost(type, level)
                val affordable = !maxed && profile.credits >= cost

                SpacePanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(type.title.uppercase(), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(type.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        StatProgressBar(
                            label = "TIER",
                            ratio = level.toFloat() / type.maxLevel.toFloat(),
                            barColor = CyanHighlight,
                            valueText = "$level / ${type.maxLevel}"
                        )
                        Button(
                            onClick = { onPurchaseUpgrade(type) },
                            enabled = affordable,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upgrade_${type.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (maxed) SpaceSurfaceElevated else GoldCredit,
                                contentColor = SpaceDeepNavy,
                                disabledContainerColor = SpaceSurfaceElevated,
                                disabledContentColor = TextMuted
                            )
                        ) {
                            Text(
                                text = if (maxed) "MAXED" else "UPGRADE • $cost CR",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    achievements: List<AchievementEntity>,
    credits: Int,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val unlockedCount = achievements.count { it.isUnlocked }
        ScreenTopHeader(
            title = "ACHIEVEMENTS ($unlockedCount/${achievements.size})",
            credits = credits,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(achievements, key = { it.id }) { ach ->
                SpacePanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (ach.isUnlocked) GoldCredit.copy(alpha = 0.65f) else SpaceBorder
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (ach.isUnlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                            contentDescription = ach.title,
                            tint = if (ach.isUnlocked) GoldCredit else TextMuted,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ach.title.uppercase(), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "+${ach.rewardCredits} CR",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ach.isUnlocked) HullGreen else GoldCredit
                                )
                            }
                            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            StatProgressBar(
                                label = ach.category.uppercase(),
                                ratio = ach.currentProgress.toFloat() / ach.targetProgress.coerceAtLeast(1).toFloat(),
                                barColor = if (ach.isUnlocked) GoldCredit else SpaceBlue,
                                valueText = "${ach.currentProgress} / ${ach.targetProgress}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatisticsScreen(
    profile: PlayerProfileEntity,
    recentRuns: List<RunHistoryEntity>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader(title = "FLIGHT RECORDS", credits = profile.credits, onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SpacePanelCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("PILOT DOSSIER", style = MaterialTheme.typography.titleLarge, color = CyanHighlight)
                        StatLine("Pilot Rank", "Rank ${profile.pilotRank} (${profile.xp} XP)")
                        StatLine("High Score", profile.highScore.toString())
                        StatLine("Highest Sector", "Sector ${profile.highestSector}")
                        StatLine("Total Sorties", profile.totalMissionsPlayed.toString())
                        StatLine("Hostiles Destroyed", profile.totalKills.toString())
                        StatLine("Bosses Defeated", profile.totalBossesDefeated.toString())
                        StatLine("Power-Ups Collected", profile.totalPowerUpsCollected.toString())
                    }
                }
            }

            item {
                Text("RECENT MISSIONS", style = MaterialTheme.typography.titleLarge, color = CyanHighlight)
            }

            if (recentRuns.isEmpty()) {
                item {
                    SpacePanelCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No sorties logged yet. Launch a mission to record flight telemetry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(recentRuns, key = { it.id }) { run ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SpaceSurfaceElevated,
                        border = BorderStroke(1.dp, SpaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Sector ${run.sectorReached} • ${if (run.victory) "CLEARED" else "LOST"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (run.victory) HullGreen else TextPrimary
                                )
                                Text(
                                    text = "${run.enemiesDefeated} Kills • +${run.creditsEarned} CR",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = run.score.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = CyanHighlight
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onMusicChange: (Float) -> Unit,
    onSfxChange: (Float) -> Unit,
    onQualityChange: (VisualQuality) -> Unit,
    onScreenEffectsChange: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTopHeader(title = "SYSTEM SETTINGS", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpacePanelCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("AUDIO & TOUCH CONTROLS", style = MaterialTheme.typography.titleLarge, color = CyanHighlight)

                    SliderSetting("Music Volume", settings.musicVolume, 0f..1f, "${(settings.musicVolume * 100).toInt()}%", onMusicChange)
                    SliderSetting("SFX Volume", settings.sfxVolume, 0f..1f, "${(settings.sfxVolume * 100).toInt()}%", onSfxChange)
                    SliderSetting(
                        "Touch Drag Sensitivity",
                        settings.touchSensitivity,
                        0.6f..2.0f,
                        "${String.format("%.2f", settings.touchSensitivity)}x",
                        onSensitivityChange
                    )
                }
            }

            SpacePanelCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("PERFORMANCE & FEEDBACK", style = MaterialTheme.typography.titleLarge, color = CyanHighlight)

                    Text("Visual Effects Quality", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VisualQuality.entries.forEach { quality ->
                            val selected = settings.visualQuality == quality
                            Surface(
                                onClick = { onQualityChange(quality) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CyanHighlight.copy(alpha = 0.2f) else SpaceSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) CyanHighlight else SpaceBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = quality.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) CyanHighlight else TextSecondary,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }

                    SwitchSetting(
                        title = "Screen Shake & EMP Flashes",
                        checked = settings.screenEffectsEnabled,
                        onCheckedChange = onScreenEffectsChange
                    )
                    SwitchSetting(
                        title = "Haptic Impact Feedback",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onHapticsChange
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderSetting(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = CyanHighlight)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = CyanHighlight, activeTrackColor = CyanHighlight)
        )
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = SpaceDeepNavy, checkedTrackColor = CyanHighlight)
        )
    }
}
