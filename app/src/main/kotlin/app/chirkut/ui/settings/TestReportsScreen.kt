package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import app.chirkut.R

/** Only test builds reach this screen. It goes away with the test reports. */
@Composable
fun TestReportsScreen(access: SettingsAccess, nav: SettingsNav) {
    val settings = access.current
    SettingsPage(R.string.settings_test_reports, nav.back) {
        SwitchRow(R.string.settings_send_reports, settings.sendReports) { on ->
            access.change { it.copy(sendReports = on) }
        }
        SwitchRow(R.string.settings_ask_after_call, settings.askAfterCall) { on ->
            access.change { it.copy(askAfterCall = on) }
        }
    }
}
