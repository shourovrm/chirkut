package app.chirkut.call

/**
 * Brings people into the call the center holds: calls one more person in, answers someone who
 * meets this phone inside the call, and meets the people a Members step names.
 */
class CallJoins(private val services: CallServices) {
    /** Opens the connection with one more person in the call of [run]. */
    suspend fun connect(run: CallRun, memberKey: ByteArray, role: CallRole) {
        val engine = run.engine ?: return
        val session = checkNotNull(services.session()) { "no community session" }
        val person = CallPerson(memberKey, services.nameOf(memberKey))
        val link = CallLink(run.link.callId, memberKey, services.chatWith(memberKey))
        val signalling = MessagingSignalling(session.messenger, link)
        run.others[memberKey.toHexString()] = signalling
        val with = engine.state.value.others.map { it.key }
        engine.addPeer(PeerLink(person, signalling, role, with))
    }

    /**
     * Takes a step of the running call before it is handed on. Someone not met yet who offers
     * is another member meeting this phone, and is answered without ringing.
     */
    suspend fun welcome(run: CallRun, senderKey: ByteArray, signal: SignalMessage) {
        val engine = run.engine ?: return
        val known = run.signallingFor(senderKey.toHexString()) != null
        if (!known && signal is SignalMessage.Offer && engine.state.value.roomForMore) {
            connect(run, senderKey, CallRole.Answerer)
        }
        if (signal is SignalMessage.Members) meet(run, engine, signal.keys)
    }

    private suspend fun meet(run: CallRun, engine: CallEngine, keys: List<String>) {
        val own = services.ownKey()?.toHexString() ?: return
        for (key in keys) {
            if (offersTo(own, key, engine.state.value)) {
                connect(run, key.hexToByteArray(), CallRole.Caller)
            }
        }
    }
}

// Of two people who have not met, the one with the lower key offers, so they never both do.
private fun offersTo(own: String, key: String, state: CallState): Boolean {
    if (key <= own) return false
    val met = state.others.any { it.key == key }
    return !met && state.roomForMore
}
