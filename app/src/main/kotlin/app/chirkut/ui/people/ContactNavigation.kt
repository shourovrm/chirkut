package app.chirkut.ui.people

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.goBack
import app.chirkut.ui.start.openScanned

private const val LINK = "link"
private const val ADD_CONTACT_PATTERN = "add_contact?$LINK={$LINK}"

// The page a browser shows for a contact code opens the app here.
private const val CONTACT_DEEP_LINK = "chirkut://contact?link={$LINK}"

// The page a browser shows for a guest link opens the app here.
private const val GUEST_DEEP_LINK = "chirkut://guest?link={$LINK}"
private const val GUEST_JOIN_PATTERN = "guest_join?$LINK={$LINK}"

const val ROUTE_MY_CODE = "my_code"
const val ROUTE_SCAN_CODE = "scan_code"
const val ROUTE_GUEST_LINK = "guest_link"

fun addContactRoute(link: String) = "add_contact?$LINK=${Uri.encode(link)}"

@Composable
private fun CodeDestination(first: CodeSide, navController: NavHostController) {
    CodeScreen(
        first,
        onScanned = { scanned -> navController.openScanned(scanned) },
        onBack = { navController.goBack() }
    )
}

/** Adds the screens that bring two people of different communities together. */
fun NavGraphBuilder.contactScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.goBack() }
    composable(ROUTE_MY_CODE) { CodeDestination(CodeSide.Mine, navController) }
    composable(ROUTE_SCAN_CODE) { CodeDestination(CodeSide.Scan, navController) }
    composable(ROUTE_GUEST_LINK) { GuestLinkScreen(back) }
    composable(
        GUEST_JOIN_PATTERN,
        arguments = listOf(navArgument(LINK) { defaultValue = "" }),
        deepLinks = listOf(navDeepLink { uriPattern = GUEST_DEEP_LINK })
    ) { entry ->
        GuestJoinScreen(
            link = entry.arguments?.getString(LINK).orEmpty(),
            onBack = back,
            onOpenChat = { chatId ->
                navController.navigate(conversationRoute(chatId)) {
                    popUpTo(GUEST_JOIN_PATTERN) { inclusive = true }
                }
            }
        )
    }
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
