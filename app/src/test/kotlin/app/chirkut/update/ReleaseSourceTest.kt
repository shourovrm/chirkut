package app.chirkut.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RELEASES = "https://github.com/shourovrm/chirkut/releases"

class ReleaseSourceTest {
    @Test
    fun theReleasePageNamesTheVersion() {
        assertEquals("0.0.7", versionOnPage("$RELEASES/tag/v0.0.7"))
    }

    @Test
    fun withoutAReleaseThereIsNoVersion() {
        assertNull(versionOnPage(RELEASES))
    }

    @Test
    fun aTagThatIsNotAVersionIsLeftOut() {
        assertNull(versionOnPage("$RELEASES/tag/v0.0.7-test"))
        assertNull(versionOnPage("$RELEASES/tag/v0.0.7/../../other"))
    }

    @Test
    fun versionsAreComparedNumberByNumber() {
        assertTrue(isNewer("0.0.10", "0.0.9"))
        assertTrue(isNewer("0.1", "0.0.9"))
        assertFalse(isNewer("0.0.6", "0.0.6"))
        assertFalse(isNewer("0.0.5", "0.0.6"))
        assertFalse(isNewer("1.0", "1.0.0"))
    }

    @Test
    fun theApkIsTheOneForTheProcessorType() {
        assertEquals(
            "$RELEASES/download/v0.0.7/chirkut-0.0.7-arm64-v8a.apk",
            apkAddress("0.0.7", "arm64-v8a")
        )
    }
}
