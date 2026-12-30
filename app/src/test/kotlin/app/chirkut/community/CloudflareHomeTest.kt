package app.chirkut.community

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val API = "https://api.cloudflare.com"
private const val WORKERS = "/client/v4/accounts/acc1/workers"
private const val RELAY_KEYS = "/client/v4/accounts/acc1/realtime/turn_keys"
private const val HOME = "https://chirkut-server.lane14.workers.dev"
private const val SECOND_HOME = "https://chirkut-server-2.lane14.workers.dev"
private val setupCode = "c".repeat(43)
private const val READY_PAGE = "<p>This server is ready.</p>"

// What the public page used to carry. It must no longer be read.
private val oldPage =
    """<a href="chirkut://setup?server=$HOME&amp;code=${"p".repeat(43)}">Open</a>"""

/** Answers like Cloudflare and the new home do, and notes every request. */
private class FakeCloudflare {
    val sent = mutableListOf<String>()
    val requests = mutableListOf<ApiRequest>()
    val refusals = mutableMapOf<String, Int>()
    val answers = mutableMapOf(
        "GET $API/client/v4/accounts" to """{"result":[{"id":"acc1"}]}""",
        "GET $API$WORKERS/subdomain" to """{"result":{"subdomain":"lane14"}}""",
        "GET $API$WORKERS/scripts" to """{"result":[{"id":"my-blog"}]}""",
        "GET $HOME/" to READY_PAGE,
        "POST $HOME/owner/setup-code" to """{"code":"$setupCode"}""",
        "POST $API$RELAY_KEYS" to """{"result":{"uid":"k1","secret":"s1"}}"""
    )

    fun send(origin: String, request: ApiRequest): ApiResponse {
        val line = request.method + " " + origin + request.path
        sent += line
        requests += request
        refusals[line]?.let { throw ServerException(it, "refused at $line") }
        val answer = answers[line]
            ?: if (request.method == "GET") throw ServerException(404, "nothing at $line") else "{}"
        return ApiResponse(200, answer.encodeToByteArray(), 0)
    }
}

class CloudflareHomeTest {
    private val cloudflare = FakeCloudflare()
    private val program = ServerProgram("{}".encodeToByteArray(), "export {}".encodeToByteArray())
    private val home = CloudflareHome("token") { origin, request ->
        cloudflare.send(origin, request)
    }
    private val upload = "PUT $API$WORKERS/scripts/chirkut-server"
    private val secret = "$upload/secrets"
    private val relayKey = "POST $API$RELAY_KEYS"

    private fun problemOfInstall(): Problem? = runBlocking {
        val failure = runCatching { home.install(program) }.exceptionOrNull()
        (failure as? CommunityException)?.problem
    }

    @Test
    fun aNewHomeIsUploadedAndItsSetupCodeRead() = runBlocking {
        val ready = home.install(program)

        assertEquals(HOME, ready.setup.origin)
        assertEquals(setupCode, ready.setup.code)
        assertTrue(upload in cloudflare.sent)
        assertTrue(secret in cloudflare.sent)
    }

    @Test
    fun theSetupCodeComesFromTheOwnerRouteAndNotFromThePublicPage() = runBlocking {
        cloudflare.answers["GET $HOME/"] = READY_PAGE + oldPage

        val ready = home.install(program)

        assertEquals(setupCode, ready.setup.code)
        val asked = cloudflare.requests.single { it.path == "/owner/setup-code" }
        assertEquals("Bearer ${ready.ownerCode}", asked.headers["Authorization"])
    }

    @Test
    fun theOwnerCodeIsSetBeforeTheSetupCodeIsAsked() = runBlocking {
        home.install(program)

        val codeAsked = cloudflare.sent.indexOf("POST $HOME/owner/setup-code")
        assertTrue(cloudflare.sent.indexOf(secret) < codeAsked)
    }

    @Test
    fun aNewHomeGetsAKeyForTheCallRelay() = runBlocking {
        home.install(program)

        assertTrue(relayKey in cloudflare.sent)
        // The relay key's id and token, and the owner code.
        assertEquals(3, cloudflare.sent.count { it == secret })
    }

    @Test
    fun aHomeIsStillMadeWhenTheCallRelayIsNotAllowed() = runBlocking {
        cloudflare.refusals[relayKey] = 403

        val ready = home.install(program)

        assertFalse(ready.hasCallRelay)
        assertEquals(setupCode, ready.setup.code)
    }

    @Test
    fun theCodePageAsksForTheThreePermissions() {
        val page = cloudflareCodePage()

        assertTrue(page.startsWith("https://dash.cloudflare.com/profile/api-tokens?"))
        assertTrue("%22key%22%3A%22workers_scripts%22%2C%22type%22%3A%22edit%22" in page)
    }

    @Test
    fun theStagesOfTheSetupAreToldInOrder() = runBlocking {
        val stages = mutableListOf<SetupStage>()

        home.install(program) { stages += it }

        assertEquals(SetupStage.entries, stages)
    }

    @Test
    fun callsAreTurnedOnAfterTheHomeWasMade() = runBlocking {
        cloudflare.refusals[relayKey] = 403
        assertFalse(home.turnOnCalls(HOME))

        cloudflare.refusals.clear()
        assertTrue(home.turnOnCalls(HOME))
        assertEquals(2, cloudflare.sent.count { it == secret })
    }

    @Test
    fun anUnconfirmedEmailIsToldApartFromARefusedCode() {
        val answer = "{\"message\":\"workers.api.error.email_verification_required\"}"

        assertEquals(Problem.EmailNotConfirmed, cloudflareProblem(ServerException(403, answer)))
        assertEquals(Problem.CloudflareRefused, cloudflareProblem(ServerException(403, "no")))
    }

    @Test
    fun aHomeIsStillMadeWhenTheCallRelayFails() = runBlocking {
        cloudflare.refusals[relayKey] = 500

        assertFalse(home.install(program).hasCallRelay)
    }

    @Test
    fun aHomeInUseIsLeftAsItIsAndTheNewOneIsMadeBesideIt() = runBlocking {
        cloudflare.answers["GET $API$WORKERS/scripts"] = """{"result":[{"id":"chirkut-server"}]}"""
        cloudflare.answers["GET $HOME/"] = "This server is set up."
        cloudflare.answers["GET $SECOND_HOME/"] = READY_PAGE
        cloudflare.answers["POST $SECOND_HOME/owner/setup-code"] = """{"code":"$setupCode"}"""

        val ready = home.install(program)

        assertEquals(SECOND_HOME, ready.setup.origin)
        assertTrue("$upload-2" in cloudflare.sent)
        assertEquals(3, cloudflare.sent.count { it == "$upload-2/secrets" })
        assertFalse(upload in cloudflare.sent)
        assertFalse(secret in cloudflare.sent)
    }

    @Test
    fun anUpdateReplacesOnlyTheProgram() = runBlocking {
        cloudflare.answers["GET $API$WORKERS/scripts"] = """{"result":[{"id":"chirkut-server"}]}"""
        cloudflare.answers["GET $API$WORKERS/scripts/chirkut-server/secrets"] =
            """{"result":[{"name":"TURN_KEY_ID"},{"name":"TURN_KEY_API_TOKEN"}]}"""

        assertTrue(home.update(HOME, program))

        assertEquals(listOf("$upload/content"), cloudflare.sent.filter { !it.startsWith("GET") })
        val body = cloudflare.requests.single { it.method == "PUT" }.body.decodeToString()
        assertTrue("{\"main_module\":\"index.js\"}" in body)
        assertTrue("export {}" in body)
    }

    @Test
    fun anUpdateAddsAMissingCallRelay() = runBlocking {
        cloudflare.answers["GET $API$WORKERS/scripts"] = """{"result":[{"id":"chirkut-server"}]}"""
        cloudflare.answers["GET $API$WORKERS/scripts/chirkut-server/secrets"] =
            """{"result":[{"name":"OWNER_CODE"}]}"""

        assertTrue(home.update(HOME, program))

        assertTrue(relayKey in cloudflare.sent)
        assertEquals(2, cloudflare.sent.count { it == secret })
    }

    @Test
    fun anUpdateWithoutACallRelaySaysSo() = runBlocking {
        cloudflare.answers["GET $API$WORKERS/scripts"] = """{"result":[{"id":"chirkut-server"}]}"""
        cloudflare.answers["GET $API$WORKERS/scripts/chirkut-server/secrets"] = """{"result":[]}"""
        cloudflare.refusals[relayKey] = 403

        assertFalse(home.update(HOME, program))
        assertTrue("$upload/content" in cloudflare.sent)
    }

    @Test
    fun anUpdateOfTheSecondHomeLeavesTheFirstAlone() = runBlocking {
        cloudflare.answers["GET $API$WORKERS/scripts"] =
            """{"result":[{"id":"chirkut-server"},{"id":"chirkut-server-2"}]}"""
        cloudflare.answers["GET $API$WORKERS/scripts/chirkut-server-2/secrets"] =
            """{"result":[{"name":"TURN_KEY_ID"},{"name":"TURN_KEY_API_TOKEN"}]}"""

        home.update(SECOND_HOME, program)

        assertEquals(listOf("$upload-2/content"), cloudflare.sent.filter { !it.startsWith("GET") })
    }

    @Test
    fun aHomeInAnotherAccountIsNotUpdated() {
        cloudflare.answers["GET $API$WORKERS/scripts"] = """{"result":[{"id":"chirkut-server"}]}"""

        val failure = runCatching {
            runBlocking { home.update("https://chirkut-server.other.workers.dev", program) }
        }.exceptionOrNull()

        assertEquals(Problem.OtherHome, (failure as? CommunityException)?.problem)
        assertFalse("$upload/content" in cloudflare.sent)
    }

    @Test
    fun removingAHomeDeletesItsProgramAndNoOther() = runBlocking {
        cloudflare.answers["GET $API$WORKERS/scripts"] =
            """{"result":[{"id":"chirkut-server"},{"id":"chirkut-server-2"}]}"""

        home.remove(SECOND_HOME)

        assertEquals(
            listOf("DELETE $API$WORKERS/scripts/chirkut-server-2?force=true"),
            cloudflare.sent.filter { !it.startsWith("GET") }
        )
    }

    @Test
    fun aHomeInAnotherAccountIsNotRemoved() {
        cloudflare.answers["GET $API$WORKERS/scripts"] = """{"result":[{"id":"chirkut-server"}]}"""

        val failure = runCatching {
            runBlocking { home.remove("https://chirkut-server.other.workers.dev") }
        }.exceptionOrNull()

        assertEquals(Problem.OtherHome, (failure as? CommunityException)?.problem)
        assertFalse(cloudflare.sent.any { it.startsWith("DELETE") })
    }

    @Test
    fun aHomeLeftHalfWayIsFinishedWithoutASecondUpload() = runBlocking {
        cloudflare.answers["GET $API$WORKERS/scripts"] = """{"result":[{"id":"chirkut-server"}]}"""

        assertEquals(setupCode, home.install(program).setup.code)
        assertFalse(upload in cloudflare.sent)
    }

    @Test
    fun severalAccountsAreNotGuessedBetween() {
        cloudflare.answers["GET $API/client/v4/accounts"] =
            """{"result":[{"id":"acc1"},{"id":"acc2"}]}"""

        assertEquals(Problem.OneAccount, problemOfInstall())
    }

    @Test
    fun theUploadHasTheSettingsAndTheProgramAsParts() {
        val body = uploadBody(program).decodeToString()

        assertEquals(
            "--chirkut-home\r\n" +
                "Content-Disposition: form-data; name=\"metadata\"\r\n" +
                "Content-Type: application/json\r\n\r\n{}\r\n" +
                "--chirkut-home\r\n" +
                "Content-Disposition: form-data; name=\"index.js\"; filename=\"index.js\"\r\n" +
                "Content-Type: application/javascript+module\r\n\r\nexport {}\r\n" +
                "--chirkut-home--\r\n",
            body
        )
    }

    // The example of RFC 7636, appendix B.
    @Test
    fun theChallengeIsMadeAsTheStandardSays() {
        assertEquals(
            "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            challengeOf("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk")
        )
    }
}
