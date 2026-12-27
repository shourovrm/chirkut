package app.chirkut.call

import android.media.AudioDeviceInfo
import app.chirkut.settings.LowData
import org.junit.Assert.assertEquals
import org.junit.Test

private const val CRLF = "\r\n"
private const val OFFER_WITH_FMTP = "m=audio 9 UDP/TLS/RTP/SAVPF 111" + CRLF +
    "a=rtpmap:111 opus/48000/2" + CRLF +
    "a=fmtp:111 minptime=10;useinbandfec=0" + CRLF +
    "a=ptime:20" + CRLF
private const val OFFER_WITHOUT_FMTP = "m=audio 9 UDP/TLS/RTP/SAVPF 111" + CRLF +
    "a=rtpmap:111 opus/48000/2" + CRLF +
    "a=ptime:20" + CRLF

/** The rules that decide how a call is tuned, which need no phone to check. */
class CallRulesTest {
    @Test
    fun opusProtectionReplacesWhatTheFormatLineSaysAlready() {
        val edited = withOpusProtection(OFFER_WITH_FMTP)

        assertEquals(
            "a=fmtp:111 minptime=10;useinbandfec=1;usedtx=1",
            edited.split(CRLF)[2]
        )
    }

    @Test
    fun opusProtectionAddsAFormatLineWhenThereIsNone() {
        val edited = withOpusProtection(OFFER_WITHOUT_FMTP).split(CRLF)

        assertEquals("a=fmtp:111 useinbandfec=1;usedtx=1", edited[2])
        assertEquals("a=ptime:20", edited[3])
    }

    @Test
    fun lowDataHalvesTheVoiceBitrate() {
        val normal = audioBitrateLimit(LowData.Never, metered = true)

        assertEquals(normal / 2, audioBitrateLimit(LowData.Always, metered = false))
        assertEquals(normal / 2, audioBitrateLimit(LowData.OnMobileData, metered = true))
        assertEquals(normal, audioBitrateLimit(LowData.OnMobileData, metered = false))
    }

    @Test
    fun onlyHeadsetsCountAsHeadsets() {
        val connected = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        )

        assertEquals(listOf(AudioRoute.Wired, AudioRoute.Bluetooth), headsetsAmong(connected))
    }

    @Test
    fun aHeadsetTakesTheCallUntilThePersonPicks() {
        val headset = listOf(AudioRoute.Bluetooth)
        val usual = AudioRoute.Speaker

        assertEquals(AudioRoute.Bluetooth, chooseRoute(headset, picked = null, usual))
        assertEquals(AudioRoute.Speaker, chooseRoute(headset, AudioRoute.Speaker, usual))
        assertEquals(AudioRoute.Earpiece, chooseRoute(headset, AudioRoute.Earpiece, usual))
    }

    @Test
    fun aHeadsetThatHasGoneLeavesTheUsualPlace() {
        val usual = AudioRoute.Earpiece

        assertEquals(usual, chooseRoute(emptyList(), AudioRoute.Bluetooth, usual))
        assertEquals(usual, chooseRoute(emptyList(), picked = null, usual))
    }
}
