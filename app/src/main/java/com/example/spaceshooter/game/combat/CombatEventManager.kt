package com.example.spaceshooter.game.combat

import androidx.compose.ui.graphics.Color

sealed class CombatEvent {
    data class PlayerFired(val tier: Int, val isRail: Boolean) : CombatEvent()
    data class EnemyDamaged(val x: Float, val y: Float, val damage: Int, val color: Color) : CombatEvent()
    data class EnemyDefeated(
        val x: Float,
        val y: Float,
        val scoreAwarded: Int,
        val isBoss: Boolean,
        val color: Color,
        val explosionEffectId: String = ""
    ) : CombatEvent()
    data class PlayerDamaged(val x: Float, val y: Float, val absorbedByShield: Boolean) : CombatEvent()
    data object ShieldBroken : CombatEvent()
    data object ShieldActivated : CombatEvent()
    data class PowerUpCollected(val x: Float, val y: Float, val name: String, val color: Color) : CombatEvent()
    data class BossPhaseChanged(val bossName: String, val phase: Int) : CombatEvent()
    data class LevelCompleted(val sector: Int) : CombatEvent()
    data object EmpDetonated : CombatEvent()
}

class CombatEventManager {
    private val queue = ArrayDeque<CombatEvent>(32)

    fun emit(event: CombatEvent) {
        if (queue.size < 64) {
            queue.addLast(event)
        }
    }

    fun drain(consumer: (CombatEvent) -> Unit) {
        while (queue.isNotEmpty()) {
            consumer(queue.removeFirst())
        }
    }

    fun clear() = queue.clear()
}
