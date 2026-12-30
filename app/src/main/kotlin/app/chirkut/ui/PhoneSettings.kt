package app.chirkut.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import app.chirkut.community.isBatteryUnrestricted
import app.chirkut.media.startIfPossible

private const val TAG = "PhoneSettings"

/** Opens the page the phone's settings have for this app. */
fun openAppPage(context: Context) {
    val page = Uri.fromParts("package", context.packageName, null)
    startIfPossible(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
}

/**
 * Asks to run without battery limits. A phone without that question, or one that allows it
 * already and so would show nothing, opens the app's page.
 */
fun openBatteryRequest(context: Context) {
    if (isBatteryUnrestricted(context)) {
        openAppPage(context)
        return
    }
    val app = Uri.fromParts("package", context.packageName, null)
    val request = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, app)
    if (!startIfPossible(context, request)) openAppPage(context)
}

fun openNotificationSettings(context: Context) {
    val settings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    startIfPossible(context, settings)
}

/** Opens a maker's own page. False when the phone has none or lets no other app open it. */
fun opensPage(context: Context, page: Intent): Boolean = try {
    startIfPossible(context, page)
} catch (refused: SecurityException) {
    Log.w(TAG, "the phone does not let the app open its page", refused)
    false
}
