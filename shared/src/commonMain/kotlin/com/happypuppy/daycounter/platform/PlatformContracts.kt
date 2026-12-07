package com.happypuppy.daycounter.platform

/**
 * Platform seams implemented by Android (`:app` / `androidMain`) and iOS (`iosMain`)
 * so shared Compose Multiplatform UI and ViewModels stay free of platform SDK imports.
 */
interface HapticsController {
    fun vibrate(durationMs: Long = 100L)
}

interface AppVersionProvider {
    val versionName: String
    val versionCode: String
    val fullVersionInfo: String
        get() = "$versionName ($versionCode)"
}

interface StoreReviewOpener {
    fun openStoreReview()
}

data class PlatformCapabilities(
    val supportsDynamicColor: Boolean,
)
