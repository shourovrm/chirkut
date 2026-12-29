package app.chirkut.ui.start

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.chirkut.R
import app.chirkut.community.OwnedServer
import app.chirkut.ui.theme.Spacing

/** Asks where the new community should live: in one of the person's [homes], or in a new one. */
@Composable
fun StartPlaceScreen(homes: List<OwnedServer>, actions: PlaceActions, state: FormState) {
    // The address of the chosen home. Null stands for a new one.
    var place by rememberSaveable { mutableStateOf<String?>(homes.first().origin) }
    StartScaffold(title = R.string.start_action_start, onBack = actions.onBack) {
        Text(stringResource(R.string.place_title), style = MaterialTheme.typography.titleLarge)
        for (home in homes) {
            PlaceOption(selected = place == home.origin, onSelect = { place = home.origin }) {
                val hint = stringResource(R.string.place_my_home_hint)
                val address = home.origin.removePrefix("https://")
                PlaceText(R.string.place_my_home, listOf(address, hint))
            }
        }
        PlaceOption(selected = place == null, onSelect = { place = null }) {
            PlaceText(R.string.place_new_home, listOf(stringResource(R.string.place_new_home_hint)))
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

@Composable
private fun PlaceOption(selected: Boolean, onSelect: () -> Unit, text: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val outline = if (selected) colors.primary else colors.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.surfaceContainerLowest)
            .border(2.dp, outline, MaterialTheme.shapes.medium)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(Spacing.dp16),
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
