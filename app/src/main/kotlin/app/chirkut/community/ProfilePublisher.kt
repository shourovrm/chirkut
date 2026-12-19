package app.chirkut.community

import android.util.Log
import app.chirkut.media.FileTooLargeException
import app.chirkut.messaging.SealedFile
import app.chirkut.storage.StoredSetting
import app.chirkut.ui.profile.OWN_PHOTO_FILE
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val LOG_TAG = "ProfilePublisher"

// Renamed when the form of a sealed profile changes, so that every phone publishes it again.
private const val PUBLISHED_AT = "profileWithKeyPublishedAt"

// The server deletes files after 30 days. Publishing again after half of that keeps the photo
// there without uploading it on every start of the app.
private const val REPUBLISH_AFTER_DAYS = 15L

/**
 * Seals this member's profile, photo included, and sends it to the server. The photo is
 * uploaded again with every publish, so the copy on the server is never older than the profile.
 */
class ProfilePublisher(private val context: CommunityContext) {
    // Publishing must finish even when the screen that asked has gone.
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    suspend fun ownName(): String = context.app.database.ownProfile().get()?.name.orEmpty()

    /** Throws ServerException when the server refuses or cannot be reached. */
    suspend fun publish() {
        val record = context.state.value
        val session = context.session
        val own = context.app.database.ownProfile().get()
        if (record == null || session == null || own == null) return
        val profile = Profile(own.name, own.about, record.keys.deliveryToken, uploadedPhoto())
        val sealed = sealProfile(profile, record.keys.publicKey, record.keys.secret)
        session.server.updateOwnRecord(OwnRecord(profile = sealed))
        val now = System.currentTimeMillis().toString()
        context.database.settings().save(StoredSetting(PUBLISHED_AT, now))
    }

    /** Publishes when nothing was published yet, or long enough ago for the photo to expire. */
    suspend fun publishWhenDue() {
        val last = context.database.settings().value(PUBLISHED_AT)?.toLong() ?: 0L
        val age = System.currentTimeMillis() - last
        if (age < TimeUnit.DAYS.toMillis(REPUBLISH_AFTER_DAYS)) return
        publish()
    }

    /** Publishes in the background; a failure is logged and the next app start tries again. */
    fun publishSoon() {
        background.launch {
            try {
                publish()
            } catch (refused: ServerException) {
                Log.w(LOG_TAG, "The profile was not published, status ${refused.status}", refused)
            }
        }
    }

    // Without a photo file, or when it cannot be uploaded, the profile goes out without one.
    private suspend fun uploadedPhoto(): SealedFile? {
        val vault = context.chats?.vault
        val photo = File(context.app.filesDir, OWN_PHOTO_FILE)
        if (vault == null || !photo.exists()) return null
        return try {
            vault.upload(photo)
        } catch (tooLarge: FileTooLargeException) {
            Log.w(LOG_TAG, "The profile photo is too large to upload", tooLarge)
            null
        } catch (unreadable: IOException) {
            Log.w(LOG_TAG, "The profile photo could not be read", unreadable)
            null
        }
    }
}
