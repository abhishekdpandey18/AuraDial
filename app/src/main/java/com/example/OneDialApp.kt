package com.example

import android.app.Application
import android.os.StrictMode
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.core.common.AppContainer

class OneDialApp : Application(), ImageLoaderFactory {

    @Volatile
    private var containerInitialized: Boolean = false

    val container: AppContainer by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AppContainer(this).also { containerInitialized = true }
    }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build()
            )
        }
        // Zero sync disk, Room, DataStore, or ContentResolver I/O here for sub-30ms cold wake.
    }

    override fun newImageLoader(): ImageLoader = container.imageLoader

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!containerInitialized) return
        if (shouldClearMemoryCache(level)) {
            container.imageLoader.memoryCache?.clear()
        }
    }

    @Suppress("DEPRECATION")
    private fun shouldClearMemoryCache(level: Int): Boolean {
        return level >= TRIM_MEMORY_BACKGROUND ||
            level == TRIM_MEMORY_RUNNING_LOW ||
            level == TRIM_MEMORY_RUNNING_CRITICAL
    }
}
