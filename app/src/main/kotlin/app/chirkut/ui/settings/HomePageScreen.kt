package app.chirkut.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.chirkut.R
import app.chirkut.appearance.rememberUnlock
import app.chirkut.community.OwnedHome
import app.chirkut.community.OwnedServer
import app.chirkut.community.newSetupLink
import app.chirkut.ui.components.IconBlock
import app.chirkut.ui.components.PageHeader
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowDivider
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.shortAddress
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.start.nameCommunityRoute
import app.chirkut.ui.start.rememberOwnedHomes
import app.chirkut.ui.start.rememberToasting

/** One home of this phone: its communities, and everything that can be done with the home. */
@Composable
fun HomePageScreen(origin: String, nav: SettingsNav) {
    val homes by rememberOwnedHomes()
    val home = homes?.find { it.origin == origin } ?: return
    var version by remember { mutableIntStateOf(0) }
    val contents = rememberHomeContents(home, version)
    val perform = rememberToasting()
    // Runs from the page, because the question that asked for it closes at once.
    val page = HomePage(home, nav) { change ->
        perform {
            change(OwnedHome(home))
            version++
        }
    }
    Scaffold(topBar = { BackTopBar(nav.back) }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            PageHeader(shortAddress(origin), contentsLine(contents)) {
                IconBlock(R.drawable.ic_home)
            }
            if (contents is HomeContents.Listed) {
                for (community in contents.communities) {
                    key(community.id) { HomeCommunityRow(page, community) }
                }
            }
            RowDivider()
            HomeActionRows(home, nav)
            RemoveHomeRow(origin, contents, nav)
        }
    }
}

/** What a row of a home's page needs. [change] acts on the home and then reads it again. */
internal class HomePage(
    val home: OwnedServer,
    val nav: SettingsNav,
    val change: (suspend (OwnedHome) -> Unit) -> Unit
)

@Composable
private fun HomeActionRows(home: OwnedServer, nav: SettingsNav) {
    val startHere = rememberStartHere(home, nav)
    PageRow(RowLabel(R.string.home_start_here, R.drawable.ic_add), onClick = startHere)
    PageRow(
        RowLabel(R.string.settings_update_home, R.drawable.ic_update),
        onClick = { nav.open(updateHomeRoute(home.origin)) }
    )
    OwnerCodeRow(home)
}

// The screen lock is asked, because the home gives its setup link for the owner code.
@Composable
private fun rememberStartHere(home: OwnedServer, nav: SettingsNav): () -> Unit {
    val perform = rememberToasting()
    return rememberUnlock {
        perform {
            val link = home.newSetupLink()
            nav.open(nameCommunityRoute(link))
        }
    }
}
