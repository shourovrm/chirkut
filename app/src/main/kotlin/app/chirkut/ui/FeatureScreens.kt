package app.chirkut.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import app.chirkut.ChirkutApplication
import app.chirkut.call.CallCenter
import app.chirkut.community.fromBase64Url
import app.chirkut.messaging.ChatService
import app.chirkut.messaging.ChatServices
import app.chirkut.messaging.startPerson
import app.chirkut.sample.SampleData
import app.chirkut.ui.announcements.announcementsScreens
import app.chirkut.ui.call.TEST_CALL_ROUTE
import app.chirkut.ui.call.callEngineScreens
import app.chirkut.ui.chats.chatsScreens
import app.chirkut.ui.conversation.conversationRoute
import app.chirkut.ui.conversation.conversationScreens
import app.chirkut.ui.people.MemberLinks
import app.chirkut.ui.people.PeopleActions
import app.chirkut.ui.people.ROUTE_BLOCKED
import app.chirkut.ui.people.ROUTE_EDIT_PROFILE
import app.chirkut.ui.people.peopleScreens
import app.chirkut.ui.people.securityCodeRoute
import app.chirkut.ui.settings.CommunityActions
import app.chirkut.ui.settings.PhoneActions
import app.chirkut.ui.settings.SettingsActions
import app.chirkut.ui.settings.settingsScreens
import app.chirkut.ui.start.JOIN_GUIDE
import app.chirkut.ui.start.START_GUIDE
import app.chirkut.ui.start.callRoute
import app.chirkut.ui.start.startAndCallScreens
import app.chirkut.ui.start.videoCallRoute
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

// Until a person can really join, the sample community stands in and its first
// member's security code is the one Settings shows.
private const val OWN_MEMBER_ID = 0

/** The screens each area of the app brings with it. */
internal fun NavGraphBuilder.featureScreens(navController: NavHostController, center: CallCenter?) {
    conversationScreens(navController)
    chatsScreens(navController)
    callEngineScreens(navController, center)
    announcementsScreens(navController, isAdmin = true)
    peopleScreens(navController, memberLinks(navController))
    startAndCallScreens(navController)
    settingsScreens(
        navController,
        SettingsActions(
            people = app.chirkut.ui.settings.PeopleActions(
                onOpenProfile = { navController.navigate(ROUTE_EDIT_PROFILE) },
                onOpenSecurityCode = { navController.navigate(securityCodeRoute(OWN_MEMBER_ID)) },
                onOpenBlocked = { navController.navigate(ROUTE_BLOCKED) }
            ),
            phone = PhoneActions(onTestCall = { navController.navigate(TEST_CALL_ROUTE) }),
            communities = CommunityActions(
                onJoin = { navController.navigate(JOIN_GUIDE) },
                onStart = { navController.navigate(START_GUIDE) }
            )
        )
    )
}

private fun memberLinks(navController: NavHostController) = MemberLinks(
    onMessage = { memberId -> navController.message(memberId) },
    onCall = { memberId -> navController.navigate(callRoute(memberId)) },
    onVideo = { memberId -> navController.navigate(videoCallRoute(memberId)) }
)

private fun NavHostController.message(memberId: Int) {
    val chats = ChatServices.current
    if (chats == null) {
        messageSampleMember(memberId)
    } else {
        MainScope().launch { navigate(conversationRoute(chats.chatWithMember(context, memberId))) }
    }
}

// In a real community a member's id is their place in the stored member list.
private suspend fun ChatService.chatWithMember(context: Context, memberId: Int): String {
    val stored = (context.applicationContext as ChirkutApplication).database.communityMembers()
    val key = stored.all()[memberId].memberKey.fromBase64Url()
    val contact = checkNotNull(members.contact(key)) { "this member cannot be written to yet" }
    return startPerson(contact)
}

private fun NavHostController.messageSampleMember(memberId: Int) {
    val name = SampleData.members[memberId].name
    // The sample data holds a chat for only some members.
    if (SampleData.chats.none { it.name == name }) return
    navigate(conversationRoute(name))
}
