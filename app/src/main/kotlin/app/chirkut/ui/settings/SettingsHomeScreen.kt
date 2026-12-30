package app.chirkut.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.messaging.ChatServices
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.conversation.BarIconButton
import app.chirkut.ui.people.ROUTE_EDIT_PROFILE
import app.chirkut.ui.people.ROUTE_MY_CODE
import app.chirkut.ui.profile.OwnAvatar
import app.chirkut.ui.profile.rememberOwnName
import app.chirkut.ui.rememberCallReadiness
import app.chirkut.ui.theme.SettingsSizes
import app.chirkut.ui.theme.Sizes

private class SettingsGroup(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    val route: String
)

private val groups = listOf(
    SettingsGroup(
        R.string.settings_notifications,
        R.drawable.ic_notifications,
        NOTIFICATIONS_ROUTE
    ),
    SettingsGroup(R.string.settings_calls, R.drawable.ic_call, CALLS_ROUTE),
    SettingsGroup(R.string.settings_chats, R.drawable.ic_chat, CHATS_ROUTE),
    SettingsGroup(R.string.settings_privacy, R.drawable.ic_lock, PRIVACY_ROUTE),
    SettingsGroup(R.string.settings_appearance, R.drawable.ic_palette, APPEARANCE_ROUTE),
    SettingsGroup(R.string.settings_permissions, R.drawable.ic_key, PERMISSIONS_ROUTE),
    SettingsGroup(R.string.settings_communities, R.drawable.ic_apartment, COMMUNITIES_ROUTE),
    SettingsGroup(R.string.settings_homes, R.drawable.ic_home, MY_HOMES_ROUTE),
    SettingsGroup(R.string.settings_about, R.drawable.ic_info, ABOUT_ROUTE)
)

/** The first settings screen: the profile, then one row for each group of settings. */
@Composable
fun SettingsHomeScreen(nav: SettingsNav) {
    val needsFixing = rememberCallReadiness().settingsToChange > 0
    SettingsPage(R.string.settings_title, nav.back) {
        ProfileRow(nav)
        for (group in groups) {
            val warns = needsFixing && group.route == PERMISSIONS_ROUTE
            PageRow(
                RowLabel(group.label, group.icon),
                onClick = { nav.open(group.route) },
                end = if (warns) ({ FixMark() }) else null
            )
        }
    }
}

@Composable
private fun FixMark() {
    Icon(
        painter = painterResource(R.drawable.ic_error_filled),
        contentDescription = stringResource(R.string.calls_fix),
        tint = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun ProfileRow(nav: SettingsNav) {
    ListItem(
        headlineContent = {
            Text(rememberOwnName(), style = MaterialTheme.typography.titleLarge)
        },
        leadingContent = { OwnAvatar(Sizes.profileRowAvatar) },
        trailingContent = {
            // The code leads to a mailbox, which a person in no community does not have.
            if (ChatServices.current != null) {
                BarIconButton(R.drawable.ic_qr_code, R.string.contact_my_code) {
                    nav.open(ROUTE_MY_CODE)
                }
            }
        },
        modifier = Modifier
            .heightIn(min = SettingsSizes.profileRowHeight)
            .clickable { nav.open(ROUTE_EDIT_PROFILE) }
    )
}
