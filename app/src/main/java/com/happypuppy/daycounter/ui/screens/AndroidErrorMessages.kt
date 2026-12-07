package com.happypuppy.daycounter.ui.screens

import com.happypuppy.daycounter.R
import com.happypuppy.daycounter.util.UiText

val EventError.message: UiText
    get() = when (this) {
        EventError.LoadFailed -> UiText.StringResource(R.string.main_error_load_failed)
        EventError.SaveFailed -> UiText.StringResource(R.string.main_error_save_failed)
        EventError.UpdateFailed -> UiText.StringResource(R.string.main_error_update_failed)
        EventError.DeleteFailed -> UiText.StringResource(R.string.main_error_delete_failed)
        EventError.RestoreFailed -> UiText.StringResource(R.string.main_error_restore_failed)
    }

val CategoryError.message: UiText
    get() = when (this) {
        CategoryError.LoadFailed -> UiText.StringResource(R.string.category_mgmt_error_load_failed)
        CategoryError.AddFailed -> UiText.StringResource(R.string.category_mgmt_error_add_failed)
        CategoryError.DuplicateName -> UiText.StringResource(R.string.category_mgmt_error_duplicate)
        CategoryError.DeleteFailed -> UiText.StringResource(R.string.category_mgmt_error_delete_failed)
        CategoryError.RestoreFailed -> UiText.StringResource(R.string.category_mgmt_error_restore_failed)
    }
