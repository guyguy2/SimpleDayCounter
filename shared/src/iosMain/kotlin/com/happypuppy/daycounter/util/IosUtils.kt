package com.happypuppy.daycounter.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSString
import platform.Foundation.rangeOfComposedCharacterSequenceAtIndex

@OptIn(ExperimentalForeignApi::class)
actual fun isSingleGrapheme(text: String): Boolean {
    if (text.isEmpty()) return true
    @Suppress("CAST_NEVER_SUCCEEDS")
    val nsString = text as NSString
    val range = nsString.rangeOfComposedCharacterSequenceAtIndex(0uL)
    return range.useContents { location == 0uL && length == nsString.length }
}
