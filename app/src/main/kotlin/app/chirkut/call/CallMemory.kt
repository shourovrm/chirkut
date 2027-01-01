package app.chirkut.call

/** What this phone knows of a call: nothing yet, a step of it came before, or it ended here. */
enum class CallPast { New, Met, Over }

/**
 * The calls of this run of the app, by their ids, so that an offer sent again during a call, or
 * by another member of a group call, is not taken for a missed call. One let go before the app
 * restarted cannot be told apart from a new one: that would need stored ids, and the mailbox
 * rarely hands out an old offer a second time.
 */
class CallMemory {
    private val met = mutableSetOf<String>()
    private val over = mutableSetOf<String>()

    /** What came before of this call, which counts as met from now on. */
    fun meet(callId: String): CallPast {
        if (callId in over) return CallPast.Over
        return if (met.add(callId)) CallPast.New else CallPast.Met
    }

    /**
     * Notes that a call with one person has ended here. Nobody is called back into such a call,
     * so an offer in it comes from a phone that has not heard the goodbye yet and is trying to
     * connect again. It must not ring. In a call with several people, an offer can also add
     * someone back.
     */
    fun close(callId: String) {
        over.add(callId)
    }
}
