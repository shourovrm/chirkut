package app.chirkut.ui.settings

import android.media.RingtoneManager
import androidx.compose.runtime.Composable
import app.chirkut.R
import app.chirkut.settings.LowData
import app.chirkut.settings.UnknownCallers
import app.chirkut.ui.call.TEST_CALL_ROUTE
import app.chirkut.ui.components.RowDivider

@Composable
fun CallsSettingsScreen(access: SettingsAccess, nav: SettingsNav) {
    SettingsPage(R.string.settings_calls, nav.back) {
        RingingRows(access)
        RowDivider()
        ConnectionRows(access)
        // Temporary, with the test reports: hear your own voice back to judge the sound.
        ValueRow(R.string.settings_test_call, value = null, onClick = { nav.open(TEST_CALL_ROUTE) })
    }
}

@Composable
private fun RingingRows(access: SettingsAccess) {
    val settings = access.current
    SwitchRow(R.string.calls_ringing, settings.notifyCalls) { on ->
        access.change { it.copy(notifyCalls = on) }
    }
    ToneRow(
        R.string.settings_ringtone,
        Tone(settings.ringtone, RingtoneManager.TYPE_RINGTONE) { picked ->
            access.change { it.copy(ringtone = picked) }
        }
    )
    SwitchRow(R.string.settings_vibrate, settings.vibrate) { on ->
        access.change { it.copy(vibrate = on) }
    }
    val silencesUnknown = settings.unknownCallers == UnknownCallers.Silent
    SwitchRow(R.string.settings_silence_unknown, silencesUnknown) { on ->
        val chosen = if (on) UnknownCallers.Silent else UnknownCallers.Ring
        access.change { it.copy(unknownCallers = chosen) }
    }
}

@Composable
private fun ConnectionRows(access: SettingsAccess) {
    val settings = access.current
    ChoiceRow(
        R.string.settings_low_data,
        Choice(LowData.entries, settings.lowData) { picked ->
            access.change { it.copy(lowData = picked) }
        }
    )
    SwitchRow(R.string.settings_hide_address, settings.hideInternetAddress) { on ->
        access.change { it.copy(hideInternetAddress = on) }
    }
}
