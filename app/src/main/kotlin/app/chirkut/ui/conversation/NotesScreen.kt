package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.ui.components.PageHeader
import app.chirkut.ui.components.PagePhoto
import app.chirkut.ui.goBack
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.profile.OwnAvatar
import app.chirkut.ui.profile.rememberOwnPhoto
import app.chirkut.ui.theme.Sizes

/** The page of the chat with oneself. */
@Composable
fun NotesScreen(chatId: String, navController: NavHostController) {
    val chat = rememberChatRow(chatId) ?: return
    Scaffold(topBar = { BackTopBar(onBack = { navController.goBack() }) }) { padding ->
        Column(Modifier.padding(padding)) {
            PageHeader(stringResource(R.string.chats_notes_to_yourself), line = "") {
                PagePhoto(rememberOwnPhoto()) { OwnAvatar(Sizes.largeAvatar) }
            }
            ChatLookRows(chat, navController)
        }
    }
}
