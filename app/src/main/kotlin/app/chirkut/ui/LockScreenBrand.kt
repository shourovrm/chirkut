package app.chirkut.ui

import android.content.ComponentName
import android.content.Intent
import android.os.Build
import androidx.annotation.StringRes
import app.chirkut.R

/**
 * Makers whose phones keep calls off the lock screen behind switches of their own, which
 * Android's own check does not report. [hint] names the switches.
 */
enum class LockScreenBrand(val names: Set<String>, @StringRes val hint: Int) {
    Vivo(setOf("vivo", "iqoo"), R.string.phone_vivo_lock_hint),
    Xiaomi(setOf("xiaomi", "redmi", "poco"), R.string.phone_xiaomi_lock_hint);

    /** The maker's page with these switches for the app [packageName]. */
    fun settingsPage(packageName: String): Intent = when (this) {
        Vivo -> Intent()
            .setComponent(
                ComponentName(
                    "com.vivo.permissionmanager",
                    "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity"
                )
            )
            .putExtra("packagename", packageName)
        Xiaomi -> Intent("miui.intent.action.APP_PERM_EDITOR")
            .putExtra("extra_pkgname", packageName)
    }
}

fun lockScreenBrandOf(manufacturer: String, brand: String): LockScreenBrand? {
    val given = setOf(manufacturer.lowercase(), brand.lowercase())
    return LockScreenBrand.entries.firstOrNull { entry -> entry.names.any { it in given } }
}

/** This phone's maker when it has switches of its own, otherwise null. */
val lockScreenBrand: LockScreenBrand? by lazy {
    lockScreenBrandOf(Build.MANUFACTURER, Build.BRAND)
}
