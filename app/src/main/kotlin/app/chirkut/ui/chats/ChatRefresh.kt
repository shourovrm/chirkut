package app.chirkut.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.chirkut.messaging.ChatService
import kotlinx.coroutines.delay

// docs/messaging.md: until push and the live connection are wired, every 5 seconds.
private const val MAILBOX_INTERVAL_MS = 5000L

/** Checks the mailbox every few seconds while the screen that calls it is shown. */
@Composable
fun RefreshWhileShown(service: ChatService?) {
    if (service == null) return
    LaunchedEffect(service) {
        while (true) {
            service.refresh()
            delay(MAILBOX_INTERVAL_MS)
        }
    }
}
