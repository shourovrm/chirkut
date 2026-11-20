package app.chirkut.ui.settings

import androidx.annotation.StringRes

/** What a dialog asks before an action that cannot be undone. */
data class ConfirmRequest(
    val title: String,
    @StringRes val confirmLabel: Int,
    val onConfirm: () -> Unit
)
