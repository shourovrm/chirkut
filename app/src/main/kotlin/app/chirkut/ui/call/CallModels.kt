package app.chirkut.ui.call

import app.chirkut.call.CallPerson
import app.chirkut.call.CallPhase
import org.webrtc.EglBase
import org.webrtc.VideoTrack

private const val BYTE_MASK = 0xFF

/** The person on the other end of a call. */
/** [memberKey] finds the person's photo; it is empty where there is no member behind a call. */
data class CallParty(
    val name: String,
    val initials: String,
    val colorIndex: Int,
    val memberKey: ByteArray = ByteArray(0)
)

/** A member of the community as a call screen shows them. */
fun CallPerson.toParty() = CallParty(
    name = name,
    initials = name.trim().take(1).uppercase(),
    colorIndex = (key.firstOrNull()?.toInt() ?: 0) and BYTE_MASK,
    memberKey = key
)

/** A picture to draw. [own] is true for our own picture: mirrored, and above the other one. */
class VideoFeed(val track: VideoTrack?, val egl: EglBase.Context, val own: Boolean = false)

class VideoFeeds(val remote: VideoFeed, val local: VideoFeed)

data class CallSwitches(val muted: Boolean = false, val speaker: Boolean = false)

/**
 * What a call screen shows: the running time as text, whether low data is on, how the call
 * stands, the Mute and Speaker switches and, in a video call, the pictures. The defaults are
 * those of a voice call in progress.
 */
data class CallStatus(
    val elapsed: String,
    val lowData: Boolean,
    val phase: CallPhase = CallPhase.Connected,
    val switches: CallSwitches = CallSwitches(),
    val feeds: VideoFeeds? = null
)

data class CallActions(
    val onEnd: () -> Unit,
    val onVideo: () -> Unit,
    val onSwitchCamera: () -> Unit = {},
    val onMute: (Boolean) -> Unit = {},
    val onSpeaker: (Boolean) -> Unit = {}
)

/** The camera switch of an incoming video call: on, unless turned off before answering. */
class IncomingCamera(val on: Boolean, val onChange: (Boolean) -> Unit)

/** Decline and Answer; [camera] is there only where the camera can be chosen before answering. */
data class IncomingActions(
    val onDecline: () -> Unit,
    val onAnswer: () -> Unit,
    val camera: IncomingCamera? = null
)
