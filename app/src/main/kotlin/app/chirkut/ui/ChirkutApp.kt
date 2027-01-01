package app.chirkut.ui

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.chirkut.ChirkutApplication
import app.chirkut.community.Standing
import app.chirkut.ui.announcements.ANNOUNCEMENTS_ROUTE
import app.chirkut.ui.call.AfterCallSheet
import app.chirkut.ui.call.CallBar
import app.chirkut.ui.call.LIVE_CALL_ROUTE
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.NavigateOnCall
import app.chirkut.ui.calls.CallsScreen
import app.chirkut.ui.chats.ChatSelection
import app.chirkut.ui.chats.ChatSelectionBar
import app.chirkut.ui.chats.ChatsActions
import app.chirkut.ui.chats.ChatsScreen
import app.chirkut.ui.chats.SEARCH_ROUTE
import app.chirkut.ui.components.CommunityTopBar
import app.chirkut.ui.components.CommunityTopBarActions
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.people.PeopleActions
import app.chirkut.ui.people.PeopleScreen
import app.chirkut.ui.people.ROUTE_APPROVALS
import app.chirkut.ui.people.ROUTE_EDIT_PROFILE
import app.chirkut.ui.people.personRoute
import app.chirkut.ui.settings.COMMUNITIES_ROUTE
import app.chirkut.ui.settings.COMMUNITY_ROUTE
import app.chirkut.ui.settings.PERMISSIONS_ROUTE
import app.chirkut.ui.settings.SETTINGS_ROUTE
import app.chirkut.ui.share.OpenShareWhenShared
import app.chirkut.ui.share.shareScreen
import app.chirkut.ui.start.EmptyHome
import app.chirkut.ui.start.EmptyHomeActions
import app.chirkut.ui.start.HOW_IT_WORKS
import app.chirkut.ui.start.JOIN_LINK
import app.chirkut.ui.start.ProfileFirst
import app.chirkut.ui.start.START_PLACE
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberTabCommunities
import app.chirkut.ui.update.UpdateBar

// Screens slide 200 ms on the Material standard curve: quick, and easy to follow.
private const val SCREEN_SLIDE_MILLIS = 200
private val screenSlide = tween<IntOffset>(SCREEN_SLIDE_MILLIS, easing = FastOutSlowInEasing)

internal const val FIRST_PROFILE = "first_profile"

@Composable
fun ChirkutApp() {
    val app = LocalContext.current.applicationContext as ChirkutApplication
    // Reading the saved profile opens the database, so it runs off the main thread and
    // the splash background stays up until the answer is known.
    val start by produceState<String?>(initialValue = null) {
        value = startRouteOf(app)
    }
    val startRoute = start ?: return
    val navController = rememberNavController()
    val center = LocalCallCenter.current
    NavHost(
        navController = navController,
        startDestination = startRoute,
        // Forwards, the new screen slides in from the right and pushes the old one out left.
        enterTransition = { slideIntoContainer(SlideDirection.Left, screenSlide) },
        exitTransition = { slideOutOfContainer(SlideDirection.Left, screenSlide) },
        // Back, the pair runs the other way. The back gesture uses the same pair, so it slides too.
        popEnterTransition = { slideIntoContainer(SlideDirection.Right, screenSlide) },
        popExitTransition = { slideOutOfContainer(SlideDirection.Right, screenSlide) },
        predictivePopEnterTransition = { slideIntoContainer(SlideDirection.Right, screenSlide) },
        predictivePopExitTransition = { slideOutOfContainer(SlideDirection.Right, screenSlide) }
    ) {
        composable(FIRST_PROFILE) { FirstProfileDestination(navController) }
        // Moving between tabs swaps the screen in place; the bar stays put. Null keeps the
        // slide for every other screen.
        for (tab in Tab.entries) {
            composable(
                tab.route,
                enterTransition = { if (initialState.isTab()) EnterTransition.None else null },
                exitTransition = { if (targetState.isTab()) ExitTransition.None else null },
                popEnterTransition = { if (initialState.isTab()) EnterTransition.None else null },
                popExitTransition = { if (targetState.isTab()) ExitTransition.None else null }
            ) { TabScreen(tab, navController) }
        }
        featureScreens(navController, center)
        shareScreen(navController)
    }
    if (center != null) {
        NavigateOnCall(navController, center)
        AfterCallSheet(center)
    }
    LinksOpenedWhileRunning(navController)
    OpenShareWhenShared(navController)
    OpenFromNotification(navController)
}

// The first screen of a fresh install asks for the name, then gives way to Chats.
@Composable
private fun FirstProfileDestination(navController: NavHostController) {
    ProfileFirst {
        LaunchedEffect(Unit) {
            navController.navigate(Tab.Chats.route) {
                popUpTo(FIRST_PROFILE) { inclusive = true }
            }
        }
    }
}

@Composable
private fun TabScreen(tab: Tab, navController: NavHostController) {
    val community by rememberCommunity()
    val name = community?.name
    if (name == null || community?.standingOf() == Standing.Waiting) {
        NoCommunityTab(name, tab, navController)
    } else {
        CommunityTab(tab, navController)
    }
}

// A person in no community, or still waiting for an admin of [waitingFor], sees the two ways to
// get one on Chats, and empty Calls and People tabs.
@Composable
private fun NoCommunityTab(waitingFor: String?, tab: Tab, navController: NavHostController) {
    Scaffold(
        topBar = {
            NoCommunityTopBar(onOpenSettings = { navController.navigate(SETTINGS_ROUTE) })
        },
        bottomBar = { TabBar(selected = tab, onSelect = { navController.switchTo(it) }) }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.Chats -> EmptyHome(waitingFor, emptyHomeActions(navController), modifier)
            Tab.Calls, Tab.People -> Box(modifier)
        }
    }
}

@Composable
private fun CommunityTab(tab: Tab, navController: NavHostController) {
    val listed = rememberTabCommunities()
    // Only the Chats tab selects, so it stays empty on the others.
    val selection = remember { ChatSelection() }
    Scaffold(
        topBar = {
            Column {
                if (selection.active) {
                    ChatSelectionBar(selection, listed)
                } else {
                    TabTopBar(navController)
                }
                CallBar(
                    onReturn = {
                        navController.navigate(LIVE_CALL_ROUTE) { launchSingleTop = true }
                    }
                )
                UpdateBar()
            }
        },
        bottomBar = { TabBar(selected = tab, onSelect = { navController.switchTo(it) }) },
        floatingActionButton = { TabAction(tab, navController) }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        // A tab starts anew when the person chooses other communities.
        key(listed.map { it.record.id }) {
            when (tab) {
                Tab.Chats ->
                    ChatsScreen(listed, chatsActions(navController, selection), modifier)
                Tab.Calls -> CallsScreen(
                    listed,
                    onOpenCall = { navController.navigate(personRoute(it)) },
                    modifier
                )
                Tab.People -> PeopleScreen(listed, peopleActions(navController), modifier)
            }
        }
    }
}

@Composable
private fun TabTopBar(navController: NavHostController) {
    CommunityTopBar(
        CommunityTopBarActions(
            onOpenCommunities = { navController.navigate(COMMUNITIES_ROUTE) },
            onOpenSearch = { navController.navigate(SEARCH_ROUTE) },
            onOpenSettings = { navController.navigate(SETTINGS_ROUTE) }
        )
    )
}

private fun emptyHomeActions(navController: NavHostController) = EmptyHomeActions(
    onJoin = { navController.navigate(JOIN_LINK) },
    onStart = { navController.navigate(START_PLACE) },
    onHowItWorks = { navController.navigate(HOW_IT_WORKS) }
)

private fun chatsActions(navController: NavHostController, selection: ChatSelection) = ChatsActions(
    onOpenChat = { navController.navigate(conversationRoute(it)) },
    onOpenAnnouncements = { navController.navigate(ANNOUNCEMENTS_ROUTE) },
    onFixCalls = { navController.navigate(PERMISSIONS_ROUTE) },
    onOpenRoute = { navController.navigate(it) },
    selection = selection
)

private fun peopleActions(navController: NavHostController) = PeopleActions(
    onOpenProfile = { navController.navigate(ROUTE_EDIT_PROFILE) },
    onOpenCommunity = { navController.navigate(COMMUNITY_ROUTE) },
    onOpenPerson = { navController.navigate(personRoute(it)) },
    onOpenApprovals = { navController.navigate(ROUTE_APPROVALS) }
)
