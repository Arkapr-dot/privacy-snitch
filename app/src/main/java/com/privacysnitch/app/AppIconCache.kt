package com.privacysnitch.app

import android.graphics.Bitmap
import android.util.LruCache

internal data class AppIconKey(val packageName: String, val revision: Long, val densityDpi: Int, val uiMode: Int)

internal class AppIconCache {
    private val icons = LruCache<AppIconKey, Bitmap>(96)

    /** Never waits for a render in progress, so the main thread can call it. */
    fun peek(key: AppIconKey): Bitmap? = icons.get(key)

    @Synchronized
    fun getOrRender(key: AppIconKey, render: () -> Bitmap?): Bitmap? =
        icons.get(key) ?: render()?.also { icons.put(key, it) }
}

internal val appIconCache = AppIconCache()
