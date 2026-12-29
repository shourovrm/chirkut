package app.chirkut.messaging

import app.chirkut.community.CommunityAddress
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// These use org.json, which the Android stubs do not implement: the test classpath needs the
// real org.json library for them to run.
class ContentTest {
    private val file = SealedFile("f1", "a2V5", "bill.pdf", 240, "application/pdf")

    private val home = CommunityAddress("https://other.example.dev", "AAAAAAAAAAAAAAAAAAAAAA")

    private fun roundTrip(content: Content): Content = decodeContent(encodeContent(content))

    @Test
    fun everyKindSurvivesEncodingAndDecoding() {
        val contents = listOf(
            TextBody("1", 10, "hello", replyTo = "0"),
            TextBody("2", 11, "no reply"),
            PhotoBody("3", 12, file, caption = "tank"),
            FileBody("4", 13, file),
            VoiceBody("5", 14, file, seconds = 42, bars = listOf(0.5f, 1f)),
            VideoBody("5v", 14, file, seconds = 90),
            PollBody("6", 15, "Friday?", listOf("Yes", "No")),
            VoteBody("7", 16, poll = "6", option = 1),
            ReadBody("8", 17, upTo = "7"),
            NoticeBody("9", 18, "Water off", "Friday", NoticeEventBody("Sat 5 pm", "Hall")),
            NoticeBody("a", 19, "Fee", "", NoticePollBody("Raise?", listOf("Yes", "No"))),
            NoticeBody("b", 20, "Gate", "11 pm"),
            NoticeBody("p", 20, "Tank", "", photos = listOf(file, file.copy(home = home))),
            CallBody("c", 21, call = "x", step = "offer", data = "sdp"),
            ChatInfoBody("d", 22, "Building 14", "group"),
            ReactionBody("e", 23, target = "1", emoji = "❤️"),
            ReactionBody("f", 24, target = "1", emoji = ""),
            SkinBody("g", 25, skin = "river"),
            ContactBody("h", 26, code = "https://x.dev/c/a#contact=Rahima"),
            FileBody("i", 27, file.copy(home = home)),
            LeaveBody("j", 28, remover = "ab12")
        )
        for (content in contents) assertEquals(content, roundTrip(content))
    }

    @Test
    fun anUnknownKindBecomesAnUnknownBody() {
        val bytes = """{"id":"1","at":5,"kind":"sticker","pack":"x"}""".encodeToByteArray()
        assertEquals(UnknownBody("1", 5, "sticker"), decodeContent(bytes))
    }

    @Test(expected = JSONException::class)
    fun aKnownKindWithAMissingFieldFails() {
        decodeContent("""{"id":"1","at":5,"kind":"text"}""".encodeToByteArray())
    }

    @Test(expected = JSONException::class)
    fun aFileOnAServerWithoutHttpsIsRefused() {
        val json = encodeContent(FileBody("1", 5, file.copy(home = home))).decodeToString()
        decodeContent(json.replace("https:", "http:").encodeToByteArray())
    }

    @Test
    fun onlyMessagesAreShown() {
        assertTrue(TextBody("1", 1, "x").isShown)
        assertTrue(UnknownBody("1", 1, "sticker").isShown)
        assertFalse(VoteBody("1", 1, "2", 0).isShown)
        assertFalse(ReadBody("1", 1, "2").isShown)
        assertFalse(CallBody("1", 1, "x", "offer", "").isShown)
        assertFalse(ChatInfoBody("1", 1, "t", "group").isShown)
        assertFalse(ReactionBody("1", 1, "2", "👍").isShown)
        assertFalse(SkinBody("1", 1, "river").isShown)
        assertFalse(ContactBody("1", 1, "x").isShown)
        assertFalse(LeaveBody("1", 1, "x").isShown)
    }
}
