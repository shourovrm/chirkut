package app.chirkut.community

import app.chirkut.messaging.SealedFile
import app.chirkut.messaging.file
import app.chirkut.messaging.putFile
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONException
import org.json.JSONObject

private const val NONCE_BYTES = 12
private const val TAG_BITS = 128

/** What a member tells the community about themselves, with their delivery token and photo. */
class Profile(
    val name: String,
    val about: String,
    val deliveryToken: ByteArray,
    val photo: SealedFile? = null
)

/**
 * Seals a profile under the community secret, as docs/messaging.md describes. It names
 * [memberKey], so it cannot be listed under another member's key.
 */
fun sealProfile(profile: Profile, memberKey: ByteArray, secret: ByteArray): ByteArray {
    val json = JSONObject()
        .put("key", memberKey.toBase64Url())
        .put("name", profile.name)
        .put("about", profile.about)
        .put("deliveryToken", profile.deliveryToken.toBase64Url())
    profile.photo?.let { json.put("photo", JSONObject().putFile(it)) }
    return sealBytes(json.toString().encodeToByteArray(), secret)
}

/**
 * Opens the sealed profile of [memberKey]. Throws IllegalArgumentException when it is not one
 * under [secret], or belongs to another member.
 */
fun openProfile(sealed: ByteArray, memberKey: ByteArray, secret: ByteArray): Profile {
    try {
        val json = JSONObject(openBytes(sealed, secret).decodeToString())
        require(json.optString("key") == memberKey.toBase64Url()) {
            "The profile belongs to another member"
        }
        return Profile(
            json.getString("name"),
            json.optString("about"),
            json.getString("deliveryToken").fromBase64Url(),
            json.optJSONObject("photo")?.file()
        )
    } catch (failure: JSONException) {
        throw IllegalArgumentException("The profile is not valid JSON", failure)
    }
}

/** AES-256-GCM with 12 random bytes of nonce in front of the ciphertext. */
internal fun sealBytes(plain: ByteArray, secret: ByteArray): ByteArray {
    val nonce = ByteArray(NONCE_BYTES).also { SecureRandom().nextBytes(it) }
    val cipher = cipher(Cipher.ENCRYPT_MODE, secret, nonce)
    return nonce + cipher.doFinal(plain)
}

internal fun openBytes(sealed: ByteArray, secret: ByteArray): ByteArray {
    require(sealed.size > NONCE_BYTES) { "The sealed profile is too short" }
    val nonce = sealed.copyOfRange(0, NONCE_BYTES)
    try {
        val cipher = cipher(Cipher.DECRYPT_MODE, secret, nonce)
        return cipher.doFinal(sealed, NONCE_BYTES, sealed.size - NONCE_BYTES)
    } catch (failure: GeneralSecurityException) {
        throw IllegalArgumentException("The profile does not open under this secret", failure)
    }
}

private fun cipher(mode: Int, secret: ByteArray, nonce: ByteArray): Cipher =
    Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(mode, SecretKeySpec(secret, "AES"), GCMParameterSpec(TAG_BITS, nonce))
    }
