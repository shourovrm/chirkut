package app.chirkut.call

import org.webrtc.PeerConnection

// The community server hands out complete addresses (stun:, turn: and turns: on port 443
// for restrictive networks), each with the short-lived name and password it needs.
private fun RelayAddress.iceServer(): PeerConnection.IceServer {
    val builder = PeerConnection.IceServer.builder(url)
    if (username.isNotEmpty()) builder.setUsername(username).setPassword(password)
    return builder.createIceServer()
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
