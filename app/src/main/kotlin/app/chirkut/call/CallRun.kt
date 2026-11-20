package app.chirkut.call

import app.chirkut.settings.AppSettings
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallKind
import app.chirkut.storage.CallTiming
import app.chirkut.storage.CallWay
import app.chirkut.storage.CallWho

/** How long a call rings before it counts as missed, and an offer older than this is stale. */
const val RING_MILLIS = 45_000L

/** What the call center knows of the one call it holds. */
class CallRun(
    val link: CallLink,
    val signalling: MessagingSignalling,
    val party: CallPerson,
    val way: CallWay,
    var video: Boolean
) {
    val startedAtMillis = System.currentTimeMillis()
    var answered = false
    var declined = false
    var cancelledByCaller = false
    var media: CallMedia? = null
}

fun callOptions(run: CallRun, settings: AppSettings, relays: List<RelayAddress>) = CallOptions(
    role = if (run.way == CallWay.Incoming) CallRole.Callee else CallRole.Caller,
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
