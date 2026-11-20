package app.chirkut.messaging

/** What a sealed message holds, apart from the encrypted bytes themselves. */
enum class EnvelopeKind(val code: Byte) { Welcome(code = 1), Chat(code = 2) }

/**
 * The bytes left in a mailbox: one byte for the kind, one for the length of the chat id,
 * the chat id, then the MLS bytes. The server can read the chat id, as it could read the
 * group id inside the MLS bytes anyway; docs/messaging.md says what that reveals.
 */
class Envelope(val kind: EnvelopeKind, val chatId: String, val payload: ByteArray) {
    fun encode(): ByteArray {
        val id = chatId.encodeToByteArray()
        require(id.size in 1..MAX_CHAT_ID_BYTES) { "chat id must be 1 to $MAX_CHAT_ID_BYTES bytes" }
        return byteArrayOf(kind.code, id.size.toByte()) + id + payload
    }

    companion object {
        private const val HEADER_BYTES = 2
        private const val MAX_CHAT_ID_BYTES = 64

        fun decode(bytes: ByteArray): Envelope {
            require(bytes.size > HEADER_BYTES) { "envelope is too short" }
            val kind = EnvelopeKind.entries.firstOrNull { it.code == bytes[0] }
            requireNotNull(kind) { "unknown envelope kind ${bytes[0]}" }
            val idEnd = HEADER_BYTES + bytes[1]
            require(bytes[1] in 1..MAX_CHAT_ID_BYTES && bytes.size >= idEnd) {
                "bad chat id length"
            }
            val chatId = bytes.decodeToString(HEADER_BYTES, idEnd)
            return Envelope(kind, chatId, bytes.copyOfRange(idEnd, bytes.size))
        }
    }
}
