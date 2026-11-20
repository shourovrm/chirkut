package app.chirkut.ui.announcements

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import java.time.LocalTime

/** Shows the chosen date; the calendar button opens the date picker. */
@Composable
fun DateField(value: String, onPicked: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    ReadOnlyField(value, stringResource(R.string.notice_event_date)) {
        IconButton(onClick = { picking = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_calendar_today),
                contentDescription = stringResource(R.string.notice_pick_date)
            )
        }
    }
    if (picking) {
        DateDialog(
            onPicked = {
                picking = false
                onPicked(it)
            },
            onDismiss = { picking = false }
        )
    }
}

/** Shows the chosen time; the clock button opens the time picker. */
@Composable
fun TimeField(value: String, onPicked: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    ReadOnlyField(value, stringResource(R.string.notice_event_time)) {
        IconButton(onClick = { picking = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_schedule),
                contentDescription = stringResource(R.string.notice_pick_time)
            )
        }
    }
    if (picking) {
        TimeDialog(
            onPicked = {
                picking = false
                onPicked(it)
            },
            onDismiss = { picking = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateDialog(onPicked: (String) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onPicked(formatDate(it)) } },
                enabled = state.selectedDateMillis != null
            ) {
                Text(stringResource(R.string.notice_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notice_cancel)) }
        }
    ) {
        DatePicker(state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(onPicked: (String) -> Unit, onDismiss: () -> Unit) {
    val now = LocalTime.now()
    val state = rememberTimePickerState(initialHour = now.hour, initialMinute = now.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onPicked(formatTime(state.hour, state.minute)) }) {
                Text(stringResource(R.string.notice_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notice_cancel)) }
        },
        text = { TimePicker(state) }
    )
}
