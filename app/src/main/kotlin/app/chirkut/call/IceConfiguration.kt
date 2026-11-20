package app.chirkut.call

import org.webrtc.PeerConnection

private const val STANDARD_PORT = 3478

// Restrictive networks often let only encrypted traffic on port 443 through.
private const val RESTRICTIVE_PORT = 443

private fun RelayAddress.iceServer(): PeerConnection.IceServer {
    val addresses = listOf(
        "stun:$host:$STANDARD_PORT",
        "turn:$host:$STANDARD_PORT?transport=udp",
        "turns:$host:$RESTRICTIVE_PORT?transport=tcp"
    )
    return PeerConnection.IceServer.builder(addresses)
        .setUsername(username)
        .setPassword(password)
        .createIceServer()
}

/** How a phone looks for a route to the other phone, and keeps looking while the call runs. */
fun iceConfiguration(options: CallOptions): PeerConnection.RTCConfiguration {
    val configuration = PeerConnection.RTCConfiguration(options.relays.map { it.iceServer() })
    configuration.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
    // Gathering never stops, so a new route is ready when Wi-Fi gives way to mobile data.
    configuration.continualGatheringPolicy =
        PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
    // Hide my internet address: only relayed routes, so the other phone never sees ours.
    configuration.iceTransportsType = if (options.hideInternetAddress) {
        PeerConnection.IceTransportsType.RELAY
    } else {
        PeerConnection.IceTransportsType.ALL
    }
    return configuration
}
