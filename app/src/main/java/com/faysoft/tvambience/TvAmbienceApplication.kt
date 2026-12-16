package com.faysoft.tvambience

import android.app.Application
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import java.io.File

class TvAmbienceApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_image_cache"))
                    .maxSizeBytes(COIL_DISK_CACHE_BYTES)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()

    companion object {
        private const val COIL_DISK_CACHE_BYTES = 150L * 1024L * 1024L
        private const val MEDIA3_DISK_CACHE_BYTES = 250L * 1024L * 1024L

        @Volatile
        private var simpleCacheInstance: SimpleCache? = null

        @OptIn(UnstableApi::class)
        @Synchronized
        fun getMediaCache(context: Context): SimpleCache {
            simpleCacheInstance?.let { return it }
            val appCtx = context.applicationContext
            val cacheDir = File(appCtx.cacheDir, "media3_cache")
            val databaseProvider = StandaloneDatabaseProvider(appCtx)
            return SimpleCache(
                cacheDir,
                LeastRecentlyUsedCacheEvictor(MEDIA3_DISK_CACHE_BYTES),
                databaseProvider
            ).also { simpleCacheInstance = it }
        }
    }
}
