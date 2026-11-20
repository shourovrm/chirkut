package app.chirkut.messaging

import java.security.SecureRandom

private const val ID_BYTES = 16
private val random = SecureRandom()

fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

/** A new chat or content id: 16 random bytes as hex. */
fun newId(): String = ByteArray(ID_BYTES).also { random.nextBytes(it) }.toHex()
