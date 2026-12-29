package com.leonxlnx.imagesorter

import android.app.Application
import android.app.ActivityManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.memory.MemoryCache
import com.leonxlnx.imagesorter.data.FolderRepository
import com.leonxlnx.imagesorter.data.PhotoRepository
import com.leonxlnx.imagesorter.data.ReviewedRepository
import com.leonxlnx.imagesorter.data.SettingsRepository
import com.leonxlnx.imagesorter.data.SortActions

/**
 * Application entry point. Hosts the lightweight service-locator used across the app.
 *
 * Each repository is intentionally cheap so we eagerly construct them and expose them as
 * singletons. This keeps the rest of the codebase free of any DI framework.
 */
class ImageSorterApp : Application(), ImageLoaderFactory {
    val lowMemoryDevice by lazy {
        val manager = getSystemService(ActivityManager::class.java)
        manager.isLowRamDevice || manager.memoryClass <= 192
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components { add(VideoFrameDecoder.Factory()) }
        .memoryCache {
            val cap = (if (lowMemoryDevice) 20 else 48) * 1024 * 1024
            MemoryCache.Builder(this)
                .maxSizeBytes(minOf(cap, (Runtime.getRuntime().maxMemory() / 6).toInt()))
                .build()
        }
        .diskCache(null)
        .build()

    lateinit var photoRepository: PhotoRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var folderRepository: FolderRepository
        private set
    lateinit var reviewedRepository: ReviewedRepository
        private set
    lateinit var sortActions: SortActions
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        folderRepository = FolderRepository(applicationContext)
        reviewedRepository = ReviewedRepository(applicationContext)
        photoRepository = PhotoRepository(applicationContext)
        sortActions = SortActions(applicationContext, folderRepository, reviewedRepository)
    }
}
