package app.chirkut.ui.start

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** The link field starts with [initialLink], filled when a code was scanned. */
class JoinLinkForm(val initialLink: String = "", val state: FormState = FormState())
