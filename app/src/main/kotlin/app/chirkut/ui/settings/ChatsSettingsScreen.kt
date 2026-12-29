package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import app.chirkut.R
import app.chirkut.settings.RemoveMediaAfter

@Composable
fun ChatsSettingsScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SettingsPage(R.string.settings_chats, nav.back) {
        ValueRow(
            label = R.string.settings_disappearing,
            value = disappearLabel(settings),
            onClick = { nav.open(DISAPPEARING_ROUTE) }
        )
        SwitchRow(R.string.settings_read_marks, settings.readMarks) { on ->
            access.change { it.copy(readMarks = on) }
        }
        SwitchRow(R.string.settings_link_previews, settings.linkPreviews) { on ->
            access.change { it.copy(linkPreviews = on) }
        }
        SwitchRow(R.string.settings_save_to_gallery, settings.saveToGallery) { on ->
            access.change { it.copy(saveToGallery = on) }
        }
        ChoiceRow(
            R.string.settings_remove_media_after,
            Choice(RemoveMediaAfter.entries, settings.removeMediaAfter) { picked ->
                access.change { it.copy(removeMediaAfter = picked) }
            }
        )
    }
}
