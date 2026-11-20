package app.chirkut.community


import java.net.URLDecoder
import java.net.URLEncoder

/** The fields of a link such as chirkut://contact?a=1&b=2, decoded. */
internal fun queryOf(text: String, prefix: String): Map<String, String> {
    require(text.startsWith(prefix)) { "Not a link that starts with $prefix" }
    val fields = text.removePrefix(prefix).split('&').filter { it.isNotEmpty() }
    return fields.associate { field ->
        field.substringBefore('=') to URLDecoder.decode(field.substringAfter('=', ""), "UTF-8")
    }
}

internal fun Map<String, String>.field(name: String): String =
    requireNotNull(this[name]) { "The link has no $name" }

internal fun encodeField(value: String): String = URLEncoder.encode(value, "UTF-8")
