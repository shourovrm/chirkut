package app.chirkut.call

import android.content.Context
import android.util.Log
import app.chirkut.messaging.ChatItem
import app.chirkut.storage.CallWay
import app.chirkut.testreports.traceCall
import java.time.LocalTime
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "CallCenter"

/**
 * The one place that owns the current call. It starts calls, rings for incoming ones,
 * answers a second caller with busy, and hands each call to a [CallEngine]. The screens
 * read [current]. Everything that changes the current call runs one step at a time.
 * [shownServices] gives the services of the community on screen, which calls start in.
 */
class CallCenter(
    context: Context,
    private val shownServices: () -> CallServices,
    onReport: (CallQualityReport) -> Unit
) {
    private val appContext = context.applicationContext
    private val launcher = CallLauncher(appContext, onReport)
    private val joins = CallJoins()
    private val ringer = CallRinger(appContext)
    private val notification = IncomingCallNotification(appContext)
    private val deciding = Mutex()
    private val active = MutableStateFlow<CurrentCall?>(null)
    private val failed = MutableStateFlow(false)

    // The screens read it through [services], from another thread.
    @Volatile
    private var run: CallRun? = null

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default.limitedParallelism(1) +
            CoroutineExceptionHandler { _, failure ->
                Log.e(TAG, "A call could not be set up", failure)
                run?.media?.release()
                run = null
                active.value = null
                failed.value = true
            }
    )

    val current: StateFlow<CurrentCall?> = active.asStateFlow()

    /** True after a call could not be started, until the next one is tried. */
    val couldNotStart: StateFlow<Boolean> = failed.asStateFlow()

    /** The last call, when nobody took it, until the screen that says so is closed. */
    val untaken = MutableStateFlow<UntakenCall?>(null)

    /** The services of the community the running call is in, otherwise of the one on screen. */
    val services: CallServices get() = run?.services ?: shownServices()

    /**
     * Calls one member, or all the members of a group. Nothing happens when a call is already
     * going.
     */
    fun startCall(memberKeys: List<ByteArray>, video: Boolean) {
        if (memberKeys.isEmpty()) return
        val services = shownServices()
        scope.launch {
            deciding.withLock {
                failed.value = false
                if (run == null) dial(services, memberKeys, video)
            }
        }
    }

    /** Calls one more member into the running call. */
    fun addToCall(memberKey: ByteArray) {
        scope.launch {
            deciding.withLock {
                run?.let { joins.connect(it, memberKey, CallRole.Caller) }
            }
        }
    }

    /**
     * Takes a received item of kind call, with the services of the community it came from. It
     * returns once the step has had its effect, such as the phone ringing, so that a wake-up
     * does not end before that.
     */
    suspend fun onCallContent(item: ChatItem, from: CallServices) {
        val step = readCallContent(item.content) ?: return
        traceCall(step.callId, "received " + stepName(step.signal))
        scope.launch { deciding.withLock { route(item, step, from) } }.join()
    }

    /** Answers the ringing call. [cameraAllowed] is false when the camera is not permitted. */
    fun answer(cameraAllowed: Boolean) {
        scope.launch {
            deciding.withLock {
                val ringing = run
                val session = ringing?.services?.session()
                if (ringing != null && session != null && active.value is CurrentCall.Ringing) {
                    ringer.stop()
                    notification.cancel()
                    ringing.answered = true
                    ringing.video = ringing.video && cameraAllowed
                    val engine = launcher.engineFor(ringing, session, ::ended)
                    ringing.engine = engine
                    val startedHere = ringing.starter == ringing.services.ownKey()?.toHexString()
                    active.value = CurrentCall.InCall(ringing.party, engine, startedHere)
                    engine.start()
                    engine.answer()
                }
            }
        }
    }

    /** Declines the ringing call. */
    fun decline() {
        scope.launch {
            deciding.withLock {
                run?.declined = true
                run?.let { endRinging(it) }
            }
        }
    }

    /** Declines the ringing call and writes the caller [reply] in the chat with them. */
    fun declineWith(reply: String) {
        scope.launch {
            deciding.withLock {
                val ringing = run
                if (ringing != null && active.value is CurrentCall.Ringing) {
                    ringing.declined = true
                    endRinging(ringing)
                    ringing.services.sendText(ringing.party.key, reply)
                }
            }
        }
    }

    private suspend fun dial(services: CallServices, memberKeys: List<ByteArray>, video: Boolean) {
        val session = checkNotNull(services.session()) { "no community session" }
        val memberKey = memberKeys.first()
        val party = CallPerson(memberKey, services.nameOf(memberKey))
        val link = CallLink(newCallId(), memberKey, services.chatWith(memberKey))
        val signalling = MessagingSignalling(session.messenger, link)
        val outgoing = CallRun(services, signalling, party, CallWay.Outgoing, video)
        outgoing.starter = services.ownKey()?.toHexString()
        run = outgoing
        val engine = launcher.engineFor(outgoing, session, ::ended)
        outgoing.engine = engine
        active.value = CurrentCall.InCall(party, engine, startedHere = true)
        untaken.value = null
        engine.start()
        for (other in memberKeys.drop(1)) joins.connect(outgoing, other, CallRole.Caller)
    }

    private suspend fun route(item: ChatItem, step: CallContent, from: CallServices) {
        val held = run
        val senderKey = item.senderKey
        val isOffer = step.signal is SignalMessage.Offer
        // Not the sender's time: the clocks of two phones can be minutes apart.
        val fresh = System.currentTimeMillis() - item.receivedAtMillis < RING_MILLIS
        if (held != null && held.callId == step.callId) {
            held.note(step.signal)
            joins.welcome(held, senderKey, step.signal)
            held.signallingFor(senderKey.toHexString())?.onCallContent(senderKey, item.content)
            val leaves = setOf(SignalMessage.HangUp, SignalMessage.EndForEveryone)
            if (step.signal in leaves) {
                // The caller gave up before the person answered: missed, and nothing is sent.
                held.cancelledByCaller = true
                endRinging(held)
            }
        } else if (isOffer && fresh && held == null) {
            ring(item, step, from)
        } else if (isOffer && fresh) {
            launcher.replyBusy(from, senderKey, step.callId)
        }
    }

    private suspend fun ring(item: ChatItem, step: CallContent, services: CallServices) {
        val senderKey = item.senderKey
        val session = checkNotNull(services.session()) { "no community session" }
        val callerKnown = services.hasChatWith(senderKey)
        val party = CallPerson(senderKey, services.nameOf(senderKey))
        val link = CallLink(step.callId, senderKey, services.chatWith(senderKey))
        val offer = step.signal as SignalMessage.Offer
        val video = offer.sdp.contains("m=video")
        val others = offer.with.map { services.nameOf(it.hexToByteArray()) }
        val signalling = MessagingSignalling(session.messenger, link)
        val incoming = CallRun(services, signalling, party, CallWay.Incoming, video)
        incoming.starter = offer.starter ?: senderKey.toHexString()
        signalling.onCallContent(senderKey, item.content)
        run = incoming
        val ringing = CurrentCall.Ringing(step.callId, party, video, others)
        active.value = ringing
        untaken.value = null
        CallService.onHangUpRequested = ::decline
        // On screen, the app's own ringing screen shows; a notification would cover it.
        if (!services.appOnScreen()) notification.show(ringing)
        ringer.start(services.settings(), LocalTime.now(), callerKnown)
        scope.launch { signalling.send(SignalMessage.Ringing) }
        scope.launch {
            delay(RING_MILLIS)
            deciding.withLock { endRinging(incoming) }
        }
    }

    private suspend fun endRinging(ringing: CallRun) {
        if (run !== ringing || active.value !is CurrentCall.Ringing) return
        ringer.stop()
        notification.cancel()
        CallService.onHangUpRequested = null
        run = null
        active.value = null
        launcher.record(ringing)
        if (!ringing.cancelledByCaller) ringing.signalling.send(SignalMessage.Decline)
    }

    private fun ended(finished: CallRun) {
        scope.launch {
            deciding.withLock {
                if (run === finished) {
                    untaken.value = untakenCall(finished)
                    run = null
                    active.value = null
                }
            }
        }
    }
}
