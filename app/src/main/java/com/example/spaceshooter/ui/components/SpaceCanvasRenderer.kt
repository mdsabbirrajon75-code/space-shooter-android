package com.example.spaceshooter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.config.ShipSpec
import com.example.spaceshooter.data.storage.VisualQuality
import com.example.spaceshooter.game.GameEngine
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.bosses.BossAssetCatalog
import com.example.spaceshooter.game.bosses.BossEntity
import com.example.spaceshooter.game.bosses.BossLifecycleState
import com.example.spaceshooter.game.bosses.BossNozzleSpec
import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.components.GameState
import com.example.spaceshooter.game.effects.BossEntranceTheme
import com.example.spaceshooter.game.effects.BossEntranceVisual
import com.example.spaceshooter.game.enemies.AsteroidObstacle
import com.example.spaceshooter.game.enemies.EnemyEntity
import com.example.spaceshooter.game.enemies3d.Enemy3DModelCatalog
import com.example.spaceshooter.game.player.PlayerShipState
import com.example.spaceshooter.game.powerups.PowerUpId
import com.example.spaceshooter.game.powerups.PowerUpPickupEntity
import com.example.spaceshooter.ui.gl3d.Enemy3DTextureView
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SpaceGameplayCanvas(
    engine: GameEngine,
    gameState: GameState,
    visualQuality: VisualQuality,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val playerAircraftBitmap = remember(resources) {
        runCatching {
            ImageBitmap.imageResource(resources, R.drawable.img_player_aircraft)
        }.getOrNull()
    }
    val bossBitmaps = remember(resources) {
        BossAssetCatalog.allConfigs.associate { cfg ->
            cfg.archetype to runCatching {
                ImageBitmap.imageResource(resources, cfg.drawableResId)
            }.getOrNull()
        }
    }
    val textMeasurer = rememberTextMeasurer()
    val reusablePath = remember { Path() }
    val isPlayableState = gameState == GameState.PLAYING || gameState == GameState.BOSS_ENCOUNTER
    val currentIsPlayable by rememberUpdatedState(isPlayableState)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawing = WindowInsets.safeDrawing
    val safeTopPx = safeDrawing.getTop(density).toFloat()
    val safeBottomPx = safeDrawing.getBottom(density).toFloat()
    val safeLeftPx = safeDrawing.getLeft(density, layoutDirection).toFloat()
    val safeRightPx = safeDrawing.getRight(density, layoutDirection).toFloat()

    var canvasWidthPx by remember { mutableFloatStateOf(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlayableState) {
        if (!isPlayableState) {
            engine.touchController.onTouchCancelled()
        }
    }

    LaunchedEffect(canvasWidthPx, canvasHeightPx, safeTopPx, safeBottomPx, safeLeftPx, safeRightPx) {
        if (canvasWidthPx > 10f && canvasHeightPx > 10f) {
            engine.updateViewport(canvasWidthPx, canvasHeightPx)
            val scale = minOf(
                canvasWidthPx / engine.worldWidth,
                canvasHeightPx / engine.worldHeight
            ).coerceAtLeast(0.01f)
            engine.updateSafeInsets(
                topWorld = safeTopPx / scale,
                bottomWorld = safeBottomPx / scale,
                leftWorld = safeLeftPx / scale,
                rightWorld = safeRightPx / scale
            )
        }
    }

    val isMenuOnly = gameState == GameState.MAIN_MENU ||
        gameState == GameState.LEVEL_SELECTION ||
        gameState == GameState.SHIP_SELECTION ||
        gameState == GameState.UPGRADES ||
        gameState == GameState.ACHIEVEMENTS ||
        gameState == GameState.STATISTICS ||
        gameState == GameState.SETTINGS

    val shakeMag = if (engine.effectManager.screenShakeTimer > 0f) engine.effectManager.screenShakeIntensity else 0f
    val shakeX = remember(frameTick, shakeMag) {
        if (shakeMag > 0f) (Random.nextFloat() - 0.5f) * shakeMag else 0f
    }
    val shakeY = remember(frameTick, shakeMag) {
        if (shakeMag > 0f) (Random.nextFloat() - 0.5f) * shakeMag else 0f
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Layer 1: Deep Space Backdrop, Nebulae, Starfield, Asteroids, Pickups & 3D Depth Shadows
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val worldScale = minOf(size.width / engine.worldWidth, size.height / engine.worldHeight)
            val offsetX = (size.width - engine.worldWidth * worldScale) * 0.5f
            val offsetY = (size.height - engine.worldHeight * worldScale) * 0.5f

            val theme = engine.currentLevel.theme
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(theme.spaceTop, theme.spaceBottom, Color(0xFF03050D))
                )
            )

            withTransform({
                translate(left = offsetX, top = offsetY)
                scale(scaleX = worldScale, scaleY = worldScale, pivot = Offset.Zero)
                if (shakeMag > 0f) translate(left = shakeX, top = shakeY)
            }) {
                val w = engine.worldWidth
                val h = engine.worldHeight

                if (visualQuality.drawNebulae) {
                    for (cloud in engine.effectManager.nebulae) {
                        val cx = cloud.xRatio * w
                        val cy = cloud.yRatio * h
                        val c = if (cloud.isPrimary) theme.nebulaPrimary else theme.nebulaSecondary
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(c.copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = cloud.radius
                            ),
                            radius = cloud.radius,
                            center = Offset(cx, cy)
                        )
                    }
                }

                val maxStars = visualQuality.starCount.coerceAtMost(engine.effectManager.stars.size)
                for (i in 0 until maxStars) {
                    val star = engine.effectManager.stars[i]
                    drawCircle(
                        color = theme.starTint.copy(alpha = star.alpha),
                        radius = star.size,
                        center = Offset(star.xRatio * w, star.yRatio * h)
                    )
                }

                if (isMenuOnly) return@withTransform

                for (rock in engine.enemyController.asteroids) {
                    if (rock.active) drawAsteroid(rock, reusablePath)
                }

                for (pickup in engine.powerUpManager.pickups) {
                    if (pickup.active) drawPowerUpPickup(pickup, textMeasurer)
                }

                // Soft grounded 3D ambient shadow beneath active enemy spacecraft
                for (enemy in engine.enemyController.enemies) {
                    if (enemy.active) drawEnemy3DShadow(enemy)
                }
            }
        }

        // Layer 2: Real-Time OpenGL ES PBR 3D Enemy Aircraft Renderer (GLB LOD0/LOD1 + 3D Thrusters)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx -> Enemy3DTextureView(ctx) },
            update = { view ->
                @Suppress("UNUSED_EXPRESSION")
                frameTick
                view.syncFromEngine(
                    engine = engine,
                    gameState = gameState,
                    visualQuality = visualQuality,
                    shakeX = shakeX,
                    shakeY = shakeY
                )
            }
        )

        // Layer 3: Foreground Interactive Combat Canvas (Enemy HP Bars, Bosses, Projectiles, AEGIS V, FX & Touch Input)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gameplay_canvas")
                .onSizeChanged { intSize ->
                    val w = intSize.width.toFloat()
                    val h = intSize.height.toFloat()
                    canvasWidthPx = w
                    canvasHeightPx = h
                    engine.updateViewport(w, h)
                    if (w > 10f && h > 10f) {
                        val scale = minOf(w / engine.worldWidth, h / engine.worldHeight).coerceAtLeast(0.01f)
                        engine.updateSafeInsets(
                            topWorld = safeTopPx / scale,
                            bottomWorld = safeBottomPx / scale,
                            leftWorld = safeLeftPx / scale,
                            rightWorld = safeRightPx / scale
                        )
                    }
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (!currentIsPlayable) {
                                if (engine.touchController.isActivelyTouching()) {
                                    engine.touchController.onTouchCancelled()
                                }
                                continue
                            }

                            val canvasWidth = size.width.toFloat().coerceAtLeast(1f)
                            val canvasHeight = size.height.toFloat().coerceAtLeast(1f)
                            val renderScale = minOf(canvasWidth / engine.worldWidth, canvasHeight / engine.worldHeight)
                            val worldScale = 1f / renderScale.coerceAtLeast(0.01f)

                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.isEmpty()) {
                                val trackedId = engine.touchController.currentPointerId
                                if (trackedId != null) {
                                    engine.touchController.onTouchUp(trackedId)
                                } else if (engine.touchController.isActivelyTouching()) {
                                    engine.touchController.onTouchCancelled()
                                }
                                continue
                            }

                            val trackedId = engine.touchController.currentPointerId
                            val activeChange = if (trackedId != null) {
                                pressedChanges.firstOrNull { it.id.value == trackedId }
                            } else {
                                null
                            } ?: pressedChanges.first().also {
                                engine.touchController.forceBindPointer(it.id.value)
                            }

                            val delta = activeChange.position - activeChange.previousPosition
                            if (delta != Offset.Zero) {
                                engine.touchController.onTouchDrag(
                                    pointerId = activeChange.id.value,
                                    deltaWorldX = delta.x * worldScale,
                                    deltaWorldY = delta.y * worldScale,
                                    worldWidth = engine.worldWidth,
                                    worldHeight = engine.worldHeight
                                )
                            }
                            if (event.type == PointerEventType.Move || event.type == PointerEventType.Press) {
                                activeChange.consume()
                            }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            if (isMenuOnly) return@Canvas

            val worldScale = minOf(size.width / engine.worldWidth, size.height / engine.worldHeight)
            val offsetX = (size.width - engine.worldWidth * worldScale) * 0.5f
            val offsetY = (size.height - engine.worldHeight * worldScale) * 0.5f

            withTransform({
                translate(left = offsetX, top = offsetY)
                scale(scaleX = worldScale, scaleY = worldScale, pivot = Offset.Zero)
                if (shakeMag > 0f) translate(left = shakeX, top = shakeY)
            }) {
                val w = engine.worldWidth
                val h = engine.worldHeight

                // Mini HP bars cleanly anchored above damaged 3D enemies
                for (enemy in engine.enemyController.enemies) {
                    if (enemy.active && enemy.health.ratio < 0.99f) {
                        drawEnemy3DHpBar(enemy)
                    }
                }

                // Boss Cinematic Entrance Portal & Boss Entity
                if (engine.effectManager.bossEntrance.active) {
                    drawBossEntrancePortal(engine.effectManager.bossEntrance, reusablePath)
                }
                engine.bossController.activeBoss?.let { boss ->
                    drawBoss(
                        boss = boss,
                        bitmap = bossBitmaps[boss.archetype],
                        entrance = engine.effectManager.bossEntrance,
                        path = reusablePath
                    )
                }

            // 8. Projectiles
            engine.projectileManager.forEachActive { p ->
                when (p.style) {
                    ProjectileStyle.RAIL_LANCE -> {
                        drawLine(
                            color = Color.White,
                            start = Offset(p.x, p.y + 18f),
                            end = Offset(p.x, p.y - 18f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = p.color.copy(alpha = 0.65f),
                            start = Offset(p.x, p.y + 24f),
                            end = Offset(p.x, p.y - 24f),
                            strokeWidth = 10f,
                            cap = StrokeCap.Round
                        )
                    }
                    ProjectileStyle.SEEKER_MISSILE -> {
                        drawCircle(p.color.copy(alpha = 0.35f), p.radius * 1.9f, Offset(p.x, p.y))
                        drawCircle(Color.White, p.radius * 0.7f, Offset(p.x, p.y))
                    }
                    ProjectileStyle.BOSS_PLASMA, ProjectileStyle.ENEMY_ORB -> {
                        drawCircle(p.color.copy(alpha = 0.35f), p.radius * 1.7f, Offset(p.x, p.y))
                        drawCircle(p.color, p.radius, Offset(p.x, p.y))
                        drawCircle(Color.White, p.radius * 0.42f, Offset(p.x, p.y))
                    }
                    else -> {
                        val len = if (p.fromPlayer) 14f else 10f
                        drawLine(
                            color = p.color.copy(alpha = 0.45f),
                            start = Offset(p.x, p.y + len),
                            end = Offset(p.x, p.y - len),
                            strokeWidth = p.radius * 1.8f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(p.x, p.y + len * 0.7f),
                            end = Offset(p.x, p.y - len * 0.7f),
                            strokeWidth = p.radius * 0.75f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // 9. Player Ship & Wingman Drones & Shield
            if (engine.player.health.isAlive) {
                drawPlayerShip(
                    player = engine.player,
                    hasAegis = engine.powerUpManager.isActive(PowerUpId.AEGIS_BARRIER),
                    hasPhase = engine.powerUpManager.isActive(PowerUpId.PHASE_CLOAK),
                    hasDrones = engine.powerUpManager.isActive(PowerUpId.WINGMAN_DRONES),
                    hasOverdrive = engine.powerUpManager.isActive(PowerUpId.OVERDRIVE_THRUST),
                    playerAircraftBitmap = playerAircraftBitmap,
                    path = reusablePath
                )
            }

            // 10. Shockwave Rings, Glow Bursts, Metallic Destruction Fragments & Particles
            engine.effectManager.forEachActiveGlowBurst { glow ->
                val alpha = (glow.life / glow.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = alpha * 0.52f),
                            glow.color.copy(alpha = alpha * 0.34f),
                            Color.Transparent
                        ),
                        center = Offset(glow.x, glow.y),
                        radius = glow.radius
                    ),
                    radius = glow.radius,
                    center = Offset(glow.x, glow.y)
                )
            }

            engine.effectManager.forEachActiveRing { ring ->
                val alpha = (ring.life / ring.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = ring.color.copy(alpha = alpha * 0.7f),
                    radius = ring.radius,
                    center = Offset(ring.x, ring.y),
                    style = Stroke(width = 4.5f * alpha + 1.5f)
                )
            }

            engine.effectManager.forEachActiveDebris { frag ->
                val ratio = (frag.life / frag.maxLife).coerceIn(0f, 1f)
                val alpha = (ratio * 1.15f).coerceIn(0f, 1f)
                val scale = 0.55f + 0.45f * ratio
                val hw = frag.width * 0.5f * scale
                val hh = frag.height * 0.5f * scale
                withTransform({
                    translate(frag.x, frag.y)
                    rotate(frag.angle, Offset.Zero)
                }) {
                    reusablePath.reset()
                    reusablePath.moveTo(-hw, -hh * 0.45f)
                    reusablePath.lineTo(hw * 0.25f, -hh)
                    reusablePath.lineTo(hw, hh * 0.35f)
                    reusablePath.lineTo(-hw * 0.35f, hh)
                    reusablePath.close()
                    drawPath(reusablePath, frag.color.copy(alpha = alpha))
                    drawPath(reusablePath, frag.edgeColor.copy(alpha = alpha * 0.9f), style = Stroke(width = 1.4f))
                }
            }

            engine.effectManager.forEachActiveParticle { pt ->
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = pt.color.copy(alpha = alpha),
                    radius = pt.radius * (0.4f + alpha * 0.6f),
                    center = Offset(pt.x, pt.y)
                )
            }

            engine.effectManager.forEachActivePopup { pop ->
                val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                val layout = textMeasurer.measure(
                    text = pop.text,
                    style = TextStyle(
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = pop.color.copy(alpha = alpha)
                    )
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(pop.x - layout.size.width * 0.5f, pop.y)
                )
            }

            // EMP Flash overlay
            if (engine.effectManager.empFlashAlpha > 0f) {
                drawRect(
                    color = Color(0xFF67E8F9).copy(alpha = engine.effectManager.empFlashAlpha * 0.35f),
                    size = Size(w, h)
                )
            }
            // Portal Arrival Flash overlay
            if (engine.effectManager.portalFlashAlpha > 0f) {
                drawRect(
                    color = engine.effectManager.portalFlashColor.copy(alpha = engine.effectManager.portalFlashAlpha * 0.42f),
                    size = Size(w, h)
                )
            }
        }
    }
    }
}

private fun DrawScope.drawPlayerShip(
    player: PlayerShipState,
    hasAegis: Boolean,
    hasPhase: Boolean,
    hasDrones: Boolean,
    hasOverdrive: Boolean,
    playerAircraftBitmap: ImageBitmap?,
    path: Path
) {
    val shipAlpha = when {
        hasPhase -> 0.58f
        player.isInvulnerable && ((player.invulnerableTimer * 18f).toInt() % 2 == 0) -> 0.45f
        else -> 1f
    }

    withTransform({
        translate(player.x, player.y)
        scale(scaleX = 1f - kotlin.math.abs(player.bankAngleRatio) * 0.12f, scaleY = 1f, pivot = Offset.Zero)
        rotate(player.bankAngleRatio * 10f, pivot = Offset.Zero)
    }) {
        if (player.spec.id == ShipId.AEGIS_V && playerAircraftBitmap != null) {
            drawUpgradedPlayerAircraft(
                bitmap = playerAircraftBitmap,
                thrusterPhase = player.thrusterPhase,
                alpha = shipAlpha,
                isFlashing = player.hitFlashTimer > 0f,
                overdrive = hasOverdrive,
                path = path
            )
        } else {
            drawShipGeometry(
                spec = player.spec,
                thrusterPhase = player.thrusterPhase,
                alpha = shipAlpha,
                isFlashing = player.hitFlashTimer > 0f,
                overdrive = hasOverdrive,
                path = path
            )
        }
    }

    // Shield bubble
    if (player.shield.isActive || hasAegis) {
        val shieldColor = if (hasAegis) Color(0xFFFACC15) else Color(0xFF38BDF8)
        val shieldRadius = player.radius * (if (hasAegis) 1.65f else 1.45f)
        val alpha = if (hasAegis) 0.55f else 0.25f + player.shield.flashTimer * 1.4f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, shieldColor.copy(alpha = alpha.coerceAtMost(0.75f))),
                center = Offset(player.x, player.y),
                radius = shieldRadius
            ),
            radius = shieldRadius,
            center = Offset(player.x, player.y)
        )
        drawCircle(
            color = shieldColor.copy(alpha = (alpha + 0.25f).coerceAtMost(0.9f)),
            radius = shieldRadius,
            center = Offset(player.x, player.y),
            style = Stroke(width = if (hasAegis) 3f else 2f)
        )
    }

    // Twin Wingman Drones
    if (hasDrones) {
        val leftX = player.x - 46f + cos(player.droneOrbitPhase) * 6f
        val rightX = player.x + 46f - cos(player.droneOrbitPhase) * 6f
        val droneY = player.y + 8f + sin(player.droneOrbitPhase) * 4f
        for (dx in floatArrayOf(leftX, rightX)) {
            drawCircle(Color(0xFF818CF8).copy(alpha = 0.35f), 11f, Offset(dx, droneY))
            drawCircle(Color(0xFF818CF8), 6.5f, Offset(dx, droneY))
            drawCircle(Color.White, 2.5f, Offset(dx, droneY - 2f))
        }
    }
}

private fun DrawScope.drawUpgradedPlayerAircraft(
    bitmap: ImageBitmap,
    thrusterPhase: Float,
    alpha: Float,
    isFlashing: Boolean,
    overdrive: Boolean,
    path: Path
) {
    val drawWidth = 66f
    val aspect = bitmap.height.toFloat() / bitmap.width.toFloat().coerceAtLeast(1f)
    val drawHeight = drawWidth * aspect

    // Exact normalized coordinates measured from img_player_aircraft.png twin rear nozzles
    val leftNozzleX = (0.399f - 0.5f) * drawWidth
    val rightNozzleX = (0.601f - 0.5f) * drawWidth
    val nozzleY = (0.960f - 0.5f) * drawHeight
    val overdriveMult = if (overdrive) 1.42f else 1f

    // 1. Two separate glowing electric-blue / white-hot cyan rear thruster flames aligned to nozzles
    val nozzles = floatArrayOf(leftNozzleX, rightNozzleX)
    for (idx in nozzles.indices) {
        val nx = nozzles[idx]
        val flicker = sin(thrusterPhase + idx * 1.15f) * 3.8f + cos(thrusterPhase * 1.9f + idx) * 1.6f
        val flameLength = (19f + flicker) * overdriveMult
        val outerHalfW = (4.3f + if (overdrive) 1.1f else 0f)

        // Soft electric-blue exhaust bloom around nozzle opening
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF38BDF8).copy(alpha = 0.52f * alpha),
                    Color(0xFF0284C7).copy(alpha = 0.22f * alpha),
                    Color.Transparent
                ),
                center = Offset(nx, nozzleY + 4f),
                radius = 12f * overdriveMult
            ),
            radius = 12f * overdriveMult,
            center = Offset(nx, nozzleY + 4f)
        )

        // Outer electric-blue tapered exhaust plume
        path.reset()
        path.moveTo(nx - outerHalfW, nozzleY)
        path.lineTo(nx + outerHalfW, nozzleY)
        path.lineTo(nx + outerHalfW * 0.45f, nozzleY + flameLength * 0.52f)
        path.lineTo(nx, nozzleY + flameLength)
        path.lineTo(nx - outerHalfW * 0.45f, nozzleY + flameLength * 0.52f)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF38BDF8).copy(alpha = 0.92f * alpha),
                    Color(0xFF0EA5E9).copy(alpha = 0.65f * alpha),
                    Color.Transparent
                ),
                startY = nozzleY,
                endY = nozzleY + flameLength
            )
        )

        // Inner bright cyan plasma jet
        val midLen = flameLength * 0.72f
        val midHalfW = outerHalfW * 0.62f
        path.reset()
        path.moveTo(nx - midHalfW, nozzleY)
        path.lineTo(nx + midHalfW, nozzleY)
        path.lineTo(nx, nozzleY + midLen)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFBAE6FD).copy(alpha = 0.95f * alpha),
                    Color(0xFF67E8F9).copy(alpha = 0.75f * alpha),
                    Color.Transparent
                ),
                startY = nozzleY,
                endY = nozzleY + midLen
            )
        )

        // White-hot inner thrust core right at the nozzle lip
        val coreLen = flameLength * 0.42f
        drawLine(
            color = Color.White.copy(alpha = 0.96f * alpha),
            start = Offset(nx, nozzleY + 0.5f),
            end = Offset(nx, nozzleY + coreLen),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
    }

    // 2. High-resolution transparent 3D-look Player Aircraft sprite
    val dstOffset = IntOffset((-drawWidth * 0.5f).roundToInt(), (-drawHeight * 0.5f).roundToInt())
    val dstSize = IntSize(drawWidth.roundToInt(), drawHeight.roundToInt())
    drawImage(
        image = bitmap,
        dstOffset = dstOffset,
        dstSize = dstSize,
        alpha = alpha,
        colorFilter = if (isFlashing) {
            ColorFilter.tint(Color.White.copy(alpha = 0.55f), BlendMode.SrcAtop)
        } else {
            null
        },
        filterQuality = FilterQuality.High
    )
}

fun DrawScope.drawShipGeometry(
    spec: ShipSpec,
    thrusterPhase: Float,
    alpha: Float = 1f,
    isFlashing: Boolean = false,
    overdrive: Boolean = false,
    path: Path = Path()
) {
    val primary = if (isFlashing) Color.White else spec.primaryColor.copy(alpha = alpha)
    val secondary = if (isFlashing) Color.White else spec.secondaryColor.copy(alpha = alpha)
    val flameLen = (14f + sin(thrusterPhase) * 4.5f) * if (overdrive) 1.45f else 1f

    // Thruster flames
    for (tx in floatArrayOf(-8f, 8f)) {
        drawLine(
            color = spec.engineColor.copy(alpha = 0.55f * alpha),
            start = Offset(tx, 16f),
            end = Offset(tx, 16f + flameLen),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = alpha),
            start = Offset(tx, 16f),
            end = Offset(tx, 16f + flameLen * 0.55f),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }

    path.reset()
    when (spec.id) {
        ShipId.AEGIS_V -> {
            path.moveTo(0f, -26f)
            path.lineTo(10f, -4f)
            path.lineTo(25f, 12f)
            path.lineTo(14f, 18f)
            path.lineTo(6f, 14f)
            path.lineTo(0f, 20f)
            path.lineTo(-6f, 14f)
            path.lineTo(-14f, 18f)
            path.lineTo(-25f, 12f)
            path.lineTo(-10f, -4f)
            path.close()
        }
        ShipId.NOVA_DART -> {
            path.moveTo(0f, -28f)
            path.lineTo(7f, -2f)
            path.lineTo(27f, 16f)
            path.lineTo(9f, 12f)
            path.lineTo(0f, 21f)
            path.lineTo(-9f, 12f)
            path.lineTo(-27f, 16f)
            path.lineTo(-7f, -2f)
            path.close()
        }
        ShipId.TITAN_BASTION -> {
            path.moveTo(0f, -24f)
            path.lineTo(12f, -12f)
            path.lineTo(28f, 2f)
            path.lineTo(26f, 18f)
            path.lineTo(10f, 18f)
            path.lineTo(0f, 22f)
            path.lineTo(-10f, 18f)
            path.lineTo(-26f, 18f)
            path.lineTo(-28f, 2f)
            path.lineTo(-12f, -12f)
            path.close()
        }
        ShipId.ECLIPSE_WRAITH -> {
            path.moveTo(0f, -28f)
            path.lineTo(8f, -8f)
            path.lineTo(26f, -6f)
            path.lineTo(18f, 18f)
            path.lineTo(7f, 12f)
            path.lineTo(0f, 20f)
            path.lineTo(-7f, 12f)
            path.lineTo(-18f, 18f)
            path.lineTo(-26f, -6f)
            path.lineTo(-8f, -8f)
            path.close()
        }
    }

    drawPath(path = path, color = secondary)
    drawPath(path = path, color = primary, style = Stroke(width = 2.6f))

    // Center cockpit canopy
    drawOval(
        color = Color.White.copy(alpha = 0.85f * alpha),
        topLeft = Offset(-4f, -11f),
        size = Size(8f, 14f)
    )
    drawOval(
        color = spec.engineColor.copy(alpha = 0.7f * alpha),
        topLeft = Offset(-2.5f, -9f),
        size = Size(5f, 10f)
    )
}

private fun DrawScope.drawEnemy3DShadow(enemy: EnemyEntity) {
    val spec = Enemy3DModelCatalog.specFor(enemy.model3dId)
    val depthFactor = (enemy.zDepth / 45f).coerceIn(-1f, 1f)
    val shadowR = spec.hitbox3D.boundingRadius * (1.05f + depthFactor * 0.14f)
    val shadowCenter = Offset(
        enemy.x + 12f + depthFactor * 6f,
        enemy.y + 18f + depthFactor * 9f
    )
    val coreAlpha = (0.40f - depthFactor * 0.08f).coerceIn(0.24f, 0.52f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF020617).copy(alpha = coreAlpha),
                spec.accentColor.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = shadowCenter,
            radius = shadowR
        ),
        radius = shadowR,
        center = shadowCenter
    )
}

private fun DrawScope.drawEnemy3DHpBar(enemy: EnemyEntity) {
    val spec = Enemy3DModelCatalog.specFor(enemy.model3dId)
    val accent = if (enemy.damagedFlashTimer > 0f) Color.White else spec.accentColor
    val barW = (spec.hitbox3D.wingHalfWidth * 1.35f).coerceIn(32f, 82f)
    val barY = enemy.y - spec.hitbox3D.fuselageHalfLength - 14f
    drawRect(Color(0xB80F172A), Offset(enemy.x - barW * 0.5f, barY), Size(barW, 4.5f))
    drawRect(accent, Offset(enemy.x - barW * 0.5f, barY), Size(barW * enemy.health.ratio.coerceIn(0f, 1f), 4.5f))
}

private fun DrawScope.drawBossEntrancePortal(
    entrance: BossEntranceVisual,
    path: Path
) {
    val fadeFactor = if (entrance.fadingOut) {
        (entrance.fadeTimer / entrance.fadeDuration.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
    } else {
        1f
    }
    val openScale = entrance.openingProgress.coerceIn(0.08f, 1f)
    val alpha = (openScale * 1.15f).coerceIn(0f, 1f) * fadeFactor
    if (alpha <= 0.01f) return

    val t = entrance.elapsed
    val pulse = 1f + sin(t * 7.5f) * 0.055f
    val baseScale = when (entrance.theme) {
        BossEntranceTheme.LEVEL1_CYBER_TITAN -> 112f
        BossEntranceTheme.LEVEL2_VOID_EMPEROR -> 124f
        BossEntranceTheme.VOID_REAPER_ABYSS -> 126f
        BossEntranceTheme.TITAN_OVERLORD_FORGE -> 130f
        BossEntranceTheme.NEBULA_EMPEROR_CROWN -> 136f
        BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW -> 128f
        BossEntranceTheme.XENOMORPH_QUEEN_HIVE -> 130f
        BossEntranceTheme.ECLIPSE_SERAPH_CORONA -> 134f
        BossEntranceTheme.RIFT_STALKER_TEAR -> 128f
        BossEntranceTheme.NECRO_COLOSSUS_CRYPT -> 136f
        BossEntranceTheme.STAR_EATER_SINGULARITY -> 138f
        BossEntranceTheme.ASTRAL_ARACHNID_WEB -> 132f
        BossEntranceTheme.CHRONO_CHIMERA_DIAL -> 136f
        BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL -> 140f
        BossEntranceTheme.ENTROPY_APEX_SUPERNOVA -> 146f
    }
    val baseRadius = baseScale * openScale * pulse

    withTransform({ translate(entrance.x, entrance.y) }) {
        when (entrance.theme) {
            BossEntranceTheme.LEVEL1_CYBER_TITAN -> {
                // BOSS 1: Cygnus Guardian Blue & Cyan Energy Portal
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE0F2FE).copy(alpha = 0.72f * alpha),
                            Color(0xFF67E8F9).copy(alpha = 0.56f * alpha),
                            Color(0xFF0EA5E9).copy(alpha = 0.34f * alpha),
                            Color(0xFF1E3A8A).copy(alpha = 0.16f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 1.32f
                    ),
                    radius = baseRadius * 1.32f,
                    center = Offset.Zero
                )

                // Inner glowing cyan energy aperture
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.78f * alpha),
                            Color(0xFF67E8F9).copy(alpha = 0.48f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 0.52f
                    ),
                    radius = baseRadius * 0.52f,
                    center = Offset.Zero
                )

                // Multiple rotating blue & cyan segmented rings
                val ringConfigs = arrayOf(
                    Triple(baseRadius * 0.98f, t * 92f, Color(0xFF38BDF8)),
                    Triple(baseRadius * 0.78f, -t * 138f, Color(0xFF67E8F9)),
                    Triple(baseRadius * 0.56f, t * 188f, Color(0xFFBAE6FD))
                )
                for (rIdx in ringConfigs.indices) {
                    val (rad, rotDeg, ringColor) = ringConfigs[rIdx]
                    drawCircle(
                        color = ringColor.copy(alpha = 0.25f * alpha),
                        radius = rad,
                        center = Offset.Zero,
                        style = Stroke(width = 2.2f)
                    )
                    rotate(rotDeg, Offset.Zero) {
                        val segCount = 4
                        for (s in 0 until segCount) {
                            val startA = s * 90f + 10f
                            drawArc(
                                color = ringColor.copy(alpha = 0.88f * alpha),
                                startAngle = startA,
                                sweepAngle = 56f,
                                useCenter = false,
                                topLeft = Offset(-rad, -rad),
                                size = Size(rad * 2f, rad * 2f),
                                style = Stroke(width = 4.2f - rIdx * 0.7f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Electric-blue jagged lightning arcs around portal rim
                val tick = (t * 18f).toInt()
                val boltCount = 6
                for (b in 0 until boltCount) {
                    val seed = tick * 19 + b * 43
                    val a0 = b * (Math.PI.toFloat() * 2f / boltCount) + sin(seed * 0.7f) * 0.35f
                    val rInner = baseRadius * 0.36f
                    val rOuter = baseRadius * (1.02f + (b % 2) * 0.14f)
                    path.reset()
                    path.moveTo(cos(a0) * rInner, sin(a0) * rInner)
                    for (step in 1..4) {
                        val f = step / 4f
                        val jitter = sin(seed * 1.3f + step * 2.9f) * 0.20f * (1f - f * 0.4f)
                        val curR = rInner + (rOuter - rInner) * f
                        val ang = a0 + jitter
                        path.lineTo(cos(ang) * curR, sin(ang) * curR)
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFF38BDF8).copy(alpha = 0.75f * alpha),
                        style = Stroke(width = 3.8f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = path,
                        color = Color(0xFFE0F2FE).copy(alpha = 0.92f * alpha),
                        style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                    )
                }
            }

            BossEntranceTheme.LEVEL2_VOID_EMPEROR -> {
                // BOSS 2: Orbital Destroyer Dark Purple-Red Dimensional Portal
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF07020E).copy(alpha = 0.94f * alpha),
                            Color(0xFF3B0764).copy(alpha = 0.72f * alpha),
                            Color(0xFF9F1239).copy(alpha = 0.48f * alpha),
                            Color(0xFFE11D48).copy(alpha = 0.18f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 1.36f
                    ),
                    radius = baseRadius * 1.36f,
                    center = Offset.Zero
                )

                // Dark singularity core with crimson-violet rim
                drawCircle(
                    color = Color(0xFF05010A).copy(alpha = 0.90f * alpha),
                    radius = baseRadius * 0.46f,
                    center = Offset.Zero
                )
                drawCircle(
                    color = Color(0xFFA855F7).copy(alpha = 0.78f * alpha),
                    radius = baseRadius * 0.46f,
                    center = Offset.Zero,
                    style = Stroke(width = 3.2f)
                )

                // Counter-rotating crimson & violet dimensional rings
                val ringConfigs = arrayOf(
                    Triple(baseRadius * 1.02f, -t * 108f, Color(0xFFE11D48)),
                    Triple(baseRadius * 0.80f, t * 158f, Color(0xFFA855F7)),
                    Triple(baseRadius * 0.60f, -t * 212f, Color(0xFFF43F5E))
                )
                for (rIdx in ringConfigs.indices) {
                    val (rad, rotDeg, ringColor) = ringConfigs[rIdx]
                    drawCircle(
                        color = ringColor.copy(alpha = 0.28f * alpha),
                        radius = rad,
                        center = Offset.Zero,
                        style = Stroke(width = 2.4f)
                    )
                    rotate(rotDeg, Offset.Zero) {
                        val segCount = 5
                        for (s in 0 until segCount) {
                            val startA = s * 72f + 8f
                            drawArc(
                                color = ringColor.copy(alpha = 0.90f * alpha),
                                startAngle = startA,
                                sweepAngle = 44f,
                                useCenter = false,
                                topLeft = Offset(-rad, -rad),
                                size = Size(rad * 2f, rad * 2f),
                                style = Stroke(width = 4.6f - rIdx * 0.7f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Red & violet branching dimensional lightning
                val tick = (t * 20f).toInt()
                val boltCount = 7
                for (b in 0 until boltCount) {
                    val seed = tick * 23 + b * 59
                    val a0 = b * (Math.PI.toFloat() * 2f / boltCount) + cos(seed * 0.6f) * 0.38f
                    val rInner = baseRadius * 0.40f
                    val rOuter = baseRadius * (1.08f + (b % 2) * 0.18f)
                    path.reset()
                    path.moveTo(cos(a0) * rInner, sin(a0) * rInner)
                    var branchX = 0f
                    var branchY = 0f
                    for (step in 1..4) {
                        val f = step / 4f
                        val jitter = cos(seed * 1.4f + step * 3.1f) * 0.24f
                        val curR = rInner + (rOuter - rInner) * f
                        val ang = a0 + jitter
                        val px = cos(ang) * curR
                        val py = sin(ang) * curR
                        path.lineTo(px, py)
                        if (step == 2) {
                            branchX = px
                            branchY = py
                        }
                    }
                    val isCrimson = b % 2 == 0
                    val boltOuterColor = if (isCrimson) Color(0xFFE11D48) else Color(0xFFA855F7)
                    val boltCoreColor = if (isCrimson) Color(0xFFFDA4AF) else Color(0xFFE9D5FF)
                    drawPath(
                        path = path,
                        color = boltOuterColor.copy(alpha = 0.85f * alpha),
                        style = Stroke(width = 4.0f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = path,
                        color = boltCoreColor.copy(alpha = 0.94f * alpha),
                        style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                    )

                    val forkAngle = a0 + if (isCrimson) 0.48f else -0.48f
                    val forkLen = baseRadius * 0.34f
                    drawLine(
                        color = boltOuterColor.copy(alpha = 0.72f * alpha),
                        start = Offset(branchX, branchY),
                        end = Offset(branchX + cos(forkAngle) * forkLen, branchY + sin(forkAngle) * forkLen),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round
                    )
                }
            }

            BossEntranceTheme.VOID_REAPER_ABYSS -> {
                // BOSS 3: Void Reaper Dark Violet Crescent Singularity Portal
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF04010A).copy(alpha = 0.96f * alpha),
                            Color(0xFF4C1D95).copy(alpha = 0.74f * alpha),
                            Color(0xFF9333EA).copy(alpha = 0.46f * alpha),
                            Color(0xFFC084FC).copy(alpha = 0.14f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 1.40f
                    ),
                    radius = baseRadius * 1.40f,
                    center = Offset.Zero
                )
                drawCircle(
                    color = Color(0xFF05010D).copy(alpha = 0.92f * alpha),
                    radius = baseRadius * 0.48f,
                    center = Offset.Zero
                )
                drawCircle(
                    color = Color(0xFFC084FC).copy(alpha = 0.85f * alpha),
                    radius = baseRadius * 0.48f,
                    center = Offset.Zero,
                    style = Stroke(width = 3.2f)
                )
                // Twin rotating scythe-like crescent arcs
                for (ringIdx in 0..2) {
                    val rad = baseRadius * (1.02f - ringIdx * 0.21f)
                    val dir = if (ringIdx % 2 == 0) 1f else -1f
                    val col = when (ringIdx) {
                        0 -> Color(0xFF9333EA)
                        1 -> Color(0xFFC084FC)
                        else -> Color(0xFFE9D5FF)
                    }
                    rotate(t * (115f + ringIdx * 48f) * dir, Offset.Zero) {
                        for (c in 0..2) {
                            drawArc(
                                color = col.copy(alpha = 0.88f * alpha),
                                startAngle = c * 120f + 12f,
                                sweepAngle = 68f,
                                useCenter = false,
                                topLeft = Offset(-rad, -rad),
                                size = Size(rad * 2f, rad * 2f),
                                style = Stroke(width = 5.0f - ringIdx * 1.0f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                val tick = (t * 16f).toInt()
                for (b in 0 until 6) {
                    val seed = tick * 29 + b * 47
                    val a0 = b * (Math.PI.toFloat() * 2f / 6f) + sin(seed * 0.8f) * 0.3f
                    val rInner = baseRadius * 0.42f
                    val rOuter = baseRadius * 1.16f
                    path.reset()
                    path.moveTo(cos(a0) * rInner, sin(a0) * rInner)
                    for (step in 1..4) {
                        val f = step / 4f
                        val ang = a0 + sin(seed + step * 2.5f) * 0.28f
                        val curR = rInner + (rOuter - rInner) * f
                        path.lineTo(cos(ang) * curR, sin(ang) * curR)
                    }
                    drawPath(path, Color(0xFF9333EA).copy(alpha = 0.84f * alpha), style = Stroke(4.2f, cap = StrokeCap.Round))
                    drawPath(path, Color(0xFFF3E8FF).copy(alpha = 0.92f * alpha), style = Stroke(1.6f, cap = StrokeCap.Round))
                }
            }

            BossEntranceTheme.TITAN_OVERLORD_FORGE -> {
                // BOSS 4: Titan Overlord Industrial Molten Amber Warp Gate
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFEF08A).copy(alpha = 0.84f * alpha),
                            Color(0xFFF97316).copy(alpha = 0.64f * alpha),
                            Color(0xFFDC2626).copy(alpha = 0.34f * alpha),
                            Color(0xFF475569).copy(alpha = 0.18f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 1.38f
                    ),
                    radius = baseRadius * 1.38f,
                    center = Offset.Zero
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.82f * alpha),
                            Color(0xFFFB923C).copy(alpha = 0.56f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 0.54f
                    ),
                    radius = baseRadius * 0.54f,
                    center = Offset.Zero
                )
                // Heavy armored octagonal plates & counter-rotating orange forge rings
                val ringConfigs = arrayOf(
                    Triple(baseRadius * 1.00f, t * 72f, Color(0xFFF97316)),
                    Triple(baseRadius * 0.78f, -t * 118f, Color(0xFFFACC15)),
                    Triple(baseRadius * 0.56f, t * 165f, Color(0xFFFB923C))
                )
                for (rIdx in ringConfigs.indices) {
                    val (rad, rotDeg, ringColor) = ringConfigs[rIdx]
                    drawCircle(ringColor.copy(alpha = 0.30f * alpha), rad, Offset.Zero, style = Stroke(3.0f))
                    rotate(rotDeg, Offset.Zero) {
                        val segCount = 8
                        for (s in 0 until segCount) {
                            drawArc(
                                color = ringColor.copy(alpha = 0.90f * alpha),
                                startAngle = s * 45f + 6f,
                                sweepAngle = 28f,
                                useCenter = false,
                                topLeft = Offset(-rad, -rad),
                                size = Size(rad * 2f, rad * 2f),
                                style = Stroke(width = 5.4f - rIdx * 0.9f, cap = StrokeCap.Butt)
                            )
                        }
                    }
                }
                val tick = (t * 18f).toInt()
                for (b in 0 until 8) {
                    val seed = tick * 17 + b * 31
                    val a0 = b * (Math.PI.toFloat() * 2f / 8f) + cos(seed * 0.5f) * 0.22f
                    val rInner = baseRadius * 0.44f
                    val rOuter = baseRadius * (1.06f + (b % 2) * 0.14f)
                    drawLine(
                        color = Color(0xFFF97316).copy(alpha = 0.85f * alpha),
                        start = Offset(cos(a0) * rInner, sin(a0) * rInner),
                        end = Offset(cos(a0) * rOuter, sin(a0) * rOuter),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFEF08A).copy(alpha = 0.95f * alpha),
                        start = Offset(cos(a0) * rInner, sin(a0) * rInner),
                        end = Offset(cos(a0) * (rInner + (rOuter - rInner) * 0.65f), sin(a0) * (rInner + (rOuter - rInner) * 0.65f)),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }

            BossEntranceTheme.NEBULA_EMPEROR_CROWN -> {
                // BOSS 5: Nebula Emperor Celestial Gold, Violet & Cyan Star-Gate
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.88f * alpha),
                            Color(0xFFFDE047).copy(alpha = 0.64f * alpha),
                            Color(0xFF22D3EE).copy(alpha = 0.46f * alpha),
                            Color(0xFF9333EA).copy(alpha = 0.26f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 1.44f
                    ),
                    radius = baseRadius * 1.44f,
                    center = Offset.Zero
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.92f * alpha),
                            Color(0xFF22D3EE).copy(alpha = 0.52f * alpha),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = baseRadius * 0.56f
                    ),
                    radius = baseRadius * 0.56f,
                    center = Offset.Zero
                )
                val ringConfigs = arrayOf(
                    Triple(baseRadius * 1.04f, t * 88f, Color(0xFFFACC15)),
                    Triple(baseRadius * 0.84f, -t * 136f, Color(0xFF22D3EE)),
                    Triple(baseRadius * 0.62f, t * 184f, Color(0xFFC084FC))
                )
                for (rIdx in ringConfigs.indices) {
                    val (rad, rotDeg, ringColor) = ringConfigs[rIdx]
                    drawCircle(ringColor.copy(alpha = 0.30f * alpha), rad, Offset.Zero, style = Stroke(2.4f))
                    rotate(rotDeg, Offset.Zero) {
                        val segCount = 6
                        for (s in 0 until segCount) {
                            drawArc(
                                color = ringColor.copy(alpha = 0.92f * alpha),
                                startAngle = s * 60f + 8f,
                                sweepAngle = 38f,
                                useCenter = false,
                                topLeft = Offset(-rad, -rad),
                                size = Size(rad * 2f, rad * 2f),
                                style = Stroke(width = 4.8f - rIdx * 0.7f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                // Regal starlight rays + gold-cyan discharges
                val tick = (t * 20f).toInt()
                for (b in 0 until 8) {
                    val seed = tick * 21 + b * 37
                    val a0 = b * (Math.PI.toFloat() * 2f / 8f) + sin(seed * 0.5f) * 0.18f
                    val rInner = baseRadius * 0.36f
                    val rOuter = baseRadius * (1.14f + (b % 2) * 0.16f)
                    val rayCol = if (b % 2 == 0) Color(0xFFFDE047) else Color(0xFF22D3EE)
                    path.reset()
                    path.moveTo(cos(a0) * rInner, sin(a0) * rInner)
                    for (step in 1..4) {
                        val f = step / 4f
                        val ang = a0 + cos(seed + step * 2.2f) * 0.16f
                        val curR = rInner + (rOuter - rInner) * f
                        path.lineTo(cos(ang) * curR, sin(ang) * curR)
                    }
                    drawPath(path, rayCol.copy(alpha = 0.84f * alpha), style = Stroke(3.6f, cap = StrokeCap.Round))
                    drawPath(path, Color.White.copy(alpha = 0.94f * alpha), style = Stroke(1.4f, cap = StrokeCap.Round))
                }
            }

            BossEntranceTheme.ABYSSAL_LEVIATHAN_MAW -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFFC026D3),
                secondaryColor = Color(0xFF22D3EE),
                coreColor = Color(0xFF0A0218),
                rayCount = 6,
                ringSegs = 4,
                darkSingularity = true
            )
            BossEntranceTheme.XENOMORPH_QUEEN_HIVE -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFF22C55E),
                secondaryColor = Color(0xFFD9F99D),
                coreColor = Color(0xFF041712),
                rayCount = 8,
                ringSegs = 5,
                darkSingularity = true
            )
            BossEntranceTheme.ECLIPSE_SERAPH_CORONA -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFFEF4444),
                secondaryColor = Color(0xFFFDE047),
                coreColor = Color(0xFF0A0204),
                rayCount = 8,
                ringSegs = 6,
                darkSingularity = true
            )
            BossEntranceTheme.RIFT_STALKER_TEAR -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFFE879F9),
                secondaryColor = Color(0xFF6366F1),
                coreColor = Color(0xFF0A0420),
                rayCount = 7,
                ringSegs = 3,
                darkSingularity = true
            )
            BossEntranceTheme.NECRO_COLOSSUS_CRYPT -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFF84CC16),
                secondaryColor = Color(0xFFECFCCB),
                coreColor = Color(0xFF0C1206),
                rayCount = 6,
                ringSegs = 8,
                darkSingularity = true
            )
            BossEntranceTheme.STAR_EATER_SINGULARITY -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFFF59E0B),
                secondaryColor = Color(0xFF9333EA),
                coreColor = Color(0xFF040108),
                rayCount = 9,
                ringSegs = 5,
                darkSingularity = true
            )
            BossEntranceTheme.ASTRAL_ARACHNID_WEB -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFF2DD4BF),
                secondaryColor = Color(0xFF3B82F6),
                coreColor = Color(0xFF030B1A),
                rayCount = 8,
                ringSegs = 6,
                darkSingularity = false
            )
            BossEntranceTheme.CHRONO_CHIMERA_DIAL -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFFFACC15),
                secondaryColor = Color(0xFF14B8A6),
                coreColor = Color(0xFF041416),
                rayCount = 12,
                ringSegs = 6,
                darkSingularity = false
            )
            BossEntranceTheme.NULL_MATRIARCH_CATHEDRAL -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFFFB7185),
                secondaryColor = Color(0xFF9F1239),
                coreColor = Color(0xFF0B0106),
                rayCount = 8,
                ringSegs = 4,
                darkSingularity = true
            )
            BossEntranceTheme.ENTROPY_APEX_SUPERNOVA -> drawCosmicVoidPortal(
                baseRadius, t, alpha, path,
                primaryColor = Color(0xFF7C3AED),
                secondaryColor = Color(0xFF22D3EE),
                coreColor = Color(0xFFFEF08A),
                rayCount = 12,
                ringSegs = 6,
                darkSingularity = false
            )
        }
    }
}

private fun DrawScope.drawCosmicVoidPortal(
    baseRadius: Float,
    t: Float,
    alpha: Float,
    path: Path,
    primaryColor: Color,
    secondaryColor: Color,
    coreColor: Color,
    rayCount: Int,
    ringSegs: Int,
    darkSingularity: Boolean
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                coreColor.copy(alpha = 0.92f * alpha),
                primaryColor.copy(alpha = 0.68f * alpha),
                secondaryColor.copy(alpha = 0.40f * alpha),
                primaryColor.copy(alpha = 0.14f * alpha),
                Color.Transparent
            ),
            center = Offset.Zero,
            radius = baseRadius * 1.42f
        ),
        radius = baseRadius * 1.42f,
        center = Offset.Zero
    )
    if (darkSingularity) {
        drawCircle(
            color = coreColor.copy(alpha = 0.92f * alpha),
            radius = baseRadius * 0.46f,
            center = Offset.Zero
        )
        drawCircle(
            color = secondaryColor.copy(alpha = 0.85f * alpha),
            radius = baseRadius * 0.46f,
            center = Offset.Zero,
            style = Stroke(width = 3.2f)
        )
    } else {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.88f * alpha),
                    coreColor.copy(alpha = 0.56f * alpha),
                    secondaryColor.copy(alpha = 0.34f * alpha),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = baseRadius * 0.56f
            ),
            radius = baseRadius * 0.56f,
            center = Offset.Zero
        )
    }

    val ringStep = 360f / ringSegs.coerceAtLeast(1)
    val ringConfigs = arrayOf(
        Triple(baseRadius * 1.02f, t * 94f, primaryColor),
        Triple(baseRadius * 0.81f, -t * 144f, secondaryColor),
        Triple(baseRadius * 0.59f, t * 196f, if (darkSingularity) primaryColor else coreColor)
    )
    for (rIdx in ringConfigs.indices) {
        val (rad, rotDeg, ringCol) = ringConfigs[rIdx]
        drawCircle(
            color = ringCol.copy(alpha = 0.28f * alpha),
            radius = rad,
            center = Offset.Zero,
            style = Stroke(width = 2.4f)
        )
        rotate(rotDeg, Offset.Zero) {
            for (s in 0 until ringSegs) {
                drawArc(
                    color = ringCol.copy(alpha = 0.90f * alpha),
                    startAngle = s * ringStep + 6f,
                    sweepAngle = (ringStep * 0.62f).coerceAtMost(72f),
                    useCenter = false,
                    topLeft = Offset(-rad, -rad),
                    size = Size(rad * 2f, rad * 2f),
                    style = Stroke(width = 4.9f - rIdx * 0.8f, cap = StrokeCap.Round)
                )
            }
        }
    }

    val tick = (t * 19f).toInt()
    val twoPi = Math.PI.toFloat() * 2f
    for (b in 0 until rayCount) {
        val seed = tick * 23 + b * 41
        val a0 = b * (twoPi / rayCount) + sin(seed * 0.65f) * 0.24f
        val rInner = baseRadius * 0.38f
        val rOuter = baseRadius * (1.10f + (b % 2) * 0.16f)
        val rayColor = if (b % 2 == 0) primaryColor else secondaryColor
        path.reset()
        path.moveTo(cos(a0) * rInner, sin(a0) * rInner)
        for (step in 1..4) {
            val f = step / 4f
            val jitter = cos(seed * 1.2f + step * 2.7f) * 0.22f
            val curR = rInner + (rOuter - rInner) * f
            val ang = a0 + jitter
            path.lineTo(cos(ang) * curR, sin(ang) * curR)
        }
        drawPath(path, rayColor.copy(alpha = 0.82f * alpha), style = Stroke(3.8f, cap = StrokeCap.Round))
        drawPath(path, Color.White.copy(alpha = 0.92f * alpha), style = Stroke(1.4f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawBossNozzlePlumes(
    drawWidth: Float,
    drawHeight: Float,
    phase: Float,
    alpha: Float,
    exhaustScale: Float,
    nozzles: List<BossNozzleSpec>,
    outerColor: Color,
    midColor: Color,
    coreColor: Color,
    baseLength: Float,
    halfWidth: Float,
    path: Path
) {
    for (idx in nozzles.indices) {
        val nozzle = nozzles[idx]
        val nx = (nozzle.xNorm - 0.5f) * drawWidth
        val ny = (nozzle.yNorm - 0.5f) * drawHeight
        val flicker = sin(phase * 11f + idx * 1.4f) * 5.2f + cos(phase * 17f + idx * 0.9f) * 2.4f
        val flameLen = (baseLength + flicker).coerceAtLeast(14f) * exhaustScale
        val hw = halfWidth * (0.75f + 0.25f * exhaustScale)

        // Radial bloom at engine nozzle lip
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    outerColor.copy(alpha = 0.56f * alpha),
                    midColor.copy(alpha = 0.24f * alpha),
                    Color.Transparent
                ),
                center = Offset(nx, ny - 4f),
                radius = hw * 3.4f
            ),
            radius = hw * 3.4f,
            center = Offset(nx, ny - 4f)
        )

        // Outer tapered energy plume streaming upward behind the boss
        path.reset()
        path.moveTo(nx - hw, ny + 2f)
        path.lineTo(nx + hw, ny + 2f)
        path.lineTo(nx + hw * 0.42f, ny - flameLen * 0.52f)
        path.lineTo(nx, ny - flameLen)
        path.lineTo(nx - hw * 0.42f, ny - flameLen * 0.52f)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    midColor.copy(alpha = 0.72f * alpha),
                    outerColor.copy(alpha = 0.96f * alpha)
                ),
                startY = ny - flameLen,
                endY = ny + 2f
            )
        )

        // Bright inner plasma jet
        val innerLen = flameLen * 0.66f
        val innerHw = hw * 0.55f
        path.reset()
        path.moveTo(nx - innerHw, ny + 2f)
        path.lineTo(nx + innerHw, ny + 2f)
        path.lineTo(nx, ny - innerLen)
        path.close()
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    coreColor.copy(alpha = 0.92f * alpha),
                    Color.White.copy(alpha = 0.96f * alpha)
                ),
                startY = ny - innerLen,
                endY = ny + 2f
            )
        )
    }
}

private fun DrawScope.drawBoss(
    boss: BossEntity,
    bitmap: ImageBitmap?,
    entrance: BossEntranceVisual,
    path: Path
) {
    val r = boss.archetype.radius
    val fill = if (boss.flashTimer > 0f) Color.White else boss.archetype.primaryColor
    val accent = if (boss.flashTimer > 0f) Color.White else boss.archetype.accentColor
    val isAttacking = boss.state == BossLifecycleState.ATTACKING
    val bossConfig = BossAssetCatalog.configFor(boss.archetype)

    // Smooth emergence transform out of the portal during BossLifecycleState.ENTERING
    val isEntering = boss.state == BossLifecycleState.ENTERING
    val portalActiveForBoss = entrance.active && bossConfig?.entranceTheme == entrance.theme
    val emergenceT = if (isEntering) {
        val targetY = if (portalActiveForBoss) entrance.y else 215f
        ((boss.y + 110f) / (targetY + 110f).coerceAtLeast(1f)).coerceIn(0f, 1f)
    } else {
        1f
    }
    val visualY = if (isEntering && portalActiveForBoss) {
        val portalStartY = entrance.y - 16f
        portalStartY + (boss.y - portalStartY) * emergenceT
    } else {
        boss.y
    }
    val visualScale = if (isEntering && portalActiveForBoss) {
        0.18f + 0.82f * (emergenceT * emergenceT * (3f - 2f * emergenceT))
    } else {
        1f
    }
    val bossAlpha = if (isEntering && portalActiveForBoss) {
        (emergenceT * 1.45f).coerceIn(0.05f, 1f)
    } else {
        1f
    }

    withTransform({
        translate(boss.x, visualY)
        if (visualScale != 1f) {
            scale(scaleX = visualScale, scaleY = visualScale, pivot = Offset.Zero)
        }
    }) {
        if (bossConfig != null && bitmap != null) {
            val targetMaxSpan = r * bossConfig.spriteSpanMultiplier
            val bw = bitmap.width.toFloat().coerceAtLeast(1f)
            val bh = bitmap.height.toFloat().coerceAtLeast(1f)
            val spriteScale = targetMaxSpan / maxOf(bw, bh)
            val drawWidth = bw * spriteScale
            val drawHeight = bh * spriteScale

            // Phase / Attacking combat halo behind sprite
            if (boss.phase >= 2 || isAttacking) {
                drawCircle(
                    color = bossConfig.haloColor.copy(
                        alpha = (if (isAttacking) 0.32f else 0.16f + boss.phase * 0.06f) * bossAlpha
                    ),
                    radius = r * (if (isAttacking) 1.38f else 1.26f),
                    center = Offset.Zero,
                    style = Stroke(width = if (isAttacking) 3.5f else 2.5f)
                )
            }

            // Rear thruster exhaust flames aligned to exact nozzle coordinates
            val exhaustScale = if (isEntering) ((emergenceT - 0.12f) / 0.88f).coerceIn(0.2f, 1f) else 1f
            drawBossNozzlePlumes(
                drawWidth = drawWidth,
                drawHeight = drawHeight,
                phase = boss.movePhase,
                alpha = bossAlpha,
                exhaustScale = exhaustScale,
                nozzles = bossConfig.nozzles,
                outerColor = bossConfig.exhaustOuterColor,
                midColor = bossConfig.exhaustMidColor,
                coreColor = bossConfig.exhaustCoreColor,
                baseLength = bossConfig.exhaustBaseLength,
                halfWidth = bossConfig.exhaustHalfWidth,
                path = path
            )

            val dstOffset = IntOffset((-drawWidth * 0.5f).roundToInt(), (-drawHeight * 0.5f).roundToInt())
            val dstSize = IntSize(drawWidth.roundToInt(), drawHeight.roundToInt())
            drawImage(
                image = bitmap,
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = bossAlpha,
                colorFilter = if (boss.flashTimer > 0f) {
                    ColorFilter.tint(Color.White.copy(alpha = 0.58f), BlendMode.SrcAtop)
                } else {
                    null
                },
                filterQuality = FilterQuality.High
            )
            return@withTransform
        }

        // Phase / Attacking energy halo for fallback geometry rendering
        if (boss.phase >= 2 || isAttacking) {
            drawCircle(
                color = accent.copy(alpha = if (isAttacking) 0.42f else 0.22f + boss.phase * 0.08f),
                radius = r * (if (isAttacking) 1.32f else 1.24f),
                center = Offset.Zero,
                style = Stroke(width = if (isAttacking) 4f else 3f)
            )
        }

        when (boss.archetype) {
            BossArchetype.CYGNUS_GUARDIAN -> {
                rotate(boss.movePhase * 32f, Offset.Zero) {
                    drawCircle(accent, r * 0.92f, Offset.Zero, style = Stroke(4.5f))
                }
                drawCircle(fill, r * 0.65f, Offset.Zero)
                drawCircle(accent, r * 0.32f, Offset.Zero)
            }
            BossArchetype.ORBITAL_DESTROYER -> {
                drawCircle(fill, r * 0.85f, Offset.Zero)
                drawCircle(accent, r * 0.85f, Offset.Zero, style = Stroke(3.6f))
                drawCircle(Color.White, r * 0.2f, Offset.Zero)
            }
            BossArchetype.VOID_REAPER -> {
                rotate(boss.movePhase * 28f, Offset.Zero) {
                    drawArc(
                        color = accent,
                        startAngle = 25f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(-r, -r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(5f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = 205f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(-r, -r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(5f, cap = StrokeCap.Round)
                    )
                }
                drawCircle(fill, r * 0.62f, Offset.Zero)
                drawCircle(accent, r * 0.26f, Offset.Zero)
            }
            BossArchetype.TITAN_OVERLORD -> {
                drawRect(
                    color = fill,
                    topLeft = Offset(-r * 0.78f, -r * 0.62f),
                    size = Size(r * 1.56f, r * 1.24f)
                )
                drawRect(
                    color = accent,
                    topLeft = Offset(-r * 0.78f, -r * 0.62f),
                    size = Size(r * 1.56f, r * 1.24f),
                    style = Stroke(4f)
                )
                drawCircle(accent, r * 0.28f, Offset.Zero)
            }
            BossArchetype.NEBULA_EMPEROR -> {
                rotate(boss.movePhase * 30f, Offset.Zero) {
                    drawCircle(Color(0xFFFACC15), r * 0.96f, Offset.Zero, style = Stroke(4.5f))
                }
                drawCircle(fill, r * 0.68f, Offset.Zero)
                drawCircle(accent, r * 0.34f, Offset.Zero)
                drawCircle(Color.White, r * 0.16f, Offset.Zero)
            }
            BossArchetype.CHRONOS_SENTINEL -> {
                rotate(boss.movePhase * 35f, Offset.Zero) {
                    drawCircle(accent, r * 0.95f, Offset.Zero, style = Stroke(6f))
                    for (i in 0 until 4) {
                        val a = i * (Math.PI.toFloat() / 2f)
                        drawCircle(fill, 11f, Offset(cos(a) * r * 0.95f, sin(a) * r * 0.95f))
                    }
                }
                drawCircle(fill, r * 0.55f, Offset.Zero)
                drawCircle(Color.White, r * 0.2f, Offset.Zero)
            }
            BossArchetype.CRIMSON_LEVIATHAN -> {
                path.reset()
                path.moveTo(0f, r * 0.95f)
                path.lineTo(r * 1.15f, -r * 0.1f)
                path.lineTo(r * 0.8f, -r * 0.9f)
                path.lineTo(-r * 0.8f, -r * 0.9f)
                path.lineTo(-r * 1.15f, -r * 0.1f)
                path.close()
                drawPath(path, fill)
                drawPath(path, accent, style = Stroke(4f))
                drawCircle(accent, 14f, Offset(-r * 0.52f, r * 0.15f))
                drawCircle(accent, 14f, Offset(r * 0.52f, r * 0.15f))
                drawCircle(Color.White, 11f, Offset(0f, 6f))
            }
            BossArchetype.VOID_SOVEREIGN -> {
                path.reset()
                path.moveTo(0f, r * 1.05f)
                path.lineTo(r * 0.35f, r * 0.2f)
                path.lineTo(r * 1.2f, -r * 0.45f)
                path.lineTo(r * 0.45f, -r * 0.95f)
                path.lineTo(0f, -r * 0.45f)
                path.lineTo(-r * 0.45f, -r * 0.95f)
                path.lineTo(-r * 1.2f, -r * 0.45f)
                path.lineTo(-r * 0.35f, r * 0.2f)
                path.close()
                drawPath(path, fill)
                drawPath(path, accent, style = Stroke(3.5f))
                drawCircle(accent, 16f, Offset.Zero)
            }
            BossArchetype.OMEGA_SINGULARITY -> {
                rotate(-boss.movePhase * 45f, Offset.Zero) {
                    drawRect(
                        color = accent,
                        topLeft = Offset(-r * 0.72f, -r * 0.72f),
                        size = Size(r * 1.44f, r * 1.44f),
                        style = Stroke(4f)
                    )
                }
                rotate(boss.movePhase * 45f, Offset.Zero) {
                    drawRect(
                        color = fill,
                        topLeft = Offset(-r * 0.62f, -r * 0.62f),
                        size = Size(r * 1.24f, r * 1.24f)
                    )
                }
                drawCircle(Color.White, r * 0.28f, Offset.Zero)
            }
            else -> {
                rotate(boss.movePhase * 28f, Offset.Zero) {
                    drawCircle(accent, r * 0.92f, Offset.Zero, style = Stroke(4.2f))
                }
                drawCircle(fill, r * 0.66f, Offset.Zero)
                drawCircle(accent, r * 0.32f, Offset.Zero)
                drawCircle(Color.White, r * 0.16f, Offset.Zero)
            }
        }
    }
}

private fun DrawScope.drawAsteroid(rock: AsteroidObstacle, path: Path) {
    val fill = if (rock.flashTimer > 0f) Color.White else Color(0xFF475569)
    val rim = if (rock.flashTimer > 0f) Color.White else Color(0xFF94A3B8)
    withTransform({
        translate(rock.x, rock.y)
        rotate(rock.rotation * 57.3f, Offset.Zero)
    }) {
        path.reset()
        val sides = 7
        for (i in 0 until sides) {
            val angle = i * (Math.PI.toFloat() * 2f / sides)
            val rad = rock.radius * (if (i % 2 == 0) 1.0f else 0.78f)
            val px = cos(angle) * rad
            val py = sin(angle) * rad
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, fill)
        drawPath(path, rim, style = Stroke(2.2f))
        drawCircle(Color(0xFF334155), rock.radius * 0.25f, Offset(rock.radius * 0.25f, -rock.radius * 0.18f))
    }
}

private fun DrawScope.drawPowerUpPickup(pickup: PowerUpPickupEntity, textMeasurer: TextMeasurer) {
    val c = pickup.definition.color
    val r = pickup.radius
    withTransform({ translate(pickup.x, pickup.y) }) {
        drawCircle(c.copy(alpha = 0.25f), r * 1.35f, Offset.Zero)
        drawCircle(Color(0xFF0B1226), r, Offset.Zero)
        drawCircle(c, r, Offset.Zero, style = Stroke(2.5f))
        val layout = textMeasurer.measure(
            text = pickup.definition.shortBadge,
            style = TextStyle(
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                color = c
            )
        )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(-layout.size.width * 0.5f, -layout.size.height * 0.5f)
        )
    }
}
