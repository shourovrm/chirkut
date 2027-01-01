package app.chirkut.ui.conversation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.appearance.ChatSkin
import app.chirkut.appearance.skinOf
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.isSelfAdmin
import app.chirkut.messaging.setCommunitySkin
import app.chirkut.messaging.setOwnSkin
import app.chirkut.messaging.setSharedSkin
import app.chirkut.messaging.skins
import app.chirkut.storage.ChatKind
import app.chirkut.ui.components.NoSkinRow
import app.chirkut.ui.components.SectionHeader
import app.chirkut.ui.components.SkinPicker
import app.chirkut.ui.goBack
import app.chirkut.ui.settings.SettingsPage
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

/** The skin this person chose for the chat, and what happens when another one is picked. */
class OwnSkin(val selected: ChatSkin?, val onSelect: (ChatSkin?) -> Unit)

/** A skin for the others as well: the section's title, the skin now set, and the choice. */
class EveryoneSkin(
    @StringRes val title: Int,
    val selected: ChatSkin?,
    val onSelect: (ChatSkin) -> Unit
)

/**
 * Picks the skin of one chat: for this phone only, and where this person may, for everyone
 * who is in the chat.
 */
@Composable
fun ChatSkinScreen(own: OwnSkin, everyone: EveryoneSkin?, onBack: () -> Unit) {
    SettingsPage(R.string.skin_chat_title, onBack) {
        SectionHeader(stringResource(R.string.skin_section_only_me))
        SkinPicker(own.selected, onSelect = own.onSelect) {
            NoSkinRow(R.string.skin_same_as_chat, own.selected == null) { own.onSelect(null) }
        }
        everyone?.let {
            SectionHeader(stringResource(it.title))
            SkinPicker(it.selected, it.onSelect)
        }
        Text(
            text = stringResource(R.string.skin_own_wins_note),
            modifier = Modifier.padding(Spacing.dp16),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * The skins of a chat. Anyone in a one-to-one chat or a group may set the skin everyone sees;
 * in the announcements chat only an admin may, and it is the skin of the community. The chat
 * with oneself has no one else to set it for.
 */
@Composable
fun ChatSkinDestination(chatId: String, navController: NavHostController) {
    val service = ChatServices.current ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chosen by remember(chatId) { service.skins(chatId) }.collectAsState(initial = null)
    val kind by produceState<ChatKind?>(null, chatId) {
        value = service.storage.chats.chat(chatId)?.kind
    }
    val admin by produceState(false, service) { value = service.isSelfAdmin() }
    val ids = chosen ?: return
    val own = OwnSkin(ChatSkin.fromId(ids.own)) { skin ->
        scope.launch { service.setOwnSkin(chatId, skin) }
    }
    val shared = ChatSkin.fromId(ids.shared)
    val change: (suspend () -> Unit) -> Unit = { change ->
        scope.launch { changeForOthers(context, R.string.skin_failed, change) }
    }
    val everyone = when {
        kind == ChatKind.Announcements && admin ->
            EveryoneSkin(R.string.skin_section_community, shared) { skin ->
                change { service.setCommunitySkin(skin) }
            }
        kind == ChatKind.Person || kind == ChatKind.Group ->
            EveryoneSkin(R.string.skin_section_everyone, shared) { skin ->
                change { service.setSharedSkin(chatId, skin) }
            }
        else -> null
    }
    ChatSkinScreen(own, everyone, onBack = { navController.goBack() })
}

/** The skin a chat shows, once both its choices and the phone's settings have been read. */
@Composable
fun rememberSkin(link: ChatLink): ChatSkin? {
    val chosen by remember(link) { link.service.skins(link.chatId) }
        .collectAsState(initial = null)
    val settings by remember(link) { link.settings.settings }.collectAsState(initial = null)
    val ids = chosen
    val loaded = settings
    return if (ids == null || loaded == null) null else skinOf(ids, loaded.ownSkin)
}
