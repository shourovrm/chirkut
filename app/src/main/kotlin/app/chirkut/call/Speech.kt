package app.chirkut.call

import kotlin.math.sqrt
import org.webrtc.RTCStatsReport

// Speech is well above this share of the loudest sound, and the noise of a quiet room below it.
private const val SPEECH_LEVEL = 0.02

/** The sound heard from one person since the call began: its energy, and how long it lasted. */
data class HeardSound(val energy: Double, val seconds: Double)

/** Whether the sound between two moments was loud enough to be speech. */
fun isSpeech(before: HeardSound, now: HeardSound): Boolean {
    val seconds = now.seconds - before.seconds
    val energy = now.energy - before.energy
    if (seconds <= 0.0 || energy <= 0.0) return false
    return sqrt(energy / seconds) > SPEECH_LEVEL
}

/** Tells from each round of reports who spoke since the round before. */
class SpeechMeter {
    private var heard = emptyMap<String, HeardSound>()

    /** The hex keys of those who spoke. [reports] holds one report for each hex key. */
    fun speakersIn(reports: Map<String, RTCStatsReport>): Set<String> {
        val before = heard
        heard = reports.mapValues { it.value.heardSound() }
        return heard.filter { (key, now) -> before[key]?.let { isSpeech(it, now) } == true }.keys
    }
}
