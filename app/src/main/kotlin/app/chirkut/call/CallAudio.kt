package app.chirkut.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PROXIMITY_LOCK_TAG = "chirkut:proximity"

/**
 * Where the sound of a call goes: the phone is put in call mode, the earpiece is used for
 * voice and the speaker for video, a headset takes over when connected, the person can pick
 * another place, and the screen goes dark at the ear. [stop] puts everything back as it was.
 */
class CallAudio(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private val proximityLock: PowerManager.WakeLock? =
        if (power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, PROXIMITY_LOCK_TAG)
        } else {
            null
        }
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        .build()
    private val deviceCallback = object : AudioDeviceCallback() {
        // Whoever connects a headset during a call wants to hear the call in it.
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
            if (headsetsAmong(added.map { it.type }.toSet()).isNotEmpty()) picked = null
            updateRoute()
        }

        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = updateRoute()
    }

    private var previousMode = AudioManager.MODE_NORMAL
    private var usual = AudioRoute.Earpiece
    private var picked: AudioRoute? = null
    private val current = MutableStateFlow(CallSound(AudioRoute.Earpiece))

    val sound: StateFlow<CallSound> = current.asStateFlow()

    fun start(video: Boolean) {
        previousMode = audioManager.mode
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.requestAudioFocus(focusRequest)
        audioManager.registerAudioDeviceCallback(deviceCallback, null)
        usual = if (video) AudioRoute.Speaker else AudioRoute.Earpiece
        updateRoute()
    }

    fun pick(route: AudioRoute) {
        picked = route
        updateRoute()
    }

    fun stop() {
        audioManager.unregisterAudioDeviceCallback(deviceCallback)
        releaseRoute()
        setProximity(atEar = false)
        audioManager.abandonAudioFocusRequest(focusRequest)
        audioManager.mode = previousMode
    }

    private fun updateRoute() {
        val connected = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .map { it.type }
            .toSet()
        val headsets = headsetsAmong(connected)
        val chosen = chooseRoute(headsets, picked, usual)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            useCommunicationDevice(chosen)
        } else {
            useLegacyRoute(chosen)
        }
        setProximity(atEar = chosen == AudioRoute.Earpiece)
        current.value = CallSound(chosen, headsets)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun useCommunicationDevice(route: AudioRoute) {
        val device = audioManager.availableCommunicationDevices
            .firstOrNull { it.type in route.deviceTypes } ?: return
        audioManager.setCommunicationDevice(device)
    }

    // Before Android 12 the route is set with switches instead of a chosen device.
    private fun useLegacyRoute(route: AudioRoute) {
        audioManager.isSpeakerphoneOn = route == AudioRoute.Speaker
        if (route == AudioRoute.Bluetooth) {
            audioManager.startBluetoothSco()
            audioManager.isBluetoothScoOn = true
        } else {
            audioManager.isBluetoothScoOn = false
            audioManager.stopBluetoothSco()
        }
    }

    private fun releaseRoute() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioManager.clearCommunicationDevice()
        } else {
            useLegacyRoute(AudioRoute.Earpiece)
        }
    }

    // The proximity lock turns the screen off while the phone is at the ear.
    private fun setProximity(atEar: Boolean) {
        val lock = proximityLock ?: return
        if (atEar && !lock.isHeld) lock.acquire(MAX_CALL_MILLIS)
        if (!atEar && lock.isHeld) lock.release()
    }
}
