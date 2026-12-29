package app.chirkut.ui.call

import android.content.Context
import app.chirkut.call.AudioRoute
import app.chirkut.call.CallPerson
import app.chirkut.call.CallPhase
import app.chirkut.call.CallSound
import app.chirkut.messaging.toHex
import app.chirkut.ui.conversation.colorIndexOf
import org.webrtc.EglBase
import org.webrtc.VideoTrack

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
    colorIndex = colorIndexOf(key.toHex()),
    memberKey = key
)

/**
 * A picture to draw. [own] is true for our own picture, which is drawn above the other one.
 * [mirrored] is true for our front camera, where people expect to see themselves as in a mirror.
 */
class VideoFeed(
    val track: VideoTrack?,
    val egl: EglBase.Context,
    val own: Boolean = false,
    val mirrored: Boolean = false
)

/** What a person in a call does with their microphone. */
class Voice(val muted: Boolean, val speaking: Boolean)

/** One other person on a call screen: who, how the connection to them stands, their picture. */
class OnCall(val party: CallParty, val phase: CallPhase, val feed: VideoFeed?, val voice: Voice)

data class CallSwitches(
    val muted: Boolean = false,
    val sound: CallSound = CallSound(AudioRoute.Earpiece)
)

/**
 * What a call screen shows: the running time as text, whether low data is on, how the call
 * stands, the Mute switch and where the sound goes, the others in the call with their pictures,
 * our own picture, and whether the connection is weak. The defaults are those of a voice call
 * in progress.
 */
data class CallStatus(
    val elapsed: String,
    val lowData: Boolean,
    val phase: CallPhase = CallPhase.Connected,
    val switches: CallSwitches = CallSwitches(),
    val people: List<OnCall> = emptyList(),
    val own: VideoFeed? = null,
    val weak: Boolean = false
)

data class CallActions(
    val onEnd: () -> Unit,
    val onVideo: () -> Unit,
    // Goes back to the chats while the call goes on.
    val onLeaveScreen: () -> Unit,
    // Null while our camera is off.
    val onSwitchCamera: (() -> Unit)? = null,
    val onMute: (Boolean) -> Unit = {},
    val onSound: (AudioRoute) -> Unit = {},
    val onVoiceOnly: () -> Unit = {},
    val onAdd: () -> Unit = {},
    // Null unless this person may end the call for everyone.
    val onEndForEveryone: (() -> Unit)? = null
)

/** The camera switch of an incoming video call: on, unless turned off before answering. */
class IncomingCamera(val on: Boolean, val onChange: (Boolean) -> Unit)

/**
 * Decline and Answer. [camera] is there only where the camera can be chosen before answering,
 * and [onReply], which declines with a message, only where one can be sent.
 */
data class IncomingActions(
    val onDecline: () -> Unit,
    val onAnswer: () -> Unit,
    val camera: IncomingCamera? = null,
    val onReply: ((String) -> Unit)? = null
)
