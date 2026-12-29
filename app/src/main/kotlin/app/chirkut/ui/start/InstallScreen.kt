package app.chirkut.ui.start

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.community.NewHome
import app.chirkut.community.Problem
import app.chirkut.community.SetupStage
import app.chirkut.ui.theme.Spacing

/** Runs [install] and shows how far it is. After a failure it can run again as it was. */
@Composable
fun InstallScreen(
    install: suspend (onStage: (SetupStage) -> Unit) -> NewHome,
    onBack: () -> Unit,
    onInstalled: (NewHome) -> Unit
) {
    var tries by remember { mutableIntStateOf(0) }
    var reached by remember { mutableStateOf<SetupStage?>(null) }
    var problem by remember { mutableStateOf<Problem?>(null) }
    LaunchedEffect(tries) {
        reached = null
        problem = null
        problem = attempt { onInstalled(install { reached = it }) }
    }
    StartScaffold(title = R.string.home_title, onBack = onBack) {
        StageList(reached, failed = problem != null)
        val failed = problem
        if (failed == null) {
            HomeNote(R.string.home_working)
        } else {
            ProblemLine(failed)
            Spacer(Modifier.weight(1f))
            StartButton(label = R.string.home_try_again, onClick = { tries++ })
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_another_code))
            }
        }
    }
}

// The stage after the last one reached is the one that runs, or that failed.
@Composable
private fun StageList(reached: SetupStage?, failed: Boolean) {
    val current = if (reached == null) 0 else reached.ordinal + 1
    for (stage in SetupStage.entries) {
        when {
            stage.ordinal < current -> StageRow(stage.label) { StageIcon(R.drawable.ic_check) }
            stage.ordinal > current -> StageRow(stage.label) {
                StageIcon(R.drawable.ic_radio_button_unchecked)
            }
            failed -> StageRow(R.string.home_not_made) {
                Icon(
                    painter = painterResource(R.drawable.ic_error_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            }
            else -> StageRow(stage.label) { CircularProgressIndicator(Modifier.size(Spacing.dp24)) }
        }
    }
}

private val SetupStage.label: Int
    get() = when (this) {
        SetupStage.CodeAccepted -> R.string.home_stage_accepted
        SetupStage.HomeMade -> R.string.home_stage_made
        SetupStage.Ready -> R.string.home_stage_ready
    }

@Composable
private fun StageIcon(@DrawableRes icon: Int) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun StageRow(@StringRes label: Int, sign: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.dp16)
    ) {
        sign()
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
    }
}
