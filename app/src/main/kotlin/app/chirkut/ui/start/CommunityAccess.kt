package app.chirkut.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import app.chirkut.ChirkutApplication
import app.chirkut.community.Communities
import app.chirkut.community.CommunityService
import app.chirkut.community.JoinedCommunity
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.MemberRecord

/** Every community of this phone, and which one is shown. */
@Composable
fun rememberCommunities(): Communities =
    (LocalContext.current.applicationContext as ChirkutApplication).communities

/** The service of the community that is shown. */
@Composable
fun rememberCommunityService(): CommunityService =
    rememberCommunities().shown.collectAsState().value

/** The communities this phone is in or waits for, in the order they were joined. */
@Composable
fun rememberJoinedCommunities(): State<List<JoinedCommunity>> =
    rememberCommunities().joined.collectAsState(initial = emptyList())

/**
 * The community that is shown, or null when this phone is in none. A record whose
 * standing is Waiting means the person joined and an admin has not yet let them in.
 */
@Composable
fun rememberCommunity(): State<CommunityRecord?> =
    rememberCommunityService().community.collectAsState()

/** The people this phone knows in the community of [service], including those still waiting. */
@Composable
fun rememberMembers(
    service: CommunityService = rememberCommunityService()
): State<List<MemberRecord>> = service.memberRecords.collectAsState(initial = emptyList())
