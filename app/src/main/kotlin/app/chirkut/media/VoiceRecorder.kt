package app.chirkut.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.IOException

private const val TAG = "VoiceRecorder"
private const val VOICE_FILE_NAME = "voice.m4a"
private const val MILLIS_PER_SECOND = 1000L
private const val BAR_COUNT = 26
private const val MIN_BAR = 0.1f

// The largest value MediaRecorder.getMaxAmplitude reports.
private const val LOUDEST_AMPLITUDE = 32_767f

/** A finished voice note: the .m4a file, its length and the heights of its waveform bars. */
data class RecordedVoice(val file: File, val seconds: Int, val bars: List<Float>)

/** One stretch of recording, from a start or a Go on to the next pause. */
private class Take(val recorder: MediaRecorder, val file: File, val startedAt: Long)

/**
 * Records one voice note at a time with the microphone. A note can be paused, listened to
 * while paused, and recorded on; each stretch is joined to what came before when it ends.
 * Needs the microphone permission.
 */
class VoiceRecorder {
    /** True while a note is open, recording or paused. */
    var recording by mutableStateOf(false)
        private set
    var paused by mutableStateOf(false)
        private set
    var seconds by mutableIntStateOf(0)
        private set

    /** What was recorded up to the pause, as one file, to listen to. Null while recording. */
    var kept by mutableStateOf<File?>(null)
        private set
    private var keptMillis = 0L
    private var take: Take? = null
    private val levels = mutableStateListOf<Int>()

    /** Starts a new note. False when the microphone cannot be used, for example in a call. */
    fun start(context: Context): Boolean {
        kept = null
        keptMillis = 0L
        levels.clear()
        seconds = 0
        return record(context)
    }

    /** Records on after a pause. False when the microphone cannot be used. */
    fun goOn(context: Context): Boolean = record(context)

    /** Called a few times a second while recording: updates the time and the waveform. */
    fun sample() {
        val current = take ?: return
        val recordedMillis = keptMillis + SystemClock.elapsedRealtime() - current.startedAt
        seconds = (recordedMillis / MILLIS_PER_SECOND).toInt()
        levels += current.recorder.maxAmplitude
    }

    /** The loudness of the last moments while recording, newest last, for the live waveform. */
    fun recentBars(count: Int): List<Float> =
        levels.takeLast(count).map { maxOf(it.toFloat() / LOUDEST_AMPLITUDE, MIN_BAR) }

    /** The waveform of the whole note so far. */
    fun bars(): List<Float> = toBars(levels)

    /** Ends the stretch being recorded and joins it to the note. Throws IOException. */
    suspend fun pause(context: Context) {
        val current = take ?: return
        take = null
        keptMillis += SystemClock.elapsedRealtime() - current.startedAt
        paused = true
        if (!stop(current.recorder)) {
            current.file.delete()
            return
        }
        kept = joined(context, kept, current.file)
    }

    /** Ends the note and hands it over. Null when it held no sound. Throws IOException. */
    suspend fun finish(context: Context): RecordedVoice? {
        pause(context)
        val file = kept
        val voice = file?.let { RecordedVoice(it, seconds, toBars(levels)) }
        close()
        return voice
    }

    /** Stops and throws the note away. */
    fun cancel() {
        take?.let {
            it.recorder.release()
            it.file.delete()
        }
        take = null
        kept?.delete()
        close()
    }

    private fun record(context: Context): Boolean {
        val file = newAttachmentFile(context, VOICE_FILE_NAME)
        val recorder = newMediaRecorder(context)
        val started = try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setOutputFile(file)
            recorder.prepare()
            recorder.start()
            true
        } catch (e: IOException) {
            giveUp(recorder, e)
        } catch (e: IllegalStateException) {
            giveUp(recorder, e)
        }
        if (!started) return false
        take = Take(recorder, file, SystemClock.elapsedRealtime())
        recording = true
        paused = false
        return true
    }

    private fun close() {
        kept = null
        recording = false
        paused = false
    }
}

// MediaRecorder.stop throws a plain RuntimeException when it is stopped before any sound
// arrived; no narrower type exists for it.
private fun stop(recorder: MediaRecorder): Boolean = try {
    recorder.stop()
    true
} catch (expectedWhenSilent: RuntimeException) {
    Log.w(TAG, "a stretch of the voice note held no sound", expectedWhenSilent)
    false
} finally {
    recorder.release()
}

private fun giveUp(recorder: MediaRecorder, cause: Exception): Boolean {
    Log.w(TAG, "cannot record", cause)
    recorder.release()
    return false
}

// The note so far followed by the new stretch, as one file; the two parts are removed.
private suspend fun joined(context: Context, before: File?, part: File): File {
    if (before == null) return part
    val output = newAttachmentFile(context, VOICE_FILE_NAME)
    context.joinVoice(listOf(before, part), output)
    before.delete()
    part.delete()
    return output
}

private fun newMediaRecorder(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
    } else {
        MediaRecorder()
    }

// Spreads the loudness readings over a fixed number of bars, the loudest filling the full height.
private fun toBars(levels: List<Int>): List<Float> {
    if (levels.isEmpty()) return List(BAR_COUNT) { MIN_BAR }
    val loudest = maxOf(levels.max(), 1)
    return List(BAR_COUNT) { bar ->
        maxOf(levels[bar * levels.size / BAR_COUNT].toFloat() / loudest, MIN_BAR)
    }
}
