package app.chirkut.ui.start

import android.net.Uri
import android.util.Log
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import app.chirkut.community.ContactCode
import app.chirkut.community.SetupLink
import app.chirkut.qr.QrScannerScreen
import app.chirkut.ui.people.ROUTE_INVITE
import app.chirkut.ui.people.addContactRoute

const val JOIN_LINK = "join_link"
const val JOIN_SCAN = "join_scan"
const val START_GUIDE = "start_guide"
const val NAME_COMMUNITY = "name_community"
const val HOW_IT_WORKS = "how_it_works"

private const val LOG_TAG = "StartNavigation"
private const val LINK = "link"
private const val SERVER = "server"
private const val CODE = "code"
private const val JOIN_LINK_PATTERN = "$JOIN_LINK?$LINK={$LINK}"
private const val NAME_PATTERN = "$NAME_COMMUNITY?$SERVER={$SERVER}&$CODE={$CODE}"

// The link on the setup page of a new server opens the app here.
private const val SETUP_DEEP_LINK = "chirkut://setup?server={$SERVER}&code={$CODE}"

// The page a browser shows for an invite link opens the app here.
private const val JOIN_DEEP_LINK = "chirkut://join?link={$LINK}"

// Where Begin leads: the page that opens a free Cloudflare account.
private const val START_ADDRESS = "https://dash.cloudflare.com/sign-up"

// Opens the Invite link screen with the field already filled.
fun joinLinkRoute(link: String) = "$JOIN_LINK?$LINK=${Uri.encode(link)}"

// Opens Name your community for the server that made [setup].
fun nameCommunityRoute(setup: SetupLink) =
    "$NAME_COMMUNITY?$SERVER=${Uri.encode(setup.origin)}&$CODE=${Uri.encode(setup.code)}"

internal fun NavGraphBuilder.startScreens(navController: NavHostController) {
    joinScreens(navController)
    createScreens(navController)
    composable(HOW_IT_WORKS) { HowItWorksScreen(onBack = { navController.popBackStack() }) }
}

private fun NavGraphBuilder.joinScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(JOIN_SCAN) {
        QrScannerScreen(
            onResult = { navController.openScanned(it) },
            onPasteLink = { navController.navigate(JOIN_LINK) },
            onBack = back
        )
    }
    val arguments = listOf(navArgument(LINK) { defaultValue = "" })
    val deepLinks = listOf(navDeepLink { uriPattern = JOIN_DEEP_LINK })
    composable(JOIN_LINK_PATTERN, arguments, deepLinks) { entry ->
        val link = entry.arguments?.getString(LINK).orEmpty()
        JoinLinkRoute(link, onBack = back, onJoined = { navController.leave(JOIN_SCAN) })
    }
}

private fun NavGraphBuilder.createScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(START_GUIDE) {
        StartGuideScreen(
            START_ADDRESS,
            onBack = back,
            onScan = { navController.navigate(JOIN_SCAN) }
        )
    }
    val arguments = listOf(
        navArgument(SERVER) {
            type = NavType.StringType
            defaultValue = ""
        },
        navArgument(CODE) {
            type = NavType.StringType
            defaultValue = ""
        }
    )
    val deepLinks = listOf(navDeepLink { uriPattern = SETUP_DEEP_LINK })
    composable(NAME_PATTERN, arguments, deepLinks) { entry ->
        val server = entry.arguments?.getString(SERVER).orEmpty()
        val code = entry.arguments?.getString(CODE).orEmpty()
        val setup = if (server.isEmpty() || code.isEmpty()) null else SetupLink(server, code)
        NameCommunityRoute(setup, onBack = back, onCreated = { navController.showInvite() })
    }
}

// A contact code opens the person, and a setup code Name your community. Anything else is
// taken for an invite link.
private fun NavHostController.openScanned(scanned: String) {
    val route = if (ContactCode.isContactCode(scanned)) {
        addContactRoute(scanned)
    } else {
        communityRouteOf(scanned)
    }
    navigate(route) { popUpTo(JOIN_SCAN) { inclusive = true } }
}

private fun communityRouteOf(scanned: String): String = try {
    nameCommunityRoute(SetupLink.parse(scanned))
} catch (notSetup: IllegalArgumentException) {
    Log.w(LOG_TAG, "The scanned code is not a setup link, so it is read as an invite", notSetup)
    joinLinkRoute(scanned)
}

// Goes back to the screen that opened [route], or one step back when it is not on the stack.
private fun NavHostController.leave(route: String) {
    if (!popBackStack(route, inclusive = true)) popBackStack()
}

// The last step of starting a community: invite people.
private fun NavHostController.showInvite() {
    navigate(ROUTE_INVITE) { popUpTo(NAME_PATTERN) { inclusive = true } }
}
