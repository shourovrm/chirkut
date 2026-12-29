package app.chirkut.messaging

import app.chirkut.media.RecordedVoice
import app.chirkut.storage.StoredVote
import java.io.File

// The kinds of content a person can send. A photo, file, video or voice note is uploaded first, so
// a failed upload stores nothing and the exception reaches the screen: ServerException,
// FileTooLargeException, java.io.IOException.

private fun now(): Long = System.currentTimeMillis()

/** A text to send: what was written, the message it answers, and the card of its link. */
class TextToSend(val text: String, val replyTo: String?, val link: LinkCard?)

suspend fun ChatService.sendText(chatId: String, message: TextToSend) =
    send(chatId, TextBody(newId(), now(), message.text, message.replyTo, message.link))

suspend fun ChatService.sendPoll(chatId: String, question: String, options: List<String>) =
    send(chatId, PollBody(newId(), now(), question, options))

/** Records the vote here at once, then tells the others. pollId may be a notice's id. */
suspend fun ChatService.sendVote(chatId: String, pollId: String, option: Int) {
    storage.votes.save(StoredVote(pollId, ownKey, chatId, option, now()))
    send(chatId, VoteBody(newId(), now(), pollId, option))
}

suspend fun ChatService.sendPhoto(chatId: String, photo: File, caption: String?) {
    val sealed = vault.upload(photo)
    send(chatId, PhotoBody(newId(), now(), sealed, caption))
}

suspend fun ChatService.sendFile(chatId: String, file: File) {
    val sealed = vault.upload(file)
    send(chatId, FileBody(newId(), now(), sealed))
}

suspend fun ChatService.sendVoice(chatId: String, voice: RecordedVoice) {
    val sealed = vault.upload(voice.file)
    send(chatId, VoiceBody(newId(), now(), sealed, voice.seconds, voice.bars))
}

suspend fun ChatService.sendVideo(chatId: String, video: File, seconds: Int) {
    val sealed = vault.upload(video)
    send(chatId, VideoBody(newId(), now(), sealed, seconds))
}

/** A notice to post: its texts, its event or poll, and the photos to upload with it. */
class NoticeToPost(
    val title: String,
    val details: String,
    val attachment: NoticeAttachmentBody?,
    val photos: List<File>
)

/** Posts a notice in the announcements chat, which an admin starts on the first notice. */
suspend fun ChatService.postNotice(notice: NoticeToPost) {
    val photos = notice.photos.map { vault.upload(it) }
    val chatId = announcementsChatId() ?: startAnnouncements()
    val body = NoticeBody(
        newId(),
        now(),
        notice.title,
        notice.details,
        notice.attachment,
        photos
    )
    send(chatId, body)
}
