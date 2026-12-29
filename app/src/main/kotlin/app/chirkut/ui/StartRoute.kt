package app.chirkut.ui

import app.chirkut.ChirkutApplication

// A person without a profile starts at the welcome screen, everyone else on the Chats tab. The
// communities are loaded first, so that Chats does not show "No community yet" for a moment.
internal suspend fun startRouteOf(app: ChirkutApplication): String {
    if (app.database.ownProfile().get() == null) return WELCOME
    app.communities.resume()
    return Tab.Chats.route
}
