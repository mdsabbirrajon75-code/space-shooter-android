package com.example.spaceshooter.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.spaceshooter.config.ShipId
import com.example.spaceshooter.config.ShipSpec
import com.example.spaceshooter.data.storage.VisualQuality
import com.example.spaceshooter.game.GameEngine
import com.example.spaceshooter.game.bosses.BossArchetype
import com.example.spaceshooter.game.bosses.BossEntity
import com.example.spaceshooter.game.bosses.BossLifecycleState
import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.components.GameState
import com.example.spaceshooter.game.enemies.AsteroidObstacle
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.enemies.EnemyEntity
import com.example.spaceshooter.game.player.PlayerShipState
import com.example.spaceshooter.game.powerups.PowerUpId
import com.example.spaceshooter.game.powerups.PowerUpPickupEntity
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.cos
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

    Canvas(
        modifier = modifier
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
        // Touch frameTick to ensure 60fps redraw when engine steps
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val worldScale = minOf(size.width / engine.worldWidth, size.height / engine.worldHeight)
        val offsetX = (size.width - engine.worldWidth * worldScale) * 0.5f
        val offsetY = (size.height - engine.worldHeight * worldScale) * 0.5f
        val shakeMag = if (engine.effectManager.screenShakeTimer > 0f) engine.effectManager.screenShakeIntensity else 0f
        val shakeX = if (shakeMag > 0f) (Random.nextFloat() - 0.5f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0f) (Random.nextFloat() - 0.5f) * shakeMag else 0f

        // 1. Deep Space Background Gradient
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

            // 2. Nebulae (respecting VisualQuality)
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

            // 3. Parallax Starfield
            val maxStars = visualQuality.starCount.coerceAtMost(engine.effectManager.stars.size)
            for (i in 0 until maxStars) {
                val star = engine.effectManager.stars[i]
                drawCircle(
                    color = theme.starTint.copy(alpha = star.alpha),
                    radius = star.size,
                    center = Offset(star.xRatio * w, star.yRatio * h)
                )
            }

            // If on menu-only states, stop here so no gameplay entities render behind menus
            if (gameState == GameState.MAIN_MENU ||
                gameState == GameState.LEVEL_SELECTION ||
                gameState == GameState.SHIP_SELECTION ||
                gameState == GameState.UPGRADES ||
                gameState == GameState.ACHIEVEMENTS ||
                gameState == GameState.STATISTICS ||
                gameState == GameState.SETTINGS
            ) {
                return@withTransform
            }

            // 4. Asteroids
            for (rock in engine.enemyController.asteroids) {
                if (rock.active) drawAsteroid(rock, reusablePath)
            }

            // 5. Power-Up Pickups
            for (pickup in engine.powerUpManager.pickups) {
                if (pickup.active) drawPowerUpPickup(pickup, textMeasurer)
            }

            // 6. Enemies
            for (enemy in engine.enemyController.enemies) {
                if (enemy.active) drawEnemy(enemy, reusablePath)
            }

            // 7. Boss
            engine.bossController.activeBoss?.let { boss ->
                drawBoss(boss, reusablePath)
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
                    path = reusablePath
                )
            }

            // 10. Shockwave Rings & Particles & Floating Popups
            engine.effectManager.forEachActiveRing { ring ->
                val alpha = (ring.life / ring.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = ring.color.copy(alpha = alpha * 0.7f),
                    radius = ring.radius,
                    center = Offset(ring.x, ring.y),
                    style = Stroke(width = 4.5f * alpha + 1.5f)
                )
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
        }
    }
}

private fun DrawScope.drawPlayerShip(
    player: PlayerShipState,
    hasAegis: Boolean,
    hasPhase: Boolean,
    hasDrones: Boolean,
    hasOverdrive: Boolean,
    path: Path
) {
    // Blink during i-frames
    if (player.isInvulnerable && ((player.invulnerableTimer * 18f).toInt() % 2 == 0)) {
        // Translucent blink
    }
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
        drawShipGeometry(
            spec = player.spec,
            thrusterPhase = player.thrusterPhase,
            alpha = shipAlpha,
            isFlashing = player.hitFlashTimer > 0f,
            overdrive = hasOverdrive,
            path = path
        )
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

private fun DrawScope.drawEnemy(enemy: EnemyEntity, path: Path) {
    val r = enemy.category.radius
    val isFlashing = enemy.damagedFlashTimer > 0f
    val fill = if (isFlashing) Color.White else enemy.category.primaryColor
    val accent = if (isFlashing) Color.White else enemy.category.accentColor

    withTransform({ translate(enemy.x, enemy.y) }) {
        if (enemy.stage <= 1) {
            // Stage 1 visuals preserved verbatim
            path.reset()
            when (enemy.category) {
                EnemyCategory.BASIC -> {
                    path.moveTo(0f, r)
                    path.lineTo(r * 0.95f, -r * 0.45f)
                    path.lineTo(0f, -r * 0.9f)
                    path.lineTo(-r * 0.95f, -r * 0.45f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(2f))
                }
                EnemyCategory.FAST -> {
                    path.moveTo(0f, r * 1.15f)
                    path.lineTo(r * 0.85f, -r * 0.9f)
                    path.lineTo(0f, -r * 0.35f)
                    path.lineTo(-r * 0.85f, -r * 0.9f)
                    path.close()
                    drawPath(path, fill)
                    drawCircle(Color.White, 3.5f, Offset(0f, 2f))
                }
                EnemyCategory.HEAVY -> {
                    path.moveTo(-r, -r * 0.5f)
                    path.lineTo(-r * 0.45f, -r)
                    path.lineTo(r * 0.45f, -r)
                    path.lineTo(r, -r * 0.5f)
                    path.lineTo(r * 0.75f, r * 0.85f)
                    path.lineTo(-r * 0.75f, r * 0.85f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(3f))
                    drawCircle(accent, r * 0.28f, Offset.Zero)
                }
                EnemyCategory.ARMORED -> {
                    drawRect(fill, topLeft = Offset(-r * 0.85f, -r * 0.75f), size = Size(r * 1.7f, r * 1.5f))
                    drawArc(
                        color = Color(0xFF38BDF8),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(-r * 1.05f, -r * 0.3f),
                        size = Size(r * 2.1f, r * 1.4f),
                        style = Stroke(4f)
                    )
                }
                EnemyCategory.ELITE -> {
                    path.moveTo(0f, r)
                    path.lineTo(r, 0f)
                    path.lineTo(r * 0.55f, -r)
                    path.lineTo(0f, -r * 0.4f)
                    path.lineTo(-r * 0.55f, -r)
                    path.lineTo(-r, 0f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(2.5f))
                }
                EnemyCategory.SPECIAL -> {
                    drawCircle(fill.copy(alpha = 0.35f), r, Offset.Zero)
                    drawCircle(fill, r * 0.65f, Offset.Zero)
                    rotate(enemy.phaseOffset * 50f, Offset.Zero) {
                        drawRect(
                            color = accent,
                            topLeft = Offset(-r * 0.78f, -r * 0.78f),
                            size = Size(r * 1.56f, r * 1.56f),
                            style = Stroke(2.5f)
                        )
                    }
                }
                EnemyCategory.MINI_BOSS -> {
                    path.moveTo(0f, r)
                    path.lineTo(r, -r * 0.2f)
                    path.lineTo(r * 0.65f, -r)
                    path.lineTo(-r * 0.65f, -r)
                    path.lineTo(-r, -r * 0.2f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(3.5f))
                    drawCircle(Color.White, r * 0.22f, Offset.Zero)
                }
            }
        } else {
            // Stage 2 & Stage 3 evolved sci-fi silhouettes matching Stage 1 palette, shading & crisp outlines
            val isStage3 = enemy.stage >= 3
            val shadeRecess = if (isFlashing) Color.White else Color(0xFF0B1224)
            val specularRim = if (isFlashing) Color.White else Color.White.copy(alpha = 0.28f)
            val coreDot = Color.White

            path.reset()
            when (enemy.category) {
                EnemyCategory.BASIC -> {
                    // Viper Drone Mk-II / Mk-III: crisp downward diamond with side canard fins
                    path.moveTo(0f, r)
                    path.lineTo(r * 0.42f, r * 0.22f)
                    path.lineTo(r * 0.98f, -r * 0.35f)
                    path.lineTo(r * 0.62f, -r * 0.72f)
                    path.lineTo(0f, -r * 0.94f)
                    path.lineTo(-r * 0.62f, -r * 0.72f)
                    path.lineTo(-r * 0.98f, -r * 0.35f)
                    path.lineTo(-r * 0.42f, r * 0.22f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(2.2f))

                    // Inner wing bevel & canopy glint consistent with Stage 1 lighting
                    drawLine(specularRim, Offset(-r * 0.56f, -r * 0.4f), Offset(0f, r * 0.6f), strokeWidth = 1.8f)
                    drawLine(specularRim, Offset(r * 0.56f, -r * 0.4f), Offset(0f, r * 0.6f), strokeWidth = 1.8f)
                    drawCircle(shadeRecess, r * 0.26f, Offset(0f, -r * 0.1f))
                    drawCircle(accent, r * 0.14f, Offset(0f, -r * 0.1f))
                    if (isStage3) {
                        drawLine(accent, Offset(-r * 0.95f, -r * 0.35f), Offset(-r * 0.65f, r * 0.15f), strokeWidth = 2f, cap = StrokeCap.Round)
                        drawLine(accent, Offset(r * 0.95f, -r * 0.35f), Offset(r * 0.65f, r * 0.15f), strokeWidth = 2f, cap = StrokeCap.Round)
                    }
                }
                EnemyCategory.FAST -> {
                    // Dart Interceptor Mk-II / Mk-III: razor forward-swept needle delta
                    path.moveTo(0f, r * 1.15f)
                    path.lineTo(r * 0.35f, r * 0.05f)
                    path.lineTo(r * 0.92f, -r * 0.85f)
                    path.lineTo(r * 0.28f, -r * 0.48f)
                    path.lineTo(0f, -r * 0.78f)
                    path.lineTo(-r * 0.28f, -r * 0.48f)
                    path.lineTo(-r * 0.92f, -r * 0.85f)
                    path.lineTo(-r * 0.35f, r * 0.05f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(2.0f))

                    // Central spine highlight + cockpit glint
                    drawLine(specularRim, Offset(0f, -r * 0.55f), Offset(0f, r * 0.85f), strokeWidth = 2f)
                    drawCircle(coreDot, 3.8f, Offset(0f, r * 0.18f))
                    if (isStage3) {
                        drawCircle(accent, 2.5f, Offset(-r * 0.72f, -r * 0.62f))
                        drawCircle(accent, 2.5f, Offset(r * 0.72f, -r * 0.62f))
                    }
                }
                EnemyCategory.HEAVY -> {
                    // Titan Gunship Mk-II / Mk-III: broad hex hull with docked twin cannon sponsons
                    path.moveTo(-r, -r * 0.45f)
                    path.lineTo(-r * 0.48f, -r)
                    path.lineTo(r * 0.48f, -r)
                    path.lineTo(r, -r * 0.45f)
                    path.lineTo(r * 0.82f, r * 0.82f)
                    path.lineTo(r * 0.35f, r * 0.92f)
                    path.lineTo(-r * 0.35f, r * 0.92f)
                    path.lineTo(-r * 0.82f, r * 0.82f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(3.0f))

                    // Recessed armor core & twin forward barrels
                    drawRect(shadeRecess, Offset(-r * 0.42f, -r * 0.42f), Size(r * 0.84f, r * 0.84f))
                    drawRect(accent, Offset(-r * 0.42f, -r * 0.42f), Size(r * 0.84f, r * 0.84f), style = Stroke(1.8f))
                    drawCircle(accent, r * 0.24f, Offset.Zero)
                    drawCircle(coreDot, r * 0.11f, Offset.Zero)
                    if (isStage3) {
                        drawLine(accent, Offset(-r * 0.65f, r * 0.5f), Offset(-r * 0.65f, r * 1.02f), strokeWidth = 3f, cap = StrokeCap.Round)
                        drawLine(accent, Offset(r * 0.65f, r * 0.5f), Offset(r * 0.65f, r * 1.02f), strokeWidth = 3f, cap = StrokeCap.Round)
                    }
                }
                EnemyCategory.ARMORED -> {
                    // Aegis Frigate Mk-II / Mk-III: chamfered bastion plate + forward energy deflector arc
                    path.moveTo(-r * 0.65f, -r * 0.82f)
                    path.lineTo(r * 0.65f, -r * 0.82f)
                    path.lineTo(r * 0.92f, -r * 0.35f)
                    path.lineTo(r * 0.88f, r * 0.62f)
                    path.lineTo(0f, r * 0.86f)
                    path.lineTo(-r * 0.88f, r * 0.62f)
                    path.lineTo(-r * 0.92f, -r * 0.35f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(2.6f))

                    drawRect(shadeRecess, Offset(-r * 0.44f, -r * 0.45f), Size(r * 0.88f, r * 0.72f))
                    drawLine(specularRim, Offset(-r * 0.58f, -r * 0.62f), Offset(r * 0.58f, -r * 0.62f), strokeWidth = 2f)
                    drawArc(
                        color = Color(0xFF38BDF8),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(-r * 1.05f, -r * 0.26f),
                        size = Size(r * 2.1f, r * 1.38f),
                        style = Stroke(if (isStage3) 4.4f else 3.8f)
                    )
                    if (isStage3) {
                        drawCircle(Color(0xFF38BDF8), 3.2f, Offset(-r * 0.86f, r * 0.28f))
                        drawCircle(Color(0xFF38BDF8), 3.2f, Offset(r * 0.86f, r * 0.28f))
                    }
                }
                EnemyCategory.ELITE -> {
                    // Phantom Striker Mk-II / Mk-III: split-wing stealth spearhead
                    path.moveTo(0f, r * 1.04f)
                    path.lineTo(r * 0.44f, r * 0.18f)
                    path.lineTo(r, 0f)
                    path.lineTo(r * 0.62f, -r)
                    path.lineTo(r * 0.22f, -r * 0.46f)
                    path.lineTo(0f, -r * 0.72f)
                    path.lineTo(-r * 0.22f, -r * 0.46f)
                    path.lineTo(-r * 0.62f, -r)
                    path.lineTo(-r, 0f)
                    path.lineTo(-r * 0.44f, r * 0.18f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(2.6f))

                    drawLine(specularRim, Offset(-r * 0.62f, -r * 0.3f), Offset(0f, r * 0.65f), strokeWidth = 1.8f)
                    drawLine(specularRim, Offset(r * 0.62f, -r * 0.3f), Offset(0f, r * 0.65f), strokeWidth = 1.8f)
                    drawCircle(shadeRecess, r * 0.24f, Offset.Zero)
                    drawCircle(coreDot, r * 0.12f, Offset.Zero)
                    if (isStage3) {
                        drawCircle(accent, r * 0.36f, Offset.Zero, style = Stroke(1.6f))
                    }
                }
                EnemyCategory.SPECIAL -> {
                    // Ion Carrier Mk-II / Mk-III: concentric plasma core + rotating gyroscope brackets
                    drawCircle(fill.copy(alpha = 0.34f), r, Offset.Zero)
                    drawCircle(fill, r * 0.64f, Offset.Zero)
                    drawCircle(accent, r * 0.64f, Offset.Zero, style = Stroke(2.0f))
                    rotate(enemy.phaseOffset * 55f, Offset.Zero) {
                        drawRect(
                            color = accent,
                            topLeft = Offset(-r * 0.78f, -r * 0.78f),
                            size = Size(r * 1.56f, r * 1.56f),
                            style = Stroke(2.5f)
                        )
                    }
                    if (isStage3) {
                        rotate(-enemy.phaseOffset * 42f, Offset.Zero) {
                            drawRect(
                                color = coreDot.copy(alpha = 0.85f),
                                topLeft = Offset(-r * 0.5f, -r * 0.5f),
                                size = Size(r, r),
                                style = Stroke(1.8f)
                            )
                        }
                    }
                    drawCircle(coreDot, r * 0.22f, Offset.Zero)
                }
                EnemyCategory.MINI_BOSS -> {
                    // Valkyrie Corvette Mk-II / Mk-III: distinct heavy command wedge with armored wing pods
                    path.moveTo(0f, r * 1.02f)
                    path.lineTo(r * 0.54f, r * 0.48f)
                    path.lineTo(r * 1.02f, -r * 0.16f)
                    path.lineTo(r * 0.72f, -r)
                    path.lineTo(-r * 0.72f, -r)
                    path.lineTo(-r * 1.02f, -r * 0.16f)
                    path.lineTo(-r * 0.54f, r * 0.48f)
                    path.close()
                    drawPath(path, fill)
                    drawPath(path, accent, style = Stroke(3.5f))

                    // Recessed bridge & armored wing ribs
                    drawCircle(shadeRecess, r * 0.34f, Offset.Zero)
                    drawCircle(accent, r * 0.34f, Offset.Zero, style = Stroke(2.2f))
                    drawCircle(coreDot, r * 0.18f, Offset.Zero)
                    drawLine(specularRim, Offset(-r * 0.68f, -r * 0.6f), Offset(-r * 0.32f, r * 0.36f), strokeWidth = 2.4f)
                    drawLine(specularRim, Offset(r * 0.68f, -r * 0.6f), Offset(r * 0.32f, r * 0.36f), strokeWidth = 2.4f)
                    if (isStage3) {
                        drawCircle(accent, 4.5f, Offset(-r * 0.74f, 0f))
                        drawCircle(accent, 4.5f, Offset(r * 0.74f, 0f))
                    }
                }
            }
        }

        // Mini HP bar when damaged
        if (enemy.health.ratio < 0.99f) {
            val barW = r * 1.8f
            drawRect(Color(0xAA0F172A), Offset(-barW * 0.5f, -r - 10f), Size(barW, 4f))
            drawRect(accent, Offset(-barW * 0.5f, -r - 10f), Size(barW * enemy.health.ratio, 4f))
        }
    }
}

private fun DrawScope.drawBoss(boss: BossEntity, path: Path) {
    val r = boss.archetype.radius
    val fill = if (boss.flashTimer > 0f) Color.White else boss.archetype.primaryColor
    val accent = if (boss.flashTimer > 0f) Color.White else boss.archetype.accentColor
    val isAttacking = boss.state == BossLifecycleState.ATTACKING

    withTransform({ translate(boss.x, boss.y) }) {
        // Phase / Attacking energy halo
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
                // Sleek Level 01 Orbital Ring Sentinel with dual wing emitter pylons
                rotate(boss.movePhase * 32f, Offset.Zero) {
                    drawCircle(accent, r * 0.92f, Offset.Zero, style = Stroke(4.5f))
                    for (i in 0 until 4) {
                        val a = i * (Math.PI.toFloat() / 2f)
                        drawCircle(fill, 9f, Offset(cos(a) * r * 0.92f, sin(a) * r * 0.92f))
                    }
                }
                path.reset()
                path.moveTo(0f, r * 0.88f)
                path.lineTo(r * 0.98f, 0f)
                path.lineTo(r * 0.52f, -r * 0.72f)
                path.lineTo(-r * 0.52f, -r * 0.72f)
                path.lineTo(-r * 0.98f, 0f)
                path.close()
                drawPath(path, Color(0xFF0B152E))
                drawPath(path, fill.copy(alpha = 0.85f))
                drawPath(path, accent, style = Stroke(3f))
                drawCircle(accent, r * 0.32f, Offset.Zero)
                drawCircle(Color.White, r * 0.16f, Offset.Zero)
            }
            BossArchetype.ORBITAL_DESTROYER -> {
                // Heavy Level 02 Siege Dreadnought with twin forward cannons & layered crimson armor
                path.reset()
                path.moveTo(0f, r * 1.02f)
                path.lineTo(r * 0.45f, r * 0.6f)
                path.lineTo(r * 1.15f, r * 0.18f)
                path.lineTo(r * 1.05f, -r * 0.65f)
                path.lineTo(r * 0.42f, -r * 0.95f)
                path.lineTo(-r * 0.42f, -r * 0.95f)
                path.lineTo(-r * 1.05f, -r * 0.65f)
                path.lineTo(-r * 1.15f, r * 0.18f)
                path.lineTo(-r * 0.45f, r * 0.6f)
                path.close()
                drawPath(path, Color(0xFF1A0914))
                drawPath(path, fill.copy(alpha = 0.9f))
                drawPath(path, accent, style = Stroke(3.6f))
                // Twin siege cannon pods
                for (cx in floatArrayOf(-r * 0.68f, r * 0.68f)) {
                    drawRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(cx - 10f, -r * 0.25f),
                        size = Size(20f, r * 0.88f)
                    )
                    drawRect(
                        color = accent,
                        topLeft = Offset(cx - 10f, -r * 0.25f),
                        size = Size(20f, r * 0.88f),
                        style = Stroke(2.2f)
                    )
                    drawCircle(accent, 7f, Offset(cx, r * 0.62f))
                }
                drawCircle(accent.copy(alpha = 0.4f), r * 0.36f, Offset.Zero)
                drawCircle(Color.White, r * 0.17f, Offset.Zero)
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
