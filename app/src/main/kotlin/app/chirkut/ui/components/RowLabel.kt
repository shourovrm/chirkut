package app.chirkut.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** What a row is about. A row after which something is lost is red. */
class RowLabel(@StringRes val text: Int, @DrawableRes val icon: Int, val loss: Boolean = false)
