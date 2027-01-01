package app.chirkut.ui.people

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import app.chirkut.qr.QrScannerScreen
import app.chirkut.ui.goBack
import app.chirkut.ui.profile.EditProfileRoute

private const val MEMBER_KEY = "memberKey"

// Set on the security code screen's saved state when the scanned code was not the person's.
private const val SCAN_FAILED = "scanFailed"

const val ROUTE_PERSON = "person/{$MEMBER_KEY}"
const val ROUTE_SECURITY_CODE = "security_code/{$MEMBER_KEY}"
const val ROUTE_SECURITY_SCAN = "security_code/{$MEMBER_KEY}/scan"
const val ROUTE_INVITE = "invite"
const val ROUTE_APPROVALS = "approvals"
const val ROUTE_ADMINS = "admins"
const val ROUTE_BLOCKED = "blocked"
const val ROUTE_EDIT_PROFILE = "profile/edit"

/** The page of the person with this member key, as hex. */
fun personRoute(memberKey: String) = "person/$memberKey"

fun securityCodeRoute(memberKey: String) = "security_code/$memberKey"

private fun NavBackStackEntry.memberKey(): String =
    requireNotNull(arguments?.getString(MEMBER_KEY)) { "route has no $MEMBER_KEY" }

/** Adds the people and profile screens to the app's navigation graph. */
fun NavGraphBuilder.peopleScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.goBack() }
    composable(ROUTE_PERSON) { PersonScreen(it.memberKey(), navController) }
    securityCodeScreens(navController)
    composable(ROUTE_INVITE) { InviteScreen(back) }
    composable(ROUTE_APPROVALS) { ApprovalsScreen(back) }
    composable(ROUTE_ADMINS) {
        AdminsScreen(back, onOpenPerson = { navController.navigate(personRoute(it)) })
    }
    composable(ROUTE_BLOCKED) { BlockedScreen(back) }
    composable(ROUTE_EDIT_PROFILE) { EditProfileRoute(back) }
}

private fun NavGraphBuilder.securityCodeScreens(navController: NavHostController) {
    val back: () -> Unit = { navController.goBack() }
    composable(ROUTE_SECURITY_CODE) { entry ->
        val memberKey = entry.memberKey()
        val check = rememberSecurityCheck(memberKey)
        val actions = SecurityCodeActions(
            onBack = back,
            onScan = { navController.navigate("security_code/$memberKey/scan") },
            onNumbersMatch = {
                check?.confirm()
                back()
            }
        )
        val scanFailed by entry.savedStateHandle.getStateFlow(SCAN_FAILED, false).collectAsState()
        SecurityCodeScreen(memberKey, actions, scanFailed)
    }
    composable(ROUTE_SECURITY_SCAN) { entry ->
        val memberKey = entry.memberKey()
        val check = rememberSecurityCheck(memberKey)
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
