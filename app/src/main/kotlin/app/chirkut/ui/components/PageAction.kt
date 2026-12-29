package app.chirkut.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** One of the main things to do on a page, for [ActionTiles]. */
class PageAction(@StringRes val label: Int, @DrawableRes val icon: Int, val onClick: () -> Unit)
