package app.chirkut.community


import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RequestSigningTest {
    @Test
    fun theSignedTextHasMethodPathTimeAndBodyHash() {
        val request = ApiRequest("GET", "/c/AAAAAAAAAAAAAAAAAAAAAA/members")

        // 47DE... is the SHA-256 of an empty body in base64url, as auth.ts computes it.
        assertEquals(
            "GET\n/c/AAAAAAAAAAAAAAAAAAAAAA/members\n1700000000\n" +
                "47DEQpj8HBSa-_TImW-5JCeuQeRkm5NMpJWZG3hSuFU",
            signedText(request, 1_700_000_000)
        )
    }

    @Test
    fun theBodyIsPartOfTheSignedText() {
        val empty = signedText(ApiRequest("PUT", "/c/x/me"), 1)
        val withBody = signedText(ApiRequest("PUT", "/c/x/me", "{}".encodeToByteArray()), 1)

        assertNotEquals(empty, withBody)
    }

    @Test
    fun base64UrlHasNoPaddingAndTheUrlAlphabet() {
        val bytes = byteArrayOf(-5, -1)

        assertEquals("-_8", bytes.toBase64Url())
        assertEquals(bytes.toList(), "-_8".fromBase64Url().toList())
    }
}
