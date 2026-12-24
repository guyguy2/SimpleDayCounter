package com.happypuppy.daycounter.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.key.KeyEvent

/**
 * Platform seams implemented by Android (`androidMain` / `:app`) and iOS (`iosMain`)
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

interface ExternalLinkOpener {
    fun openUrl(url: String, onError: () -> Unit)
    fun openStoreReview(onError: () -> Unit)
}

@Immutable
data class PlatformCapabilities(
    val supportsDynamicColor: Boolean,
    val isIos: Boolean = false,
)

@Immutable
data class PlatformServices(
    val haptics: HapticsController,
    val appVersion: AppVersionProvider,
    val storeReview: StoreReviewOpener,
    val capabilities: PlatformCapabilities,
    val externalLink: ExternalLinkOpener = NoOpExternalLinkOpener,
)

object NoOpHapticsController : HapticsController {
    override fun vibrate(durationMs: Long) = Unit
}

object FallbackAppVersionProvider : AppVersionProvider {
    override val versionName: String = "1.0.0"
    override val versionCode: String = "1"
}

object NoOpStoreReviewOpener : StoreReviewOpener {
    override fun openStoreReview() = Unit
}

object NoOpExternalLinkOpener : ExternalLinkOpener {
    override fun openUrl(url: String, onError: () -> Unit) = Unit
    override fun openStoreReview(onError: () -> Unit) = Unit
}

val LocalHapticsController = staticCompositionLocalOf<HapticsController> {
    NoOpHapticsController
}

val LocalAppVersionProvider = staticCompositionLocalOf<AppVersionProvider> {
    FallbackAppVersionProvider
}

val LocalStoreReviewOpener = staticCompositionLocalOf<StoreReviewOpener> {
    NoOpStoreReviewOpener
}

val LocalExternalLinkOpener = staticCompositionLocalOf<ExternalLinkOpener> {
    NoOpExternalLinkOpener
}

val LocalPlatformCapabilities = staticCompositionLocalOf<PlatformCapabilities> {
    PlatformCapabilities(supportsDynamicColor = false)
}

@Composable
expect fun rememberPlatformServices(): PlatformServices

@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

@Composable
expect fun rememberReducedMotion(): Boolean

@Composable
expect fun ObserveSystemClockChanges(onClockChanged: () -> Unit)

expect fun KeyEvent.isInitialPress(): Boolean
