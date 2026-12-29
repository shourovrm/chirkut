package app.chirkut.community

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Ends this member's stay in the community, by their own choice or by an admin's. */
class Leaving(private val context: CommunityContext) {
    /**
     * Leaves the community and forgets it. The server keeps the last admin of a community, so
     * a person who is alone in it only forgets it.
     */
    suspend fun leave() {
        val record = checkNotNull(context.state.value) { "this phone is in no community" }
        val own = record.keys.publicKey.toBase64Url()
        val isAlone = context.members.all()
            .none { it.memberKey != own && it.roleOf() != Standing.Waiting }
        if (!isAlone) AdminDecisions(context).leave()
        forget()
    }

    /** Removes the community from this phone. */
    suspend fun forget() = withContext(NonCancellable) {
        context.members.deleteAll()
        context.communities.delete()
        context.state.value = null
        context.session = null
    }
}
