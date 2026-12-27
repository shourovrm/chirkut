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
import app.chirkut.ui.call.CallBar
import app.chirkut.ui.call.LIVE_CALL_ROUTE
import app.chirkut.ui.call.LocalCallCenter
import app.chirkut.ui.call.NavigateOnCall
import app.chirkut.ui.calls.CallsScreen
import app.chirkut.ui.calls.callInfoRoute
import app.chirkut.ui.chats.ChatsActions
import app.chirkut.ui.chats.ChatsScreen
import app.chirkut.ui.chats.SEARCH_ROUTE
import app.chirkut.ui.components.CommunityTopBar
import app.chirkut.ui.components.CommunityTopBarActions
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.people.PeopleActions
import app.chirkut.ui.people.PeopleScreen
import app.chirkut.ui.people.ROUTE_APPROVALS
import app.chirkut.ui.people.memberRoute
import app.chirkut.ui.settings.CALLS_ON_PHONE_ROUTE
import app.chirkut.ui.settings.COMMUNITIES_ROUTE
import app.chirkut.ui.settings.LANGUAGE_ROUTE
import app.chirkut.ui.settings.SETTINGS_ROUTE
import app.chirkut.ui.share.OpenShareWhenShared
import app.chirkut.ui.share.shareScreen
import app.chirkut.ui.start.EmptyHome
import app.chirkut.ui.start.EmptyHomeActions
import app.chirkut.ui.start.HOW_IT_WORKS
import app.chirkut.ui.start.JOIN_SCAN
import app.chirkut.ui.start.START_GUIDE
import app.chirkut.ui.start.WaitingHome
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.update.UpdateBar

// Screens slide 200 ms on the Material standard curve: quick, and easy to follow.
private const val SCREEN_SLIDE_MILLIS = 200
private val screenSlide = tween<IntOffset>(SCREEN_SLIDE_MILLIS, easing = FastOutSlowInEasing)

internal const val WELCOME = "welcome"

// The waiting screen, shown while an admin has not yet let the person in.
internal const val NO_COMMUNITY = "no_community"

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
        composable(WELCOME) { WelcomeDestination(navController) }
        composable(NO_COMMUNITY) { WaitingScreen(navController) }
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
    ShowWaitingHome(navController)
    if (center != null) NavigateOnCall(navController, center)
    LinksOpenedWhileRunning(navController)
    OpenShareWhenShared(navController)
    OpenFromNotification(navController)
}

@Composable
private fun WelcomeDestination(navController: NavHostController) {
    WelcomeScreen(
        WelcomeActions(
            // Both choices ask for the profile before they join or create anything.
            onJoin = {
                navController.leaveWelcome()
                navController.navigate(JOIN_SCAN)
            },
            onStart = {
                navController.leaveWelcome()
                navController.navigate(START_GUIDE)
            },
            onSkip = { navController.leaveWelcome() },
            onLanguage = { navController.navigate(LANGUAGE_ROUTE) }
        )
    )
}

private fun NavHostController.leaveWelcome() {
    navigate(Tab.Chats.route) {
        popUpTo(WELCOME) { inclusive = true }
    }
}

/** A person who joined a community and waits for an admin to let them in. */
@Composable
private fun WaitingScreen(navController: NavHostController) {
    val community by rememberCommunity()
    val standing = community?.standingOf()
    // Once an admin has let the person in, the waiting screen gives way to the chats.
    LaunchedEffect(standing) {
        if (standing != null && standing != Standing.Waiting) {
            navController.navigate(Tab.Chats.route) { popUpTo(NO_COMMUNITY) { inclusive = true } }
        }
    }
    Scaffold { padding ->
        val waitingFor = community?.takeIf { standing == Standing.Waiting }
        if (waitingFor != null) {
            WaitingHome(waitingFor.name, Modifier.padding(padding))
        }
    }
}

@Composable
private fun TabScreen(tab: Tab, navController: NavHostController) {
    val community by rememberCommunity()
    val name = community?.name
    if (name == null) {
        NoCommunityTab(tab, navController)
    } else {
        CommunityTab(name, tab, navController)
    }
}

// A person in no community sees the two ways to get one on Chats, and empty Calls and People tabs.
@Composable
private fun NoCommunityTab(tab: Tab, navController: NavHostController) {
    Scaffold(
        topBar = {
            NoCommunityTopBar(onOpenSettings = { navController.navigate(SETTINGS_ROUTE) })
        },
        bottomBar = { TabBar(selected = tab, onSelect = { navController.switchTo(it) }) }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.Chats -> EmptyHome(
                EmptyHomeActions(
                    onJoin = { navController.navigate(JOIN_SCAN) },
                    onStart = { navController.navigate(START_GUIDE) },
                    onHowItWorks = { navController.navigate(HOW_IT_WORKS) }
                ),
                modifier
            )
            Tab.Calls, Tab.People -> Box(modifier)
        }
    }
}

@Composable
private fun CommunityTab(communityName: String, tab: Tab, navController: NavHostController) {
    val service = rememberCommunityService()
    Scaffold(
        topBar = {
            Column {
                CommunityTopBar(
                    name = communityName,
                    actions = CommunityTopBarActions(
                        onOpenCommunities = { navController.navigate(COMMUNITIES_ROUTE) },
                        onOpenSearch = { navController.navigate(SEARCH_ROUTE) },
                        onOpenSettings = { navController.navigate(SETTINGS_ROUTE) }
                    )
                )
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
        when (tab) {
            Tab.Chats -> ChatsScreen(chatsActions(navController), modifier)
            // These two start anew when another community is shown.
            Tab.Calls -> key(service) {
                CallsScreen({ navController.navigate(callInfoRoute(it)) }, modifier)
            }
            Tab.People -> key(service) { PeopleScreen(modifier, peopleActions(navController)) }
        }
    }
}

private fun chatsActions(navController: NavHostController) = ChatsActions(
    onOpenChat = { navController.navigate(conversationRoute(it)) },
    onOpenAnnouncements = { navController.navigate(ANNOUNCEMENTS_ROUTE) },
    onFixCalls = { navController.navigate(CALLS_ON_PHONE_ROUTE) }
)

private fun peopleActions(navController: NavHostController) = PeopleActions(
    onOpenMember = { navController.navigate(memberRoute(it)) },
    onOpenApprovals = { navController.navigate(ROUTE_APPROVALS) },
    onOpenAnnouncements = { navController.navigate(ANNOUNCEMENTS_ROUTE) }
)
