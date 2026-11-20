package app.chirkut.ui.conversation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink

// An address starts with http:// or https:// and does not end in punctuation.
private val WebAddress = Regex("""https?://\S*[^\s.,;:!?)]""")

/** The text with each web address made tappable. onLink gets the address that was tapped. */
@Composable
fun linkedText(text: String, onLink: (String) -> Unit): AnnotatedString {
    val style = TextLinkStyles(
        SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
    )
    return buildAnnotatedString {
        var end = 0
        for (match in WebAddress.findAll(text)) {
            append(text.substring(end, match.range.first))
            val link = LinkAnnotation.Clickable(match.value, style) { onLink(match.value) }
            withLink(link) { append(match.value) }
            end = match.range.last + 1
        }
        append(text.substring(end))
    }
}
