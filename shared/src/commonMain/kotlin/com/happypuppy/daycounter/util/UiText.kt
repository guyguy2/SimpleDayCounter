package com.happypuppy.daycounter.util

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.PluralStringResource as CmpPluralStringResource
import org.jetbrains.compose.resources.StringResource as CmpStringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Text that a ViewModel or other non-UI code can hand to the UI without needing a platform context.
 * The UI resolves it with [asString] (inside composition) or [resolve] (in a coroutine).
 */
sealed interface UiText {
    data class DynamicString(val value: String) : UiText

    data class StringResource(
        val res: CmpStringResource,
        val args: List<Any> = emptyList()
    ) : UiText

    data class PluralResource(
        val res: CmpPluralStringResource,
        val count: Int,
        val args: List<Any> = emptyList()
    ) : UiText

    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> stringResource(res, *args.toTypedArray())
        is PluralResource -> pluralStringResource(res, count, *args.toTypedArray())
    }

    suspend fun resolve(): String = when (this) {
        is DynamicString -> value
        is StringResource -> getString(res, *args.toTypedArray())
        is PluralResource -> getPluralString(res, count, *args.toTypedArray())
    }
}
