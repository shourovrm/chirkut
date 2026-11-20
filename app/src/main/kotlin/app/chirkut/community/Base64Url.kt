package app.chirkut.community


import java.security.MessageDigest
import java.util.Base64

private val urlEncoder = Base64.getUrlEncoder().withoutPadding()
private val urlDecoder = Base64.getUrlDecoder()

/** Keys, tokens and sealed bytes travel as base64url without padding. */
fun ByteArray.toBase64Url(): String = urlEncoder.encodeToString(this)

fun String.fromBase64Url(): ByteArray = urlDecoder.decode(this)

fun sha256(bytes: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(bytes)
