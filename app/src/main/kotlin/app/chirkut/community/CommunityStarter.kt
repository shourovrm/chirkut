package app.chirkut.community

import app.chirkut.storage.CommunityKeys
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.HomeState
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
        // The founder is this phone: no admin record is trusted that does not start from it.
        val founder = keys.publicKey.toBase64Url()
        val home = HomeState(founderKey = founder)
        val record = CommunityRecord(id, setup.origin, name, keys, Standing.Waiting.name)
            .withHome(home)
        return context.remember(record)
    }

    /** Asks to join the community of [link]. An admin has to approve before it is active. */
    suspend fun join(link: InviteLink): CommunityRecord {
        val own = ownProfile()
        val keys = newKeys(link.secret)
        val server = httpServerApi(link.origin, link.community, identityOf(keys))
        val info = guarded { server.community() }
        guarded { server.join(link.code, sealedProfile(own, keys)) }
        val id = info.firstId ?: link.community
        val address = CommunityAddress(link.origin, link.community).text()
        val home = HomeState(movedTo = address.takeIf { id != link.community })
        val record = CommunityRecord(id, link.origin, info.name, keys, Standing.Waiting.name)
            .withHome(home)
        return context.remember(record)
    }

    /**
     * Takes the pass of [link] for this phone and keeps [name] as the own name. The guest is in
     * no community: only a mailbox on the member's server, for as long as the pass lasts.
     */
    suspend fun joinAsGuest(link: GuestLink, name: String): CommunityRecord {
        val about = context.app.database.ownProfile().get()?.about.orEmpty()
        context.app.database.ownProfile().save(OwnProfile(name, about))
        val keys = newKeys(newSecret())
        val home = link.member.home
        val server = httpGuestServerApi(home.origin, home.community, identityOf(keys))
        guarded { server.redeemGuestPass(link.pass, sha256(keys.deliveryToken)) }
        val record =
            CommunityRecord(
                home.community,
                home.origin,
                link.member.name,
                keys,
                Standing.Guest.name
            )
        return context.remember(record)
    }

    private suspend fun ownProfile(): OwnProfile {
        val own = context.app.database.ownProfile().get()
        if (own == null || own.name.isBlank()) throw CommunityException(Problem.NoProfile)
        return own
    }

    private fun sealedProfile(own: OwnProfile, keys: CommunityKeys): ByteArray =
        sealProfile(Profile(own.name, own.about, keys.deliveryToken), keys.publicKey, keys.secret)
}
