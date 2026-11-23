package app.chirkut.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import app.chirkut.messaging.LinkCard
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "LinkCards"
private const val TIMEOUT_MILLIS = 4_000
private const val PAGE_MAX_BYTES = 256 * 1024
private const val PICTURE_MAX_BYTES = 2 * 1024 * 1024
private const val PICTURE_SIDE = 240
private const val PICTURE_QUALITY = 70
private const val TITLE_MAX_CHARS = 120

private val LINK = Regex("""https?://[^\s<>"]+""")
private val META = Regex("""<meta\s[^>]*>""", RegexOption.IGNORE_CASE)
private val TITLE = Regex("""<title[^>]*>([^<]*)</title>""", RegexOption.IGNORE_CASE)

/** What a page says about itself: its title, its site's name and the address of a picture. */
data class PageFacts(val title: String, val site: String, val pictureUrl: String?)

/** The first web address in a message, or null. */
fun firstLink(text: String): String? = LINK.find(text)?.value?.trimEnd('.', ',', ')', '!', '?')

/**
 * Reads the Open Graph tags of a page, falling back to its title and the host name. Null
 * when the page names no title at all.
 */
fun pageFacts(html: String, pageUrl: String): PageFacts? {
    val tags = META.findAll(html).map { it.value }.toList()
    val title = tagContent(tags, "og:title")
        ?: TITLE.find(html)?.groupValues?.get(1)?.trim()?.ifEmpty { null }
    val host = hostOf(pageUrl)
    if (title == null || host == null) return null
    val site = tagContent(tags, "og:site_name") ?: host.removePrefix("www.")
    val picture = tagContent(tags, "og:image")?.let { resolve(pageUrl, it) }
    return PageFacts(unescape(title).take(TITLE_MAX_CHARS), unescape(site), picture)
}

/**
 * Fetches the page at [url] and makes its card. Null when the page cannot be read or has no
 * title; the message is then sent without a card.
 */
suspend fun fetchLinkCard(url: String): LinkCard? = withContext(Dispatchers.IO) {
    try {
        val html = download(url, PAGE_MAX_BYTES).decodeToString()
        val facts = pageFacts(html, url) ?: return@withContext null
        LinkCard(url, facts.title, facts.site, facts.pictureUrl?.let(::smallPicture))
    } catch (e: IOException) {
        Log.w(TAG, "no card for a link: the page could not be read", e)
        null
    }
}

// A picture that cannot be read leaves the card without one.
private fun smallPicture(url: String): String? = try {
    val bytes = download(url, PICTURE_MAX_BYTES)
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    bitmap?.let { encodeSmall(it) }
} catch (e: IOException) {
    Log.w(TAG, "a link card goes without its picture", e)
    null
}

private fun encodeSmall(bitmap: Bitmap): String {
    val scale = PICTURE_SIDE.toFloat() / maxOf(bitmap.width, bitmap.height)
    val small = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt(),
            (bitmap.height * scale).toInt(),
            true
        )
    } else {
        bitmap
    }
    val out = ByteArrayOutputStream()
    small.compress(Bitmap.CompressFormat.JPEG, PICTURE_QUALITY, out)
    return Base64.encodeToString(
        out.toByteArray(),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )
}

// Reads at most [limit] bytes; a longer answer is cut, which is enough for a page's head.
private fun download(url: String, limit: Int): ByteArray {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = TIMEOUT_MILLIS
    connection.readTimeout = TIMEOUT_MILLIS
    connection.instanceFollowRedirects = true
    try {
        if (connection.responseCode !in
            HttpURLConnection.HTTP_OK until HttpURLConnection.HTTP_MULT_CHOICE
        ) {
            throw IOException("the page answered ${connection.responseCode}")
        }
        return connection.inputStream.use { it.readAtMost(limit) }
    } finally {
        connection.disconnect()
    }
}

private fun InputStream.readAtMost(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (out.size() < limit) {
        val read = read(buffer)
        if (read < 0) break
        out.write(buffer, 0, minOf(read, limit - out.size()))
    }
    return out.toByteArray()
}

// The content of the meta tag whose property or name is [key].
private fun tagContent(tags: List<String>, key: String): String? {
    val tag =
        tags.firstOrNull {
            Regex(
                """(property|name)\s*=\s*["']$key["']""",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(it)
        }
            ?: return null
    return Regex("""content\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE).find(tag)
        ?.groupValues?.get(1)?.trim()?.ifEmpty { null }
}

private fun hostOf(url: String): String? = try {
    URI(url).host
} catch (e: URISyntaxException) {
    Log.w(TAG, "a link is not a web address", e)
    null
}

private fun resolve(pageUrl: String, address: String): String? = try {
    URI(pageUrl).resolve(address).toString()
} catch (e: IllegalArgumentException) {
    Log.w(TAG, "a picture address cannot be read", e)
    null
}

private fun unescape(text: String): String = text
    .replace("&amp;", "&")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
