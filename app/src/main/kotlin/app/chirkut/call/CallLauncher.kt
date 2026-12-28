package app.chirkut.call

import android.content.Context
import android.util.Log
import app.chirkut.community.Session
import app.chirkut.messaging.ChatItem
import app.chirkut.storage.CallWay
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "CallLauncher"

/** Builds the engine of a call and writes the call to the history when it ends. */
class CallLauncher(
    private val context: Context,
    private val onReport: (CallQualityReport) -> Unit
) {
    private val missed = MissedCallNotification(context)
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, failure ->
            Log.e(TAG, "A finished call could not be recorded", failure)
        }
    )

    /** The engine for [run], with the relays of the community and the saved settings. */
    suspend fun engineFor(run: CallRun, session: Session, onEnded: (CallRun) -> Unit): CallEngine {
        val settings = run.services.settings()
        val relays = session.server.callRelays().map {
            RelayAddress(it.address, it.username.orEmpty(), it.password.orEmpty())
        }
        val media = CallMedia(context)
        run.media = media
        val options = callOptions(run, settings, relays)
        val role = if (run.way == CallWay.Incoming) CallRole.Callee else CallRole.Caller
        val first = PeerLink(run.party, run.signalling, role)
        return CallEngine(media, first, options) { report ->
            media.release()
            run.end(report.outcome)
            val entry = historyEntry(run)
            scope.launch { run.services.history.add(entry) }
            onEnded(run)
            onReport(report)
        }
    }

    /** Writes a call that ended before any engine ran: it rang and was declined or missed. */
    suspend fun record(run: CallRun) {
        val entry = historyEntry(run)
        run.services.history.add(entry)
        if (entry.timing.missed) {
            missed.show(run.party, run.signalling.link.chatId, run.services.settings())
        }
    }

    /** Answers a call that came while another was running, and notes it as missed. */
    suspend fun replyBusy(services: CallServices, senderKey: ByteArray, callId: String) {
        val session = checkNotNull(services.session()) { "no community session" }
        val link = CallLink(callId, senderKey, services.chatWith(senderKey))
        MessagingSignalling(session.messenger, link).send(SignalMessage.Decline)
        val party = CallPerson(senderKey, services.nameOf(senderKey))
        services.history.add(missedCall(party, System.currentTimeMillis(), video = false))
        missed.show(party, link.chatId, services.settings())
    }

    /** Notes a call that arrived too late to ring as missed, at the time the server got it. */
    suspend fun recordLate(services: CallServices, item: ChatItem, offer: SignalMessage.Offer) {
        val party = CallPerson(item.senderKey, services.nameOf(item.senderKey))
        services.history.add(missedCall(party, item.receivedAtMillis, offer.hasVideo))
        missed.show(party, services.chatWith(item.senderKey), services.settings())
    }
}
