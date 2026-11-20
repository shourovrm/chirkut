package app.chirkut.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.ConversationSizes
import app.chirkut.ui.theme.Spacing

@Composable
fun VoiceMessage(content: VoiceContent) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        FilledIconButton(onClick = {}) {
            Icon(
                painter = painterResource(R.drawable.ic_play_arrow),
                contentDescription = stringResource(R.string.conversation_play)
            )
        }
        Waveform(content.waveform)
        Text(text = content.duration, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun Waveform(bars: List<Float>) {
    Row(
        modifier = Modifier.height(ConversationSizes.waveformHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConversationSizes.waveformBar)
    ) {
        for (bar in bars) {
            Box(
                Modifier
                    .width(ConversationSizes.waveformBar)
                    .fillMaxHeight(bar)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}
