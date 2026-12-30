package app.chirkut.ui

import android.app.NotificationManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.util.Log

private const val TAG = "LockScreenAccess"
private const val VIVO_PROVIDER = "content://com.vivo.permissionmanager.provider.permission"
private const val VIVO_ON = 0
private const val VIVO_OFF = 1

/** Whether calls can show on the lock screen. Unknown where the phone does not tell. */
enum class LockScreenAccess { Allowed, Blocked, Unknown }

/** Whether Android's own switch keeps calls off the lock screen. Before Android 14 none did. */
fun androidBlocksLockScreenCalls(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
    return !context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
}

fun lockScreenAccess(context: Context): LockScreenAccess {
    if (androidBlocksLockScreenCalls(context)) return LockScreenAccess.Blocked
    return when (lockScreenBrand) {
        null -> LockScreenAccess.Allowed
        LockScreenBrand.Xiaomi -> LockScreenAccess.Unknown
        LockScreenBrand.Vivo -> vivoAccess(
            lockScreen = vivoSwitch(context, "control_locked_screen_action"),
            backgroundStart = vivoSwitch(context, "start_bg_activity")
        )
    }
}

/** What vivo's two switches add up to; each is its stored state, or null when unreadable. */
internal fun vivoAccess(lockScreen: Int?, backgroundStart: Int?): LockScreenAccess = when {
    lockScreen == VIVO_OFF || backgroundStart == VIVO_OFF -> LockScreenAccess.Blocked
    lockScreen == VIVO_ON && backgroundStart == VIVO_ON -> LockScreenAccess.Allowed
    else -> LockScreenAccess.Unknown
}

// vivo does not document this table and may change or close it, so every failure only means
// that the state is not known.
private fun vivoSwitch(context: Context, table: String): Int? = runCatching {
    val uri = Uri.parse("$VIVO_PROVIDER/$table")
    context.contentResolver.query(uri, null, null, null, null)
        ?.use { stateOf(it, context.packageName) }
}.onFailure { Log.w(TAG, "the phone does not tell the state of $table", it) }.getOrNull()

private fun stateOf(rows: Cursor, packageName: String): Int? {
    val name = rows.getColumnIndexOrThrow("pkgname")
    val state = rows.getColumnIndexOrThrow("currentstate")
    while (rows.moveToNext()) {
        if (rows.getString(name) == packageName) return rows.getInt(state)
    }
    return null
}
