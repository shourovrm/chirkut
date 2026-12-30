package app.chirkut.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import app.chirkut.R
import app.chirkut.community.OwnedServer
import app.chirkut.ui.components.OpensMark
import app.chirkut.ui.components.PageRow
import app.chirkut.ui.components.RowDivider
import app.chirkut.ui.components.RowLabel
import app.chirkut.ui.components.RowName
import app.chirkut.ui.components.shortAddress
import app.chirkut.ui.start.ADD_YOUR_HOME
import app.chirkut.ui.start.SET_UP_HOME
import app.chirkut.ui.start.rememberOwnedHomes

/** The homes this phone owns, and the two ways to get another one. */
@Composable
fun MyHomesScreen(nav: SettingsNav) {
    val homes by rememberOwnedHomes()
    SettingsPage(R.string.settings_homes, nav.back) {
        for (home in homes.orEmpty()) {
            HomeRow(home) { nav.open(homePageRoute(home.origin)) }
        }
        RowDivider()
        PageRow(
            RowLabel(R.string.home_set_up, R.drawable.ic_add),
            onClick = { nav.open(SET_UP_HOME) }
        )
        PageRow(
            RowLabel(R.string.start_action_use_home, R.drawable.ic_key),
            onClick = { nav.open(ADD_YOUR_HOME) }
        )
    }
}

@Composable
private fun HomeRow(home: OwnedServer, onClick: () -> Unit) {
    val line = contentsLine(rememberHomeContents(home))
    ListItem(
        headlineContent = { RowName(shortAddress(home.origin)) },
        supportingContent = { Text(line) },
        leadingContent = { Icon(painterResource(R.drawable.ic_home), contentDescription = null) },
        trailingContent = { OpensMark() },
        modifier = Modifier.clickable(onClick = onClick)
    )
}
