package com.happypuppy.daycounter

import androidx.compose.ui.window.ComposeUIViewController
import com.happypuppy.daycounter.di.initIosKoin
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    initIosKoin()
    return ComposeUIViewController {
        SimpleDayCounterApp()
    }
}
