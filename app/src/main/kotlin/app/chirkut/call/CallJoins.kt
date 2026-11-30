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
        engine.addPeer(PeerLink(person, signalling, role, with, run.starter))
    }

    /**
     * Takes a step of the running call before it is handed on. Someone not met yet who offers
     * is another member meeting this phone, and is answered without ringing.
     */
    suspend fun welcome(run: CallRun, senderKey: ByteArray, signal: SignalMessage) {
        val engine = run.engine ?: return
        val known = run.signallingFor(senderKey.toHexString()) != null
        if (!known && signal is SignalMessage.Offer) {
            connect(run, senderKey, CallRole.Answerer)
        }
        if (signal is SignalMessage.Members) meet(run, engine, signal.keys)
        // This phone then tells the others too, in case the starter's step did not reach them.
        val fromStarter = senderKey.toHexString() == run.starter
        if (signal == SignalMessage.EndForEveryone && fromStarter) engine.hangUp()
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
    return state.others.none { it.key == key }
}
