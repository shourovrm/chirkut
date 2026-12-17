package app.chirkut.media

import app.chirkut.community.CommunityAddress
import app.chirkut.community.FilesAndRelays
import app.chirkut.messaging.SealedFile
import java.io.IOException
import java.util.Base64
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private val home = CommunityAddress("https://home.example.dev", "AAAAAAAAAAAAAAAAAAAAAA")
private val contactHome = CommunityAddress("https://friend.example.dev", "BBBBBBBBBBBBBBBBBBBBBB")
private val stranger = CommunityAddress("https://stranger.example.dev", "CCCCCCCCCCCCCCCCCCCCCC")

/** Gives the same sealed file for every id and notes which community was asked. */
private class FakeFiles(private val sealed: ByteArray) : FilesAndRelays {
    val asked = mutableListOf<CommunityAddress?>()

    override suspend fun uploadFile(encrypted: ByteArray) = "f1"

    override suspend fun downloadFile(fileId: String, home: CommunityAddress?): ByteArray {
        asked += home
        return sealed
    }

    override suspend fun callRelays() = error("not used here")
}

class FileVaultTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val bill = "Lift repair, 4000 taka".encodeToByteArray()
    private val key = FileSeal.newKey()
    private val files = FakeFiles(FileSeal.seal(bill, key))
    private val vault by lazy { FileVault(folder.root, home, files) { it == contactHome } }

    private fun fileAt(address: CommunityAddress?, id: String = "f1") = SealedFile(
        id,
        Base64.getUrlEncoder().withoutPadding().encodeToString(key),
        "bill.txt",
        bill.size.toLong(),
        "text/plain",
        address
    )

    @Test
    fun aFileOfAContactIsFetchedFromTheirCommunity() = runBlocking {
        assertArrayEquals(bill, vault.open(fileAt(contactHome)).readBytes())
        assertEquals(listOf(contactHome), files.asked)
    }

    @Test
    fun aFileOfThisCommunityIsFetchedHereAtWhateverAddressItNames() = runBlocking {
        vault.open(fileAt(null, "f1"))
        vault.open(fileAt(home, "f2"))
        vault.open(fileAt(home.copy(origin = "https://moved.example.dev"), "f3"))

        assertEquals(listOf(null, null, null), files.asked)
    }

    @Test
    fun aFileOnAnUnknownServerIsNotFetched() = runBlocking {
        val opened = runCatching { vault.open(fileAt(stranger)) }

        assertTrue(opened.exceptionOrNull() is IOException)
        assertTrue(files.asked.isEmpty())
    }

    @Test
    fun aFileIdThatLeavesTheFolderIsRefused() = runBlocking {
        val opened = runCatching { vault.open(fileAt(null, "../chirkut")) }

        assertTrue(opened.exceptionOrNull() is IOException)
    }
}
