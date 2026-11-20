package app.chirkut.community

import app.chirkut.ChirkutApplication
import com.google.firebase.messaging.FirebaseMessagingService
import kotlinx.coroutines.runBlocking

/** Receives what Firebase delivers: a new address for this phone, and wake-ups. */
class PushService : FirebaseMessagingService() {
    private val app get() = application as ChirkutApplication

    // Firebase calls this on a background thread, so waiting here is fine.
    override fun onNewToken(token: String) = runBlocking {
        app.community.resume()
        app.session?.let { publishPushAddress(it, token) }
        Unit
    }
}
