package app.chirkut.ui.settings

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import app.chirkut.community.BackupState
import app.chirkut.community.BackupStatus
import app.chirkut.community.CommunityAddress
import app.chirkut.community.CommunityException
import app.chirkut.community.Standing
import app.chirkut.community.canAddBackup
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.start.rememberMembers

/** Where the backup copy of a community stands. */
internal sealed interface CopyState {
    data object NoCopy : CopyState

    /** The owner of the home has yet to agree. */
    data object Waiting : CopyState

    class At(val origin: String) : CopyState
}

/**
 * [recorded] is the copy the signed records name, and [request] what the home answers about the
 * last request, null while unknown. A waiting request is newer than what the records name.
 */
internal fun copyState(recorded: CommunityAddress?, request: BackupStatus?): CopyState {
    if (request?.state == BackupState.Waiting) return CopyState.Waiting
    val approved = request?.address?.takeIf { request?.state == BackupState.Approved }
    val copy = recorded ?: CommunityAddress.parse(approved.orEmpty())
    return if (copy == null) CopyState.NoCopy else CopyState.At(copy.origin)
}

/** The copy of the shown community. A new [version] asks its home again. */
@Composable
internal fun rememberCopyState(version: Int = 0): CopyState {
    val service = rememberCommunityService()
    val community by rememberCommunity()
    val request by produceState<BackupStatus?>(null, service, version) {
        // Without an answer the records still say where the copy is.
        value = try {
            service.backup.status()
        } catch (failed: CommunityException) {
            Log.w("CopyState", "The home did not say where the copy stands", failed)
            null
        }
    }
    return copyState(community?.backup(), request)
}

/** Offered to an admin once two admins stand in the signed records, or one while it ends. */
@Composable
internal fun rememberMayAddBackup(): Boolean {
    val shown by rememberCommunity()
    val members by rememberMembers()
    val community = shown ?: return false
    val admins = members.count { it.roleOf() == Standing.Admin }
    val home = community.home
    val ending = home.deletesAt > 0
    return canAddBackup(community.standingOf(), admins, home.recordCount > 0, ending)
}
