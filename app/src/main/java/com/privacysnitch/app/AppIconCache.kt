package com.privacysnitch.app

import android.graphics.Bitmap
import android.util.LruCache

internal data class AppIconKey(val packageName: String, val revision: Long, val densityDpi: Int, val uiMode: Int)

internal class AppIconCache {
    private val icons = LruCache<AppIconKey, Bitmap>(32)

    @Synchronized
    fun getOrRender(key: AppIconKey, render: () -> Bitmap): Bitmap =
        icons.get(key) ?: render().also { icons.put(key, it) }
}

internal val appIconCache = AppIconCache()
