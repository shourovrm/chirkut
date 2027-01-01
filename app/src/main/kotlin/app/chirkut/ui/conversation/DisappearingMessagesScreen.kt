package app.chirkut.ui.conversation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.messaging.ChatServices
import app.chirkut.ui.goBack
import kotlinx.coroutines.launch

/** Picks how long messages stay in a chat. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisappearingMessagesScreen(
    selected: DisappearAfter,
    onSelect: (DisappearAfter) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.conversation_disappearing_title)) },
                navigationIcon = {
                    BarIconButton(R.drawable.ic_arrow_back, R.string.action_back, onBack)
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            for (option in DisappearAfter.entries) {
                OptionRow(option, option == selected, onClick = { onSelect(option) })
            }
        }
    }
}

@Composable
private fun OptionRow(option: DisappearAfter, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(option.label)) },
        modifier = Modifier.selectable(
            selected = selected,
            onClick = onClick,
            role = Role.RadioButton
        ),
        leadingContent = { RadioButton(selected = selected, onClick = null) }
    )
}

/** The picker for one chat. A choice is saved, then leads back. */
@Composable
fun DisappearingDestination(chatId: String, navController: NavHostController) {
    val service = ChatServices.current ?: return
    val chat = rememberChatRow(chatId) ?: return
    val scope = rememberCoroutineScope()
    DisappearingMessagesScreen(
        selected = DisappearAfter.fromMillis(chat.facts.disappearAfterMillis),
        onSelect = { option ->
            scope.launch {
                service.setDisappear(chatId, option.millis)
                navController.popBackStack()
            }
        },
        onBack = { navController.goBack() }
    )
}
