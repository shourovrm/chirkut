package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.appearance.ChatSkin
import app.chirkut.community.Standing
import app.chirkut.community.canAddBackup
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.communitySkin
import app.chirkut.messaging.setCommunitySkin
import app.chirkut.settings.NewMembers
import app.chirkut.settings.WhoCan
import app.chirkut.ui.components.SkinPicker
import app.chirkut.ui.components.label
import app.chirkut.ui.conversation.changeForOthers
import app.chirkut.ui.people.ROUTE_INVITE
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberMembers
import kotlinx.coroutines.launch

/** Mute, Leave and, for an admin, the rules of one community. */
@Composable
fun CommunitySettingsScreen(communityName: String, nav: SettingsNav, actions: CommunityActions) {
    val community by rememberCommunity()
    // The name in the route is the one from before a rename.
    val name = community?.name ?: communityName
    var muted by rememberSaveable { mutableStateOf(false) }
    var leaving by rememberSaveable { mutableStateOf(false) }
    SettingsPage(title = R.string.settings_communities, onBack = nav.back) {
        if (community?.isFounder() == true) FounderRows(name, nav)
        SwitchRow(R.string.settings_mute, muted) { muted = it }
        ValueRow(R.string.settings_leave, value = null, onClick = { leaving = true })
        if (community?.standingOf() == Standing.Admin) AdminRows(nav)
    }
    if (leaving) {
        val request = ConfirmRequest(
            title = stringResource(R.string.settings_leave_title, name),
            confirmLabel = R.string.settings_leave,
            onConfirm = { actions.onLeave(name) }
        )
        ConfirmDialog(request, onDismiss = { leaving = false })
    }
}

@Composable
private fun FounderRows(communityName: String, nav: SettingsNav) {
    CommunityNameRow(communityName)
    ValueRow(
        R.string.settings_update_home,
        stringResource(R.string.settings_update_home_hint),
        onClick = { nav.open(UPDATE_HOME_ROUTE) }
    )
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
    BackupHomeRow(nav, adminCount)
    CommunitySkinRow(nav)
}

// Offered to an admin once two admins stand in the signed records.
@Composable
private fun BackupHomeRow(nav: SettingsNav, adminCount: Int) {
    val community by rememberCommunity()
    val current = community ?: return
    val recordsStarted = current.home.recordCount > 0
    if (!canAddBackup(current.standingOf(), adminCount, recordsStarted)) return
    val added = current.home.backupAddress != null
    ValueRow(
        R.string.settings_backup_home,
        if (added) stringResource(R.string.backup_added_short) else null,
        onClick = { nav.open(BACKUP_HOME_ROUTE) }
    )
}

// Hidden where there is no community to set it for.
@Composable
private fun CommunitySkinRow(nav: SettingsNav) {
    val service = remember { ChatServices.current } ?: return
    val id by remember(service) { service.communitySkin() }.collectAsState(initial = null)
    ValueRow(
        R.string.settings_community_skin,
        ChatSkin.fromId(id)?.label(),
        onClick = { nav.open(COMMUNITY_SKIN_ROUTE) }
    )
}

/** Picks the skin of the whole community. Only an admin reaches it. */
@Composable
fun CommunitySkinScreen(nav: SettingsNav) {
    val service = remember { ChatServices.current } ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val id by remember(service) { service.communitySkin() }.collectAsState(initial = null)
    SettingsPage(R.string.settings_community_skin, nav.back) {
        SkinPicker(
            ChatSkin.fromId(id),
            onSelect = { skin ->
                scope.launch { changeForOthers(context) { service.setCommunitySkin(skin) } }
            }
        )
    }
}
