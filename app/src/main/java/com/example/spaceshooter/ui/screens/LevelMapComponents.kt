package com.example.spaceshooter.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spaceshooter.game.levels.LevelDefinition
import com.example.spaceshooter.game.levels.MissionDifficulty
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanBright
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.GoldCredit
import com.example.ui.theme.HullGreen
import com.example.ui.theme.NebulaIndigo
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceBlue
import com.example.ui.theme.SpaceBorder
import com.example.ui.theme.SpaceDeepNavy
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * Deterministic horizontal S-curve lane position (0.0..1.0) for a given level number.
 * Cycles smoothly across left, center-left, center-right, and right so the map reads
 * like a winding celestial journey without hugging screen edges.
 */
internal fun nodeHorizontalFraction(levelNumber: Int): Float = when ((levelNumber - 1).mod(8)) {
    0 -> 0.24f
    1 -> 0.44f
    2 -> 0.72f
    3 -> 0.78f
    4 -> 0.56f
    5 -> 0.26f
    6 -> 0.20f
    else -> 0.46f
}

/**
 * Picks a distinct deep cosmic nebula color pair per 5-level zone cluster.
 */
internal fun zoneNebulaColors(levelNumber: Int): Pair<Color, Color> = when (((levelNumber - 1) / 5).mod(4)) {
    0 -> Color(0xFF0C3A5E) to NebulaIndigo.copy(alpha = 0.24f)      // Levels 1-5: Cyan-Indigo Drift
    1 -> NebulaViolet.copy(alpha = 0.30f) to Color(0xFF4C1130)      // Levels 6-10: Violet-Crimson Rift
    2 -> Color(0xFF0B4A4A) to WarningAmber.copy(alpha = 0.16f)      // Levels 11-15: Teal-Amber Expanse
    else -> Color(0xFF1A2B66) to Color(0xFF581C87).copy(alpha = 0.26f) // Levels 16+: Deep Cosmic Horizon
}

/**
 * Full-bleed Canvas backdrop for one row in the winding star-lane map:
 * draws the zone's ambient nebula bloom, twinkling stars, and mathematically seamless
 * cubic Bézier star-lane connectors to the previous and next nodes.
 */
@Composable
internal fun StarLaneRowBackdrop(
    levelNumber: Int,
    hasPrev: Boolean,
    hasNext: Boolean,
    isCurrentUnlocked: Boolean,
    isPrevCleared: Boolean,
    isNextUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val (nebulaA, nebulaB) = remember(levelNumber) { zoneNebulaColors(levelNumber) }
    val curFrac = remember(levelNumber) { nodeHorizontalFraction(levelNumber) }
    val prevFrac = remember(levelNumber) { nodeHorizontalFraction((levelNumber - 1).coerceAtLeast(1)) }
    val nextFrac = remember(levelNumber) { nodeHorizontalFraction(levelNumber + 1) }

    val pathDash = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f) }
    val starSeeds = remember(levelNumber) {
        val base = levelNumber * 131
        List(7) { idx ->
            val h = ((base + idx * 97) * 2654435761L).ushr(12).toFloat()
            val xf = ((h % 997f) / 997f).coerceIn(0.04f, 0.96f)
            val yf = ((((base + idx * 53) * 1103515245L).ushr(14) % 991L).toFloat() / 991f).coerceIn(0.08f, 0.92f)
            val r = 1.2f + (idx % 3) * 0.95f
            val alpha = 0.22f + (idx % 4) * 0.14f
            Triple(Offset(xf, yf), r, alpha)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * curFrac
        val cy = h * 0.5f

        // 1. Deep cosmic nebula wash anchored near alternating sides of the zone
        val nebulaCenterX = if ((levelNumber / 2) % 2 == 0) w * 0.25f else w * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(nebulaA.copy(alpha = 0.34f), nebulaB.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(nebulaCenterX, cy),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(nebulaCenterX, cy)
        )

        // Subtle secondary glow behind the active orbital beacon
        if (isCurrentUnlocked) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyanHighlight.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = 128f
                ),
                radius = 128f,
                center = Offset(cx, cy)
            )
        }

        // 2. Ambient star dust dots
        for ((pos, rad, a) in starSeeds) {
            drawCircle(
                color = if (rad > 2.4f) CyanBright.copy(alpha = a) else TextPrimary.copy(alpha = a),
                radius = rad,
                center = Offset(pos.x * w, pos.y * h)
            )
        }

        // 3. Seamless C1 cubic Bézier star-lane connectors clipped strictly to this row
        clipRect(0f, 0f, w, h) {
            val path = Path()
            if (hasPrev) {
                val px = w * prevFrac
                path.reset()
                path.moveTo(cx, cy)
                path.cubicTo(cx, h, px, h, px, h * 1.5f)
                if (isPrevCleared || isCurrentUnlocked) {
                    drawPath(
                        path = path,
                        color = (if (isPrevCleared) HullGreen else CyanHighlight).copy(alpha = 0.24f),
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = path,
                        color = (if (isPrevCleared) HullGreen else CyanHighlight).copy(alpha = 0.85f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                } else {
                    drawPath(
                        path = path,
                        color = SpaceBorder.copy(alpha = 0.72f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round, pathEffect = pathDash)
                    )
                }
            }

            if (hasNext) {
                val nx = w * nextFrac
                path.reset()
                path.moveTo(cx, cy)
                path.cubicTo(cx, 0f, nx, 0f, nx, -h * 0.5f)
                if (isNextUnlocked) {
                    drawPath(
                        path = path,
                        color = CyanHighlight.copy(alpha = 0.24f),
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = path,
                        color = CyanHighlight.copy(alpha = 0.88f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                } else {
                    drawPath(
                        path = path,
                        color = SpaceBorder.copy(alpha = 0.68f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round, pathEffect = pathDash)
                    )
                }
            }
        }
    }
}

/**
 * Minimal orbital map node displaying crisp level number OR lock icon only.
 */
@Composable
internal fun CosmicLevelNodeOrb(
    levelNumber: Int,
    isUnlocked: Boolean,
    isCleared: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "node_pulse_$levelNumber")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val orbSize = if (isSelected && isUnlocked) 68.dp else 60.dp
    val ringColor = when {
        !isUnlocked -> SpaceBorder
        isSelected -> CyanHighlight
        isCleared -> HullGreen
        else -> SpaceBlue
    }
    val innerBrush = when {
        !isUnlocked -> Brush.radialGradient(listOf(SpaceSurfaceElevated, SpaceDeepNavy))
        isSelected -> Brush.radialGradient(listOf(Color(0xFF0E7490), Color(0xFF0A2540)))
        isCleared -> Brush.radialGradient(listOf(Color(0xFF065F46), Color(0xFF052024)))
        else -> Brush.radialGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0E1B3A)))
    }

    Box(
        modifier = modifier
            .size(86.dp)
            .drawBehind {
                if (isSelected && isUnlocked) {
                    drawCircle(
                        color = CyanHighlight.copy(alpha = pulseAlpha),
                        radius = (size.minDimension * 0.44f) * pulseScale
                    )
                    drawCircle(
                        color = CyanBright.copy(alpha = pulseAlpha * 0.85f),
                        radius = (size.minDimension * 0.39f) * (1f + (pulseScale - 1f) * 0.45f),
                        style = Stroke(width = 2.4f)
                    )
                } else if (isCleared) {
                    drawCircle(
                        color = HullGreen.copy(alpha = 0.22f),
                        radius = size.minDimension * 0.41f
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(orbSize)
                .shadow(
                    elevation = if (isSelected && isUnlocked) 12.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = ringColor,
                    spotColor = ringColor
                )
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag("level_card_$levelNumber"),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isSelected && isUnlocked) 3.dp else 2.dp,
                color = ringColor
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(innerBrush),
                contentAlignment = Alignment.Center
            ) {
                if (isUnlocked) {
                    Text(
                        text = levelNumber.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (levelNumber >= 1000) 15.sp else if (levelNumber >= 100) 18.sp else 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (isSelected) Color.White else TextPrimary,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Level $levelNumber locked",
                        tint = TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact floating preview card positioned right beside the currently selected node,
 * containing mission details and the Launch button without cluttering the map orbs.
 */
@Composable
internal fun FloatingNodePreviewPopup(
    visible: Boolean,
    level: LevelDefinition,
    isUnlocked: Boolean,
    isCleared: Boolean,
    bestScore: Long,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val difficultyColor = when (level.difficulty) {
        MissionDifficulty.EASY -> HullGreen
        MissionDifficulty.NORMAL -> WarningAmber
        MissionDifficulty.HARD -> GoldCredit
        MissionDifficulty.EXTREME -> CrimsonAlert
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ),
        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.90f),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 178.dp, max = 228.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = CyanHighlight,
                    spotColor = CyanHighlight
                ),
            shape = RoundedCornerShape(16.dp),
            color = SpaceSurface.copy(alpha = 0.96f),
            border = BorderStroke(
                width = 1.4.dp,
                color = if (isUnlocked) CyanHighlight.copy(alpha = 0.82f) else SpaceBorder
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LVL ${level.sectorNumber.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isUnlocked) CyanHighlight else TextMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = difficultyColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, difficultyColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = level.difficulty.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = difficultyColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                Text(
                    text = level.sectorName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = level.bossArchetype.bossName,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (bestScore > 0L) "BEST $bestScore" else "${level.totalStages} STAGES",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary
                    )
                    Text(
                        text = if (isCleared) "CLEARED" else "+${level.clearXpReward} XP",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isCleared) HullGreen else GoldCredit
                    )
                }

                if (isUnlocked) {
                    Button(
                        onClick = onPlayClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanHighlight,
                            contentColor = SpaceDeepNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(top = 2.dp)
                            .testTag("play_level_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Launch Level ${level.sectorNumber}",
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "PLAY",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SpaceSurfaceElevated,
                        border = BorderStroke(1.dp, SpaceBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked",
                                tint = TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "CLEAR LVL ${level.sectorNumber - 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
