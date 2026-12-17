package com.example.spaceshooter.game.procedural

import com.example.spaceshooter.config.CombatBalanceConfiguration
import com.example.spaceshooter.data.storage.PlayerProfileEntity
import kotlin.math.ln

/**
 * Runtime performance telemetry fed into AdaptiveDifficultyController.
 */
data class PlayerPerformanceTelemetry(
    val currentHealthRatio: Float = 1.0f,
    val currentShieldRatio: Float = 1.0f,
    val livesRemaining: Int = 3,
    val maxLives: Int = 5,
    val recentDamageRatio: Float = 0.0f,
    val enemyEliminationSpeedPerSec: Float = 0.65f,
    val averageWaveCompletionTimeSec: Float = 8.0f,
    val survivalTimeSec: Float = 0.0f,
    val recentVictories: Int = 0,
    val recentFailures: Int = 0,
    val lastBossPerformance: Float = 0.5f
)

/**
 * Explicitly bounded adaptive difficulty output parameters.
 * Guarantees smooth scaling with strict hard floors and ceilings.
 */
data class AdaptiveDifficultyProfile(
    val levelNumber: Int,
    val skillRating: Float,
    val playerPowerRating: Float,
    val enemyQuantityMultiplier: Float,
    val enemyHealthMultiplier: Float,
    val enemySpeedMultiplier: Float,
    val spawnIntervalMultiplier: Float,
    val enemyFireRateMultiplier: Float,
    val waveComplexityTier: Int,
    val formationDifficultyTier: Int,
    val bossHealthMultiplier: Float,
    val bossAggressionMultiplier: Float
) {
    companion object {
        const val MIN_QUANTITY_MULT = 0.72f
        const val MAX_QUANTITY_MULT = 1.45f

        const val MIN_ENEMY_HP_MULT = 0.75f
        const val MAX_ENEMY_HP_MULT = 24.0f

        const val MIN_SPEED_MULT = 0.78f
        const val MAX_SPEED_MULT = 1.78f

        const val MIN_SPAWN_INTERVAL_MULT = 0.78f
        const val MAX_SPAWN_INTERVAL_MULT = 1.38f

        const val MIN_FIRE_RATE_MULT = 0.72f
        const val MAX_FIRE_RATE_MULT = 2.20f

        const val MIN_BOSS_HP_MULT = 0.78f
        const val MAX_BOSS_HP_MULT = 26.0f

        const val MIN_BOSS_AGGRO_MULT = 0.76f
        const val MAX_BOSS_AGGRO_MULT = 1.65f
    }
}

/**
 * Accumulates real-time combat telemetry across waves and sessions for adaptive difficulty balancing.
 */
class AdaptiveTelemetryTracker {
    var recentVictories: Int = 0
        private set
    var recentFailures: Int = 0
        private set
    var lastBossPerformance: Float = 0.5f
        private set

    private var missionKills: Int = 0
    private var missionElapsedSec: Float = 0f
    private var currentWaveElapsedSec: Float = 0f
    private var completedWavesCount: Int = 0
    private var cumulativeWaveTimeSec: Float = 0f
    private var survivalStreakSec: Float = 0f
    private var rollingDamageRatio: Float = 0f

    fun startMission() {
        missionKills = 0
        missionElapsedSec = 0f
        currentWaveElapsedSec = 0f
        completedWavesCount = 0
        cumulativeWaveTimeSec = 0f
        survivalStreakSec = 0f
        rollingDamageRatio = 0f
    }

    fun step(dt: Float) {
        if (dt <= 0f) return
        missionElapsedSec += dt
        currentWaveElapsedSec += dt
        survivalStreakSec += dt
        rollingDamageRatio = (rollingDamageRatio * (1f - (dt * 0.15f).coerceAtMost(0.5f))).coerceAtLeast(0f)
    }

    fun recordKills(count: Int) {
        if (count > 0) missionKills += count
    }

    fun recordDamageTaken(damage: Float, totalVitality: Float) {
        val denom = totalVitality.coerceAtLeast(1f)
        val delta = (damage / denom).coerceIn(0f, 1.5f)
        rollingDamageRatio = (rollingDamageRatio + delta).coerceIn(0f, 2.5f)
    }

    fun recordLifeLost() {
        survivalStreakSec = 0f
        rollingDamageRatio = (rollingDamageRatio + 0.55f).coerceAtMost(2.5f)
    }

    fun recordWaveCompleted() {
        if (currentWaveElapsedSec > 0.25f) {
            cumulativeWaveTimeSec += currentWaveElapsedSec.coerceAtMost(35f)
            completedWavesCount++
        }
        currentWaveElapsedSec = 0f
    }

    fun recordMissionOutcome(victory: Boolean, remainingHpRatio: Float, remainingLives: Int) {
        if (victory) {
            recentVictories = (recentVictories + 1).coerceAtMost(12)
            recentFailures = (recentFailures - 1).coerceAtLeast(0)
            val lifeBonus = (remainingLives.coerceIn(1, 5) / 5f) * 0.45f
            val hpBonus = remainingHpRatio.coerceIn(0f, 1f) * 0.35f
            val speedBonus = if (missionElapsedSec < 85f) 0.20f else 0.08f
            lastBossPerformance = (lifeBonus + hpBonus + speedBonus).coerceIn(0.25f, 1.0f)
        } else {
            recentFailures = (recentFailures + 1).coerceAtMost(12)
            recentVictories = (recentVictories - 1).coerceAtLeast(0)
            lastBossPerformance = (lastBossPerformance * 0.65f).coerceAtLeast(0.15f)
        }
    }

    fun seedFromHistory(victories: Int, failures: Int, bossPerf: Float = 0.5f) {
        recentVictories = victories.coerceIn(0, 12)
        recentFailures = failures.coerceIn(0, 12)
        lastBossPerformance = bossPerf.coerceIn(0.1f, 1.0f)
    }

    fun snapshot(
        healthRatio: Float,
        shieldRatio: Float,
        lives: Int,
        maxLives: Int
    ): PlayerPerformanceTelemetry {
        val elimRate = if (missionElapsedSec >= 2f) {
            (missionKills / missionElapsedSec).coerceIn(0f, 4f)
        } else {
            0.65f
        }
        val avgWaveTime = if (completedWavesCount > 0) {
            (cumulativeWaveTimeSec / completedWavesCount.toFloat()).coerceIn(2f, 30f)
        } else {
            8.0f
        }
        return PlayerPerformanceTelemetry(
            currentHealthRatio = healthRatio.coerceIn(0f, 1f),
            currentShieldRatio = shieldRatio.coerceIn(0f, 1f),
            livesRemaining = lives.coerceAtLeast(0),
            maxLives = maxLives.coerceAtLeast(1),
            recentDamageRatio = rollingDamageRatio.coerceIn(0f, 2.5f),
            enemyEliminationSpeedPerSec = elimRate,
            averageWaveCompletionTimeSec = avgWaveTime,
            survivalTimeSec = survivalStreakSec,
            recentVictories = recentVictories,
            recentFailures = recentFailures,
            lastBossPerformance = lastBossPerformance
        )
    }
}

/**
 * Evaluates multi-signal player skill, upgrade power, XP progression, and level curves
 * to produce smooth, bounded difficulty parameters without punishing struggling players.
 */
object AdaptiveDifficultyController {

    fun evaluate(
        levelNumber: Int,
        profile: PlayerProfileEntity,
        telemetry: PlayerPerformanceTelemetry = PlayerPerformanceTelemetry()
    ): AdaptiveDifficultyProfile {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val playerPower = XpEvolutionController.computePlayerPowerRating(profile)
        val skill = computeSkillRating(telemetry)

        val baseEnemyHp = CombatBalanceConfiguration.enemyHealthMultiplier(safeLevel)
        val baseEnemySpeed = CombatBalanceConfiguration.enemySpeedMultiplier(safeLevel)
        val baseEnemyFire = CombatBalanceConfiguration.enemyFireRateMultiplier(safeLevel)
        val baseBossHp = CombatBalanceConfiguration.bossHealthMultiplier(safeLevel)
        val baseBossAggro = CombatBalanceConfiguration.bossAggressionMultiplier(safeLevel)

        // Player upgrades & XP evolution gently compensate enemy durability so upgrades feel impactful
        // without creating unstoppable steamrolls.
        val powerCompensationHp = 1f + playerPower * 0.42f
        val skillHpMod = if (skill >= 0f) 1f + skill * 0.22f else 1f + skill * 0.26f
        val enemyHpMult = (baseEnemyHp * powerCompensationHp * skillHpMod)
            .coerceIn(AdaptiveDifficultyProfile.MIN_ENEMY_HP_MULT, AdaptiveDifficultyProfile.MAX_ENEMY_HP_MULT)

        val skillSpeedMod = 1f + skill * 0.14f
        val enemySpeedMult = (baseEnemySpeed * skillSpeedMod)
            .coerceIn(AdaptiveDifficultyProfile.MIN_SPEED_MULT, AdaptiveDifficultyProfile.MAX_SPEED_MULT)

        val skillFireMod = if (skill >= 0f) 1f + skill * 0.16f + playerPower * 0.08f else 1f + skill * 0.24f
        val enemyFireMult = (baseEnemyFire * skillFireMod)
            .coerceIn(AdaptiveDifficultyProfile.MIN_FIRE_RATE_MULT, AdaptiveDifficultyProfile.MAX_FIRE_RATE_MULT)

        val quantityMult = (1.0f + skill * 0.20f + playerPower * 0.14f)
            .coerceIn(AdaptiveDifficultyProfile.MIN_QUANTITY_MULT, AdaptiveDifficultyProfile.MAX_QUANTITY_MULT)

        // Struggling players get slightly longer breathing room between spawns; high skill tightens pacing
        val spawnIntervalMult = (1.0f - skill * 0.18f + (if (skill < -0.25f) 0.12f else 0f))
            .coerceIn(AdaptiveDifficultyProfile.MIN_SPAWN_INTERVAL_MULT, AdaptiveDifficultyProfile.MAX_SPAWN_INTERVAL_MULT)

        val logLevel = ln(1.0 + safeLevel.toDouble()).toFloat()
        val rawComplexity = 1 + (logLevel * 0.72f).toInt() +
            (if (skill > 0.30f) 1 else if (skill < -0.30f) -1 else 0) +
            (if (playerPower > 0.55f) 1 else 0)
        val waveComplexityTier = rawComplexity.coerceIn(1, 5)

        val rawFormationDiff = 1 + (logLevel * 0.55f).toInt() +
            (if (skill > 0.25f) 1 else if (skill < -0.25f) -1 else 0)
        val formationDifficultyTier = rawFormationDiff.coerceIn(1, 4)

        val bossHpComp = 1f + playerPower * 0.36f + skill * (if (skill >= 0f) 0.18f else 0.22f)
        val bossHealthMult = (baseBossHp * bossHpComp)
            .coerceIn(AdaptiveDifficultyProfile.MIN_BOSS_HP_MULT, AdaptiveDifficultyProfile.MAX_BOSS_HP_MULT)

        val bossAggroComp = 1f + skill * 0.16f + playerPower * 0.06f
        val bossAggroMult = (baseBossAggro * bossAggroComp)
            .coerceIn(AdaptiveDifficultyProfile.MIN_BOSS_AGGRO_MULT, AdaptiveDifficultyProfile.MAX_BOSS_AGGRO_MULT)

        return AdaptiveDifficultyProfile(
            levelNumber = safeLevel,
            skillRating = skill,
            playerPowerRating = playerPower,
            enemyQuantityMultiplier = quantityMult,
            enemyHealthMultiplier = enemyHpMult,
            enemySpeedMultiplier = enemySpeedMult,
            spawnIntervalMultiplier = spawnIntervalMult,
            enemyFireRateMultiplier = enemyFireMult,
            waveComplexityTier = waveComplexityTier,
            formationDifficultyTier = formationDifficultyTier,
            bossHealthMultiplier = bossHealthMult,
            bossAggressionMultiplier = bossAggroMult
        )
    }

    /**
     * Combines health, shield, lives, damage taken, kill speed, wave completion speed,
     * survival streak, win/loss history, and boss clear performance into [-1f .. +1f].
     */
    fun computeSkillRating(t: PlayerPerformanceTelemetry): Float {
        val vitality = (t.currentHealthRatio * 0.5f + t.currentShieldRatio * 0.3f +
            (t.livesRemaining.toFloat() / t.maxLives.coerceAtLeast(1)) * 0.2f).coerceIn(0f, 1f)
        val vitalitySignal = (vitality - 0.58f) * 0.9f

        val damagePenalty = -(t.recentDamageRatio.coerceIn(0f, 1.8f) * 0.35f)
        val killSignal = ((t.enemyEliminationSpeedPerSec - 0.65f) * 0.35f).coerceIn(-0.45f, 0.45f)
        val waveSpeedSignal = ((8.0f - t.averageWaveCompletionTimeSec) / 10.0f).coerceIn(-0.40f, 0.40f)
        val survivalSignal = ((t.survivalTimeSec / 60f).coerceIn(0f, 1f) * 0.22f)
        val streakNet = ((t.recentVictories - t.recentFailures) * 0.14f).coerceIn(-0.65f, 0.65f)
        val bossSignal = ((t.lastBossPerformance - 0.5f) * 0.45f).coerceIn(-0.25f, 0.25f)

        return (vitalitySignal + damagePenalty + killSignal + waveSpeedSignal + survivalSignal + streakNet + bossSignal)
            .coerceIn(-1.0f, 1.0f)
    }
}
