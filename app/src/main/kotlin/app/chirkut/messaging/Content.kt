package app.chirkut.messaging

import app.chirkut.community.CommunityAddress

/** What a message says. Every content has an id and the sender's clock; docs/messaging.md. */
sealed interface Content {
    val id: String
    val at: Long
    val kind: String
}

/**
 * A file that was sealed and uploaded. fileKey is base64url without padding. home is the
 * community that holds the file; a file sent by an older version does not say.
 */
data class SealedFile(
    val fileId: String,
    val fileKey: String,
    val name: String,
    val size: Long,
    val mime: String,
    val home: CommunityAddress? = null
)

/**
 * The card of a link in a message, made on the sender's phone so the reader's phone contacts
 * no website. picture is a small JPEG as base64url, or null when the page has none.
 */
data class LinkCard(val url: String, val title: String, val site: String, val picture: String?)

data class TextBody(
    override val id: String,
    override val at: Long,
    val text: String,
    val replyTo: String? = null,
    val link: LinkCard? = null
) : Content {
    override val kind: String get() = KIND_TEXT
}

data class PhotoBody(
    override val id: String,
    override val at: Long,
    val file: SealedFile,
    val caption: String? = null
) : Content {
    override val kind: String get() = KIND_PHOTO
}

data class FileBody(override val id: String, override val at: Long, val file: SealedFile) :
    Content {
    override val kind: String get() = KIND_FILE
}

data class VoiceBody(
    override val id: String,
    override val at: Long,
    val file: SealedFile,
    val seconds: Int,
    val bars: List<Float>
) : Content {
    override val kind: String get() = KIND_VOICE
}

data class VideoBody(
    override val id: String,
    override val at: Long,
    val file: SealedFile,
    val seconds: Int
) : Content {
    override val kind: String get() = KIND_VIDEO
}

data class PollBody(
    override val id: String,
    override val at: Long,
    val question: String,
    val options: List<String>
) : Content {
    override val kind: String get() = KIND_POLL
}

/** poll is the id of the poll message or of the notice that holds the poll. */
data class VoteBody(
    override val id: String,
    override val at: Long,
    val poll: String,
    val option: Int
) : Content {
    override val kind: String get() = KIND_VOTE
}

/** Tells the others of the chat that this member has seen their messages up to upTo. */
data class ReadBody(override val id: String, override val at: Long, val upTo: String) : Content {
    override val kind: String get() = KIND_READ
}

/** Tells the others of the chat that this phone received their messages up to upTo. */
data class ReceivedBody(override val id: String, override val at: Long, val upTo: String) :
    Content {
    override val kind: String get() = KIND_RECEIVED
}

/** Asks the others' phones to remove the sender's messages they have not shown yet. */
data class DeleteBody(override val id: String, override val at: Long, val targets: List<String>) :
    Content {
    override val kind: String get() = KIND_DELETE
}

/** The sender's reaction to one message. A later one replaces it; an empty emoji removes it. */
data class ReactionBody(
    override val id: String,
    override val at: Long,
    val target: String,
    val emoji: String
) : Content {
    override val kind: String get() = KIND_REACTION
}

/** The skin everyone in the chat sees. In the announcements chat it is the whole community's. */
data class SkinBody(override val id: String, override val at: Long, val skin: String) : Content {
    override val kind: String get() = KIND_SKIN
}

sealed interface NoticeAttachmentBody

data class NoticeEventBody(val whenText: String, val place: String) : NoticeAttachmentBody

data class NoticePollBody(val question: String, val options: List<String>) :
    NoticeAttachmentBody

data class NoticeBody(
    override val id: String,
    override val at: Long,
    val title: String,
    val details: String,
    val attachment: NoticeAttachmentBody? = null,
    val photos: List<SealedFile> = emptyList()
) : Content {
    override val kind: String get() = KIND_NOTICE
}

/** step is one of the call steps in docs/messaging.md. */
data class CallBody(
    override val id: String,
    override val at: Long,
    val call: String,
    val step: String,
    val data: String
) : Content {
    override val kind: String get() = KIND_CALL
}

/**
 * Names a chat for the people added to it, because an encrypted chat carries no name of
 * its own. type is "group" or "announcements". Not in docs/messaging.md's first table.
 */
data class ChatInfoBody(
    override val id: String,
    override val at: Long,
    val title: String,
    val type: String
) : Content {
    override val kind: String get() = KIND_CHAT
}

/** The sender's own contact code, for a person in another community who could not answer else. */
data class ContactBody(override val id: String, override val at: Long, val code: String) :
    Content {
    override val kind: String get() = KIND_CONTACT
}

/** The sender leaves the group. The member with the key [remover] takes them out of it. */
data class LeaveBody(override val id: String, override val at: Long, val remover: String) :
    Content {
    override val kind: String get() = KIND_LEAVE
}

/** A kind this version does not know. The conversation shows it as one plain line. */
data class UnknownBody(override val id: String, override val at: Long, override val kind: String) :
    Content

const val KIND_TEXT = "text"
const val KIND_PHOTO = "photo"
const val KIND_FILE = "file"
const val KIND_VOICE = "voice"
const val KIND_VIDEO = "video"
const val KIND_POLL = "poll"
const val KIND_VOTE = "vote"
const val KIND_READ = "read"
const val KIND_RECEIVED = "received"
const val KIND_DELETE = "delete"
const val KIND_NOTICE = "notice"
const val KIND_CALL = "call"
const val KIND_CHAT = "chat"
const val KIND_REACTION = "reaction"
const val KIND_SKIN = "skin"
const val KIND_CONTACT = "contact"
const val KIND_LEAVE = "leave"

/** True for contents that are shown as a message. The rest change something else. */
val Content.isShown: Boolean
    get() = this !is VoteBody &&
        this !is ReadBody &&
        this !is ReceivedBody &&
        this !is DeleteBody &&
        this !is CallBody &&
        this !is ReactionBody &&
        this !is SkinBody &&
        this !is ChatInfoBody &&
        this !is ContactBody &&
        this !is LeaveBody
