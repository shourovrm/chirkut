package app.chirkut.call

import app.chirkut.settings.AppSettings
import app.chirkut.storage.CallFailure
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallKind
import app.chirkut.storage.CallTiming
import app.chirkut.storage.CallWay
import app.chirkut.storage.CallWho

/** How long a call rings before it counts as missed, and an offer older than this is stale. */
const val RING_MILLIS = 45_000L

// A sleeping phone needs a few seconds to wake. A call given up sooner says nothing about it.
private const val WAKE_MILLIS = 10_000L

/** What to do with an offer that does not belong to the call held. */
enum class OfferArrival { Ring, Busy, Late, Ignore }

/**
 * [ageMillis] is how long ago the server received the offer, [inCall] whether a call is held,
 * and [past] what came before of the same call.
 */
fun offerArrival(ageMillis: Long, inCall: Boolean, past: CallPast): OfferArrival {
    val stale = ageMillis >= RING_MILLIS
    return when {
        past == CallPast.Over -> OfferArrival.Ignore
        stale && past == CallPast.Met -> OfferArrival.Ignore
        stale -> OfferArrival.Late
        inCall -> OfferArrival.Busy
        else -> OfferArrival.Ring
    }
}

/** Whether the offer is for a video call. */
val SignalMessage.Offer.hasVideo: Boolean get() = sdp.contains("m=video")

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

    /** True once the phone of anyone called has rung, taken the call or turned it down. */
    var reached = false
    var declined = false
    var cancelledByCaller = false
    var media: CallMedia? = null

    /** The engine once the call runs: at once for an outgoing call, on answering for another. */
    var engine: CallEngine? = null

    /** How the engine ended the call, or null when none ran. */
    var outcome: CallOutcome? = null
        private set

    /** Why the call was not taken, for a call from this phone that has ended. */
    var failure: CallFailure? = null
        private set

    /** The steps of everyone else in the call, by their key as hex. */
    val others = mutableMapOf<String, MessagingSignalling>()

    /** Notes what a received step says about the phone it came from. */
    fun note(step: SignalMessage) {
        if (step is SignalMessage.Answer) answered = true
        val fromRingingPhone = setOf(SignalMessage.Ringing, SignalMessage.Decline)
        if (step is SignalMessage.Answer || step in fromRingingPhone) reached = true
    }

    /** Notes how the engine ended the call. */
    fun end(result: CallOutcome) {
        outcome = result
        if (way == CallWay.Incoming) return
        failure = failureOf(answered, reached, System.currentTimeMillis() - startedAtMillis)
    }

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

/**
 * Why a call was not taken. Null when it was, and when it was given up before the other phone
 * could wake.
 */
fun failureOf(answered: Boolean, reached: Boolean, waitedMillis: Long): CallFailure? = when {
    answered -> null
    reached -> CallFailure.NoAnswer
    waitedMillis >= WAKE_MILLIS -> CallFailure.NotReached
    else -> null
}

/** The history line of a call. An incoming call nobody answered or declined is missed. */
fun historyEntry(run: CallRun): CallHistoryEntry {
    val missed = run.way == CallWay.Incoming && !run.answered && !run.declined
    return CallHistoryEntry(
        who = CallWho(run.party.key.toHexString(), run.party.name),
        kind = CallKind(run.way, run.video),
        timing = CallTiming(run.startedAtMillis, run.outcome?.durationSeconds ?: 0L, missed),
        failure = run.failure
    )
}

/**
 * The call [run] as the call screen shows it when it was not taken. Null for a call that was,
 * a call to several people, and a call the person gave up themselves while it rang.
 */
fun untakenCall(run: CallRun): UntakenCall? {
    val failure = run.failure
    val gaveUp = failure == CallFailure.NoAnswer && run.outcome?.endReason == EndReason.HungUp
    if (failure == null || gaveUp || run.others.isNotEmpty()) return null
    return UntakenCall(run.party, run.signalling.link.chatId, run.video, failure)
}

/** The call [run] once it is over. Null when it never connected or had several people. */
fun finishedCall(run: CallRun): FinishedCall? {
    val seconds = run.outcome?.durationSeconds ?: 0L
    if (seconds == 0L || run.others.isNotEmpty()) return null
    return FinishedCall(run.party, run.services, seconds)
}

/** The history line of a call that never rang here: the phone was busy, or it came too late. */
fun missedCall(party: CallPerson, atMillis: Long, video: Boolean) = CallHistoryEntry(
    who = CallWho(party.key.toHexString(), party.name),
    kind = CallKind(CallWay.Incoming, video),
    timing = CallTiming(atMillis, durationSeconds = 0L, missed = true)
)
