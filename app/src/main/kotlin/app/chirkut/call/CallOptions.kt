package app.chirkut.call

import app.chirkut.settings.LowData

/**
 * Who offers first on the connection with one person. The Caller offers; the Callee's phone
 * rings first; the Answerer answers at once, because both are in the same call already.
 */
enum class CallRole { Caller, Callee, Answerer }

/** One relay address of the community: where a call goes when two phones cannot meet directly. */
data class RelayAddress(val url: String, val username: String, val password: String)

/** Everything about one call that the person's settings and the community decide. */
data class CallOptions(
    val lowData: LowData,
    val hideInternetAddress: Boolean,
    val relays: List<RelayAddress> = emptyList(),
    val video: Boolean = false
)

/**
 * The connection with one person: who they are, the way their steps travel, who offers first,
 * the hex keys of the others in the call when the connection begins, and the hex key of
 * whoever started the call, or null when the one who offers did.
 */
class PeerLink(
    val person: CallPerson,
    val signalling: CallSignalling,
    val role: CallRole,
    val with: List<String> = emptyList(),
    val starter: String? = null
)
