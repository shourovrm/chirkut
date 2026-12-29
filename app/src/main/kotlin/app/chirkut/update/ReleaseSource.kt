package app.chirkut.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val RELEASES = "https://github.com/shourovrm/chirkut/releases"

// The page of the newest release.
private const val LATEST_RELEASE = "$RELEASES/latest"

/**
 * The APK in the newest release for most phones. GitHub serves a file of the latest release at
 * such an address only under a name without the version, so each release carries this copy.
 */
const val APK_MOST_PHONES = "$LATEST_RELEASE/download/chirkut-arm64-v8a.apk"

/** The same for older phones, whose processor is 32-bit. */
const val APK_OLDER_PHONES = "$LATEST_RELEASE/download/chirkut-armeabi-v7a.apk"

private const val TIMEOUT_MILLIS = 20_000

// A release is tagged with its version: v0.0.6.
private val releasePage = Regex("""/releases/tag/v(\d{1,6}(?:\.\d{1,6})*)$""")

/**
 * The newest published version, or null when none is published. GitHub redirects the address
 * of the latest release to the page of that release, which names the version. Its API would
 * say the same, but allows few requests an hour to everyone behind one internet address.
 */
suspend fun latestVersion(): String? = withContext(Dispatchers.IO) {
    val connection = URL(LATEST_RELEASE).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "HEAD"
        connection.instanceFollowRedirects = false
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        // Android's own value would name the model of the phone.
        connection.setRequestProperty("User-Agent", "Chirkut")
        val page = connection.getHeaderField("Location")
            ?: throw IOException("no redirect, status ${connection.responseCode}")
        versionOnPage(page)
    } finally {
        connection.disconnect()
    }
}

internal fun versionOnPage(address: String): String? =
    releasePage.find(address)?.groupValues?.get(1)

/** Where the APK of [version] for the processor type [abi] is published. */
internal fun apkAddress(version: String, abi: String): String =
    "$RELEASES/download/v$version/chirkut-$version-$abi.apk"

/** Compares number by number, so 0.0.10 is newer than 0.0.9. */
internal fun isNewer(version: String, installed: String): Boolean {
    val new = version.split(".").map { it.toInt() }
    val old = installed.split(".").map { it.toInt() }
    for (index in 0 until maxOf(new.size, old.size)) {
        val difference = new.getOrElse(index) { 0 } - old.getOrElse(index) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}
