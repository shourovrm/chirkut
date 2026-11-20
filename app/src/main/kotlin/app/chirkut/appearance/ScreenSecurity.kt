package app.chirkut.appearance

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager

/** Blocks screenshots and the picture in the recent apps list, or allows them again. */
fun setScreenSecurity(activity: Activity, blocked: Boolean) {
    if (blocked) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

internal tailrec fun Context.findActivity(): Activity = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> error("No activity behind this context")
}
