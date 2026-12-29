package app.chirkut.ui

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import app.chirkut.call.CallCenter
import app.chirkut.ui.announcements.announcementsScreens
import app.chirkut.ui.call.callEngineScreens
import app.chirkut.ui.chats.chatsScreens
import app.chirkut.ui.conversation.conversationScreens
import app.chirkut.ui.people.contactScreens
import app.chirkut.ui.people.peopleScreens
import app.chirkut.ui.settings.settingsScreens
import app.chirkut.ui.start.startAndCallScreens

/** The screens each area of the app brings with it. */
internal fun NavGraphBuilder.featureScreens(navController: NavHostController, center: CallCenter?) {
    conversationScreens(navController)
    chatsScreens(navController)
    callEngineScreens(navController, center)
    announcementsScreens(navController, isAdmin = true)
    peopleScreens(navController)
    contactScreens(navController)
    startAndCallScreens(navController)
    settingsScreens(navController)
}
