package com.example.spaceshooter.game.enemies

import com.example.spaceshooter.game.combat.ProjectileStyle
import com.example.spaceshooter.game.enemies3d.Enemy3DModelSpec
import com.example.spaceshooter.game.enemies3d.Enemy3DWeaponPattern
import com.example.spaceshooter.game.projectiles.ProjectileManager
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bespoke projectile patterns for the 20 Batch 2 3D enemy aircraft across
 * Sci-Fi/Stealth, Bio-Alien, and Heavy/Elite classes.
 */
internal fun fireBatch2EnemyWeapon(
    e: EnemyEntity,
    spec: Enemy3DModelSpec,
    nx: Float,
    ny: Float,
    baseAngle: Float,
    muzY: Float,
    speedScale: Float,
    projectileManager: ProjectileManager
) {
    when (spec.weaponPattern) {
        Enemy3DWeaponPattern.AETHER_NEEDLE_PAIR -> {
            for (offX in floatArrayOf(-16f, 16f)) {
                val a = baseAngle + (if (offX < 0f) 0.08f else -0.08f)
                projectileManager.spawn(
                    false, e.x + offX, muzY,
                    cos(a) * 395f * speedScale, sin(a) * 395f * speedScale,
                    4.6f, 12f, ProjectileStyle.ENEMY_DART, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.HORNET_QUAD_STING -> {
            for (off in floatArrayOf(-0.20f, -0.07f, 0.07f, 0.20f)) {
                val a = baseAngle + off
                projectileManager.spawn(
                    false, e.x + off * 42f, muzY,
                    cos(a) * 315f * speedScale, sin(a) * 315f * speedScale,
                    4.4f, 10f, ProjectileStyle.ENEMY_DART, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.MIRAGE_SWEEP_DARTS -> {
            for (off in floatArrayOf(-0.16f, 0f, 0.16f)) {
                val a = baseAngle + off
                projectileManager.spawn(
                    false, e.x + off * 36f, muzY,
                    cos(a) * 380f * speedScale, sin(a) * 380f * speedScale,
                    4.7f, 12f, ProjectileStyle.ENEMY_DART,
                    if (off == 0f) spec.thrusterInnerColor else spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.KESTREL_SCOUT_BURST -> {
            for (offX in floatArrayOf(-12f, 12f)) {
                projectileManager.spawn(
                    false, e.x + offX, muzY,
                    nx * 85f, 310f * speedScale,
                    5f, 12f, ProjectileStyle.ENEMY_ORB, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.ECLIPSE_PHANTOM_ARC -> {
            for (i in -2..2) {
                val a = baseAngle + i * 0.17f
                projectileManager.spawn(
                    false, e.x + i * 8f, muzY,
                    cos(a) * 350f * speedScale, sin(a) * 350f * speedScale,
                    5.5f, 14f, ProjectileStyle.ENEMY_DART,
                    if (i % 2 == 0) spec.accentColor else spec.thrusterInnerColor
                )
            }
        }
        Enemy3DWeaponPattern.CHRONO_PHASE_TRIAD -> {
            for (off in floatArrayOf(-0.24f, 0f, 0.24f)) {
                val a = baseAngle + off
                val spd = if (off == 0f) 360f else 285f
                projectileManager.spawn(
                    false, e.x, muzY,
                    cos(a) * spd * speedScale, sin(a) * spd * speedScale,
                    5.8f, 14f, ProjectileStyle.BOSS_PLASMA, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.CRYO_FROST_LANCE -> {
            projectileManager.spawn(
                false, e.x, muzY,
                nx * 415f * speedScale, ny * 415f * speedScale,
                5f, 13f, ProjectileStyle.ENEMY_DART, spec.thrusterInnerColor
            )
            for (offX in floatArrayOf(-19f, 19f)) {
                projectileManager.spawn(
                    false, e.x + offX, muzY,
                    nx * 140f, 330f * speedScale,
                    4.6f, 11f, ProjectileStyle.ENEMY_DART, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.MANTIS_SCYTHE_DUO -> {
            for (side in floatArrayOf(-1f, 1f)) {
                val a = baseAngle + side * 0.18f
                projectileManager.spawn(
                    false, e.x + side * 18f, muzY,
                    cos(a) * 380f * speedScale, sin(a) * 380f * speedScale,
                    5f, 12f, ProjectileStyle.ENEMY_DART, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.SCARAB_ACID_ORB -> {
            for (off in floatArrayOf(-0.14f, 0.14f)) {
                val a = baseAngle + off
                projectileManager.spawn(
                    false, e.x, muzY,
                    cos(a) * 280f * speedScale, sin(a) * 280f * speedScale,
                    6f, 13f, ProjectileStyle.ENEMY_ORB, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.WASP_BIO_SPURT -> {
            for (k in 0..1) {
                projectileManager.spawn(
                    false, e.x, muzY - k * 10f,
                    nx * (320f + k * 55f) * speedScale, ny * (320f + k * 55f) * speedScale,
                    4.8f, 11f, ProjectileStyle.ENEMY_DART, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.KRAKEN_MAW_VOLLEY -> {
            for (off in floatArrayOf(-0.34f, -0.17f, 0f, 0.17f, 0.34f)) {
                val a = baseAngle + off
                projectileManager.spawn(
                    false, e.x, muzY,
                    cos(a) * 255f * speedScale, sin(a) * 255f * speedScale,
                    6.8f, 16f, ProjectileStyle.ENEMY_ORB, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.SERAPH_SPORE_BLOOM -> {
            for (i in 0 until 6) {
                val angle = i * (Math.PI.toFloat() * 2f / 6f) + e.phaseOffset * 0.6f
                projectileManager.spawn(
                    false, e.x, e.y,
                    cos(angle) * 215f * speedScale, sin(angle) * 215f * speedScale,
                    5.8f, 13f, ProjectileStyle.ENEMY_ORB, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.HYDRA_TWIN_FANG -> {
            for (side in floatArrayOf(-1f, 1f)) {
                for (k in floatArrayOf(-0.08f, 0.08f)) {
                    val a = baseAngle + k
                    projectileManager.spawn(
                        false, e.x + side * 14f, muzY,
                        cos(a) * 345f * speedScale, sin(a) * 345f * speedScale,
                        5.4f, 14f, ProjectileStyle.ENEMY_DART,
                        if (k < 0f) spec.accentColor else spec.thrusterOuterColor
                    )
                }
            }
        }
        Enemy3DWeaponPattern.NAUTILUS_SHELL_BURST -> {
            for (a in floatArrayOf(-0.38f, -0.19f, 0.19f, 0.38f)) {
                projectileManager.spawn(
                    false, e.x, muzY,
                    sin(a) * 255f * speedScale, cos(a) * 255f * speedScale,
                    6.6f, 16f, ProjectileStyle.ENEMY_ORB, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.HAMMER_SIEGE_SLAM -> {
            for (offX in floatArrayOf(-20f, 20f)) {
                projectileManager.spawn(
                    false, e.x + offX, muzY,
                    offX * 1.1f, 275f * speedScale,
                    7.4f, 18f, ProjectileStyle.BOSS_PLASMA, spec.accentColor
                )
            }
            projectileManager.spawn(
                false, e.x, muzY + 4f,
                nx * 240f * speedScale, ny * 240f * speedScale,
                8f, 20f, ProjectileStyle.ENEMY_ORB, spec.thrusterInnerColor
            )
        }
        Enemy3DWeaponPattern.BULWARK_SHIELD_FAN -> {
            for (i in -2..2) {
                val a = (Math.PI.toFloat() / 2f) + i * 0.22f
                projectileManager.spawn(
                    false, e.x + i * 11f, muzY,
                    cos(a) * 255f * speedScale, sin(a) * 255f * speedScale,
                    6.4f, 16f, ProjectileStyle.ENEMY_ORB, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.MORTAR_HEAVY_TWINS -> {
            for (offX in floatArrayOf(-17f, 17f)) {
                projectileManager.spawn(
                    false, e.x + offX, muzY + 4f,
                    nx * 190f * speedScale, 255f * speedScale,
                    8.2f, 20f, ProjectileStyle.BOSS_PLASMA, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.CARRIER_DRONE_PULSE -> {
            for (offX in floatArrayOf(-24f, 0f, 24f)) {
                projectileManager.spawn(
                    false, e.x + offX, muzY,
                    nx * (if (offX == 0f) 280f else 130f) * speedScale,
                    (if (offX == 0f) ny * 280f else 260f) * speedScale,
                    6f, 15f, ProjectileStyle.ENEMY_ORB, spec.accentColor
                )
            }
        }
        Enemy3DWeaponPattern.VALKYRIE_ROYAL_FAN -> {
            for (i in -2..2) {
                val a = baseAngle + i * 0.16f
                projectileManager.spawn(
                    false, e.x + i * 10f, muzY,
                    cos(a) * 320f * speedScale, sin(a) * 320f * speedScale,
                    7f, 18f, ProjectileStyle.BOSS_PLASMA,
                    if (i % 2 == 0) spec.accentColor else spec.thrusterOuterColor
                )
            }
        }
        Enemy3DWeaponPattern.GOLIATH_CITADEL_SALVO -> {
            for (offX in floatArrayOf(-28f, -10f, 10f, 28f)) {
                projectileManager.spawn(
                    false, e.x + offX, muzY + 4f,
                    offX * 2.1f, 265f * speedScale,
                    7.6f, 20f, ProjectileStyle.BOSS_PLASMA, spec.accentColor
                )
            }
            projectileManager.spawn(
                false, e.x, muzY + 6f,
                nx * 250f * speedScale, ny * 250f * speedScale,
                8.8f, 22f, ProjectileStyle.ENEMY_ORB, spec.thrusterInnerColor
            )
        }
        else -> Unit
    }
}
