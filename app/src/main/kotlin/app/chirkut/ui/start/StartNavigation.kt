package app.chirkut.ui.start

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.chirkut.qr.QrScannerScreen

const val JOIN_GUIDE = "join_guide"
const val JOIN_LINK = "join_link"
const val JOIN_SCAN = "join_scan"
const val START_GUIDE = "start_guide"
const val NAME_COMMUNITY = "name_community"
const val HOW_IT_WORKS = "how_it_works"

private const val LINK = "link"
private const val JOIN_LINK_PATTERN = "$JOIN_LINK?$LINK={$LINK}"

// Where Begin leads: the page that opens a free Cloudflare account.
private const val START_ADDRESS = "https://dash.cloudflare.com/sign-up"

// Opens the Invite link screen with the field already filled.
fun joinLinkRoute(link: String) = "$JOIN_LINK?$LINK=${Uri.encode(link)}"

internal fun NavGraphBuilder.startScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(JOIN_GUIDE) {
        JoinGuideScreen(
            onBack = back,
            onScan = { navController.navigate(JOIN_SCAN) },
            onPasteLink = { navController.navigate(JOIN_LINK) }
        )
    }
    composable(JOIN_SCAN) {
        QrScannerScreen(
            onResult = { link ->
                navController.navigate(joinLinkRoute(link)) {
                    popUpTo(JOIN_SCAN) { inclusive = true }
                }
            },
            onBack = back
        )
    }
    composable(JOIN_LINK_PATTERN, listOf(navArgument(LINK) { defaultValue = "" })) { entry ->
        val link = entry.arguments?.getString(LINK).orEmpty()
        JoinLinkScreen(onBack = back, onJoin = {}, initialLink = link)
    }
    composable(START_GUIDE) { StartGuideScreen(START_ADDRESS, onBack = back) }
    composable(NAME_COMMUNITY) {
        NameCommunityScreen(onBack = back, onCreate = {})
    }
    composable(HOW_IT_WORKS) { HowItWorksScreen(onBack = back) }
}
