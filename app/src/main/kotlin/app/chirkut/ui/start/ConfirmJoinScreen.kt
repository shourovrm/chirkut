package app.chirkut.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import app.chirkut.R
import app.chirkut.community.CommunityException
import app.chirkut.community.Problem
import app.chirkut.community.invitedCommunityName
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** The answer of the community of an invite link: its name, or why there is none. */
private class Invited(val name: String? = null, val problem: Problem? = null)

/** Names the community of an opened or scanned invite [link] and joins it after a tap. */
@Composable
fun ConfirmJoinScreen(link: String, form: JoinForm, onBack: () -> Unit) {
    val invited by produceState<Invited?>(initialValue = null, link) {
        value = try {
            Invited(name = invitedCommunityName(link))
        } catch (failed: CommunityException) {
            Invited(problem = failed.problem)
        }
    }
    StartScaffold(title = R.string.action_join_community, onBack = onBack) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (invited == null) CircularProgressIndicator()
            invited?.name?.let { InvitingCommunity(it) }
        }
        (form.state.problem ?: invited?.problem)?.let { ProblemLine(it) }
        StartButton(
            label = R.string.join_link_action,
            onClick = { form.onJoin(link) },
            enabled = invited != null && !form.state.busy
        )
    }
}

@Composable
private fun InvitingCommunity(name: String) {
    Avatar(name.take(1).uppercase(), colorIndex = 0, size = Sizes.largeAvatar)
    Text(name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text(
        text = stringResource(R.string.people_invite_approves),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
