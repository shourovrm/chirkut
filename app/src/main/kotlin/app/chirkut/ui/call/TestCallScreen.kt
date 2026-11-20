package app.chirkut.ui.call

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.call.LiveStats
import app.chirkut.call.LoopbackCall
import app.chirkut.ui.theme.Spacing
import kotlin.math.roundToInt

private val TEST_CALL_PERMISSIONS = arrayOf(
    Manifest.permission.RECORD_AUDIO,
    Manifest.permission.POST_NOTIFICATIONS
)

/**
 * Starts a call from this phone to itself. The person speaks and hears their own voice
 * through the earpiece, while the screen shows how the sound is travelling.
 */
@Composable
fun TestCallScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var call by remember { mutableStateOf<LoopbackCall?>(null) }
    var microphoneOff by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { call?.stop() } }
    val askPermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        microphoneOff = granted[Manifest.permission.RECORD_AUDIO] != true
        if (!microphoneOff) call = LoopbackCall(context) { call = null }.also { it.start() }
    }
    val onPress = {
        val running = call
        if (running == null) askPermissions.launch(TEST_CALL_PERMISSIONS) else running.stop()
    }
    Scaffold(topBar = { TestCallTopBar(onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            TestCallBody(call, microphoneOff, onPress)
        }
    }
}

@Composable
private fun ColumnScope.TestCallBody(
    call: LoopbackCall?,
    microphoneOff: Boolean,
    onPress: () -> Unit
) {
    Text(
        text = stringResource(R.string.test_call_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (microphoneOff) {
        Text(
            text = stringResource(R.string.test_call_microphone_off),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
    if (call != null) RunningTest(call)
    Spacer(Modifier.weight(1f))
    val label = if (call == null) R.string.test_call_start else R.string.test_call_stop
    Button(
        onClick = onPress,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun RunningTest(call: LoopbackCall) {
    val state by call.state.collectAsState()
    val stats by call.liveStats.collectAsState()
    val status = state.toStatus(lowData = false)
    Text(text = callStateLine(status), style = MaterialTheme.typography.titleMedium)
    TestNumbers(stats)
}

@Composable
private fun TestNumbers(stats: LiveStats) {
    val lost = stringResource(R.string.test_call_count, stats.packetsLost)
    val jitter = stringResource(R.string.test_call_milliseconds, stats.jitterMillis.roundToInt())
    val roundTrip = stringResource(
        R.string.test_call_milliseconds,
        stats.roundTripMillis.roundToInt()
    )
    val bitrate = stringResource(R.string.test_call_kbps, stats.bitrateKbps.roundToInt())
    Column {
        NumberRow(R.string.test_call_packets_lost, lost)
        NumberRow(R.string.test_call_jitter, jitter)
        NumberRow(R.string.test_call_round_trip, roundTrip)
        NumberRow(R.string.test_call_bitrate, bitrate)
    }
}

@Composable
private fun NumberRow(@StringRes label: Int, value: String) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        trailingContent = { Text(value) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TestCallTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.test_call_title)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back)
                )
            }
        }
    )
}
