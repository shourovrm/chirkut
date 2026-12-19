package app.chirkut.community

import app.chirkut.storage.StoredSetting
import app.chirkut.storage.StoredSettingDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val HOME = "https://chirkut-server.lane14.workers.dev"
private val ownerCode = "o".repeat(43)

private class FakeSettings : StoredSettingDao {
    val rows = mutableMapOf<String, String>()

    override fun observeAll(): Flow<List<StoredSetting>> =
        flowOf(rows.map { StoredSetting(it.key, it.value) })

    override suspend fun value(name: String): String? = rows[name]

    override suspend fun save(setting: StoredSetting) {
        rows[setting.name] = setting.value
    }
}

class OwnedServersTest {
    private val settings = FakeSettings()
    private val owned = OwnedServers(settings)

    @Test
    fun aPhoneThatSetNothingUpKnowsNoServer() = runBlocking {
        assertNull(owned.current())
    }

    @Test
    fun theAddressAndOwnerCodeAreReadBackFromTheSettings() = runBlocking {
        owned.remember(OwnedServer(HOME, ownerCode))

        val found = OwnedServers(settings).current()

        assertEquals(HOME, found?.origin)
        assertEquals(ownerCode, found?.ownerCode)
    }

    @Test
    fun anAddressWithoutItsOwnerCodeIsNotAServer() = runBlocking {
        settings.rows["ownedHomeAddress"] = HOME

        assertNull(owned.current())
    }

    @Test
    fun typedAddressesBecomeHttpsAddresses() {
        assertEquals(HOME, serverOrigin(" chirkut-server.lane14.workers.dev/ "))
        assertEquals(HOME, serverOrigin(HOME))
        assertNull(serverOrigin("http://chirkut-server.lane14.workers.dev"))
        assertNull(serverOrigin("lane14.workers.dev/owner"))
        assertNull(serverOrigin("not an address"))
        assertNull(serverOrigin(""))
    }

    @Test
    fun theSetupCodeIsAskedForWithTheOwnerCode() = runBlocking {
        val asked = mutableListOf<ApiRequest>()
        val link = OwnedServer(HOME, ownerCode).newSetupLink { origin, request ->
            asked += request
            assertEquals(HOME, origin)
            ApiResponse(200, """{"code":"abc"}""".encodeToByteArray(), 0)
        }

        assertEquals(SetupLink(HOME, "abc").text(), link.text())
        assertEquals("Bearer $ownerCode", asked.single().headers["Authorization"])
    }

    @Test
    fun aWrongOwnerCodeIsReportedAsThat() {
        val failure = runCatching {
            runBlocking {
                val server = OwnedServer(HOME, ownerCode)
                server.newSetupLink { _, _ -> throw ServerException(403, "no") }
            }
        }.exceptionOrNull()

        assertEquals(Problem.OwnerCodeRefused, (failure as CommunityException).problem)
    }
}
