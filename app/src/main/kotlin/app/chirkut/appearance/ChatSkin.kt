package app.chirkut.appearance

import app.chirkut.storage.ChatSkinIds

/** The looks a chat can have. [id] is stored and sent, so it never changes. */
enum class ChatSkin(val id: String) {
    Chirkut("chirkut"),
    River("river"),
    Mustard("mustard"),
    FlameTree("flame-tree"),
    TeaGarden("tea-garden"),
    Dusk("dusk");

    companion object {
        /** Null for no choice, and for a skin that only a newer version of the app has. */
        fun fromId(id: String?): ChatSkin? = entries.firstOrNull { it.id == id }
    }
}

/**
 * The skin of one chat on this phone. The person's own choices come first: the one for this
 * chat, then the one for all chats. After them comes the chat's, then the community's.
 */
fun skinOf(chosen: ChatSkinIds, ownForAll: String): ChatSkin =
    listOf(chosen.own, ownForAll, chosen.shared, chosen.community)
        .firstNotNullOfOrNull { ChatSkin.fromId(it) } ?: ChatSkin.Chirkut
