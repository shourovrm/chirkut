package app.chirkut.community

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityNumberTest {
    private val rina = ByteArray(32) { 1 }
    private val tanvir = ByteArray(32) { 2 }
    private val mallory = ByteArray(32) { 3 }

    @Test
    fun bothPhonesShowTheSameSixtyDigits() {
        val number = securityNumber(rina, tanvir)

        assertEquals(number, securityNumber(tanvir, rina))
        assertEquals(60, number.length)
        assertTrue(number.all { it.isDigit() })
    }

    @Test
    fun anotherKeyGivesAnotherNumber() {
        assertNotEquals(securityNumber(rina, tanvir), securityNumber(rina, mallory))
    }
}
