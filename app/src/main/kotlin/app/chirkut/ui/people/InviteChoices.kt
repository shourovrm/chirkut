package app.chirkut.ui.people

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.InviteLifetime
import app.chirkut.community.InvitePeople
import app.chirkut.community.InviteTerms
import app.chirkut.ui.theme.Spacing

/** How many people an invite is for, and how long it works. */
@Composable
fun TermsChoices(selected: InviteTerms, onChoose: (InviteTerms) -> Unit) {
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8, Alignment.CenterHorizontally)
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
internal fun InviteLifetime.label(): Int = when (this) {
    InviteLifetime.Hour -> R.string.people_invite_hour
    InviteLifetime.Day -> R.string.people_invite_day
    InviteLifetime.Week -> R.string.people_invite_week
}
