package app.chirkut.call

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.RTCStatsReport
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription

// WebRTC reports every result through a callback; these turn each one into a suspend call.

suspend fun PeerConnection.awaitOffer(): SessionDescription =
    suspendCancellableCoroutine { result ->
        createOffer(CreateObserver(result), MediaConstraints())
    }

suspend fun PeerConnection.awaitAnswer(): SessionDescription =
    suspendCancellableCoroutine { result ->
        createAnswer(CreateObserver(result), MediaConstraints())
    }

suspend fun PeerConnection.awaitLocalDescription(description: SessionDescription) =
    suspendCancellableCoroutine { result ->
        setLocalDescription(SetObserver(result), description)
    }

suspend fun PeerConnection.awaitRemoteDescription(description: SessionDescription) =
    suspendCancellableCoroutine { result ->
        setRemoteDescription(SetObserver(result), description)
    }

suspend fun PeerConnection.awaitStats(): RTCStatsReport =
    suspendCancellableCoroutine { result -> getStats { report -> result.resume(report) } }

private class CreateObserver(
    private val result: CancellableContinuation<SessionDescription>
) : SdpObserver {
    override fun onCreateSuccess(description: SessionDescription) = result.resume(description)

    override fun onCreateFailure(reason: String?) =
        result.resumeWithException(IllegalStateException("Could not create a description: $reason"))

    override fun onSetSuccess() = Unit

    override fun onSetFailure(reason: String?) = Unit
}

private class SetObserver(private val result: CancellableContinuation<Unit>) : SdpObserver {
    override fun onCreateSuccess(description: SessionDescription) = Unit

    override fun onCreateFailure(reason: String?) = Unit

    override fun onSetSuccess() = result.resume(Unit)

    override fun onSetFailure(reason: String?) =
        result.resumeWithException(IllegalStateException("Could not set a description: $reason"))
}
