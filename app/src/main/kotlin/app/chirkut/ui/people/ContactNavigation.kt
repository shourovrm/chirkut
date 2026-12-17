package app.chirkut.ui.people

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import app.chirkut.ui.conversation.conversationRoute

private const val LINK = "link"
private const val ADD_CONTACT_PATTERN = "add_contact?$LINK={$LINK}"

// The page a browser shows for a contact code opens the app here.
private const val CONTACT_DEEP_LINK = "chirkut://contact?link={$LINK}"

const val ROUTE_MY_CODE = "my_code"

fun addContactRoute(link: String) = "add_contact?$LINK=${Uri.encode(link)}"

/** Adds the screens that bring two people of different communities together. */
fun NavGraphBuilder.contactScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(ROUTE_MY_CODE) { MyCodeScreen(back) }
    composable(
        ADD_CONTACT_PATTERN,
        arguments = listOf(navArgument(LINK) { defaultValue = "" }),
        deepLinks = listOf(navDeepLink { uriPattern = CONTACT_DEEP_LINK })
    ) { entry ->
        AddContactScreen(
            link = entry.arguments?.getString(LINK).orEmpty(),
            onBack = back,
            onOpenChat = { chatId ->
                navController.navigate(conversationRoute(chatId)) {
                    popUpTo(ADD_CONTACT_PATTERN) { inclusive = true }
                }
            }
        )
    }
}
