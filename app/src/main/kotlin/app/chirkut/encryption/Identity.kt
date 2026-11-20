package app.chirkut.encryption

import com.vitorpamplona.crypto.curve25519.Ed25519

/**
 * The member's own key pair. The public key is the member's name to the server and to
 * other members; the private key never leaves the encrypted database.
 */
class Identity(val publicKey: ByteArray, val privateKey: ByteArray) {
    fun sign(message: ByteArray): ByteArray = Ed25519.sign(message, privateKey)

    companion object {
        fun create(): Identity {
            val pair = Ed25519.generateKeyPair()
            return Identity(pair.publicKey, pair.privateKey)
        }

        fun verify(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean =
            Ed25519.verify(message, signature, publicKey)
    }
}
