package app.chirkut.call

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.StateFlow
import org.webrtc.VideoTrack

private const val TAG = "CallPictures"

/** The pictures of a running call, as the person turns them on and off. */
class CallPictures(
    private val peers: CallPeers,
    private val context: Context,
    private val quality: () -> VideoQuality
) {
    /** Our own picture, while we send one. */
    val own: StateFlow<VideoTrack?> get() = peers.ownPicture

    /** Whether our own picture comes from the front camera. */
    val fromFrontCamera: StateFlow<Boolean> get() = peers.fromFrontCamera

    /** Sends our picture to everyone; without a camera the call goes on with sound only. */
    fun start() {
        try {
            peers.startPicture(quality())
            // The camera may have been allowed only now, and the service has to say it uses it.
            CallService.update(context)
        } catch (failure: CameraUnavailableException) {
            Log.w(TAG, "The call goes on with sound only", failure)
        }
    }

    /** Stops sending our picture; the call goes on with sound only if nobody else sends one. */
    fun stop() = peers.stopPicture()

    /** Goes on with sound only, both ways, until our own picture is started again. */
    fun voiceOnly() {
        peers.stopPicture()
        for (peer in peers.all) peer.theirPicture.refuse()
    }

    fun switchCamera() = peers.switchCamera()
}
