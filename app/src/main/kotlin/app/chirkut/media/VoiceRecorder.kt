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

private class Take(val recorder: MediaRecorder, val file: File, val startedAt: Long)

/** Records one voice note at a time with the microphone. Needs the microphone permission. */
class VoiceRecorder {
    var recording by mutableStateOf(false)
        private set
    var seconds by mutableIntStateOf(0)
        private set
    private var take: Take? = null
    private val levels = mutableStateListOf<Int>()

    /** The loudness of the last moments while recording, newest last, for the live waveform. */
    fun recentBars(count: Int): List<Float> =
        levels.takeLast(count).map { maxOf(it.toFloat() / LOUDEST_AMPLITUDE, MIN_BAR) }

    /** False when the microphone cannot be used, for example during a call. */
    fun start(context: Context): Boolean {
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
        levels.clear()
        seconds = 0
        recording = true
        return true
    }

    /** Called a few times a second while recording: updates the time and the waveform. */
    fun sample() {
        val current = take ?: return
        seconds = secondsSince(current.startedAt)
        levels += current.recorder.maxAmplitude
    }

    /** Stops and keeps the note. Null when nothing is being recorded or it held no sound. */
    fun finish(): RecordedVoice? {
        val current = take ?: return null
        take = null
        recording = false
        val length = secondsSince(current.startedAt)
        val hasSound = stop(current.recorder)
        if (!hasSound) current.file.delete()
        return if (hasSound) RecordedVoice(current.file, length, toBars(levels)) else null
    }

    // MediaRecorder.stop throws a plain RuntimeException when it is stopped before any sound
    // arrived; no narrower type exists for it.
    private fun stop(recorder: MediaRecorder): Boolean = try {
        recorder.stop()
        true
    } catch (expectedWhenSilent: RuntimeException) {
        Log.w(TAG, "the voice note held no sound", expectedWhenSilent)
        false
    } finally {
        recorder.release()
    }

    /** Stops and throws the note away. */
    fun cancel() {
        val current = take ?: return
        take = null
        recording = false
        current.recorder.release()
        current.file.delete()
    }

    private fun giveUp(recorder: MediaRecorder, cause: Exception): Boolean {
        Log.w(TAG, "cannot record", cause)
        recorder.release()
        return false
    }
}

private fun newMediaRecorder(context: Context): MediaRecorder =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
    } else {
        MediaRecorder()
    }

private fun secondsSince(start: Long): Int =
    ((SystemClock.elapsedRealtime() - start) / MILLIS_PER_SECOND).toInt()

// Spreads the loudness readings over a fixed number of bars, the loudest filling the full height.
private fun toBars(levels: List<Int>): List<Float> {
    if (levels.isEmpty()) return List(BAR_COUNT) { MIN_BAR }
    val loudest = maxOf(levels.max(), 1)
    return List(BAR_COUNT) { bar ->
        maxOf(levels[bar * levels.size / BAR_COUNT].toFloat() / loudest, MIN_BAR)
    }
}
