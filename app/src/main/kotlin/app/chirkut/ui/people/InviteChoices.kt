package app.chirkut.ui.people

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.InviteLifetime
import app.chirkut.community.InvitePeople
import app.chirkut.community.InviteTerms
import app.chirkut.ui.theme.Spacing

/** Asks how many people a new link is for and how long it works, then makes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewLinkSheet(onMake: (InviteTerms) -> Unit, onDismiss: () -> Unit) {
    var people by rememberSaveable { mutableStateOf(InvitePeople.Group) }
    var lifetime by rememberSaveable { mutableStateOf(InviteLifetime.Week) }
    // Opened in full, or the button at its end is cut off on a small screen.
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            modifier = Modifier.padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            Text(
                text = stringResource(R.string.people_new_link),
                style = MaterialTheme.typography.titleMedium
            )
            TermsChoices(InviteTerms(lifetime, people)) { terms ->
                people = terms.people
                lifetime = terms.lifetime
            }
            Text(
                text = stringResource(R.string.people_invite_replaces),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { onMake(InviteTerms(lifetime, people)) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) { Text(stringResource(R.string.people_make_link)) }
        }
    }
}

@Composable
private fun TermsChoices(selected: InviteTerms, onChoose: (InviteTerms) -> Unit) {
    ChoiceRow {
        for (people in InvitePeople.entries) {
            ChoiceChip(people.label(), people == selected.people) {
                onChoose(selected.copy(people = people))
            }
        }
    }
    ChoiceRow {
        for (lifetime in InviteLifetime.entries) {
            ChoiceChip(lifetime.label(), lifetime == selected.lifetime) {
                onChoose(selected.copy(lifetime = lifetime))
            }
        }
    }
}

@Composable
private fun ChoiceRow(chips: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        chips()
    }
}

@Composable
private fun ChoiceChip(@StringRes label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(label)) },
        shape = MaterialTheme.shapes.small
    )
}

@StringRes
private fun InvitePeople.label(): Int = when (this) {
    InvitePeople.One -> R.string.people_invite_one
    InvitePeople.Group -> R.string.people_invite_group
}

@StringRes
private fun InviteLifetime.label(): Int = when (this) {
    InviteLifetime.Hour -> R.string.people_invite_hour
    InviteLifetime.Day -> R.string.people_invite_day
    InviteLifetime.Week -> R.string.people_invite_week
}
