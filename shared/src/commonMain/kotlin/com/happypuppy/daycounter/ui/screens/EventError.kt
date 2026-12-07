package com.happypuppy.daycounter.ui.screens

/** Why an [EventViewModel] operation failed. Carries no raw exception text. */
sealed interface EventError {
    data object LoadFailed : EventError
    data object SaveFailed : EventError
    data object UpdateFailed : EventError
    data object DeleteFailed : EventError
    data object RestoreFailed : EventError
}
