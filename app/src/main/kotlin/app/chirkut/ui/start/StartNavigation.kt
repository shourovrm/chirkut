package app.chirkut.ui.start

import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import app.chirkut.R
import app.chirkut.community.CLOUDFLARE_CLIENT_ID
import app.chirkut.community.ContactCode
import app.chirkut.community.SetupLink
import app.chirkut.community.SignInAnswer
import app.chirkut.qr.QrScannerScreen
import app.chirkut.ui.Tab
import app.chirkut.ui.people.ROUTE_INVITE
import app.chirkut.ui.people.addContactRoute
import app.chirkut.ui.settings.COMMUNITIES_ROUTE

const val JOIN_LINK = "join_link"
const val JOIN_SCAN = "join_scan"
const val START_GUIDE = "start_guide"
const val NAME_COMMUNITY = "name_community"
const val CLOUDFLARE_ACCOUNT = "cloudflare_account"
const val CLOUDFLARE_CODE = "cloudflare_code"
const val HOW_IT_WORKS = "how_it_works"
const val START_PLACE = "start_place"
const val YOUR_HOME = "your_home"

// The same two pages, for a home that gets no community yet.
const val SET_UP_HOME = "set_up_home"
const val ADD_YOUR_HOME = "add_your_home"

private const val LOG_TAG = "StartNavigation"
private const val LINK = "link"
private const val SERVER = "server"
private const val CODE = "code"
private const val STATE = "state"
private const val HOME_PATTERN = "home_setup?$CODE={$CODE}&$STATE={$STATE}"
private const val JOIN_LINK_PATTERN = "$JOIN_LINK?$LINK={$LINK}"
private const val NAME_PATTERN = "$NAME_COMMUNITY?$SERVER={$SERVER}&$CODE={$CODE}"

// The link on the setup page of a new server opens the app here.
private const val SETUP_DEEP_LINK = "chirkut://setup?server={$SERVER}&code={$CODE}"

// The page a browser shows for an invite link opens the app here.
private const val JOIN_DEEP_LINK = "chirkut://join?link={$LINK}"

// The Cloudflare sign-in comes back to the app here.
private const val HOME_DEEP_LINK = "chirkut://cloudflare?code={$CODE}&state={$STATE}"

// Opens the screen that names the community of [link] and offers to join it.
fun joinLinkRoute(link: String) = "$JOIN_LINK?$LINK=${Uri.encode(link)}"

// Opens Name your community for the server that made [setup].
fun nameCommunityRoute(setup: SetupLink) =
    "$NAME_COMMUNITY?$SERVER=${Uri.encode(setup.origin)}&$CODE=${Uri.encode(setup.code)}"

internal fun NavGraphBuilder.startScreens(navController: NavHostController) {
    joinScreens(navController)
    createScreens(navController)
    homeScreen(navController)
    placeScreens(navController)
    composable(HOW_IT_WORKS) { HowItWorksScreen(onBack = { navController.popBackStack() }) }
}

private fun NavGraphBuilder.joinScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(JOIN_SCAN) {
        QrScannerScreen(
            onResult = { navController.openScanned(it) },
            onBack = back
        )
    }
    val arguments = listOf(navArgument(LINK) { defaultValue = "" })
    val deepLinks = listOf(navDeepLink { uriPattern = JOIN_DEEP_LINK })
    composable(JOIN_LINK_PATTERN, arguments, deepLinks) { entry ->
        val link = entry.arguments?.getString(LINK).orEmpty()
        JoinLinkRoute(
            link,
            JoinActions(
                onBack = back,
                onScan = { navController.navigate(JOIN_SCAN) },
                onJoined = { navController.showJoined() }
            )
        )
    }
}

private fun NavGraphBuilder.createScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(START_GUIDE) {
        StartGuideRoute(R.string.start_action_start, YOUR_HOME, navController)
    }
    composable(SET_UP_HOME) {
        StartGuideRoute(R.string.home_set_up, ADD_YOUR_HOME, navController)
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

@Composable
private fun StartGuideRoute(
    @StringRes title: Int,
    useHomeRoute: String,
    navController: NavHostController
) {
    val openCloudflare = rememberOpenCloudflare()
    val actions = StartGuideActions(
        onBack = { navController.popBackStack() },
        onBegin = {
            // A registered app signs in at Cloudflare. Until then the person makes a code.
            if (CLOUDFLARE_CLIENT_ID.isEmpty()) {
                navController.navigate(CLOUDFLARE_ACCOUNT)
            } else {
                openCloudflare()
            }
        },
        onUseHome = { navController.navigate(useHomeRoute) }
    )
    StartGuideScreen(title, actions)
}

private fun NavGraphBuilder.homeScreen(navController: NavHostController) {
    val arguments = listOf(
        navArgument(CODE) { defaultValue = "" },
        navArgument(STATE) { defaultValue = "" }
    )
    val deepLinks = listOf(navDeepLink { uriPattern = HOME_DEEP_LINK })
    composable(HOME_PATTERN, arguments, deepLinks) { entry ->
        val setup = rememberHomeSetup()
        val answer = SignInAnswer(
            code = entry.arguments?.getString(CODE).orEmpty(),
            state = entry.arguments?.getString(STATE).orEmpty()
        )
        HomeSetupScreen(
            HomeWork(install = { setup.finish(answer) }, turnOnCalls = null),
            onBack = { navController.popBackStack() },
            onReady = { link -> navController.homeReady(link, HOME_PATTERN) }
        )
    }
    composable(CLOUDFLARE_ACCOUNT) {
        CloudflareAccountScreen(
            onBack = { navController.popBackStack() },
            onReady = { navController.navigate(CLOUDFLARE_CODE) }
        )
    }
    composable(CLOUDFLARE_CODE) {
        CloudflareCodeRoute(
            onBack = { navController.popBackStack() },
            onReady = { link -> navController.homeReady(link, CLOUDFLARE_CODE) }
        )
    }
}

// A contact code opens the person, and a setup code Name your community. Anything else is
// taken for an invite link. The scanning screen, which is on top, is left behind.
internal fun NavHostController.openScanned(scanned: String) {
    val route = if (ContactCode.isContactCode(scanned)) {
        addContactRoute(scanned)
    } else {
        communityRouteOf(scanned)
    }
    popBackStack()
    navigate(route)
}

private fun communityRouteOf(scanned: String): String = try {
    nameCommunityRoute(SetupLink.parse(scanned))
} catch (notSetup: IllegalArgumentException) {
    Log.w(LOG_TAG, "The scanned code is not a setup link, so it is read as an invite", notSetup)
    joinLinkRoute(scanned)
}

// The list of communities says that the new one waits for an admin, so a person who came from
// there returns to it. Everyone else goes to Chats, which says so in a first community.
private fun NavHostController.showJoined() {
    if (popBackStack(COMMUNITIES_ROUTE, inclusive = false)) return
    navigate(Tab.Chats.route) { popUpTo(graph.id) { inclusive = true } }
}

// The last step of starting a community: invite people. Back from there leads to Chats, not to
// the steps that are done.
private fun NavHostController.showInvite() {
    navigate(Tab.Chats.route) { popUpTo(graph.id) { inclusive = true } }
    navigate(ROUTE_INVITE)
}
