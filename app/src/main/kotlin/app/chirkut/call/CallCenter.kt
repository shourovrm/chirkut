package app.chirkut.call

import android.content.Context
import android.util.Log
import app.chirkut.storage.CallHistoryDao
import app.chirkut.storage.CallHistoryEntry
import app.chirkut.storage.CallWay
import java.time.LocalTime
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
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
 */
class CallCenter(
    context: Context,
    private val services: CallServices,
    private val historyDao: CallHistoryDao,
    onReport: (CallQualityReport) -> Unit
) {
    private val appContext = context.applicationContext
    private val launcher = CallLauncher(appContext, services, historyDao, onReport)
    private val ringer = CallRinger(appContext)
    private val notification = IncomingCallNotification(appContext)
    private val deciding = Mutex()
    private val active = MutableStateFlow<CurrentCall?>(null)
    private val failed = MutableStateFlow(false)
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

    /** The calls of the past, newest first. */
    val history: Flow<List<CallHistoryEntry>> = historyDao.observeAll()

    suspend fun people(): List<CallPerson> = services.people()

    /** Calls a member. Nothing happens when a call is already going. */
    fun startCall(memberKey: ByteArray, video: Boolean) {
        scope.launch {
            deciding.withLock {
                failed.value = false
                if (run == null) dial(memberKey, video)
            }
        }
    }

    /** The main session calls this with each received item of kind call. */
    fun onCallContent(senderKey: ByteArray, content: ByteArray) {
        val step = readCallContent(content) ?: return
        scope.launch { deciding.withLock { route(senderKey, content, step) } }
    }

    /** Answers the ringing call. [cameraAllowed] is false when the camera is not permitted. */
    fun answer(cameraAllowed: Boolean) {
        scope.launch {
            deciding.withLock {
                val ringing = run
                val session = services.session()
                if (ringing != null && session != null && active.value is CurrentCall.Ringing) {
                    ringer.stop()
                    notification.cancel()
                    ringing.answered = true
                    ringing.video = ringing.video && cameraAllowed
                    val engine = launcher.engineFor(ringing, session, ::ended)
                    active.value = CurrentCall.InCall(ringing.party, engine)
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

    private suspend fun dial(memberKey: ByteArray, video: Boolean) {
        val session = checkNotNull(services.session()) { "no community session" }
        val party = CallPerson(memberKey, services.nameOf(memberKey))
        val link = CallLink(newCallId(), memberKey, services.chatWith(memberKey))
        val signalling = MessagingSignalling(session.messenger, link)
        val outgoing = CallRun(link, signalling, party, CallWay.Outgoing, video)
        run = outgoing
        val engine = launcher.engineFor(outgoing, session, ::ended)
        active.value = CurrentCall.InCall(party, engine)
        engine.start()
        // A call nobody answers stops ringing at the same time as it would on their phone.
        scope.launch {
            delay(RING_MILLIS)
            if (engine.state.value.phase == CallPhase.Ringing) engine.hangUp()
        }
    }

    private suspend fun route(senderKey: ByteArray, raw: ByteArray, step: CallContent) {
        val held = run
        val isOffer = step.signal is SignalMessage.Offer
        val fresh = System.currentTimeMillis() - step.sentAtMillis < RING_MILLIS
        if (held != null && held.link.callId == step.callId) {
            held.signalling.onCallContent(senderKey, raw)
            if (step.signal == SignalMessage.HangUp) {
                // The caller gave up before the person answered: missed, and nothing is sent.
                held.cancelledByCaller = true
                endRinging(held)
            }
        } else if (isOffer && fresh && held == null) {
            ring(senderKey, raw, step)
        } else if (isOffer && fresh) {
            launcher.replyBusy(senderKey, step.callId)
        }
    }

    private suspend fun ring(senderKey: ByteArray, raw: ByteArray, step: CallContent) {
        val session = checkNotNull(services.session()) { "no community session" }
        val callerKnown = services.hasChatWith(senderKey)
        val party = CallPerson(senderKey, services.nameOf(senderKey))
        val link = CallLink(step.callId, senderKey, services.chatWith(senderKey))
        val video = (step.signal as SignalMessage.Offer).sdp.contains("m=video")
        val signalling = MessagingSignalling(session.messenger, link)
        val incoming = CallRun(link, signalling, party, CallWay.Incoming, video)
        signalling.onCallContent(senderKey, raw)
        run = incoming
        active.value = CurrentCall.Ringing(party, video)
        CallService.onHangUpRequested = ::decline
        // On screen, the app's own ringing screen shows; a notification would cover it.
        if (!services.appOnScreen()) notification.show(party, video)
        ringer.start(services.settings(), LocalTime.now(), callerKnown)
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
        CallService.stop(appContext)
        run = null
        active.value = null
        launcher.record(ringing)
        if (!ringing.cancelledByCaller) ringing.signalling.send(SignalMessage.Decline)
    }

    private fun ended(finished: CallRun) {
        scope.launch {
            deciding.withLock {
                if (run === finished) {
                    run = null
                    active.value = null
                }
            }
        }
    }
}
