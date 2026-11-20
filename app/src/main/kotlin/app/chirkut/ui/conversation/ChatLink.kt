package app.chirkut.ui.conversation

import android.util.Log
import app.chirkut.community.ServerException
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.SealedFile
import app.chirkut.messaging.sendFile
import app.chirkut.messaging.sendPhoto
import app.chirkut.messaging.sendPoll
import app.chirkut.messaging.sendText
import app.chirkut.messaging.sendVideo
import app.chirkut.messaging.sendVoice
import app.chirkut.sample.ChatSummary
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException

private const val TAG = "ChatLink"

/** The chat a conversation screen shows: its name, how many people, and the real chat if any. */
class OpenChat(val chat: ChatSummary, val memberCount: Int?, val link: ChatLink?)

/** Ties an open conversation to the real chat of the ChatService. Null for sample chats. */
class ChatLink(val service: ChatService, val chatId: String) {
    /** Throws what ChatService throws: ServerException, IllegalStateException, IOException. */
    suspend fun send(outgoing: Outgoing) {
        when (outgoing) {
            is OutText -> service.sendText(chatId, outgoing.text, outgoing.replyTo?.id)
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

    private fun notOpened(remote: SealedFile, cause: Exception): File? {
        Log.w(TAG, "cannot open file " + remote.fileId, cause)
        return null
    }
}

private fun OutPoll.optionTexts(): List<String> = poll.options.map { it.text }
