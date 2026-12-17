package com.example.spaceshooter.game.procedural

/**
 * Tracks recently used procedural patterns across independent channels
 * to prevent repetitive consecutive gameplay while never permanently excluding any valid option.
 */
class PatternMemoryEngine(
    private val defaultCapacity: Int = 20
) {
    enum class Channel(val capacity: Int) {
        ENEMY_ASSET(24),
        ENEMY_COMBO(12),
        FORMATION(10),
        SPAWN_SEQUENCE(10),
        MOVEMENT_PATTERN(10),
        BOSS_ARCHETYPE(8),
        ENTRANCE_EFFECT(10),
        EXPLOSION_EFFECT(14),
        EFFECT_COMBO(12),
        LEVEL_CONFIG_SIGNATURE(12)
    }

    private val histories: MutableMap<Channel, ArrayDeque<String>> =
        Channel.entries.associateWith { ArrayDeque<String>() }.toMutableMap()

    private val usageCounts: MutableMap<Channel, MutableMap<String, Int>> =
        Channel.entries.associateWith { mutableMapOf<String, Int>() }.toMutableMap()

    @Synchronized
    fun record(channel: Channel, key: String) {
        if (key.isBlank()) return
        val deque = histories.getOrPut(channel) { ArrayDeque() }
        deque.addFirst(key)
        val cap = channel.capacity.coerceAtLeast(defaultCapacity / 2)
        while (deque.size > cap) {
            deque.removeLast()
        }
        val counts = usageCounts.getOrPut(channel) { mutableMapOf() }
        counts[key] = (counts[key] ?: 0) + 1
    }

    @Synchronized
    fun recordLevelConfiguration(
        levelNumber: Int,
        assetIds: List<String>,
        formations: List<String>,
        bossId: String,
        effectSignature: String
    ) {
        val sortedAssets = assetIds.sorted().joinToString("+")
        record(Channel.ENEMY_COMBO, sortedAssets)
        record(Channel.BOSS_ARCHETYPE, bossId)
        record(Channel.EFFECT_COMBO, effectSignature)
        val sig = "$sortedAssets|${formations.take(4).joinToString(",")}|$bossId|$effectSignature"
        record(Channel.LEVEL_CONFIG_SIGNATURE, sig)
    }

    /**
     * Returns a positive weight multiplier in [0.16f .. 1.38f]:
     * - Very recently used keys get strongly lowered weight so alternatives appear.
     * - Unseen or infrequently seen keys get a novelty boost.
     * - Never returns 0f so no asset or pattern is permanently excluded.
     */
    @Synchronized
    fun weightMultiplierFor(channel: Channel, key: String): Float {
        if (key.isBlank()) return 1.0f
        val deque = histories[channel] ?: return 1.25f
        val counts = usageCounts[channel]
        val totalSeen = counts?.get(key) ?: 0

        var recencyIndex = -1
        var idx = 0
        for (entry in deque) {
            if (entry == key) {
                recencyIndex = idx
                break
            }
            idx++
        }

        val recencyFactor = when {
            recencyIndex == 0 -> 0.16f
            recencyIndex == 1 -> 0.34f
            recencyIndex in 2..3 -> 0.56f
            recencyIndex in 4..6 -> 0.78f
            recencyIndex >= 7 -> 0.94f
            else -> 1.28f // Not in recent window -> fresh/available again
        }

        val rarityBoost = when {
            totalSeen == 0 -> 1.08f
            totalSeen <= 2 -> 1.02f
            else -> {
                val avg = if (counts != null && counts.isNotEmpty()) {
                    counts.values.sum().toFloat() / counts.size.toFloat()
                } else {
                    1f
                }
                if (totalSeen > avg * 1.6f) 0.82f else 1.0f
            }
        }

        return (recencyFactor * rarityBoost).coerceIn(0.15f, 1.38f)
    }

    @Synchronized
    fun wasImmediateLast(channel: Channel, key: String): Boolean {
        val deque = histories[channel] ?: return false
        return deque.firstOrNull() == key
    }

    @Synchronized
    fun recentEntries(channel: Channel): List<String> =
        histories[channel]?.toList().orEmpty()

    @Synchronized
    fun clear() {
        histories.values.forEach { it.clear() }
        usageCounts.values.forEach { it.clear() }
    }

    /**
     * Compact, crash-safe serialization for persistent storage.
     */
    @Synchronized
    fun serialize(): String = Channel.entries.joinToString(";") { ch ->
        val entries = histories[ch]?.take(8)?.joinToString("|") { sanitizeToken(it) }.orEmpty()
        "${ch.name}=$entries"
    }

    /**
     * Safely restores valid entries and ignores malformed/corrupt data.
     */
    @Synchronized
    fun restore(raw: String?) {
        if (raw.isNullOrBlank()) return
        runCatching {
            val sections = raw.split(";")
            for (sec in sections) {
                val eq = sec.indexOf('=')
                if (eq <= 0) continue
                val channelName = sec.substring(0, eq).trim()
                val channel = Channel.entries.firstOrNull { it.name == channelName } ?: continue
                val valuesRaw = sec.substring(eq + 1)
                if (valuesRaw.isBlank()) continue
                val deque = histories.getOrPut(channel) { ArrayDeque() }
                deque.clear()
                val tokens = valuesRaw.split("|").filter { it.isNotBlank() }.take(channel.capacity)
                for (t in tokens.reversed()) {
                    deque.addFirst(t)
                }
            }
        }
    }

    private fun sanitizeToken(token: String): String =
        token.replace(";", "_").replace("|", "_").replace("=", "_")
}
