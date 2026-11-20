package app.chirkut.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE = "AndroidKeyStore"
private const val WRAPPING_KEY_ALIAS = "chirkut_database_key"
private const val WRAPPED_PASSPHRASE_FILE = "database.key"
private const val AES_GCM = "AES/GCM/NoPadding"
private const val AES_KEY_BITS = 256
private const val GCM_TAG_BITS = 128
private const val GCM_NONCE_BYTES = 12
private const val PASSPHRASE_BYTES = 32

/**
 * The database passphrase is 32 random bytes. It is stored on disk only after being
 * encrypted by an AES key that lives in the Android Keystore and cannot be exported,
 * so a copy of the app's files is useless without this phone.
 */
internal class DatabaseKey(private val context: Context) {
    fun passphrase(): ByteArray {
        val file = File(context.noBackupFilesDir, WRAPPED_PASSPHRASE_FILE)
        if (file.exists()) {
            return unwrap(file.readBytes())
        }
        val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        file.writeBytes(wrap(passphrase))
        return passphrase
    }

    private fun wrap(passphrase: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, createWrappingKey())
        return cipher.iv + cipher.doFinal(passphrase)
    }

    private fun unwrap(stored: ByteArray): ByteArray {
        val nonce = stored.copyOfRange(0, GCM_NONCE_BYTES)
        val encrypted = stored.copyOfRange(GCM_NONCE_BYTES, stored.size)
        val cipher = Cipher.getInstance(AES_GCM)
        val parameters = GCMParameterSpec(GCM_TAG_BITS, nonce)
        cipher.init(Cipher.DECRYPT_MODE, existingWrappingKey(), parameters)
        return cipher.doFinal(encrypted)
    }

    private fun createWrappingKey(): SecretKey {
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(WRAPPING_KEY_ALIAS, purposes)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_BITS)
            .build()
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(spec)
        return generator.generateKey()
    }

    private fun existingWrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val key = keyStore.getKey(WRAPPING_KEY_ALIAS, null)
        // The file survived but the Keystore key did not: the database cannot be opened.
        checkNotNull(key) {
            "Keystore key '$WRAPPING_KEY_ALIAS' is missing; the database is unreadable"
        }
        return key as SecretKey
    }
}
