package app.chirkut.ui.start

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

private enum class Place { MyHome, NewHome }

/** What the buttons of Where should it live do. */
class PlaceActions(val onBack: () -> Unit, val onMyHome: () -> Unit, val onNewHome: () -> Unit)

/** Asks where the new community should live: in the home the person owns, or in a new one. */
@Composable
fun StartPlaceScreen(homeAddress: String, actions: PlaceActions, state: FormState) {
    var place by rememberSaveable { mutableStateOf(Place.MyHome) }
    StartScaffold(title = R.string.start_action_start, onBack = actions.onBack) {
        Text(stringResource(R.string.place_title), style = MaterialTheme.typography.titleMedium)
        PlaceOption(selected = place == Place.MyHome, onSelect = { place = Place.MyHome }) {
            val hint = stringResource(R.string.place_my_home_hint)
            PlaceText(R.string.place_my_home, listOf(homeAddress, hint))
        }
        PlaceOption(selected = place == Place.NewHome, onSelect = { place = Place.NewHome }) {
            PlaceText(R.string.place_new_home, listOf(stringResource(R.string.place_new_home_hint)))
        }
        state.problem?.let { ProblemLine(it) }
        Spacer(Modifier.weight(1f))
        StartButton(
            label = R.string.home_continue,
            onClick = { if (place == Place.MyHome) actions.onMyHome() else actions.onNewHome() },
            enabled = !state.busy
        )
    }
}

@Composable
private fun PlaceOption(selected: Boolean, onSelect: () -> Unit, text: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        text()
    }
}

@Composable
private fun PlaceText(@StringRes title: Int, lines: List<String>) {
    Column(Modifier.padding(start = Spacing.dp16)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        for (line in lines) {
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
