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

/** A headset that is connected takes the call; otherwise the person's Speaker choice decides. */
fun chooseRoute(connected: Set<Int>, speakerRequested: Boolean): AudioRoute = when {
    connected.any { it in AudioRoute.Wired.deviceTypes } -> AudioRoute.Wired
    connected.any { it in AudioRoute.Bluetooth.deviceTypes } -> AudioRoute.Bluetooth
    speakerRequested -> AudioRoute.Speaker
    else -> AudioRoute.Earpiece
}
