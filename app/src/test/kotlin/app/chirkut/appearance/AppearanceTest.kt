package app.chirkut.appearance

import app.chirkut.settings.LockAfter
import app.chirkut.settings.ThemeChoice
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ONE_SECOND = 1_000L
private const val ONE_MINUTE = 60_000L

class AppearanceTest {
    @Test
    fun theThemeFollowsThePhoneUnlessChosen() {
        assertTrue(isDark(ThemeChoice.SameAsPhone, systemIsDark = true))
        assertFalse(isDark(ThemeChoice.SameAsPhone, systemIsDark = false))
        assertTrue(isDark(ThemeChoice.Dark, systemIsDark = false))
        assertFalse(isDark(ThemeChoice.Light, systemIsDark = true))
    }

    @Test
    fun theAppNeverLocksWhenAppLockIsOff() {
        val away = Away(appLock = false, millis = ONE_MINUTE * 60)

        assertFalse(shouldLock(away, LockAfter.Immediately))
    }

    @Test
    fun theAppLocksOnceItWasAwayForTheChosenTime() {
        assertTrue(shouldLock(Away(appLock = true, millis = ONE_SECOND), LockAfter.Immediately))
        assertFalse(shouldLock(Away(appLock = true, millis = ONE_MINUTE - 1), LockAfter.OneMinute))
        assertTrue(shouldLock(Away(appLock = true, millis = ONE_MINUTE), LockAfter.OneMinute))
        assertFalse(shouldLock(Away(appLock = true, millis = ONE_MINUTE), LockAfter.FiveMinutes))
    }
}
