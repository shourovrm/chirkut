package app.chirkut.ui.start

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.OwnedServer
import app.chirkut.ui.components.OptionCard
import app.chirkut.ui.components.OptionText
import app.chirkut.ui.components.shortAddress

/** Asks where the new community should live: in one of the person's [homes], or in a new one. */
@Composable
fun StartPlaceScreen(homes: List<OwnedServer>, actions: PlaceActions, state: FormState) {
    // The address of the chosen home. Null stands for a new one.
    var place by rememberSaveable { mutableStateOf<String?>(homes.first().origin) }
    StartScaffold(title = R.string.start_action_start, onBack = actions.onBack) {
        Text(stringResource(R.string.place_title), style = MaterialTheme.typography.titleLarge)
        for (home in homes) {
            OptionCard(selected = place == home.origin, onSelect = { place = home.origin }) {
                val hint = stringResource(R.string.place_my_home_hint)
                val address = shortAddress(home.origin)
                OptionText(R.string.place_my_home, listOf(address, hint))
            }
        }
        OptionCard(selected = place == null, onSelect = { place = null }) {
            val hint = stringResource(R.string.place_new_home_hint)
            OptionText(R.string.place_new_home, listOf(hint))
        }
        state.problem?.let { ProblemLine(it) }
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.home_continue,
            onClick = {
                val home = homes.find { it.origin == place }
                if (home == null) actions.onNewHome() else actions.onMyHome(home)
            },
            enabled = !state.busy
        )
    }
}

/** What the buttons of Where should it live do. */
class PlaceActions(
    val onBack: () -> Unit,
    val onMyHome: (OwnedServer) -> Unit,
    val onNewHome: () -> Unit
)
