package app.chirkut.call

import android.app.Activity
import android.os.Build
import android.view.WindowManager

/**
 * Lets the app show over the lock screen and wake the screen while a call rings or runs, and
 * never otherwise: whoever holds a locked phone must not reach the chats.
 */
fun showOverLockScreen(activity: Activity, show: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        activity.setShowWhenLocked(show)
        activity.setTurnScreenOn(show)
        return
    }
    val flags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
    if (show) activity.window.addFlags(flags) else activity.window.clearFlags(flags)
}
