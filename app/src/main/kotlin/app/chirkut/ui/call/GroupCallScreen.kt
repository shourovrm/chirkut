package app.chirkut.ui.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.chirkut.R
import app.chirkut.call.CallPhase
import app.chirkut.ui.components.Avatar
import app.chirkut.ui.components.PersonAvatar
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing
import app.chirkut.ui.theme.callColors

private const val PER_ROW = 2

/** One place in a voice call with several people: a photo, a name and how they stand. */
private class Place(val party: CallParty, val name: String, val line: String, val speaking: Boolean)

/**
 * A voice call with several people: the person called first names the call at the top,
 * everyone in it is shown two to a row in a list that scrolls, and the controls stay at the
 * bottom.
 */
@Composable
fun GroupCallScreen(party: CallParty, status: CallStatus, actions: CallActions) {
    val places = status.people.map { placeOf(it) }
    val own = rememberOwnParty()
    val ownLine = if (status.switches.muted) stringResource(R.string.call_muted) else ""
    val ownPlace = own?.let { Place(it, stringResource(R.string.call_you), ownLine, false) }
    val everyone = listOfNotNull(ownPlace).let { places + it }
    CallGround {
        CallHeader(party, status, actions)
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Watermark(modifier = Modifier.fillMaxWidth())
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.dp24)
            ) {
                for (row in everyone.chunked(PER_ROW)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (place in row) PlaceView(place, Modifier.weight(1f))
                        if (row.size < PER_ROW) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        CallControls(videoOn = false, status = status, actions = actions)
    }
}

@Composable
private fun placeOf(person: OnCall): Place {
    val connection = personLine(person.phase)
    val muted = connection.isEmpty() && person.voice.muted
    val line = if (muted) stringResource(R.string.call_muted) else connection
    return Place(person.party, person.party.name, line, person.voice.speaking)
}

/** The line under a person in a call: still being called, or their connection coming back. */
@Composable
fun personLine(phase: CallPhase): String = when (phase) {
    CallPhase.Calling -> stringResource(R.string.call_state_calling)
    CallPhase.Ringing -> stringResource(R.string.call_state_ringing)
    CallPhase.Connecting -> stringResource(R.string.call_state_connecting)
    CallPhase.Reconnecting -> stringResource(R.string.call_state_reconnecting)
    CallPhase.Connected, CallPhase.Ended -> ""
}

@Composable
private fun PlaceView(place: Place, modifier: Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        val outlined = Modifier.speakingOutline(place.speaking, MaterialTheme.shapes.medium)
        Box(modifier = outlined) {
            PersonAvatar(place.party.memberKey, Sizes.largeAvatar) {
                Avatar(place.party.initials, place.party.colorIndex, Sizes.largeAvatar)
            }
        }
        Text(
            text = place.name,
            style = MaterialTheme.typography.titleMedium,
            color = callColors().content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = place.line,
            style = MaterialTheme.typography.labelMedium,
            color = callColors().contentVariant
        )
    }
}
