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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.settings.AppSettings
import app.chirkut.settings.LowData
import app.chirkut.ui.CallReadiness
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.phoneNeedsAutostart
import app.chirkut.ui.profile.PhotoAvatar
import app.chirkut.ui.profile.rememberOwnName
import app.chirkut.ui.profile.rememberOwnPhoto
import app.chirkut.ui.rememberCallReadiness
import app.chirkut.ui.start.rememberJoinedCommunities
import app.chirkut.ui.theme.SettingsSizes
import app.chirkut.ui.theme.Sizes

private class HomeRow(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    val value: String? = null,
    val onClick: () -> Unit
)

/** The first settings screen: the profile, then rows that say how each group of settings stands. */
@Composable
fun SettingsHomeScreen(access: SettingsAccess, nav: SettingsNav, actions: SettingsActions) {
    SettingsPage(R.string.settings_title, nav.back) {
        ProfileRow(actions.people.onOpenProfile)
        SectionHeader(stringResource(R.string.settings_section_phone))
        for (row in phoneRows(access.current, nav)) HomeListItem(row)
        SectionHeader(stringResource(R.string.app_name))
        for (row in chirkutRows(access.current, nav)) HomeListItem(row)
        HomeListItem(
            HomeRow(
                R.string.settings_move_phone,
                R.drawable.ic_smartphone,
                onClick = actions.phone.onMoveToNewPhone
            )
        )
        HomeListItem(
            HomeRow(R.string.settings_about, R.drawable.ic_info) { nav.open(ABOUT_ROUTE) }
        )
    }
}

@Composable
private fun phoneRows(settings: AppSettings, nav: SettingsNav): List<HomeRow> {
    val readiness = rememberCallReadiness()
    val notifications = if (readiness.notifications) R.string.people_on else R.string.people_off
    val look = stringResource(
        R.string.settings_two_values,
        labelOf(settings.theme),
        labelOf(settings.language)
    )
    return listOf(
        HomeRow(R.string.calls_on_phone, R.drawable.ic_phone_in_talk, readinessLabel(readiness)) {
            nav.open(CALLS_ON_PHONE_ROUTE)
        },
        HomeRow(
            R.string.settings_notifications,
            R.drawable.ic_notifications,
            stringResource(notifications)
        ) { nav.open(NOTIFICATIONS_ROUTE) },
        HomeRow(R.string.settings_appearance, R.drawable.ic_palette, look) {
            nav.open(APPEARANCE_ROUTE)
        }
    )
}

// The state of Autostart cannot be read, so a phone that has it is never called ready.
@Composable
private fun readinessLabel(readiness: CallReadiness): String {
    val count = readiness.settingsToChange
    return when {
        count > 0 -> pluralStringResource(R.plurals.calls_settings_to_change, count, count)
        phoneNeedsAutostart -> stringResource(R.string.calls_check_autostart)
        else -> stringResource(R.string.calls_ready)
    }
}

@Composable
private fun chirkutRows(settings: AppSettings, nav: SettingsNav): List<HomeRow> {
    val joined by rememberJoinedCommunities()
    val lock = if (settings.appLock) R.string.settings_lock_on else R.string.settings_lock_off
    val lowData = when (settings.lowData) {
        LowData.Always -> R.string.settings_low_data_always
        LowData.OnMobileData -> R.string.settings_low_data_mobile
        LowData.Never -> R.string.settings_low_data_off
    }
    return listOf(
        HomeRow(R.string.settings_chats, R.drawable.ic_chat) { nav.open(CHATS_ROUTE) },
        HomeRow(R.string.settings_privacy, R.drawable.ic_lock, stringResource(lock)) {
            nav.open(PRIVACY_ROUTE)
        },
        HomeRow(R.string.settings_storage, R.drawable.ic_data_usage, stringResource(lowData)) {
            nav.open(STORAGE_ROUTE)
        },
        HomeRow(
            R.string.settings_communities,
            R.drawable.ic_apartment,
            joined.size.toString()
        ) { nav.open(COMMUNITIES_ROUTE) }
    )
}

@Composable
private fun HomeListItem(row: HomeRow) {
    ListItem(
        headlineContent = { Text(stringResource(row.label)) },
        supportingContent = row.value?.let { value -> { Text(value) } },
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

@Composable
private fun ProfileRow(onClick: () -> Unit) {
    val name = rememberOwnName()
    val photo = rememberOwnPhoto()
    ListItem(
        headlineContent = { Text(name) },
        supportingContent = { Text(stringResource(R.string.settings_your_profile)) },
        leadingContent = {
            PhotoAvatar(photo, name.take(1).uppercase(), Sizes.profileRowAvatar)
        },
        modifier = Modifier
            .heightIn(min = SettingsSizes.profileRowHeight)
            .clickable(onClick = onClick)
    )
}
