package app.chirkut.ui.call

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

enum class CallProblem(@StringRes val label: Int) {
    VoiceCutOut(R.string.rating_voice_cut_out),
    Delay(R.string.rating_delay),
    Echo(R.string.rating_echo),
    CouldNotHear(R.string.rating_could_not_hear),
    Dropped(R.string.rating_dropped)
}

/** The answer to "How was the call?"; [good] is null when the person chose nothing. */
data class CallFeedback(val good: Boolean?, val problems: Set<CallProblem>)

/** For test builds: asks how the call was, and which problems it had when it was bad. */
@Composable
fun CallRatingScreen(partyName: String, elapsed: String, onDone: (CallFeedback) -> Unit) {
    var good by remember { mutableStateOf<Boolean?>(null) }
    var problems by remember { mutableStateOf(emptySet<CallProblem>()) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(Spacing.dp16),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        RatingHeader(partyName, elapsed)
        GoodOrBad(good) { choice ->
            good = choice
            problems = emptySet()
        }
        if (good == false) {
            ProblemChips(problems) { problem ->
                problems = if (problem in problems) problems - problem else problems + problem
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = { onDone(CallFeedback(good, problems)) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(stringResource(R.string.rating_done))
        }
    }
}

@Composable
private fun RatingHeader(partyName: String, elapsed: String) {
    Text(text = partyName, style = MaterialTheme.typography.headlineMedium)
    Text(
        text = stringResource(R.string.rating_ended, elapsed),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = stringResource(R.string.rating_title),
        style = MaterialTheme.typography.bodyLarge
    )
}

@Composable
private fun GoodOrBad(good: Boolean?, onChoose: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.dp8)) {
        RatingChip(GoodRating, selected = good == true) { onChoose(true) }
        RatingChip(BadRating, selected = good == false) { onChoose(false) }
    }
}

private data class Rating(@StringRes val label: Int, @DrawableRes val icon: Int)

private val GoodRating = Rating(R.string.rating_good, R.drawable.ic_thumb_up)
private val BadRating = Rating(R.string.rating_bad, R.drawable.ic_thumb_down)

@Composable
private fun RatingChip(rating: Rating, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(rating.label)) },
        leadingIcon = {
            Icon(painter = painterResource(rating.icon), contentDescription = null)
        },
        shape = MaterialTheme.shapes.small
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProblemChips(selected: Set<CallProblem>, onToggle: (CallProblem) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp8, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Spacing.dp8)
    ) {
        for (problem in CallProblem.entries) {
            FilterChip(
                selected = problem in selected,
                onClick = { onToggle(problem) },
                label = { Text(stringResource(problem.label)) },
                shape = MaterialTheme.shapes.small
            )
        }
    }
}
