package app.chirkut.call

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.receiveAsFlow

/** Joins two ends inside one phone: what the caller sends, the callee receives, and back. */
class LoopbackSignalling {
    private val towardsCallee = Channel<SignalMessage>(Channel.UNLIMITED)
    private val towardsCaller = Channel<SignalMessage>(Channel.UNLIMITED)

    val caller: CallSignalling = LoopbackEnd(towardsCallee, towardsCaller)
    val callee: CallSignalling = LoopbackEnd(towardsCaller, towardsCallee)
}

private class LoopbackEnd(
    private val outgoing: SendChannel<SignalMessage>,
    arriving: ReceiveChannel<SignalMessage>
) : CallSignalling {
    override val incoming = arriving.receiveAsFlow()

    override suspend fun send(message: SignalMessage) = outgoing.send(message)
}
