package app.chirkut.call

import android.content.Context
import java.time.LocalTime

/** How the phone tells that a call rings: the tone, and a notification while off screen. */
class CallAlert(context: Context) {
    private val ringer = CallRinger(context)
    private val notification = IncomingCallNotification(context)

    suspend fun start(ringing: CurrentCall.Ringing, services: CallServices, callerKnown: Boolean) {
        // On screen, the app's own ringing screen shows; a notification would cover it.
        if (!services.appOnScreen()) notification.show(ringing)
        ringer.start(services.settings(), LocalTime.now(), callerKnown)
    }

    fun stop() {
        ringer.stop()
        notification.cancel()
    }
}
