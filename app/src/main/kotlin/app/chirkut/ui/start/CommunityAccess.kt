package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.community.CommunityService
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord

/** The community service the application keeps. */
@Composable
fun rememberCommunityService(): CommunityService =
    (LocalContext.current.applicationContext as ChirkutApplication).community

/**
 * The community this phone belongs to, or null when it is in none. A record whose
 * standing is Waiting means the person joined and an admin has not yet let them in.
 */
@Composable
fun rememberCommunity(): State<CommunityRecord?> =
    rememberCommunityService().community.collectAsState()

/** The people of the community this phone knows, including those still waiting. */
@Composable
fun rememberMembers(): State<List<MemberRecord>> {
    val application = LocalContext.current.applicationContext as ChirkutApplication
    val members = remember { application.database.communityMembers().observe() }
    return members.collectAsState(initial = emptyList())
}
