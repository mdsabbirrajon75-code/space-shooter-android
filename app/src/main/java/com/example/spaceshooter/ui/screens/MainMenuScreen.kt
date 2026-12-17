package com.example.spaceshooter.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import com.example.spaceshooter.ui.components.ArcadeActionButton
import com.example.spaceshooter.ui.components.CreditsChip
import com.example.spaceshooter.ui.components.ShipPreviewCanvas
import com.example.spaceshooter.ui.components.SpaceLogoBadge
import com.example.spaceshooter.ui.components.SpacePanelCard
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceBlue
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    profile: PlayerProfileEntity,
    frameTick: Long,
    onPlayClick: () -> Unit,
    onShipsClick: () -> Unit,
    onUpgradesClick: () -> Unit,
    onAchievementsClick: () -> Unit,
    onStatsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val selectedShip = CombatBalanceConfiguration.getShip(ShipId.fromKey(profile.selectedShipId))
    val thrusterPhase = (frameTick % 360L) * 0.25f

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_space_nebula_banner_1797335565029),
            contentDescription = "Space nebula backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.24f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SpaceDeepNavy.copy(alpha = 0.78f),
                            Color.Transparent,
                            SpaceDeepNavy.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Logo + Status Row
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SpaceLogoBadge()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SpaceSurfaceElevated,
                        border = BorderStroke(1.dp, SpaceBorder)
                    ) {
                        Text(
                            text = "RANK ${profile.pilotRank} • BEST ${profile.highScore}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanHighlight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    CreditsChip(credits = profile.credits)
                }
            }

            // Middle: Scrollable Ship Showcase + Vertical Menu Navigation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SpacePanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = selectedShip.primaryColor.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ShipPreviewCanvas(
                            spec = selectedShip,
                            thrusterPhase = thrusterPhase,
                            modifier = Modifier.size(84.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "ACTIVE FIGHTER",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight
                            )
                            Text(
                                text = selectedShip.displayName.uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = selectedShip.roleTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = selectedShip.primaryColor
                            )
                            Text(
                                text = selectedShip.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2
                            )
                        }
                    }
                }

                // Vertical stack of command buttons
                MenuRowButton(
                    title = stringResource(R.string.menu_ships),
                    subtitle = "${profile.unlockedShipSet().size}/4 Starships Unlocked",
                    icon = Icons.Filled.RocketLaunch,
                    accent = CyanHighlight,
                    onClick = onShipsClick,
                    modifier = Modifier.testTag("nav_ships_button")
                )
                MenuRowButton(
                    title = stringResource(R.string.menu_upgrades),
                    subtitle = "Hull, Shields, Fire Rate & Magnet",
                    icon = Icons.Filled.Build,
                    accent = SpaceBlue,
                    onClick = onUpgradesClick,
                    modifier = Modifier.testTag("nav_upgrades_button")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuTileButton(
                        title = stringResource(R.string.menu_achievements),
                        subtitle = "Honors",
                        icon = Icons.Filled.EmojiEvents,
                        accent = GoldCredit,
                        onClick = onAchievementsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_achievements_button")
                    )
                    MenuTileButton(
                        title = stringResource(R.string.menu_stats),
                        subtitle = "Sector ${profile.highestSector}",
                        icon = Icons.Filled.BarChart,
                        accent = NebulaViolet,
                        onClick = onStatsClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_stats_button")
                    )
                }
                MenuRowButton(
                    title = stringResource(R.string.menu_settings),
                    subtitle = "Audio, Visual Quality & Touch Sensitivity • v${CombatBalanceConfiguration.GAMEPLAY_VERSION}",
                    icon = Icons.Filled.Settings,
                    accent = TextSecondary,
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("nav_settings_button")
                )
            }

            // Bottom Launch Mission CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "TOUCH & DRAG ANYWHERE • AUTO-FIRE ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                ArcadeActionButton(
                    text = stringResource(R.string.menu_play),
                    onClick = onPlayClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_mission_button")
                )
            }
        }
    }
}

@Composable
private fun MenuRowButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SpaceSurfaceElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(68.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SpaceSurfaceElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
