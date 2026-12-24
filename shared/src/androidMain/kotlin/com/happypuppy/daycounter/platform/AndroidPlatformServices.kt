package com.happypuppy.daycounter.platform

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

class AndroidHapticsController(private val context: Context) : HapticsController {
    override fun vibrate(durationMs: Long) {
        val vibratorManager =
            context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                ?: return
        vibratorManager.defaultVibrator.vibrate(
            VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }
}

class AndroidAppVersionProvider(private val context: Context) : AppVersionProvider {
    override val versionName: String
        get() = try {
            getPackageInfo(context).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }

    override val versionCode: String
        get() = try {
            getPackageInfo(context).longVersionCode.toString()
        } catch (_: Exception) {
            "1"
        }

    private fun getPackageInfo(context: Context): PackageInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }
}

class AndroidStoreReviewOpener(private val context: Context) : StoreReviewOpener {
    override fun openStoreReview() {
        AndroidExternalLinkOpener(context).openStoreReview(onError = {})
    }
}

class AndroidExternalLinkOpener(private val context: Context) : ExternalLinkOpener {
    override fun openUrl(url: String, onError: () -> Unit) {
        val webIntent = Intent(Intent.ACTION_VIEW).apply {
            data = url.toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(webIntent)
        } catch (_: ActivityNotFoundException) {
            onError()
        }
    }

    override fun openStoreReview(onError: () -> Unit) {
        val marketIntent = Intent(Intent.ACTION_VIEW).apply {
            data = "market://details?id=${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            openUrl(
                url = "https://play.google.com/store/apps/details?id=${context.packageName}",
                onError = onError,
            )
        }
    }
}

@Composable
actual fun rememberPlatformServices(): PlatformServices {
    val context = LocalContext.current
    return remember(context) {
        val appContext = context.applicationContext ?: context
        PlatformServices(
            haptics = AndroidHapticsController(appContext),
            appVersion = AndroidAppVersionProvider(appContext),
            storeReview = AndroidStoreReviewOpener(appContext),
            capabilities = PlatformCapabilities(supportsDynamicColor = true, isIos = false),
            externalLink = AndroidExternalLinkOpener(appContext),
        )
    }
}

@Composable
actual fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme? {
    val context = LocalContext.current
    return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

/**
 * Returns true when system animations are disabled (`animator_duration_scale == 0f`).
 * Falls back safely to false (normal motion) if the setting cannot be read.
 */
fun isReducedMotionEnabled(context: Context): Boolean {
    val scale = try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    } catch (_: Throwable) {
        1f
    }
    return scale == 0f
}

@Composable
actual fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isReducedMotionEnabled(context) }
}

@Composable
actual fun ObserveSystemClockChanges(onClockChanged: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, onClockChanged) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                onClockChanged()
            }
        }
        val intentFilter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            intentFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    DisposableEffect(lifecycleOwner, onClockChanged) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onClockChanged()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

actual fun KeyEvent.isInitialPress(): Boolean = nativeKeyEvent.repeatCount == 0
