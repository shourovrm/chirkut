package app.chirkut.call

import android.media.AudioDeviceInfo

enum class AudioRoute(val deviceTypes: Set<Int>) {
    Wired(
        setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET
        )
    ),
    Bluetooth(setOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET)),
    Speaker(setOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)),
    Earpiece(setOf(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE))
}

/** Where the sound of a call goes now, and the headsets it could go to instead. */
data class CallSound(val route: AudioRoute, val headsets: List<AudioRoute> = emptyList())

fun headsetsAmong(connected: Set<Int>): List<AudioRoute> =
    listOf(AudioRoute.Wired, AudioRoute.Bluetooth)
        .filter { headset -> connected.any { it in headset.deviceTypes } }

/**
 * The place the person [picked], unless that is a headset that has gone. Before they pick, a
 * headset takes the call, and without one it goes to [usual].
 */
fun chooseRoute(headsets: List<AudioRoute>, picked: AudioRoute?, usual: AudioRoute): AudioRoute {
    val builtIn = picked == AudioRoute.Speaker || picked == AudioRoute.Earpiece
    if (picked != null && (builtIn || picked in headsets)) return picked
    return headsets.firstOrNull() ?: usual
}
