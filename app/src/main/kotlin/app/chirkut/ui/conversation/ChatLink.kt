package app.chirkut.ui.conversation

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.appearance.ChatSkin
import app.chirkut.community.ServerException
import app.chirkut.media.fetchLinkCard
import app.chirkut.media.firstLink
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.LinkCard
import app.chirkut.messaging.SealedFile
import app.chirkut.messaging.TextToSend
import app.chirkut.messaging.sendFile
import app.chirkut.messaging.sendPhoto
import app.chirkut.messaging.sendPoll
import app.chirkut.messaging.sendText
import app.chirkut.messaging.sendVideo
import app.chirkut.messaging.sendVoice
import app.chirkut.sample.ChatSummary
import app.chirkut.settings.SettingsRepository
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.flow.first

private const val TAG = "ChatLink"

/** The chat a conversation screen shows: its name, how many people, and the real chat if any. */
class OpenChat(
    val chat: ChatSummary,
    val memberCount: Int?,
    val link: ChatLink?,
    // The chat with oneself: no calls, and no one to show message info about.
    val selfChat: Boolean = false,
    // A line under the name, such as when a guest chat ends.
    val note: String? = null
)

/** Ties an open conversation to the real chat of the ChatService. Null for sample chats. */
class ChatLink(val service: ChatService, val chatId: String, val settings: SettingsRepository) {
    /** Throws what ChatService throws: ServerException, IllegalStateException, IOException. */
    suspend fun send(outgoing: Outgoing) {
        when (outgoing) {
            is OutText -> {
                val text = TextToSend(outgoing.text, outgoing.replyTo?.id, linkCard(outgoing.text))
                service.sendText(chatId, text)
            }
            is OutPhoto -> service.sendPhoto(chatId, outgoing.file, outgoing.caption)
            is OutFile -> service.sendFile(chatId, outgoing.file)
            is OutVoice -> service.sendVoice(chatId, outgoing.voice)
            is OutVideo -> service.sendVideo(chatId, outgoing.file, outgoing.seconds)
            is OutPoll -> service.sendPoll(chatId, outgoing.poll.question, outgoing.optionTexts())
        }
    }

    /** The file of a received message on this phone, or null when it could not be fetched. */
    suspend fun open(remote: SealedFile): File? = try {
        service.vault.open(remote)
    } catch (e: ServerException) {
        notOpened(remote, e)
    } catch (e: IOException) {
        notOpened(remote, e)
    } catch (e: GeneralSecurityException) {
        notOpened(remote, e)
    }

    // The card of the first link, made here when Link previews is on.
    private suspend fun linkCard(text: String): LinkCard? {
        if (!settings.settings.first().linkPreviews) return null
        return firstLink(text)?.let { fetchLinkCard(it) }
    }

    private fun notOpened(remote: SealedFile, cause: Exception): File? {
        Log.w(TAG, "cannot open file " + remote.fileId, cause)
        return null
    }
}

private fun OutPoll.optionTexts(): List<String> = poll.options.map { it.text }

/**
 * What a chat is set to: how long its messages stay, and the skin they are drawn in. The skin
 * is null until it is known, and then the app's own ground shows.
 */
class ChatChoices(val disappearAfter: DisappearAfter, val skin: ChatSkin?)

@Composable
internal fun rememberSettings(): SettingsRepository {
    val app = LocalContext.current.applicationContext as ChirkutApplication
    return remember { SettingsRepository(app.database.settings()) }
}
