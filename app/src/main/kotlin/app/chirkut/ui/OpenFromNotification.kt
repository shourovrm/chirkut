package app.chirkut.ui

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import app.chirkut.ChirkutApplication
import app.chirkut.MainActivity
import app.chirkut.call.ACTION_SHOW_CALL
import app.chirkut.community.Communities
import app.chirkut.ui.announcements.ANNOUNCEMENTS_ROUTE
import app.chirkut.ui.call.LIVE_CALL_ROUTE
import app.chirkut.ui.conversation.conversationRoute
import kotlinx.coroutines.flow.MutableStateFlow

private const val ACTION_OPEN_CHAT = "app.chirkut.OPEN_CHAT"
private const val CHAT_SCHEME = "chirkut-chat"

/** What a tap on a notification asks to see. */
sealed interface OpenTarget {
    data class Chat(val chatId: String) : OpenTarget

    data object Call : OpenTarget
}

/** The target of the last tap, until the app has started, is unlocked and shows it. */
object PendingOpen {
    val target = MutableStateFlow<OpenTarget?>(null)
}

/** Opens the app on this chat. The address makes the intent of each chat its own. */
fun openChatIntent(context: Context, chatId: String): PendingIntent {
    val intent = Intent(context, MainActivity::class.java)
        .setAction(ACTION_OPEN_CHAT)
        .setData(Uri.fromParts(CHAT_SCHEME, chatId, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
}

fun openTargetOf(intent: Intent): OpenTarget? = when (intent.action) {
    ACTION_OPEN_CHAT -> intent.data?.schemeSpecificPart?.let { OpenTarget.Chat(it) }
    ACTION_SHOW_CALL -> OpenTarget.Call
    else -> null
}

/** Goes to what the tapped notification is about, once the communities have been loaded. */
@Composable
fun OpenFromNotification(navController: NavHostController) {
    val app = LocalContext.current.applicationContext as ChirkutApplication
    val target by PendingOpen.target.collectAsState()
    LaunchedEffect(target) {
        val opened = target ?: return@LaunchedEffect
        app.communities.resume()
        val route = when (opened) {
            is OpenTarget.Chat -> app.communities.openRoute(opened.chatId)
            OpenTarget.Call -> LIVE_CALL_ROUTE.takeIf { app.callCenter.current.value != null }
        }
        PendingOpen.target.value = null
        if (route != null) navController.show(route)
    }
}

// Shows the community of the chat first, because the chat's screen is about the shown one. A
// chat that is no longer on this phone has no route. Announcements show on the notice board.
private suspend fun Communities.openRoute(chatId: String): String? {
    val service = withChat(chatId) ?: return null
    show(service)
    val announcements = service.database.chatDao().announcementsId() == chatId
    return if (announcements) ANNOUNCEMENTS_ROUTE else conversationRoute(chatId)
}

// Above the tabs, so Back leads to them and not to a chat that was open before. A call stays
// where it is: it opens above whatever is shown.
private fun NavHostController.show(route: String) = navigate(route) {
    launchSingleTop = true
    if (route != LIVE_CALL_ROUTE) popUpTo(Tab.Chats.route)
}
