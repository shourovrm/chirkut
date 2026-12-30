package app.chirkut.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LockScreenBrandTest {
    @Test
    fun theSecondNameOfAMakerCountsInEitherPlaceAndAnyCase() {
        assertEquals(LockScreenBrand.Vivo, lockScreenBrandOf("vivo", "iQOO"))
        assertEquals(LockScreenBrand.Xiaomi, lockScreenBrandOf("Xiaomi", "POCO"))
        assertEquals(LockScreenBrand.Xiaomi, lockScreenBrandOf("unknown", "Redmi"))
    }

    @Test
    fun otherPhonesHaveNoSwitchesOfTheirOwn() {
        assertNull(lockScreenBrandOf("samsung", "samsung"))
    }

    @Test
    fun vivoIsAllowedOnlyWhenBothSwitchesAreKnownToBeOn() {
        assertEquals(LockScreenAccess.Allowed, vivoAccess(0, 0))
        assertEquals(LockScreenAccess.Unknown, vivoAccess(0, null))
        assertEquals(LockScreenAccess.Unknown, vivoAccess(null, null))
    }

    @Test
    fun oneSwitchOffKeepsCallsHidden() {
        assertEquals(LockScreenAccess.Blocked, vivoAccess(1, 0))
        assertEquals(LockScreenAccess.Blocked, vivoAccess(null, 1))
    }
}
