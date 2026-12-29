package app.chirkut.ui

import app.chirkut.ChirkutApplication

// A person without a profile is first asked for a name, everyone else on the Chats tab. The
// communities are loaded first, so that Chats does not show "No community yet" for a moment.
internal suspend fun startRouteOf(app: ChirkutApplication): String {
    if (app.database.ownProfile().get() == null) return FIRST_PROFILE
    app.communities.resume()
    return Tab.Chats.route
}
