package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.Standing
import app.chirkut.community.canAddBackup
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowValue
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberMembers

/** The home of the shown community: updating it, its backup, and the code of its owner. */
@Composable
fun HomeScreen(nav: SettingsNav) {
    val shown by rememberCommunity()
    val community = shown ?: return
    SettingsPage(R.string.community_home, nav.back) {
        if (community.isFounder()) {
            PageRow(
                RowLabel(R.string.settings_update_home, R.drawable.ic_update),
                onClick = { nav.open(UPDATE_HOME_ROUTE) }
            )
        }
        if (rememberMayAddBackup()) {
            val isAdded = community.home.backupAddress != null
            PageRow(
                RowLabel(R.string.settings_backup_home, R.drawable.ic_apartment),
                onClick = { nav.open(BACKUP_HOME_ROUTE) },
                end = if (isAdded) {
                    { RowValue(stringResource(R.string.backup_added_short)) }
                } else {
                    null
                }
            )
        }
        OwnerCodeRows { it.origin == community.address().origin }
    }
}

/** Offered to an admin once two admins stand in the signed records. */
@Composable
internal fun rememberMayAddBackup(): Boolean {
    val shown by rememberCommunity()
    val members by rememberMembers()
    val community = shown ?: return false
    val admins = members.count { it.roleOf() == Standing.Admin }
    return canAddBackup(community.standingOf(), admins, community.home.recordCount > 0)
}
