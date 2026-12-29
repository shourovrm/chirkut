package app.chirkut.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import app.chirkut.R
import app.chirkut.appearance.ChatSkin
import app.chirkut.community.observeMuted
import app.chirkut.community.setMuted
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.communitySkin
import app.chirkut.messaging.setCommunitySkin
import app.chirkut.storage.CommunityRecord
import app.chirkut.ui.announcements.ANNOUNCEMENTS_ROUTE
import app.chirkut.ui.components.ActionTiles
import app.chirkut.ui.components.CommunityAvatar
import app.chirkut.ui.components.PageAction
import app.chirkut.ui.components.PageHeader
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.PageSwitchRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowValue
import app.chirkut.ui.components.SkinPicker
import app.chirkut.ui.components.label
import app.chirkut.ui.conversation.BarIconButton
import app.chirkut.ui.conversation.changeForOthers
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.people.ROUTE_ADMINS
import app.chirkut.ui.people.ROUTE_APPROVALS
import app.chirkut.ui.people.ROUTE_INVITE
import app.chirkut.ui.people.WaitingRow
import app.chirkut.ui.people.mayInvite
import app.chirkut.ui.people.rememberRoster
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.theme.Sizes
import kotlinx.coroutines.launch

/** The page of the shown community. An admin also finds here what only admins do. */
@Composable
fun CommunityScreen(nav: SettingsNav) {
    val shown by rememberCommunity()
    val community = shown ?: return
    val roster = rememberRoster()
    // The others, and this member.
    val count = roster.members.size + 1
    Scaffold(
        topBar = { BackTopBar(nav.back) { if (community.isFounder()) RenameButton(community) } }
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            PageHeader(
                community.name,
                pluralStringResource(R.plurals.conversation_members, count, count)
            ) { CommunityAvatar(community, Sizes.largeAvatar) }
            CommunityTiles(community, nav)
            if (roster.waiting.isNotEmpty()) {
                WaitingRow(roster.waiting.size) { nav.open(ROUTE_APPROVALS) }
            }
            MuteRow()
            PageRow(
                RowLabel(R.string.section_admins, R.drawable.ic_admin_panel_settings),
                onClick = { nav.open(ROUTE_ADMINS) },
                end = { RowValue(roster.admins.size.toString()) }
            )
            if (roster.viewerIsAdmin) CommunitySkinRow(nav)
            if (community.isFounder() || rememberMayAddBackup()) {
                PageRow(
                    RowLabel(R.string.community_home, R.drawable.ic_home),
                    onClick = { nav.open(HOME_ROUTE) }
                )
            }
            LeaveCommunityRow(community.name, roster, nav)
        }
    }
}

@Composable
private fun RenameButton(community: CommunityRecord) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    BarIconButton(R.drawable.ic_edit, R.string.people_edit_name) { renaming = true }
    if (renaming) CommunityNameDialog(community.name, onDismiss = { renaming = false })
}

@Composable
private fun CommunityTiles(community: CommunityRecord, nav: SettingsNav) {
    val notices = PageAction(R.string.announcements, R.drawable.ic_campaign) {
        nav.open(ANNOUNCEMENTS_ROUTE)
    }
    if (!community.mayInvite()) {
        ActionTiles(listOf(notices))
        return
    }
    val invite = PageAction(R.string.community_invite, R.drawable.ic_person_add) {
        nav.open(ROUTE_INVITE)
    }
    ActionTiles(listOf(invite, notices))
}

@Composable
private fun MuteRow() {
    val service = rememberCommunityService()
    val scope = rememberCoroutineScope()
    val muted by remember(service) { service.observeMuted() }.collectAsState(initial = false)
    PageSwitchRow(RowLabel(R.string.settings_mute, R.drawable.ic_notifications), muted) { on ->
        scope.launch { service.setMuted(on) }
    }
}

// Hidden where there is no community to set it for.
@Composable
private fun CommunitySkinRow(nav: SettingsNav) {
    val service = remember { ChatServices.current } ?: return
    val id by remember(service) { service.communitySkin() }.collectAsState(initial = null)
    PageRow(
        RowLabel(R.string.community_skin, R.drawable.ic_palette),
        onClick = { nav.open(COMMUNITY_SKIN_ROUTE) },
        end = ChatSkin.fromId(id)?.let { skin -> { RowValue(skin.label()) } }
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
                scope.launch {
                    changeForOthers(context, R.string.skin_failed) {
                        service.setCommunitySkin(skin)
                    }
                }
            }
        )
    }
}
