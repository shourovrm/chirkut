package app.chirkut.community

import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.HomeState
import app.chirkut.storage.StoredSetting

private const val FORBIDDEN = 403
private const val LEAVING_COPY = "leavingCopy"

/** What ends a community, or keeps it from ending. Every function throws CommunityException. */
interface CommunityDeletion {
    /**
     * Deletes the shown community from the home [server]. Null when it is deleted and gone from
     * this phone, else when it ends.
     */
    suspend fun deleteFrom(server: OwnedServer): Long?

    /** Cancels the planned deletion. */
    suspend fun keepIn(server: OwnedServer)

    /** Answers an admin who asked to keep a copy. */
    suspend fun answerCopy(server: OwnedServer, approve: Boolean)

    /** Removes a community that was deleted from this phone. */
    suspend fun removeFromPhone()
}

class OwnerDeletion(private val context: CommunityContext) : CommunityDeletion {
    override suspend fun deleteFrom(server: OwnedServer): Long? = guarded {
        val record = current()
        record.backup()?.let { leaveCopy(record, it) }
        val own = record.keys.publicKey.toBase64Url()
        val endsAt = OwnedHome(server).delete(record.address().community, own)
        if (endsAt == null) {
            removeFromPhone()
        } else {
            changeHome { it.copy(deletesAt = endsAt, deletedBy = own) }
        }
        endsAt
    }

    override suspend fun keepIn(server: OwnedServer) {
        OwnedHome(server).keep(current().address().community)
        changeHome { it.copy(deletesAt = 0, deletedBy = null) }
    }

    override suspend fun answerCopy(server: OwnedServer, approve: Boolean) {
        OwnedHome(server).answerCopy(current().address().community, approve)
        changeHome { it.copy(copyAskedBy = null) }
    }

    override suspend fun removeFromPhone() = Leaving(context).forget()

    // The copy takes over, so it has to hold everything first. This member then leaves it, or
    // it would list them for ever.
    private suspend fun leaveCopy(record: CommunityRecord, backup: CommunityAddress) {
        val identity = identityOf(record.keys)
        val copy = httpServerApi(backup.origin, backup.community, identity)
        val held = context.serverFor(record).members().records.size
        val list = listOnCopy(copy, backup) ?: return
        if (list.records.size != held) throw CommunityException(Problem.CopyNotReady)
        // Noted so that a second try can tell "left already" from a copy that never had them.
        context.database.settings().save(StoredSetting(LEAVING_COPY, backup.text()))
        val own = record.keys.publicKey
        // A community keeps at least one admin, so the only one stays listed.
        if (list.members.none { it.role == Role.Admin && !it.key.contentEquals(own) }) return
        val leaving = AdminDecision(list.records.size, AdminAction.Remove, own)
        copy.remove(own, signAdminRecord(identity, record.id, leaving))
    }

    // Null when this member left the copy in an earlier try.
    private suspend fun listOnCopy(copy: ServerApi, backup: CommunityAddress): MemberList? = try {
        copy.members()
    } catch (refused: ServerException) {
        val leaving = context.database.settings().value(LEAVING_COPY)
        if (refused.status != FORBIDDEN || leaving != backup.text()) {
            throw CommunityException(Problem.CopyNotReady, refused)
        }
        null
    }

    private suspend fun changeHome(change: (HomeState) -> HomeState) {
        val record = current()
        context.remember(record.withHome(change(record.home)))
    }

    private fun current(): CommunityRecord =
        checkNotNull(context.state.value) { "this phone is in no community" }
}
