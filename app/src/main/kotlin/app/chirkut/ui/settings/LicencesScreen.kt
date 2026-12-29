package app.chirkut.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.chirkut.R
import app.chirkut.ui.components.RowValue
import app.chirkut.ui.conversation.openLink

private class Library(val name: String, val licence: String, val page: String)

private const val APACHE = "Apache 2.0"
private const val APACHE_PAGE = "https://www.apache.org/licenses/LICENSE-2.0"

private val libraries = listOf(
    Library("AndroidX", APACHE, APACHE_PAGE),
    Library("Firebase Messaging", APACHE, APACHE_PAGE),
    Library("Inter", "OFL 1.1", "https://openfontlicense.org"),
    Library("Kotlin", APACHE, APACHE_PAGE),
    Library("Material Symbols", APACHE, APACHE_PAGE),
    Library("MLS", "MIT", "https://github.com/vitorpamplona/mls-kmp/blob/main/LICENSE"),
    Library("SQLCipher", "BSD", "https://www.zetetic.net/sqlcipher/license/"),
    Library("Stream WebRTC", APACHE, APACHE_PAGE),
    Library("WebRTC", "BSD", "https://webrtc.org/support/license"),
    Library("ZXing", APACHE, APACHE_PAGE)
)

/** The work of others in the app. A tap opens the text of its licence. */
@Composable
fun LicencesScreen(nav: SettingsNav) {
    val context = LocalContext.current
    SettingsPage(R.string.settings_licences, nav.back) {
        for (library in libraries) {
            ListItem(
                headlineContent = { Text(library.name) },
                trailingContent = { RowValue(library.licence) },
                modifier = Modifier.clickable { openLink(context, library.page) }
            )
        }
    }
}
