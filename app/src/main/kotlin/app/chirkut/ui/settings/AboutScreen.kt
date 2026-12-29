package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.chirkut.R
import app.chirkut.ui.conversation.openLink
import app.chirkut.ui.update.UpdateRow

private const val SOURCE_PAGE = "https://github.com/shourovrm/chirkut"

@Composable
fun AboutScreen(nav: SettingsNav) {
    val context = LocalContext.current
    SettingsPage(R.string.settings_about, nav.back) {
        ValueRow(R.string.settings_version, installedVersion(), onClick = {})
        UpdateRow()
        ValueRow(R.string.settings_licences, value = null, onClick = { nav.open(LICENCES_ROUTE) })
        ValueRow(R.string.settings_source, value = null, onClick = {
            openLink(context, SOURCE_PAGE)
        })
    }
}

@Composable
private fun installedVersion(): String {
    val context = LocalContext.current
    return context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
}
