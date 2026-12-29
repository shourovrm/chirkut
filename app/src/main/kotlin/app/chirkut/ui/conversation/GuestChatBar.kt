package app.chirkut.ui.conversation

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.CommunityException
import app.chirkut.community.endGuestChat
import app.chirkut.community.toBase64Url
import app.chirkut.storage.GuestChat
import app.chirkut.ui.components.LossButton
import app.chirkut.ui.start.rememberCommunityService
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** The guest chat with the person who has this member key, as hex. Null when they are no guest. */
@Composable
fun rememberGuestChat(personKey: String?): GuestChat? {
    val service = rememberCommunityService()
    val guests by remember(service) { service.database.communityMembers().observeGuests() }
        .collectAsState(initial = emptyList())
    val key = personKey?.hexToByteArray()?.toBase64Url()
    return guests.firstOrNull { it.guestKey == key }
}

/** "Guest · ends 12 Dec", or "Guest · ended"; null for a chat that is not with a guest. */
@Composable
fun guestNote(guest: GuestChat?): String? {
    val date = guest?.let {
        DateTimeFormatter.ofPattern("d MMM")
            .format(Instant.ofEpochMilli(it.endsAt).atZone(ZoneId.systemDefault()))
    }
    return when {
        guest == null || date == null -> null
        guest.ended -> stringResource(R.string.guest_ended)
        else -> stringResource(R.string.guest_ends, date)
    }
}

/**
 * Asks, then ends the open guest chat; its note then says it ended. Null when the chat is
 * not with a guest, or is over already.
 */
@Composable
fun rememberEndGuestChat(guest: GuestChat?, name: String): (() -> Unit)? {
    val service = rememberCommunityService()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    if (guest == null || guest.ended) return null
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.guest_end_title, name)) },
            text = { Text(stringResource(R.string.guest_end_body)) },
            confirmButton = {
                LossButton(R.string.guest_end) {
                    asking = false
                    scope.launch {
                        try {
                            service.endGuestChat(guest)
                        } catch (refused: CommunityException) {
                            Toast.makeText(
                                context,
                                refused.problem.message,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { asking = false }) {
                    Text(stringResource(R.string.people_cancel))
                }
            }
        )
    }
    return { asking = true }
}
