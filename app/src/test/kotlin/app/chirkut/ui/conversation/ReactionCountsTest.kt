package app.chirkut.ui.conversation

import app.chirkut.storage.StoredReaction
import org.junit.Assert.assertEquals
import org.junit.Test

class ReactionCountsTest {
    private fun given(by: String, emoji: String) = StoredReaction("m1", by, "chat", emoji, at = 1)

    @Test
    fun equalReactionsAreCountedTogetherAndOwnOnesAreMarked() {
        val counts = reactionCounts(
            listOf(given("bob", "❤️"), given("me", "👍"), given("eve", "👍")),
            ownKey = "me"
        )

        assertEquals(
            listOf(ReactionCount("👍", 2, own = true), ReactionCount("❤️", 1, own = false)),
            counts
        )
    }

    @Test
    fun aMessageNobodyReactedToHasNone() {
        assertEquals(emptyList<ReactionCount>(), reactionCounts(emptyList(), ownKey = "me"))
    }
}
