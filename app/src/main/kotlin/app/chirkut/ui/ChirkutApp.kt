package app.chirkut.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.chirkut.ChirkutApplication
import app.chirkut.R
import app.chirkut.community.Standing
import app.chirkut.sample.CallRecord
import app.chirkut.sample.SampleData
import app.chirkut.ui.announcements.ANNOUNCEMENTS_ROUTE
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.NavigateOnCall
import app.chirkut.ui.calls.CallsScreen
import app.chirkut.ui.calls.ROUTE_NEW_CALL
import app.chirkut.ui.chats.ChatsActions
import app.chirkut.ui.chats.ChatsScreen
import app.chirkut.ui.chats.NEW_CHAT_ROUTE
import app.chirkut.ui.components.CommunityTopBar
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.people.PeopleActions
import app.chirkut.ui.people.PeopleScreen
import app.chirkut.ui.people.ROUTE_APPROVALS
import app.chirkut.ui.people.ROUTE_INVITE
import app.chirkut.ui.people.memberRoute
import app.chirkut.ui.profile.OwnProfileScreen
import app.chirkut.ui.settings.COMMUNITIES_ROUTE
import app.chirkut.ui.settings.LANGUAGE_ROUTE
import app.chirkut.ui.settings.SETTINGS_ROUTE
import app.chirkut.ui.start.EmptyHome
import app.chirkut.ui.start.EmptyHomeActions
import app.chirkut.ui.start.HOW_IT_WORKS
import app.chirkut.ui.start.JOIN_GUIDE
import app.chirkut.ui.start.START_GUIDE
import app.chirkut.ui.start.WaitingHome
import app.chirkut.ui.start.callRoute
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.videoCallRoute
import kotlinx.coroutines.launch

// Material 3's "short 2" duration. The library's default fade is seven times longer.
private const val SCREEN_FADE_MILLIS = 100

private const val WELCOME = "welcome"
private const val OWN_PROFILE = "own_profile"
private const val NO_COMMUNITY = "no_community"

private enum class Tab(
    val route: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int
) {
    Chats(
        route = "chats",
        label = R.string.tab_chats,
        icon = R.drawable.ic_chat,
        selectedIcon = R.drawable.ic_chat_filled
    ),
    Calls(
        route = "calls",
        label = R.string.tab_calls,
        icon = R.drawable.ic_call,
        selectedIcon = R.drawable.ic_call_filled
    ),
    People(
        route = "people",
        label = R.string.tab_people,
        icon = R.drawable.ic_group,
        selectedIcon = R.drawable.ic_group_filled
    )
}

@Composable
fun ChirkutApp() {
    val profiles = (LocalContext.current.applicationContext as ChirkutApplication)
        .database.ownProfile()
    // Reading the saved profile opens the database, so it runs off the main thread and
    // the splash background stays up until the answer is known.
    val start by produceState<String?>(initialValue = null) {
        value = if (profiles.get() == null) WELCOME else Tab.Chats.route
    }
    val startRoute = start ?: return
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val center = LocalCallCenter.current
    NavHost(
        navController = navController,
        startDestination = startRoute,
        // One quick cross-fade for every move between screens, forwards and back.
        enterTransition = { fadeIn(tween(SCREEN_FADE_MILLIS)) },
        exitTransition = { fadeOut(tween(SCREEN_FADE_MILLIS)) },
        popEnterTransition = { fadeIn(tween(SCREEN_FADE_MILLIS)) },
        popExitTransition = { fadeOut(tween(SCREEN_FADE_MILLIS)) }
    ) {
        composable(WELCOME) { WelcomeDestination(navController) }
        composable(OWN_PROFILE) {
            OwnProfileScreen(
                onBack = { navController.popBackStack() },
                onContinue = { profile ->
                    scope.launch {
                        profiles.save(profile)
                        navController.leaveWelcome()
                    }
                }
            )
        }
        composable(NO_COMMUNITY) { NoCommunityScreen(navController) }
        for (tab in Tab.entries) {
            composable(tab.route) { TabScreen(tab, navController) }
        }
        featureScreens(navController, center)
    }
    if (center != null) NavigateOnCall(navController, center)
}

@Composable
private fun WelcomeDestination(navController: NavHostController) {
    WelcomeScreen(
        WelcomeActions(
            onJoin = { navController.navigate(OWN_PROFILE) },
            onSkip = { navController.navigate(NO_COMMUNITY) },
            onLanguage = { navController.navigate(LANGUAGE_ROUTE) }
        )
    )
}

private fun NavHostController.leaveWelcome() {
    navigate(Tab.Chats.route) {
        popUpTo(WELCOME) { inclusive = true }
    }
}

// Back from Calls or People returns to Chats, and each tab keeps its scroll position.
private fun NavHostController.switchTo(tab: Tab) {
    navigate(tab.route) {
        popUpTo(Tab.Chats.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.call(record: CallRecord) {
    val memberId = SampleData.members.indexOfFirst { it.name == record.name }
    // A group in the sample history has no single member to ring.
    if (memberId < 0) return
    navigate(if (record.video) videoCallRoute(memberId) else callRoute(memberId))
}

/** What a person sees after Skip: the home screen with the two ways to get a community. */
@Composable
private fun NoCommunityScreen(navController: NavHostController) {
    val community by rememberCommunity()
    val standing = community?.standingOf()
    // Once an admin has let the person in, the home screen gives way to the chats.
    LaunchedEffect(standing) {
        if (standing != null && standing != Standing.Waiting) {
            navController.navigate(Tab.Chats.route) { popUpTo(NO_COMMUNITY) { inclusive = true } }
        }
    }
    Scaffold { padding ->
        val waitingFor = community?.takeIf { standing == Standing.Waiting }
        if (waitingFor != null) {
            WaitingHome(waitingFor.name, Modifier.padding(padding))
        } else {
            EmptyHome(emptyHomeActions(navController), Modifier.padding(padding))
        }
    }
}

private fun emptyHomeActions(navController: NavHostController) = EmptyHomeActions(
    onJoin = { navController.navigate(JOIN_GUIDE) },
    onStart = { navController.navigate(START_GUIDE) },
    onHowItWorks = { navController.navigate(HOW_IT_WORKS) }
)

@Composable
private fun TabScreen(tab: Tab, navController: NavHostController) {
    Scaffold(
        topBar = {
            CommunityTopBar(
                onOpenCommunities = { navController.navigate(COMMUNITIES_ROUTE) },
                onOpenSettings = { navController.navigate(SETTINGS_ROUTE) }
            )
        },
        bottomBar = { TabBar(selected = tab, onSelect = { navController.switchTo(it) }) },
        floatingActionButton = { TabAction(tab, navController) }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.Chats -> ChatsScreen(chatsActions(navController), modifier)
            Tab.Calls -> CallsScreen(onCall = { navController.call(it) }, modifier = modifier)
            Tab.People -> PeopleScreen(modifier, peopleActions(navController))
        }
    }
}

private fun chatsActions(navController: NavHostController) = ChatsActions(
    onOpenChat = { navController.navigate(conversationRoute(it)) },
    onOpenAnnouncements = { navController.navigate(ANNOUNCEMENTS_ROUTE) }
)

private fun peopleActions(navController: NavHostController) = PeopleActions(
    onOpenMember = { navController.navigate(memberRoute(it)) },
    onOpenApprovals = { navController.navigate(ROUTE_APPROVALS) }
)

@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar {
        for (tab in Tab.entries) {
            val isSelected = tab == selected
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        painter = painterResource(if (isSelected) tab.selectedIcon else tab.icon),
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(tab.label)) }
            )
        }
    }
}

private data class PrimaryAction(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val route: String
)

// The one primary action of each tab.
@Composable
private fun TabAction(tab: Tab, navController: NavHostController) {
    val action = when (tab) {
        Tab.Chats -> PrimaryAction(
            R.drawable.ic_edit_square,
            R.string.action_new_chat,
            NEW_CHAT_ROUTE
        )
        Tab.Calls -> PrimaryAction(R.drawable.ic_add_call, R.string.action_new_call, ROUTE_NEW_CALL)
        Tab.People -> PrimaryAction(R.drawable.ic_person_add, R.string.action_invite, ROUTE_INVITE)
    }
    FloatingActionButton(
        onClick = { navController.navigate(action.route) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Icon(
            painter = painterResource(action.icon),
            contentDescription = stringResource(action.label)
        )
    }
}
