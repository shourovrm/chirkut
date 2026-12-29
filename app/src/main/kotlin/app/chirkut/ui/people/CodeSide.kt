package app.chirkut.ui.people

import androidx.annotation.StringRes
import app.chirkut.R

/** The two sides of meeting someone: scanning their code, and showing one's own. */
enum class CodeSide(@StringRes val label: Int) {
    Scan(R.string.code_scan),
    Mine(R.string.contact_my_code)
}
