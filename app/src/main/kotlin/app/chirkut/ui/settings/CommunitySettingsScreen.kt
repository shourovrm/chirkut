package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.Standing
import app.chirkut.settings.NewMembers
import app.chirkut.settings.WhoCan
import app.chirkut.ui.people.ROUTE_INVITE
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberMembers

/** Mute, Leave and, for an admin, the rules of one community. */
@Composable
fun CommunitySettingsScreen(communityName: String, nav: SettingsNav, actions: CommunityActions) {
    val community by rememberCommunity()
    var muted by rememberSaveable { mutableStateOf(false) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    SettingsPage(title = R.string.settings_communities, onBack = nav.back) {
        SwitchRow(R.string.settings_mute, muted) { muted = it }
        ValueRow(R.string.settings_leave, value = null, onClick = { leaving = true })
        if (community?.standingOf() == Standing.Admin) AdminRows(nav)
    }
    if (leaving) {
        val request = ConfirmRequest(
            title = stringResource(R.string.settings_leave_title, communityName),
            confirmLabel = R.string.settings_leave,
            onConfirm = { actions.onLeave(communityName) }
        )
        ConfirmDialog(request, onDismiss = { leaving = false })
    }
}

// The server has no request for these choices yet, so they stay on this screen.
@Composable
private fun AdminRows(nav: SettingsNav) {
    val members by rememberMembers()
    var newMembers by rememberSaveable { mutableStateOf(NewMembers.AdminApproves) }
    var startGroup by rememberSaveable { mutableStateOf(WhoCan.Everyone) }
    var callEveryone by rememberSaveable { mutableStateOf(WhoCan.Admins) }
    SectionHeader(R.string.settings_section_admin)
    ChoiceRow(
        R.string.settings_new_members,
        Choice(NewMembers.entries, newMembers) { newMembers = it }
    )
    // Opening the Invite screen makes a new link.
    ValueRow(R.string.settings_invite_link, value = null, onClick = { nav.open(ROUTE_INVITE) })
    ChoiceRow(
        R.string.settings_start_group,
        Choice(WhoCan.entries, startGroup) { startGroup = it }
    )
    ChoiceRow(
        R.string.settings_call_everyone,
        Choice(WhoCan.entries, callEveryone) { callEveryone = it }
    )
    ValueRow(
        R.string.settings_disappearing,
        stringResource(R.string.settings_each_group_decides),
        onClick = {}
    )
    val adminCount = members.count { it.roleOf() == Standing.Admin }
    ValueRow(R.string.section_admins, adminCount.toString(), onClick = {})
}
