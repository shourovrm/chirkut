package app.chirkut.call

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import org.webrtc.VideoTrack

/**
 * The connections of one call, by the other person's hex key, with the work that serves each,
 * and our own picture, which goes to each person with the upload shared out between them.
 */
class CallPeers(media: CallMedia) {
    private val connections = ConcurrentHashMap<String, CallPeer>()
    private val work = ConcurrentHashMap<String, Job>()
    private val camera = LocalVideo(media)
    private var pictureQuality: VideoQuality? = null

    /** Our own picture, while we send one. */
    val ownPicture: StateFlow<VideoTrack?> get() = camera.track

    val all: Collection<CallPeer> get() = connections.values

    operator fun get(key: String): CallPeer? = connections[key]

    fun add(key: String, peer: CallPeer, serving: Job) {
        connections[key] = peer
        work[key] = serving
        refitPictures()
    }

    /** Closes the connection with one person who has left. */
    fun drop(key: String) {
        work.remove(key)?.cancel()
        connections.remove(key)?.close()
        refitPictures()
    }

    /** Closes every connection and lets the camera go, once the call is over. */
    fun dropAll() {
        for (key in connections.keys.toList()) drop(key)
        camera.release()
    }

    /** Starts the camera and sends its picture to everyone. Throws without a camera. */
    fun startPicture(quality: VideoQuality) {
        val picture = camera.start(quality)
        pictureQuality = quality
        for (peer in connections.values) peer.sent.sendVideo(picture, pictureBitrate())
    }

    fun stopPicture() {
        for (peer in connections.values) peer.sent.stopVideo()
        camera.release()
        pictureQuality = null
    }

    fun switchCamera() = camera.switchCamera()

    /** What each person may get of our picture: the whole allowance, shared out. */
    fun pictureBitrate(): Int {
        val most = pictureQuality?.maxBitrate ?: return 0
        return most / connections.size.coerceAtLeast(1)
    }

    /**
     * Tells each person in [connected] whom else this phone is connected with, so a person
     * added by one member meets all the others too.
     */
    suspend fun introduce(connected: List<String>) {
        if (connected.size < 2) return
        for (key in connected) connections[key]?.send(SignalMessage.Members(connected))
    }

    private fun refitPictures() {
        val bitrate = pictureBitrate()
        for (peer in connections.values) peer.sent.limitVideo(bitrate)
    }
}
