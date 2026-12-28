package app.chirkut.community

import android.content.Context
import android.os.PowerManager

/**
 * Whether the person has freed this app from battery optimisation. Without that Android does
 * not let a connection live with the screen off, so "Stay connected" only runs when it is true.
 */
fun isBatteryUnrestricted(context: Context): Boolean = context
    .getSystemService(PowerManager::class.java)
    .isIgnoringBatteryOptimizations(context.packageName)
