package app.chirkut.ui.people

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.chirkut.qr.QrScannerScreen
import app.chirkut.ui.profile.EditProfileRoute

private const val MEMBER_ID = "memberId"

// Set on the security code screen's saved state when the scanned code was not the person's.
private const val SCAN_FAILED = "scanFailed"

const val ROUTE_MEMBER = "member/{$MEMBER_ID}"
const val ROUTE_SECURITY_CODE = "security_code/{$MEMBER_ID}"
const val ROUTE_SECURITY_SCAN = "security_code/{$MEMBER_ID}/scan"
const val ROUTE_INVITE = "invite"
const val ROUTE_APPROVALS = "approvals"
const val ROUTE_ADMINS = "admins"
const val ROUTE_BLOCKED = "blocked"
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
        val roster = rememberRoster()
        val call = rememberMemberCall()
        val actions = MemberActions(
            onBack = back,
            onMessage = { links.onMessage(memberId) },
            onCall = { call(memberId, false) },
            onVideo = { call(memberId, true) },
            onSecurityCode = { navController.navigate(securityCodeRoute(memberId)) }
        )
        MemberProfileScreen(memberId, actions, onChange = { change ->
            roster.apply(change, memberId)
            // A blocked or removed person is no longer in the community, so the profile closes.
            if (change.destructive) back()
        })
    }
    securityCodeScreens(navController)
    composable(ROUTE_INVITE) { InviteScreen(back) }
    composable(ROUTE_APPROVALS) { ApprovalsScreen(back) }
    composable(ROUTE_ADMINS) { AdminsScreen(back) }
    composable(ROUTE_BLOCKED) { BlockedScreen(back) }
    composable(ROUTE_EDIT_PROFILE) { EditProfileRoute(back) }
}

private fun NavGraphBuilder.securityCodeScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.popBackStack() }
    composable(ROUTE_SECURITY_CODE, memberArguments) { entry ->
        val memberId = entry.memberId()
        val check = rememberSecurityCheck(memberId)
        val actions = SecurityCodeActions(
            onBack = back,
            onScan = { navController.navigate("security_code/$memberId/scan") },
            onNumbersMatch = {
                check?.confirm()
                back()
            }
        )
        val scanFailed by entry.savedStateHandle.getStateFlow(SCAN_FAILED, false).collectAsState()
        SecurityCodeScreen(memberId, actions, scanFailed)
    }
    composable(ROUTE_SECURITY_SCAN, memberArguments) { entry ->
        val memberId = entry.memberId()
        val check = rememberSecurityCheck(memberId)
        QrScannerScreen(
            onResult = { scanned ->
                val matches = check != null && scanned == check.number
                if (matches) check?.confirm()
                navController.finishSecurityScan(matches)
            },
            onBack = back
        )
    }
}

// A matching code ends the check, as Numbers match does. Any other code returns to the code
// screen, which says so.
private fun NavHostController.finishSecurityScan(matches: Boolean) {
    if (matches) {
        popBackStack(ROUTE_SECURITY_CODE, inclusive = true)
        return
    }
    previousBackStackEntry?.savedStateHandle?.set(SCAN_FAILED, true)
    popBackStack()
}
