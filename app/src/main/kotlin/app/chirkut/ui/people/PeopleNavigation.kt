package app.chirkut.ui.people

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.chirkut.ui.profile.EditProfileRoute

private const val MEMBER_ID = "memberId"

const val ROUTE_MEMBER = "member/{$MEMBER_ID}"
const val ROUTE_SECURITY_CODE = "security_code/{$MEMBER_ID}"
const val ROUTE_INVITE = "invite"
const val ROUTE_APPROVALS = "approvals"
const val ROUTE_ADMINS = "admins"
const val ROUTE_EDIT_PROFILE = "profile/edit"

fun memberRoute(memberId: Int) = "member/$memberId"

fun securityCodeRoute(memberId: Int) = "security_code/$memberId"

private val memberArguments = listOf(navArgument(MEMBER_ID) { type = NavType.IntType })

private fun NavBackStackEntry.memberId(): Int =
    arguments?.getInt(MEMBER_ID) ?: error("route has no $MEMBER_ID")

/** Adds the people and profile screens to the app's navigation graph. */
fun NavGraphBuilder.peopleScreens(navController: NavHostController, links: MemberLinks) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(ROUTE_MEMBER, memberArguments) { entry ->
        val memberId = entry.memberId()
        // The confirmed changes wait for the features behind them.
        val actions = MemberActions(
            onBack = back,
            onMessage = { links.onMessage(memberId) },
            onCall = { links.onCall(memberId) },
            onVideo = { links.onVideo(memberId) },
            onSecurityCode = { navController.navigate(securityCodeRoute(memberId)) }
        )
        MemberProfileScreen(memberId, actions, onChange = {})
    }
    composable(ROUTE_SECURITY_CODE, memberArguments) { entry ->
        // Scan code waits for the camera screen.
        val actions = SecurityCodeActions(onBack = back, onScan = {}, onNumbersMatch = back)
        SecurityCodeScreen(entry.memberId(), actions)
    }
    composable(ROUTE_INVITE) { InviteScreen(back) }
    composable(ROUTE_APPROVALS) { ApprovalsScreen(back) }
    composable(ROUTE_ADMINS) { AdminsScreen(back) }
    composable(ROUTE_EDIT_PROFILE) { EditProfileRoute(back) }
}
