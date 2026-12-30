package app.chirkut.community

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val HOME = "https://chirkut-server.lane14.workers.dev"
private const val ID = "AAAAAAAAAAAAAAAAAAAAAA"
private val ownerCode = "o".repeat(43)

class OwnedHomeTest {
    private val asked = mutableListOf<ApiRequest>()

    private fun answering(body: String) = OwnedHome(OwnedServer(HOME, ownerCode)) { _, request ->
        asked += request
        ApiResponse(200, body.encodeToByteArray(), 0)
    }

    private fun refusing(status: Int) = OwnedHome(OwnedServer(HOME, ownerCode)) { _, _ ->
        throw ServerException(status, "no")
    }

    private fun problemOfListing(status: Int): Problem? {
        val failure = runCatching { runBlocking { refusing(status).communities() } }
        return (failure.exceptionOrNull() as? CommunityException)?.problem
    }

    @Test
    fun theCommunitiesAreAskedForWithTheOwnerCode() = runBlocking {
        val body = """{"communities":[
            {"id":"$ID","name":"Family","members":4,"isCopy":false,"deletesAt":9,"copyAskedBy":"k"},
            {"id":"$ID","name":"Copy","members":1,"isCopy":true}]}"""

        val (first, second) = answering(body).communities()

        assertEquals("GET", asked.single().method)
        assertEquals("/owner/communities", asked.single().path)
        assertEquals("Bearer $ownerCode", asked.single().headers["Authorization"])
        assertEquals(
            listOf("Family", 4, 9L, "k"),
            with(first) {
                listOf(name, members, deletesAt, copyAskedBy)
            }
        )
        assertEquals(true, second.isCopy)
        assertEquals(0L, second.deletesAt)
        assertNull(second.copyAskedBy)
    }

    @Test
    fun aDeletionTellsWhenItHappensAndNamesWhoDeletes() = runBlocking {
        val endsAt = answering("""{"deletesAt":1234}""").delete(ID, by = "me")

        assertEquals(1234L, endsAt)
        assertEquals("/owner/communities/$ID/delete", asked.single().path)
        assertEquals("""{"by":"me"}""", asked.single().body.decodeToString())
    }

    @Test
    fun aCommunityDeletedAtOnceOrEarlierHasNoDate() = runBlocking {
        assertNull(answering("""{"deleted":true}""").delete(ID))
        assertNull(refusing(404).delete(ID))
    }

    @Test
    fun keepingAndAnsweringAreSentToTheCommunity() = runBlocking {
        val home = answering("""{"ok":true}""")

        home.keep(ID)
        home.answerCopy(ID, approve = false)

        assertEquals("/owner/communities/$ID/keep", asked[0].path)
        assertEquals("/owner/communities/$ID/backup", asked[1].path)
        assertEquals("""{"approve":false}""", asked[1].body.decodeToString())
    }

    @Test
    fun aRefusalIsToldApartFromAHomeThatIsTooOld() {
        assertEquals(Problem.UpdateNeeded, problemOfListing(401))
        assertEquals(Problem.OwnerCodeRefused, problemOfListing(403))
        assertEquals(Problem.NotReached, problemOfListing(NOT_REACHED))
    }
}
