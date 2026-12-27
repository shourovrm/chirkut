package app.chirkut.call

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechTest {
    private val before = HeardSound(energy = 1.0, seconds = 10.0)

    @Test
    fun loudSoundIsSpeech() {
        assertTrue(isSpeech(before, HeardSound(energy = 1.01, seconds = 11.0)))
    }

    @Test
    fun theNoiseOfAQuietRoomIsNot() {
        assertFalse(isSpeech(before, HeardSound(energy = 1.00001, seconds = 11.0)))
    }

    @Test
    fun noNewSoundIsNot() {
        assertFalse(isSpeech(before, before))
    }
}
