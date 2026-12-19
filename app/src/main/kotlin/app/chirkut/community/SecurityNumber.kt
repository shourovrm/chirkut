package app.chirkut.community

import app.chirkut.messaging.toHex

private const val GROUPS_PER_KEY = 6
private const val BYTES_PER_GROUP = 5
private const val GROUP_RANGE = 100_000L
private const val BYTE_MASK = 0xFF

/**
 * The 60 digits two members compare to confirm each other's keys. Both phones show the same
 * number, so the keys are put in one order first. A server that listed a key of its own under
 * someone's name would show a different number.
 */
fun securityNumber(oneKey: ByteArray, otherKey: ByteArray): String {
    val keys = listOf(oneKey, otherKey).sortedBy { it.toHex() }
    return keys.joinToString("") { digitsOf(it) }
}

// Thirty digits for one key: six groups of five, each from five bytes of the key's SHA-256.
private fun digitsOf(key: ByteArray): String {
    val hash = sha256(key)
    val groups = (0 until GROUPS_PER_KEY).map { group ->
        val start = group * BYTES_PER_GROUP
        var value = 0L
        for (byte in hash.copyOfRange(start, start + BYTES_PER_GROUP)) {
            value = (value shl Byte.SIZE_BITS) or (byte.toInt() and BYTE_MASK).toLong()
        }
        "%05d".format(value % GROUP_RANGE)
    }
    return groups.joinToString("")
}
