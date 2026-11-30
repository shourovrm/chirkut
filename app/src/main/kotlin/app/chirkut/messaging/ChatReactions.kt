package app.chirkut.messaging

import app.chirkut.storage.StoredReaction

/** The reactions a person can give: like and love. */
val REACTIONS = listOf("👍", "❤️")

/** Gives this member's reaction, replaces it, or removes it with an empty emoji. */
suspend fun ChatService.react(chatId: String, messageId: String, emoji: String) {
    val reaction = ReactionBody(newId(), System.currentTimeMillis(), messageId, emoji)
    storage.saveReaction(chatId, ownKey, reaction)
    send(chatId, reaction)
}

/** Keeps a reaction to a message of this chat, unless a newer one of the member is kept. */
internal suspend fun ChatStorage.saveReaction(
    chatId: String,
    memberKey: String,
    reaction: ReactionBody
) {
    val known = reaction.emoji.isEmpty() || reaction.emoji in REACTIONS
    if (!known || messages.byId(reaction.target)?.chatId != chatId) return
    val kept = votes.reaction(reaction.target, memberKey)
    if (kept != null && kept.at > reaction.at) return
    votes.save(
        StoredReaction(reaction.target, memberKey, chatId, reaction.emoji, reaction.at)
    )
}
