package app.chirkut.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.appearance.rememberUnlock
import app.chirkut.community.OwnedServer
import app.chirkut.community.newSetupLink
import app.chirkut.ui.components.OptionCard
import app.chirkut.ui.components.OptionText
import app.chirkut.ui.components.shortAddress
import app.chirkut.ui.start.FormState
import app.chirkut.ui.start.ProblemLine
import app.chirkut.ui.start.SET_UP_HOME
import app.chirkut.ui.start.StartButton
import app.chirkut.ui.start.attempt
import app.chirkut.ui.start.rememberCommunity
import app.chirkut.ui.start.rememberCommunityService
import app.chirkut.ui.start.rememberOwnedHomes
import app.chirkut.ui.theme.Spacing
import kotlinx.coroutines.launch

// Stands for a home that is not set up yet, where the others are addresses.
private const val NEW_HOME = ""

/** Where the copy of the community is, and for an admin the way to choose where it lives. */
@Composable
fun BackupHomeScreen(nav: SettingsNav) {
    var version by remember { mutableIntStateOf(0) }
    val copy = rememberCopyState(version)
    var choosing by rememberSaveable { mutableStateOf(false) }
    SettingsPage(R.string.backup_copy, nav.back) {
        Column(
            modifier = Modifier.padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            when {
                copy is CopyState.Waiting -> Text(stringResource(R.string.backup_waiting))
                copy is CopyState.At && !choosing -> CurrentCopy(copy.origin) { choosing = true }
                else -> CopyPlaces(nav) {
                    choosing = false
                    version++
                }
            }
        }
    }
}

@Composable
private fun CurrentCopy(origin: String, onChooseAnother: () -> Unit) {
    Text(shortAddress(origin), style = MaterialTheme.typography.titleMedium)
    TextButton(onClick = onChooseAnother) {
        Text(stringResource(R.string.backup_other_home))
    }
}

// The homes of this phone that hold neither the community nor its copy, and a new one.
@Composable
private fun CopyPlaces(nav: SettingsNav, onAdded: () -> Unit) {
    val community by rememberCommunity()
    val homes by rememberOwnedHomes()
    val record = community ?: return
    val taken = listOfNotNull(record.address().origin, record.backup()?.origin)
    val offered = homes?.filterNot { it.origin in taken } ?: return
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val place = picked ?: offered.firstOrNull()?.origin ?: NEW_HOME
    val adding = rememberCopyAdding(onAdded)
    Text(stringResource(R.string.backup_where), style = MaterialTheme.typography.titleLarge)
    CopyOptions(offered, place) { picked = it }
    adding.state.problem?.let { ProblemLine(it) }
    // While the community is ending nobody has to agree.
    if (record.home.deletesAt == 0L) Text(stringResource(R.string.backup_owner_once))
    StartButton(
        label = R.string.home_continue,
        onClick = {
            val home = offered.find { it.origin == place }
            if (home == null) nav.open(SET_UP_HOME) else adding.add(home)
        },
        enabled = !adding.state.busy
    )
}

@Composable
private fun CopyOptions(homes: List<OwnedServer>, place: String, onPick: (String) -> Unit) {
    for (home in homes) {
        OptionCard(selected = place == home.origin, onSelect = { onPick(home.origin) }) {
            OptionText(R.string.place_my_home, listOf(shortAddress(home.origin)))
        }
    }
    OptionCard(selected = place == NEW_HOME, onSelect = { onPick(NEW_HOME) }) {
        val hint = stringResource(R.string.backup_new_home_hint)
        OptionText(R.string.place_new_home, listOf(hint))
    }
}

private class CopyAdding(val state: FormState, val add: (OwnedServer) -> Unit)

// Puts the copy in a home of this phone, after the screen lock as for any use of its code.
@Composable
private fun rememberCopyAdding(onAdded: () -> Unit): CopyAdding {
    val service = rememberCommunityService()
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(FormState()) }
    var chosen by remember { mutableStateOf<OwnedServer?>(null) }
    val confirmLock = rememberUnlock {
        val home = chosen ?: return@rememberUnlock
        scope.launch {
            state = FormState(busy = true)
            state = FormState(attempt { service.backup.add(home.newSetupLink()) })
            if (state.problem == null) onAdded()
        }
    }
    return CopyAdding(state) {
        chosen = it
        confirmLock()
    }
}
