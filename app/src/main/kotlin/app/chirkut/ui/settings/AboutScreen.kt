package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.chirkut.R
import app.chirkut.ui.update.UpdateRow

@Composable
fun AboutScreen(nav: SettingsNav, actions: AboutActions) {
    SettingsPage(R.string.settings_about, nav.back) {
        ValueRow(R.string.settings_version, installedVersion(), onClick = {})
        UpdateRow()
        ValueRow(R.string.settings_licences, value = null, onClick = actions.onOpenLicences)
        ValueRow(R.string.settings_source, value = null, onClick = actions.onOpenSource)
    }
}

@Composable
private fun installedVersion(): String {
    val context = LocalContext.current
    return context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
}
