package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import app.chirkut.R
import app.chirkut.settings.LowData
import app.chirkut.settings.UnknownCallers

@Composable
fun CallsSettingsScreen(access: SettingsAccess, nav: SettingsNav, actions: PhoneActions) {
    val settings = access.current
    SettingsPage(R.string.settings_calls, nav.back) {
        ChoiceRow(
            R.string.settings_low_data,
            Choice(LowData.entries, settings.lowData) { picked ->
                access.change { it.copy(lowData = picked) }
            }
        )
        SwitchRow(R.string.settings_camera_off, settings.startVideoCameraOff) { on ->
            access.change { it.copy(startVideoCameraOff = on) }
        }
        SwitchRow(R.string.settings_hide_address, settings.hideInternetAddress) { on ->
            access.change { it.copy(hideInternetAddress = on) }
        }
        RingingRows(access, actions)
        // Temporary, with the test reports: hear your own voice back to judge the sound.
        ValueRow(R.string.settings_test_call, "", actions.onTestCall)
    }
}

@Composable
private fun RingingRows(access: SettingsAccess, actions: PhoneActions) {
    val settings = access.current
    SectionHeader(R.string.settings_section_ringing)
    ValueRow(R.string.settings_ringtone, toneLabel(settings.ringtone), actions.onPickRingtone)
    SwitchRow(R.string.settings_vibrate, settings.vibrate) { on ->
        access.change { it.copy(vibrate = on) }
    }
    ChoiceRow(
        R.string.settings_unknown_callers,
        Choice(UnknownCallers.entries, settings.unknownCallers) { picked ->
            access.change { it.copy(unknownCallers = picked) }
        }
    )
}
