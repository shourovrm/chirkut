package app.chirkut.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Log
import app.chirkut.R

private const val TAG = "CallTones"

/**
 * What the caller hears until the call is answered: one tone while the other phone is being
 * reached and another once it rings. They follow the call's earpiece, speaker or headset.
 */
class CallTones(private val context: Context) {
    private var player: MediaPlayer? = null
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** Plays the tone of [phase], if it has one, in place of the one before. */
    @Synchronized
    fun play(phase: CallPhase) {
        stop()
        val tone = when (phase) {
            CallPhase.Calling -> R.raw.call_calling
            CallPhase.Ringing -> R.raw.call_ringing
            else -> return
        }
        val created =
            MediaPlayer.create(context, tone, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
        if (created == null) {
            Log.w(TAG, "The tone of a call could not be played; the call goes on without it")
            return
        }
        created.isLooping = true
        created.start()
        player = created
    }

    @Synchronized
    fun stop() {
        player?.release()
        player = null
    }
}
