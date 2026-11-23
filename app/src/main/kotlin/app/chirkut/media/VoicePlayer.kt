package app.chirkut.media

import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException

private const val TAG = "VoicePlayer"
private const val SECONDS_PER_MINUTE = 60
private const val MILLIS_PER_SECOND = 1000

/** Plays one voice note at a time. file is the note that is loaded, playing or paused. */
class VoicePlayer {
    var file by mutableStateOf<File?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(0f)
        private set

    /** How far the loaded note has played, in whole seconds. */
    var playedSeconds by mutableIntStateOf(0)
        private set
    private var player: MediaPlayer? = null

    fun isPlaying(target: File?): Boolean = playing && file == target

    fun progressOf(target: File?): Float = if (file == target) progress else 0f

    /** Starts the note, pauses it when it is playing, or carries on when it is paused. */
    fun toggle(target: File) {
        if (file != target) {
            stop()
            begin(target)
            return
        }
        if (playing) pause() else resume()
    }

    /** Reads how far the note has played. Call it a few times a second while playing. */
    fun refresh() {
        val current = player ?: return
        if (current.duration > 0) progress = current.currentPosition / current.duration.toFloat()
        playedSeconds = current.currentPosition / MILLIS_PER_SECOND
    }

    /** Jumps to [fraction] of the note, 0 being the start; a note not loaded starts playing. */
    fun seek(target: File, fraction: Float) {
        if (file != target) {
            stop()
            begin(target)
        }
        val current = player ?: return
        current.seekTo((current.duration * fraction).toInt())
        refresh()
    }

    fun stop() {
        player?.release()
        player = null
        file = null
        playing = false
        progress = 0f
        playedSeconds = 0
    }

    private fun begin(target: File) {
        val created = MediaPlayer()
        try {
            created.setDataSource(target.path)
            created.setOnCompletionListener { stop() }
            created.prepare()
            created.start()
        } catch (e: IOException) {
            Log.w(TAG, "cannot play $target", e)
            created.release()
            return
        }
        player = created
        file = target
        playing = true
    }

    private fun pause() {
        player?.pause()
        playing = false
    }

    private fun resume() {
        player?.start()
        playing = true
    }
}

/** The length of a voice note as 0:42. */
fun formatDuration(seconds: Int): String =
    "%d:%02d".format(seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)
