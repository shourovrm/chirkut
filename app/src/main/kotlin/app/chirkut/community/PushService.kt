package app.chirkut.community

import app.chirkut.ChirkutApplication
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking

/** Receives what Firebase delivers: a new address for this phone, and wake-ups. */
class PushService : FirebaseMessagingService() {
    private val app get() = application as ChirkutApplication

    // Firebase calls both on a background thread and may stop the process when they return,
    // so each waits for its work. The process can be cold, so the communities are loaded first.
    override fun onNewToken(token: String) = runBlocking {
        app.communities.resume()
        for (service in app.communities.all.value) {
            service.session?.let { publishPushAddress(it, token) }
        }
    }

    // The wake-up carries nothing: the messages and call steps are collected from the mailbox.
    override fun onMessageReceived(message: RemoteMessage) = runBlocking {
        app.communities.resume()
        app.communities.visitOnce()
    }
}
