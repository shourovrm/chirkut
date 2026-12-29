package app.chirkut.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The defaults are the ones in docs/settings.md. */
class AppSettingsTest {
    @Test
    fun nothingStoredGivesTheDocumentedDefaults() {
        val settings = AppSettings.fromStored(emptyMap())

        assertEquals(DisappearAfter.Off, settings.disappearAfter)
        assertTrue(settings.readMarks)
        assertTrue(settings.linkPreviews)
        assertEquals(LowData.Never, settings.lowData)
        assertEquals(RemoveMediaAfter.Never, settings.removeMediaAfter)
        assertFalse(settings.hideInternetAddress)
        assertEquals(NotificationContent.NameAndMessage, settings.notificationContent)
        assertFalse(settings.appLock)
        assertFalse(settings.blockScreenshots)
        assertFalse(settings.stayConnected)
        assertEquals(AppLanguage.English, settings.language)
        assertEquals(ThemeChoice.SameAsPhone, settings.theme)
        assertEquals(TextSize.Default, settings.textSize)
    }

    @Test
    fun aChangedSettingSurvivesStorage() {
        val changed = AppSettings.fromStored(emptyMap()).copy(
            disappearAfter = DisappearAfter.SevenDays,
            readMarks = false,
            stayConnected = true,
            language = AppLanguage.Bangla,
            textSize = TextSize.Largest
        )

        assertEquals(changed, AppSettings.fromStored(changed.toStored()))
    }

    @Test
    fun onlyStoredNamesChangeAndTheRestKeepTheirDefaults() {
        val settings = AppSettings.fromStored(mapOf("theme" to "Dark"))

        assertEquals(ThemeChoice.Dark, settings.theme)
        assertEquals(TextSize.Default, settings.textSize)
    }

    @Test
    fun aSettingThatAnOlderVersionStoredIsIgnored() {
        val stored = mapOf("sendWithEnter" to "true", "photoQuality" to "Original")

        assertEquals(AppSettings(), AppSettings.fromStored(stored))
    }

    @Test
    fun onlyNeverKeepsMediaForever() {
        assertEquals(null, RemoveMediaAfter.Never.days)
        assertEquals(listOf(7, 30, 90), RemoveMediaAfter.entries.mapNotNull { it.days })
    }

    @Test(expected = IllegalArgumentException::class)
    fun aStoredValueThatIsNotAChoiceFailsLoudly() {
        AppSettings.fromStored(mapOf("theme" to "Purple"))
    }
}
