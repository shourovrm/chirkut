package app.chirkut.call

import app.chirkut.settings.AppSettings
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallKind
import app.chirkut.storage.CallTiming
import app.chirkut.storage.CallWay
import app.chirkut.storage.CallWho

/** How long a call rings before it counts as missed, and an offer older than this is stale. */
const val RING_MILLIS = 45_000L

/**
 * What the call center knows of the one call it holds. [services] are those of the community
 * the call is in. [party] is the person the call was made to or came from; the others in it
 * are in [others].
 */
class CallRun(
    val services: CallServices,
    val signalling: MessagingSignalling,
    val party: CallPerson,
    val way: CallWay,
    var video: Boolean
) {
    val callId: String get() = signalling.link.callId
    val startedAtMillis = System.currentTimeMillis()

    /** The hex key of whoever started the call, the only one who may end it for everyone. */
    var starter: String? = null
    var answered = false
    var declined = false
    var cancelledByCaller = false
    var media: CallMedia? = null

    /** The engine once the call runs: at once for an outgoing call, on answering for another. */
    var engine: CallEngine? = null

    /** The steps of everyone else in the call, by their key as hex. */
    val others = mutableMapOf<String, MessagingSignalling>()

    /** The way the steps of the person with this hex key travel, if they are in the call. */
    fun signallingFor(key: String): MessagingSignalling? =
        if (key == party.key.toHexString()) signalling else others[key]
}

fun callOptions(run: CallRun, settings: AppSettings, relays: List<RelayAddress>) = CallOptions(
    lowData = settings.lowData,
    hideInternetAddress = settings.hideInternetAddress,
    relays = relays,
    video = run.video
)

/** The history line of a call. An incoming call nobody answered or declined is missed. */
fun historyEntry(run: CallRun, report: CallQualityReport?): CallHistoryEntry {
    val seconds = report?.outcome?.durationSeconds ?: 0L
    val missed = run.way == CallWay.Incoming && !run.answered && !run.declined
    return CallHistoryEntry(
        who = CallWho(run.party.key.toHexString(), run.party.name),
        kind = CallKind(run.way, run.video),
        timing = CallTiming(run.startedAtMillis, seconds, missed)
    )
}

/** The history line of a call that came while another was running. */
fun missedCall(party: CallPerson, atMillis: Long) = CallHistoryEntry(
    who = CallWho(party.key.toHexString(), party.name),
    kind = CallKind(CallWay.Incoming, video = false),
    timing = CallTiming(atMillis, durationSeconds = 0L, missed = true)
)
