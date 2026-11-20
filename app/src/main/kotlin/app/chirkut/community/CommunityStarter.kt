package app.chirkut.community


import app.chirkut.storage.CommunityKeys
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.OwnProfile

/** Makes this phone a member of a new community, by starting one or by joining one. */
class CommunityStarter(private val context: CommunityContext) {
    /** Uses the one-time setup code of a server to create a community with this phone as admin. */
    suspend fun start(setup: SetupLink, name: String): CommunityRecord {
        val own = ownProfile()
        val keys = newKeys(newSecret())
        val request = SetupRequest(setup.code, name, sealedProfile(own, keys))
        val id = guarded { setUpCommunity(setup.origin, identityOf(keys), request) }
        // Waiting until the first visit to the server has published this member's token.
        val record = CommunityRecord(id, setup.origin, name, keys, Standing.Waiting.name)
        return context.remember(record)
    }

    /** Asks to join the community of [link]. An admin has to approve before it is active. */
    suspend fun join(link: InviteLink): CommunityRecord {
        val own = ownProfile()
        val keys = newKeys(link.secret)
        val server = httpServerApi(link.origin, link.community, identityOf(keys))
        val name = guarded { server.community().name }
        guarded { server.join(link.code, sealedProfile(own, keys)) }
        val record = CommunityRecord(link.community, link.origin, name, keys, Standing.Waiting.name)
        return context.remember(record)
    }

    private suspend fun ownProfile(): OwnProfile {
        if (context.state.value != null) throw CommunityException(Problem.AlreadyInCommunity)
        val own = context.app.database.ownProfile().get()
        if (own == null || own.name.isBlank()) throw CommunityException(Problem.NoProfile)
        return own
    }

    private fun sealedProfile(own: OwnProfile, keys: CommunityKeys): ByteArray =
        sealProfile(Profile(own.name, own.about, keys.deliveryToken), keys.secret)
}
