package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.settings.DownloadWhen
import app.chirkut.settings.PhotoQuality
import app.chirkut.ui.components.SectionHeader

@Composable
fun ChatsSettingsScreen(access: SettingsAccess, nav: SettingsNav) {
    SettingsPage(R.string.settings_chats, nav.back) {
        MessageRows(access, nav)
        FileRows(access)
    }
}

@Composable
private fun MessageRows(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SectionHeader(stringResource(R.string.settings_messages))
    ValueRow(
        label = R.string.settings_disappearing,
        value = disappearLabel(settings),
        onClick = { nav.open(DISAPPEARING_ROUTE) }
    )
    SwitchRow(R.string.settings_read_marks, settings.readMarks) { on ->
        access.change { it.copy(readMarks = on) }
    }
    SwitchRow(R.string.settings_send_with_enter, settings.sendWithEnter) { on ->
        access.change { it.copy(sendWithEnter = on) }
    }
    SwitchRow(R.string.settings_link_previews, settings.linkPreviews) { on ->
        access.change { it.copy(linkPreviews = on) }
    }
    SwitchRow(R.string.settings_confirm_links, settings.askBeforeOpeningLinks) { on ->
        access.change { it.copy(askBeforeOpeningLinks = on) }
    }
}

@Composable
private fun FileRows(access: SettingsAccess) {
    val settings = access.current
    SectionHeader(stringResource(R.string.settings_section_photos_files))
    val photoOptions = listOf(DownloadWhen.Always, DownloadWhen.OnWifi, DownloadWhen.Never)
    ChoiceRow(
        R.string.settings_download_photos,
        Choice(photoOptions, settings.downloadPhotos) { picked ->
            access.change { it.copy(downloadPhotos = picked) }
        }
    )
    val fileOptions = listOf(DownloadWhen.Always, DownloadWhen.OnWifi, DownloadWhen.Ask)
    ChoiceRow(
        R.string.settings_download_files,
        Choice(fileOptions, settings.downloadFiles) { picked ->
            access.change { it.copy(downloadFiles = picked) }
        }
    )
    ChoiceRow(
        R.string.settings_photo_quality,
        Choice(PhotoQuality.entries, settings.photoQuality) { picked ->
            access.change { it.copy(photoQuality = picked) }
        }
    )
    SwitchRow(R.string.settings_save_to_gallery, settings.saveToGallery) { on ->
        access.change { it.copy(saveToGallery = on) }
    }
}
