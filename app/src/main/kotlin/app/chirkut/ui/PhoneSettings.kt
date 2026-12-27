package app.chirkut.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import app.chirkut.media.startIfPossible

/** Opens the page the phone's settings have for this app. */
fun openAppPage(context: Context) {
    val page = Uri.fromParts("package", context.packageName, null)
    startIfPossible(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
}

fun openNotificationSettings(context: Context) {
    val settings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    startIfPossible(context, settings)
}
