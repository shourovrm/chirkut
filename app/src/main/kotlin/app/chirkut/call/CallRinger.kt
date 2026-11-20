package app.chirkut.call

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import app.chirkut.settings.AppSettings
import java.io.IOException
import java.time.LocalTime

private const val TAG = "CallRinger"
private const val BUZZ_MILLIS = 800L
private const val PAUSE_MILLIS = 800L
private const val REPEAT_FROM_START = 0

/** The sound and the vibration of an incoming call, following the saved settings. */
class CallRinger(private val context: Context) {
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private var player: MediaPlayer? = null

    fun start(settings: AppSettings, now: LocalTime, callerKnown: Boolean) {
        if (ringMode(settings, now, callerKnown) == RingMode.Silent) return
        playTone(settings.ringtone)
        if (settings.vibrate) {
            val pattern = longArrayOf(0L, BUZZ_MILLIS, PAUSE_MILLIS)
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, REPEAT_FROM_START))
        }
    }

    fun stop() {
        player?.release()
        player = null
        vibrator.cancel()
    }

    // An empty setting is the app's own tone, which is the phone's default ringtone.
    private fun playTone(setting: String) {
        val tone: Uri = if (setting.isEmpty()) {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        } else {
            Uri.parse(setting)
        }
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val tonePlayer = MediaPlayer()
        try {
            tonePlayer.setAudioAttributes(attributes)
            tonePlayer.setDataSource(context, tone)
            tonePlayer.isLooping = true
            tonePlayer.prepare()
            tonePlayer.start()
            player = tonePlayer
        } catch (failure: IOException) {
            tonePlayer.release()
            Log.w(TAG, "The ringtone could not be played; the call rings without it", failure)
        }
    }
}
