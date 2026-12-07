package com.happypuppy.daycounter

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.happypuppy.daycounter.data.preferences.AppSettings
import com.happypuppy.daycounter.data.preferences.DataStoreManager
import com.happypuppy.daycounter.navigation.AppNavigation
import com.happypuppy.daycounter.ui.theme.SimpleDayCounterTheme
import org.koin.compose.koinInject

/**
 * Shared Compose Multiplatform root used by iOS (`MainViewController`) and standalone entry points.
 * Subscribes to [DataStoreManager.settingsFlow] and delegates to [SimpleDayCounterApp].
 */
@Composable
fun SimpleDayCounterApp(
    dataStoreManager: DataStoreManager = koinInject()
) {
    val settings by dataStoreManager.settingsFlow.collectAsState(initial = AppSettings.Defaults)
    SimpleDayCounterApp(settings = settings)
}

/**
 * Shared Compose Multiplatform root accepting pre-resolved [AppSettings] (used by Android
 * `MainActivity` after holding the system splash screen until DataStore emits).
 */
@Composable
fun SimpleDayCounterApp(
    settings: AppSettings
) {
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme = settings.theme.isDark(isSystemInDarkTheme)

    SimpleDayCounterTheme(
        darkTheme = useDarkTheme,
        dateFormat = settings.dateFormat,
        dynamicColor = settings.dynamicColor
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AppNavigation()
        }
    }
}
