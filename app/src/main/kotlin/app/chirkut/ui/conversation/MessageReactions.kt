package app.chirkut.ui.conversation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import app.chirkut.R
import app.chirkut.messaging.REACTIONS
import app.chirkut.storage.StoredReaction
import app.chirkut.ui.theme.Spacing

private const val SEVERAL = 1

// The spoken name of each reaction, in the order of REACTIONS.
private val reactionLabels = listOf(R.string.reaction_like, R.string.reaction_love)

/** How many members gave one reaction to a message, and whether the reader is one of them. */
data class ReactionCount(val emoji: String, val count: Int, val own: Boolean)

/** The reactions given to one message as counts, in the order of REACTIONS. */
fun reactionCounts(reactions: List<StoredReaction>, ownKey: String): List<ReactionCount> =
    REACTIONS.mapNotNull { emoji ->
        val given = reactions.filter { it.emoji == emoji }
        if (given.isEmpty()) {
            null
        } else {
            ReactionCount(emoji, given.size, own = given.any { it.memberKey == ownKey })
        }
    }

@StringRes
private fun labelOf(emoji: String): Int = reactionLabels[REACTIONS.indexOf(emoji)]

/** The row of reactions to give, above the one selected message. */
@Composable
fun ReactionPicker(message: ChatMessage, state: ConversationState) {
    if (state.selectedIds != setOf(message.id) || !state.canReactTo(message)) return
    Surface(
        modifier = Modifier.padding(bottom = Spacing.dp4),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row {
            for (emoji in REACTIONS) {
                val own = message.reactions.any { it.emoji == emoji && it.own }
                PickerButton(emoji, own) { state.react(message, emoji) }
            }
        }
    }
}

@Composable
private fun PickerButton(emoji: String, own: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(Spacing.dp48),
        shape = MaterialTheme.shapes.small,
        color = if (own) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        val label = stringResource(labelOf(emoji))
        Text(
            text = emoji,
            modifier = Modifier
                .padding(Spacing.dp8)
                .clearAndSetSemantics { contentDescription = label },
            style = MaterialTheme.typography.titleLarge
        )
    }
}

/** The reactions given to a message, under its bubble. */
@Composable
fun ReactionChips(message: ChatMessage, state: ConversationState) {
    if (message.reactions.isEmpty()) return
    Row(
        modifier = Modifier.padding(top = Spacing.dp4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp4)
    ) {
        for (reaction in message.reactions) {
            ReactionChip(reaction) {
                if (state.selecting) {
                    state.toggle(message.id)
                } else {
                    state.react(message, reaction.emoji)
                }
            }
        }
    }
}

@Composable
private fun ReactionChip(reaction: ReactionCount, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val name = stringResource(labelOf(reaction.emoji))
    val spoken = if (reaction.own) {
        stringResource(R.string.reaction_chip_own, name, reaction.count)
    } else {
        stringResource(R.string.reaction_chip, name, reaction.count)
    }
    val shown = if (reaction.count > SEVERAL) {
        reaction.emoji + " " + reaction.count
    } else {
        reaction.emoji
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (reaction.own) colors.primaryContainer else colors.surfaceContainerHigh
    ) {
        Text(
            text = shown,
            modifier = Modifier
                .padding(horizontal = Spacing.dp8, vertical = Spacing.dp4)
                .clearAndSetSemantics { contentDescription = spoken },
            style = MaterialTheme.typography.labelLarge
        )
    }
}
