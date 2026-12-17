package com.example.spaceshooter.game.powerups

import androidx.compose.ui.graphics.Color

enum class PowerUpCategory(val label: String) {
    WEAPON_UPGRADE("Weapon"),
    SHIELD_ENHANCEMENT("Shield"),
    PROTECTION("Defense"),
    ENERGY_RECOVERY("Recovery"),
    MOVEMENT_ENHANCEMENT("Mobility"),
    SCORE_MULTIPLIER("Multiplier"),
    SPECIAL_ABILITY("Tactical"),
    SPECIAL_EFFECT("Pulse")
}

enum class StackRule {
    REFRESH_DURATION,
    STACK_INTENSITY,
    INSTANT
}

enum class PowerUpId {
    WEAPON_OVERCHARGE,
    SPREAD_MATRIX,
    RAPID_CYCLER,
    PIERCING_BEAM,
    HOMING_SEEKERS,
    SHIELD_RECHARGE,
    AEGIS_BARRIER,
    PHASE_CLOAK,
    HULL_NANOBOTS,
    OVERDRIVE_THRUST,
    MAGNET_SURGE,
    SCORE_MULTIPLIER_2X,
    CREDIT_RUSH,
    WINGMAN_DRONES,
    EMP_SHOCKWAVE,
    CRYO_STASIS,
    EXTRA_LIFE_CORE,
    NOVA_BURST
}

data class PowerUpDefinition(
    val id: PowerUpId,
    val displayName: String,
    val shortBadge: String,
    val description: String,
    val category: PowerUpCategory,
    val color: Color,
    val durationSec: Float,
    val stackRule: StackRule,
    val maxStacks: Int = 1,
    val dropWeight: Int = 10
)

data class ActivePowerUp(
    val definition: PowerUpDefinition,
    var remainingSec: Float,
    var stacks: Int = 1
) {
    val progressRatio: Float
        get() = if (definition.durationSec > 0f) (remainingSec / definition.durationSec).coerceIn(0f, 1f) else 0f
}

data class PowerUpPickupEntity(
    val id: Long,
    val definition: PowerUpDefinition,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 92f,
    var radius: Float = 18f,
    var bobPhase: Float = 0f,
    var active: Boolean = true
)

object PowerUpCatalog {
    val all: List<PowerUpDefinition> = listOf(
        PowerUpDefinition(
            id = PowerUpId.WEAPON_OVERCHARGE,
            displayName = "Plasma Overcharge",
            shortBadge = "WPN+",
            description = "Upgrades primary cannon tier (+1 barrel/beam) up to Tier 4.",
            category = PowerUpCategory.WEAPON_UPGRADE,
            color = Color(0xFF38BDF8),
            durationSec = 18f,
            stackRule = StackRule.STACK_INTENSITY,
            maxStacks = 3,
            dropWeight = 14
        ),
        PowerUpDefinition(
            id = PowerUpId.SPREAD_MATRIX,
            displayName = "Spread Matrix",
            shortBadge = "SPRD",
            description = "Adds wide-angle fan fire bolts to cover flanking lanes.",
            category = PowerUpCategory.WEAPON_UPGRADE,
            color = Color(0xFF60A5FA),
            durationSec = 14f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 11
        ),
        PowerUpDefinition(
            id = PowerUpId.RAPID_CYCLER,
            displayName = "Hyper Cycler",
            shortBadge = "RPD",
            description = "Accelerates auto-fire cadence by 45%.",
            category = PowerUpCategory.WEAPON_UPGRADE,
            color = Color(0xFF22D3EE),
            durationSec = 12f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 12
        ),
        PowerUpDefinition(
            id = PowerUpId.PIERCING_BEAM,
            displayName = "Rail Lance",
            shortBadge = "PRCE",
            description = "High-energy bolts pierce straight through multiple enemies.",
            category = PowerUpCategory.WEAPON_UPGRADE,
            color = Color(0xFFA78BFA),
            durationSec = 10f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 8
        ),
        PowerUpDefinition(
            id = PowerUpId.HOMING_SEEKERS,
            displayName = "Seeker Pods",
            shortBadge = "SEEK",
            description = "Launches tracking micro-missiles toward nearby targets.",
            category = PowerUpCategory.WEAPON_UPGRADE,
            color = Color(0xFFF472B6),
            durationSec = 12f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 9
        ),
        PowerUpDefinition(
            id = PowerUpId.SHIELD_RECHARGE,
            displayName = "Shield Surge",
            shortBadge = "SHLD",
            description = "Restores 50% shield energy and doubles recharge speed.",
            category = PowerUpCategory.SHIELD_ENHANCEMENT,
            color = Color(0xFF0EA5E9),
            durationSec = 10f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 12
        ),
        PowerUpDefinition(
            id = PowerUpId.AEGIS_BARRIER,
            displayName = "Aegis Dome",
            shortBadge = "AEGS",
            description = "Projects an invulnerable barrier that blocks all damage.",
            category = PowerUpCategory.PROTECTION,
            color = Color(0xFFFACC15),
            durationSec = 6f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 7
        ),
        PowerUpDefinition(
            id = PowerUpId.PHASE_CLOAK,
            displayName = "Phase Shift",
            shortBadge = "PHSE",
            description = "Reduces incoming collision damage by 60% with ghost trails.",
            category = PowerUpCategory.PROTECTION,
            color = Color(0xFFC084FC),
            durationSec = 8f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 7
        ),
        PowerUpDefinition(
            id = PowerUpId.HULL_NANOBOTS,
            displayName = "Nano-Repair",
            shortBadge = "HEAL",
            description = "Immediately repairs +35 hull integrity.",
            category = PowerUpCategory.ENERGY_RECOVERY,
            color = Color(0xFF10B981),
            durationSec = 0f,
            stackRule = StackRule.INSTANT,
            dropWeight = 13
        ),
        PowerUpDefinition(
            id = PowerUpId.OVERDRIVE_THRUST,
            displayName = "Ion Overdrive",
            shortBadge = "THRS",
            description = "Boosts ship agility and responsiveness by 35%.",
            category = PowerUpCategory.MOVEMENT_ENHANCEMENT,
            color = Color(0xFF34D399),
            durationSec = 12f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 9
        ),
        PowerUpDefinition(
            id = PowerUpId.MAGNET_SURGE,
            displayName = "Gravity Well",
            shortBadge = "MAG",
            description = "Expands collectible tractor magnet radius by 2.8x.",
            category = PowerUpCategory.MOVEMENT_ENHANCEMENT,
            color = Color(0xFF2DD4BF),
            durationSec = 15f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 9
        ),
        PowerUpDefinition(
            id = PowerUpId.SCORE_MULTIPLIER_2X,
            displayName = "Score Surge",
            shortBadge = "x2+",
            description = "Multiplies score earned (+1x per stack up to 4x).",
            category = PowerUpCategory.SCORE_MULTIPLIER,
            color = Color(0xFFFBBF24),
            durationSec = 16f,
            stackRule = StackRule.STACK_INTENSITY,
            maxStacks = 3,
            dropWeight = 10
        ),
        PowerUpDefinition(
            id = PowerUpId.CREDIT_RUSH,
            displayName = "Credit Amplifier",
            shortBadge = "CR+",
            description = "Increases credit drops from enemies by 75%.",
            category = PowerUpCategory.SCORE_MULTIPLIER,
            color = Color(0xFFF59E0B),
            durationSec = 18f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 8
        ),
        PowerUpDefinition(
            id = PowerUpId.WINGMAN_DRONES,
            displayName = "Twin Drones",
            shortBadge = "DRN",
            description = "Deploys 2 autonomous wingman drones that fire synced lasers.",
            category = PowerUpCategory.SPECIAL_ABILITY,
            color = Color(0xFF818CF8),
            durationSec = 16f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 8
        ),
        PowerUpDefinition(
            id = PowerUpId.EMP_SHOCKWAVE,
            displayName = "EMP Pulse",
            shortBadge = "EMP",
            description = "Detonates a screen-wide shockwave clearing enemy bullets.",
            category = PowerUpCategory.SPECIAL_EFFECT,
            color = Color(0xFF67E8F9),
            durationSec = 0f,
            stackRule = StackRule.INSTANT,
            dropWeight = 7
        ),
        PowerUpDefinition(
            id = PowerUpId.CRYO_STASIS,
            displayName = "Chrono Field",
            shortBadge = "TIME",
            description = "Slows enemy movement and enemy projectiles by 45%.",
            category = PowerUpCategory.SPECIAL_EFFECT,
            color = Color(0xFF7DD3FC),
            durationSec = 9f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 7
        ),
        PowerUpDefinition(
            id = PowerUpId.EXTRA_LIFE_CORE,
            displayName = "Quantum Core",
            shortBadge = "+1UP",
            description = "Grants +1 reserve life (up to 5 maximum lives).",
            category = PowerUpCategory.ENERGY_RECOVERY,
            color = Color(0xFF4ADE80),
            durationSec = 0f,
            stackRule = StackRule.INSTANT,
            dropWeight = 4
        ),
        PowerUpDefinition(
            id = PowerUpId.NOVA_BURST,
            displayName = "Solar Flare",
            shortBadge = "NOVA",
            description = "Triggers radial nova volley + amplifies weapon damage by 35%.",
            category = PowerUpCategory.SPECIAL_EFFECT,
            color = Color(0xFFFB7185),
            durationSec = 8f,
            stackRule = StackRule.REFRESH_DURATION,
            dropWeight = 8
        )
    )

    private val byId = all.associateBy { it.id }
    private val totalWeight = all.sumOf { it.dropWeight }

    fun get(id: PowerUpId): PowerUpDefinition = byId.getValue(id)

    fun pickRandom(randomFloat01: Float): PowerUpDefinition {
        var roll = (randomFloat01.coerceIn(0f, 0.9999f) * totalWeight).toInt()
        for (def in all) {
            roll -= def.dropWeight
            if (roll < 0) return def
        }
        return all.first()
    }
}

class PowerUpManager {
    private val activeMap = linkedMapOf<PowerUpId, ActivePowerUp>()
    val pickups = mutableListOf<PowerUpPickupEntity>()
    private var nextPickupId = 1L

    fun spawnPickup(x: Float, y: Float, definition: PowerUpDefinition) {
        pickups.add(
            PowerUpPickupEntity(
                id = nextPickupId++,
                definition = definition,
                x = x,
                y = y
            )
        )
    }

    fun activate(id: PowerUpId): PowerUpDefinition {
        val def = PowerUpCatalog.get(id)
        if (def.stackRule == StackRule.INSTANT || def.durationSec <= 0f) {
            return def
        }
        val existing = activeMap[id]
        if (existing != null) {
            existing.remainingSec = def.durationSec
            if (def.stackRule == StackRule.STACK_INTENSITY) {
                existing.stacks = (existing.stacks + 1).coerceAtMost(def.maxStacks)
            }
        } else {
            activeMap[id] = ActivePowerUp(definition = def, remainingSec = def.durationSec, stacks = 1)
        }
        return def
    }

    fun update(
        dt: Float,
        playerX: Float,
        playerY: Float,
        magnetRadius: Float,
        worldHeight: Float
    ) {
        val iterator = activeMap.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            entry.value.remainingSec -= dt
            if (entry.value.remainingSec <= 0f) {
                iterator.remove()
            }
        }

        val effectiveMagnet = magnetRadius * if (isActive(PowerUpId.MAGNET_SURGE)) 2.8f else 1f
        val pickupIt = pickups.iterator()
        while (pickupIt.hasNext()) {
            val p = pickupIt.next()
            if (!p.active) {
                pickupIt.remove()
                continue
            }
            p.bobPhase += dt * 4f
            val dx = playerX - p.x
            val dy = playerY - p.y
            val distSq = dx * dx + dy * dy
            if (distSq < effectiveMagnet * effectiveMagnet && distSq > 1f) {
                val dist = kotlin.math.sqrt(distSq)
                val pullSpeed = 480f
                p.x += (dx / dist) * pullSpeed * dt
                p.y += (dy / dist) * pullSpeed * dt
            } else {
                p.y += p.vy * dt
                p.x += kotlin.math.sin(p.bobPhase) * 28f * dt
            }
            if (p.y > worldHeight + 48f) {
                pickupIt.remove()
            }
        }
    }

    fun isActive(id: PowerUpId): Boolean = activeMap.containsKey(id)

    fun stackCount(id: PowerUpId): Int = activeMap[id]?.stacks ?: 0

    fun activeList(): List<ActivePowerUp> = activeMap.values.toList()

    fun scoreMultiplier(): Int = 1 + stackCount(PowerUpId.SCORE_MULTIPLIER_2X)

    fun creditMultiplier(): Float = if (isActive(PowerUpId.CREDIT_RUSH)) 1.75f else 1f

    fun enemyTimeScale(): Float = if (isActive(PowerUpId.CRYO_STASIS)) 0.55f else 1f

    fun clear() {
        activeMap.clear()
        pickups.clear()
    }
}
