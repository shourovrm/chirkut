package app.chirkut.ui.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CommunityException
import app.chirkut.community.HomeCommunity
import app.chirkut.community.OwnedHome
import app.chirkut.community.OwnedServer
import app.chirkut.community.Problem

/** What a home of this phone holds, as far as it has said. */
internal sealed interface HomeContents {
    data object Reading : HomeContents

    class Listed(val communities: List<HomeCommunity>) : HomeContents

    class Failed(val problem: Problem) : HomeContents
}

/** What the home of [server] holds. A new [version] asks again. */
@Composable
internal fun rememberHomeContents(server: OwnedServer, version: Int = 0): HomeContents {
    val contents by produceState<HomeContents>(HomeContents.Reading, server.origin, version) {
        value = try {
            HomeContents.Listed(OwnedHome(server).communities())
        } catch (failed: CommunityException) {
            HomeContents.Failed(failed.problem)
        }
    }
    return contents
}

/** The line about a home: how many communities it holds, or why that is not known. */
@Composable
internal fun contentsLine(contents: HomeContents): String = when (contents) {
    HomeContents.Reading -> ""
    is HomeContents.Failed -> stringResource(homeFailureLabel(contents.problem))
    is HomeContents.Listed -> countLine(contents.communities.size)
}

@Composable
private fun countLine(count: Int): String = if (count == 0) {
    stringResource(R.string.home_empty)
} else {
    pluralStringResource(R.plurals.home_communities, count, count)
}

/** The short words for a home that did not list its communities. */
@StringRes
internal fun homeFailureLabel(problem: Problem): Int = when (problem) {
    Problem.NotReached -> R.string.home_not_reachable
    Problem.UpdateNeeded -> R.string.home_update_needed
    else -> problem.message
}
