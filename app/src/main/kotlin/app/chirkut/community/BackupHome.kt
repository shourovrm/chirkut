package app.chirkut.community

import android.util.Log
import app.chirkut.storage.CommunityRecord

private const val LOG_TAG = "BackupHome"

/**
 * The backup home of the community: an admin adds it, the owner of the main server agrees,
 * and admin phones then keep it equal to the main server by writing to both.
 */
class BackupHome(private val context: CommunityContext) {
    private var lastCopy = ""

    /**
     * Makes the community at the new server named by [setup], with this admin as its first
     * admin, and asks the owner of the main server to approve it. Throws CommunityException.
     */
    suspend fun add(setup: SetupLink) = guarded {
        val community = current()
        val server = context.serverFor(community)
        val own = server.members().members.first { it.key.contentEquals(community.keys.publicKey) }
        val request = SetupRequest(setup.code, community.name, own.profile)
        val id = setUpCommunity(setup.origin, identityOf(community.keys), request)
        server.requestBackup(CommunityAddress(setup.origin, id).text())
    }

    /** Where the request for a backup stands, as the main server tells. */
    suspend fun status(): BackupStatus = guarded { context.serverFor(current()).backupStatus() }

    /**
     * Once the owner agreed, names the backup home in a signed record so every phone learns
     * it, and writes the first copy. Does nothing before that.
     */
    private suspend fun nameApproved(decisions: AdminDecisions) {
        val community = current()
        val status = context.serverFor(community).backupStatus()
        val address = status.address ?: return
        if (status.state != BackupState.Approved) return
        decisions.nameBackup(address)
        val home = community.home.copy(backupAddress = address)
        val named = context.remember(community.withHome(home))
        copy(context.serverFor(named).members(), null)
    }

    /** An admin's step after each look at the list: name the backup once approved, then copy. */
    suspend fun follow(decisions: AdminDecisions, list: MemberList) {
        if (current().home.backupAddress == null) nameApproved(decisions) else keepCopy(list)
    }

    /** Writes the list to the backup home when it changed since the last copy. */
    suspend fun keepCopy(list: MemberList) {
        val fingerprint = list.records.size.toString() + list.members.joinToString { member ->
            member.key.toBase64Url() + member.role + member.profile.contentHashCode()
        }
        if (fingerprint == lastCopy) return
        lastCopy = fingerprint
        copy(list, null)
    }

    /** Writes the open invite too: its hash, when it ends and how many may use it. */
    suspend fun keepInvite(invite: String) = copy(context.serverFor(current()).members(), invite)

    private suspend fun copy(list: MemberList, invite: String?) {
        val community = current()
        val address = CommunityAddress.parse(community.home.backupAddress.orEmpty())
        if (address == null || community.home.onBackup) return
        val identity = identityOf(community.keys)
        val backup = httpServerApi(address.origin, address.community, identity)
        try {
            backup.mirror(MirrorCopy(community.id, list.members, list.records, invite))
        } catch (refused: ServerException) {
            // Only the admin who set the copy up may write it at first; the others retry later.
            val status = refused.status
            Log.w(LOG_TAG, "The backup home did not take the copy, status $status", refused)
            lastCopy = ""
        }
    }

    private fun current(): CommunityRecord =
        checkNotNull(context.state.value) { "this phone is in no community" }
}
