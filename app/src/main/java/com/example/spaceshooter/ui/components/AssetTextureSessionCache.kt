package com.example.spaceshooter.ui.components

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import com.example.spaceshooter.game.enemies.EnemyCategory
import com.example.spaceshooter.game.procedural.EnemyAssetDefinition
import com.example.spaceshooter.game.procedural.EnemyAssetRegistry

/**
 * Bounded LRU texture session cache for mission-scoped enemy & boss assets.
 * Supports 10,000+ registered enemy definitions in EnemyAssetRegistry while
 * keeping ONLY active mission textures decoded in memory and unloading stale ones.
 */
class AssetTextureSessionCache(
    private val maxCachedTextures: Int = 24
) {
    private val cache = object : LinkedHashMap<Int, ImageBitmap>(maxCachedTextures, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ImageBitmap>?): Boolean {
            return size > maxCachedTextures
        }
    }

    @Synchronized
    fun prepareForMission(
        resources: Resources,
        activeEnemyAssets: List<EnemyAssetDefinition>,
        extraResIds: List<Int> = emptyList()
    ) {
        val neededIds = linkedSetOf<Int>()
        for (asset in activeEnemyAssets) {
            asset.drawableResId?.let { neededIds.add(it) }
        }
        // Always include built-in fallback category drawables only if needed by active pool
        if (neededIds.isEmpty()) {
            EnemyCategory.entries.forEach { cat ->
                EnemyAssetRegistry.shared.defaultForCategory(cat).drawableResId?.let { neededIds.add(it) }
            }
        }
        for (extra in extraResIds) {
            neededIds.add(extra)
        }

        // Unload unused older textures if cache is getting full
        if (cache.size + neededIds.size > maxCachedTextures) {
            val iterator = cache.entries.iterator()
            while (iterator.hasNext() && cache.size + neededIds.size > maxCachedTextures) {
                val entry = iterator.next()
                if (!neededIds.contains(entry.key)) {
                    iterator.remove()
                }
            }
        }

        for (resId in neededIds) {
            if (!cache.containsKey(resId)) {
                decodeBitmap(resources, resId)?.let { cache[resId] = it }
            }
        }
    }

    @Synchronized
    fun bitmapFor(resources: Resources, @DrawableRes resId: Int?): ImageBitmap? {
        if (resId == null) return null
        cache[resId]?.let { return it }
        return decodeBitmap(resources, resId)?.also { cache[resId] = it }
    }

    @Synchronized
    fun cachedCount(): Int = cache.size

    @Synchronized
    fun clear() {
        cache.clear()
    }

    private fun decodeBitmap(resources: Resources, @DrawableRes resId: Int): ImageBitmap? =
        runCatching {
            BitmapFactory.decodeResource(resources, resId)?.asImageBitmap()
        }.getOrNull()
}
