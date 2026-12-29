package app.chirkut.ui.start

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

/** One step of a guide: what to do, a line of help, and a picture of the button to look for. */
class GuideStep(
    @StringRes val text: Int,
    @StringRes val hint: Int? = null,
    val button: ButtonPicture? = null
)

/** A button on a page of Cloudflare. [name] is read aloud in place of the picture. */
class ButtonPicture(@DrawableRes val picture: Int, @StringRes val name: Int)

/** The steps of a guide, each with its number. */
@Composable
fun NumberedSteps(steps: List<GuideStep>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
        steps.forEachIndexed { index, step -> StepRow(number = index + 1, step) }
    }
}

@Composable
private fun StepRow(number: Int, step: GuideStep) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)) {
        StepNumber(number)
        Column(
            modifier = Modifier.padding(top = Spacing.dp4),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp4)
        ) {
            Text(stringResource(step.text), style = MaterialTheme.typography.bodyLarge)
            step.hint?.let { HomeNote(it) }
            step.button?.let { Image(painterResource(it.picture), stringResource(it.name)) }
        }
    }
}

@Composable
private fun StepNumber(number: Int) {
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
}

/** How far a person is in the pages of a guide. */
@Composable
fun StepProgress(page: Int, pages: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        LinearProgressIndicator(
            progress = { page.toFloat() / pages },
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.start_progress, page, pages),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
