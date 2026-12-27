package app.chirkut.ui.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.CallNoticeColor
import app.chirkut.ui.theme.OnCallNoticeColor
import app.chirkut.ui.theme.Spacing

/** Says that the connection is weak and offers to go on without pictures. */
@Composable
fun WeakConnectionStrip(onVoiceOnly: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = CallNoticeColor,
        contentColor = OnCallNoticeColor
    ) {
        Row(
            modifier = Modifier.padding(start = Spacing.dp16, end = Spacing.dp4),
            horizontalArrangement = Arrangement.spacedBy(Spacing.dp8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null)
            Text(
                text = stringResource(R.string.call_weak),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onVoiceOnly,
                colors = ButtonDefaults.textButtonColors(contentColor = OnCallNoticeColor)
            ) {
                Text(stringResource(R.string.call_voice_only))
            }
        }
    }
}
