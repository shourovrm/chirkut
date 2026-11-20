package app.chirkut.messaging

import app.chirkut.settings.AppSettings
import app.chirkut.storage.ChatKind
import app.chirkut.storage.ChatSettings
import app.chirkut.storage.StoredChat
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class MessageAlertTest {
    private val noon = LocalTime.of(12, 0)
    private val night = LocalTime.of(23, 30)

    private fun chat(kind: ChatKind, muted: Boolean = false) =
        StoredChat("chat", "Title", kind, null, ChatSettings(muted = muted))

    @Test
    fun aMessageMakesASound() {
        assertEquals(MessageAlert.Sound, alertFor(AppSettings(), chat(ChatKind.Person), noon))
    }

    @Test
    fun eachKindOfChatFollowsItsOwnSetting() {
        val off = AppSettings(notifyMessages = false)

        assertEquals(MessageAlert.None, alertFor(off, chat(ChatKind.Person), noon))
        assertEquals(MessageAlert.Sound, alertFor(off, chat(ChatKind.Group), noon))
        assertEquals(
            MessageAlert.None,
            alertFor(AppSettings(notifyAnnouncements = false), chat(ChatKind.Announcements), noon)
        )
    }

    @Test
    fun aMutedChatMakesNoNotification() {
        val muted = chat(ChatKind.Person, muted = true)

        assertEquals(MessageAlert.None, alertFor(AppSettings(), muted, noon))
    }

    @Test
    fun quietHoursMakeTheNotificationSilent() {
        val quiet = AppSettings(quietHours = true)

        assertEquals(MessageAlert.Silent, alertFor(quiet, chat(ChatKind.Person), night))
        assertEquals(MessageAlert.Sound, alertFor(quiet, chat(ChatKind.Person), noon))
    }
}
