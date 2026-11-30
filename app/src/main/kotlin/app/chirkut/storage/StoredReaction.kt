package app.chirkut.storage

import androidx.room.Entity

/**
 * One member's reaction to one message. A removed reaction stays with an empty emoji, so an
 * older one that arrives late does not bring it back.
 */
@Entity(tableName = "reaction", primaryKeys = ["messageId", "memberKey"])
class StoredReaction(
    val messageId: String,
    val memberKey: String,
    val chatId: String,
    val emoji: String,
    val at: Long
)
