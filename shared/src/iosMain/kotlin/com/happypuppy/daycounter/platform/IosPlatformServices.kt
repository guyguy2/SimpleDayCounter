package com.happypuppy.daycounter.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.KeyEvent
import platform.Foundation.NSBundle
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSSystemTimeZoneDidChangeNotification
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationSignificantTimeChangeNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene

class IosHapticsController : HapticsController {
    override fun vibrate(durationMs: Long) {
        val generator = UIImpactFeedbackGenerator(
            style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium
        )
        generator.prepare()
        generator.impactOccurred()
    }
}

class IosAppVersionProvider : AppVersionProvider {
    override val versionName: String
        get() = (NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: "1.0.0"

    override val versionCode: String
        get() = (NSBundle.mainBundle.infoDictionary?.get("CFBundleVersion") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: "1"
}

class IosStoreReviewOpener : StoreReviewOpener {
    override fun openStoreReview() {
        val activeScene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: UIApplication.sharedApplication.connectedScenes
                .filterIsInstance<UIWindowScene>()
                .firstOrNull()

        if (activeScene != null) {
            SKStoreReviewController.requestReviewInScene(activeScene)
        }
    }
}

@Composable
actual fun rememberPlatformServices(): PlatformServices = remember {
    PlatformServices(
        haptics = IosHapticsController(),
        appVersion = IosAppVersionProvider(),
        storeReview = IosStoreReviewOpener(),
        capabilities = PlatformCapabilities(supportsDynamicColor = false),
    )
}

@Composable
actual fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme? = null

@Composable
actual fun rememberReducedMotion(): Boolean = remember {
    UIAccessibilityIsReduceMotionEnabled()
}

@Composable
actual fun ObserveSystemClockChanges(onClockChanged: () -> Unit) {
    DisposableEffect(onClockChanged) {
        val center = NSNotificationCenter.defaultCenter
        val queue = NSOperationQueue.mainQueue
        val names = listOf(
            UIApplicationSignificantTimeChangeNotification,
            UIApplicationWillEnterForegroundNotification,
            NSSystemTimeZoneDidChangeNotification,
        )
        val observers = names.map { name ->
            center.addObserverForName(
                name = name,
                `object` = null,
                queue = queue,
                usingBlock = { _ -> onClockChanged() }
            )
        }
        onDispose {
            observers.forEach { observer ->
                center.removeObserver(observer)
            }
        }
    }
}

actual fun KeyEvent.isInitialPress(): Boolean = true
