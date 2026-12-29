package app.chirkut.ui.chats

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.navigation.NavHostController
import app.chirkut.R
import app.chirkut.community.ServerException
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.startGroup
import app.chirkut.messaging.startPerson
import app.chirkut.messaging.startSelf
import app.chirkut.ui.conversation.conversationRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val TAG = "ChatStarter"

/**
 * Starts the chats the New chat and New group screens ask for, then opens them. With a
 * ChatService the chats are real; without one they are the sample chats in ChatList.
 */
class ChatStarter(
    private val navController: NavHostController,
    private val service: ChatService?,
    private val scope: CoroutineScope,
    private val context: Context
) {
    fun openPerson(person: Person) {
        val contact = person.contact
        if (service == null || contact == null) {
            openChat(person.member.name)
            return
        }
        scope.launch { startThenOpen { service.startPerson(contact) } }
    }

    /** Opens the chat with oneself; a sample has none. */
    fun openSelf() {
        val chats = service ?: return
        scope.launch { startThenOpen { chats.startSelf() } }
    }

    fun createGroup(name: String, people: List<Person>) {
        val contacts = people.mapNotNull { it.contact }
        if (service == null || contacts.isEmpty()) {
            ChatList.addGroup(name, people.map { it.member })
            openChat(name)
            return
        }
        scope.launch { startThenOpen { service.startGroup(name, contacts) } }
    }

    // A chat that is open below this screen is returned to. The new chat screens are left
    // behind, so Back from the chat returns to the Chats tab.
    private fun openChat(chatId: String) {
        if (navController.popBackStack(conversationRoute(chatId), inclusive = false)) return
        navController.navigate(conversationRoute(chatId)) {
            popUpTo(NEW_CHAT_ROUTE) { inclusive = true }
        }
    }

    // A person can retry both failures: the server did not answer, or the other person has
    // no key package left.
    private suspend fun startThenOpen(start: suspend () -> String) {
        try {
            openChat(start())
        } catch (e: ServerException) {
            failed(e)
        } catch (e: IllegalStateException) {
            failed(e)
        }
    }

    private fun failed(cause: Exception) {
        Log.w(TAG, "a chat was not started", cause)
        Toast.makeText(context, R.string.chats_start_failed, Toast.LENGTH_SHORT).show()
    }
}
