package app.chirkut.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** The steps of a guide, each with its number. */
@Composable
fun NumberedSteps(steps: List<Int>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
        steps.forEachIndexed { index, step ->
            StepRow(number = index + 1, text = stringResource(step))
        }
    }
}

@Composable
private fun StepRow(number: Int, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(Spacing.dp32)
                .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.start_step_number, number),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}
