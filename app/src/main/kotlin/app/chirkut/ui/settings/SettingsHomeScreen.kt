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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.ChirkutApplication
import app.chirkut.R
import app.chirkut.settings.LowData
import app.chirkut.ui.profile.PhotoAvatar
import app.chirkut.ui.profile.rememberOwnPhoto
import app.chirkut.ui.theme.SettingsSizes
import app.chirkut.ui.theme.Sizes

private data class HomeRow(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    val onClick: () -> Unit
)

/** The first settings screen: the profile, Low data, then one row per group of settings. */
@Composable
fun SettingsHomeScreen(access: SettingsAccess, nav: SettingsNav, actions: SettingsActions) {
    val settings = access.current
    SettingsPage(R.string.settings_title, nav.back) {
        ProfileRow(actions.people.onOpenProfile)
        ChoiceRow(
            R.string.settings_low_data,
            Choice(LowData.entries, settings.lowData) { picked ->
                access.change { it.copy(lowData = picked) }
            }
        )
        for (row in homeRows(nav, actions)) {
            ListItem(
                headlineContent = { Text(stringResource(row.label)) },
                leadingContent = {
                    Icon(
                        painter = painterResource(row.icon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                modifier = Modifier.clickable(onClick = row.onClick)
            )
        }
    }
}

private fun homeRows(nav: SettingsNav, actions: SettingsActions) = listOf(
    HomeRow(R.string.settings_chats, R.drawable.ic_chat) { nav.open(CHATS_ROUTE) },
    HomeRow(R.string.settings_calls, R.drawable.ic_call) { nav.open(CALLS_ROUTE) },
    HomeRow(R.string.settings_notifications, R.drawable.ic_notifications) {
        nav.open(NOTIFICATIONS_ROUTE)
    },
    HomeRow(R.string.settings_privacy, R.drawable.ic_lock) { nav.open(PRIVACY_ROUTE) },
    HomeRow(R.string.settings_appearance, R.drawable.ic_palette) { nav.open(APPEARANCE_ROUTE) },
    HomeRow(R.string.settings_communities, R.drawable.ic_apartment) {
        nav.open(COMMUNITIES_ROUTE)
    },
    HomeRow(R.string.settings_storage, R.drawable.ic_database) { nav.open(STORAGE_ROUTE) },
    HomeRow(R.string.settings_move_phone, R.drawable.ic_smartphone, actions.phone.onMoveToNewPhone),
    HomeRow(R.string.settings_about, R.drawable.ic_info) { nav.open(ABOUT_ROUTE) }
)

@Composable
private fun ProfileRow(onClick: () -> Unit) {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    val name by produceState(initialValue = "") { value = profiles.get()?.name.orEmpty() }
    val photo = rememberOwnPhoto()
    ListItem(
        headlineContent = { Text(name) },
        leadingContent = {
            PhotoAvatar(photo, name.take(1).uppercase(), Sizes.profileRowAvatar)
        },
        modifier = Modifier
            .heightIn(min = SettingsSizes.profileRowHeight)
            .clickable(onClick = onClick)
    )
}
