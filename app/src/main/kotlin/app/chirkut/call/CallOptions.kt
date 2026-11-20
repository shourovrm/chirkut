package app.chirkut.call

import app.chirkut.settings.LowData

enum class CallRole { Caller, Callee }

/** One relay address of the community: where a call goes when two phones cannot meet directly. */
data class RelayAddress(val host: String, val username: String, val password: String)

/** Everything about one call that the person's settings and the community decide. */
data class CallOptions(
    val role: CallRole,
    val lowData: LowData,
    val hideInternetAddress: Boolean,
    val relays: List<RelayAddress> = emptyList(),
    val video: Boolean = false
)
