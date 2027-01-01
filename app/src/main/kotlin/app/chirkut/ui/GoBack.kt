package app.chirkut.ui

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController

/**
 * Goes back one page, for a button on the page. A page still takes taps while it slides away, and
 * a second tap would then close the page below it too, down to an app with no page at all. The
 * page below is resumed only once the slide is over, so until then nothing happens.
 */
fun NavHostController.goBack() {
    val page = currentBackStackEntry ?: return
    if (page.lifecycle.currentState == Lifecycle.State.RESUMED) popBackStack()
}
