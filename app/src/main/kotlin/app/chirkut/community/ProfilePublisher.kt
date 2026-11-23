package app.chirkut.community

import android.util.Log
import app.chirkut.media.FileTooLargeException
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.SealedFile
import app.chirkut.ui.profile.OWN_PHOTO_FILE
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val LOG_TAG = "ProfilePublisher"

/**
 * Seals this member's profile, photo included, and sends it to the server. The photo is
 * uploaded again every time: the server deletes files after 30 days, so a photo uploaded
 * once would disappear for the others.
 */
class ProfilePublisher(private val context: CommunityContext) {
    // Publishing must finish even when the screen that asked has gone.
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Throws ServerException when the server refuses or cannot be reached. */
    suspend fun publish() {
        val record = context.state.value
        val session = context.app.session
        val own = context.app.database.ownProfile().get()
        if (record == null || session == null || own == null) return
        val profile = Profile(own.name, own.about, record.keys.deliveryToken, uploadedPhoto())
        val sealed = sealProfile(profile, record.keys.secret)
        session.server.updateOwnRecord(OwnRecord(profile = sealed))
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
        val vault = ChatServices.current?.vault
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
