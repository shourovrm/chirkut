package app.chirkut.ui.conversation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private const val MIN_OPTIONS = 2
private const val MAX_OPTIONS = 6
private const val EMPTY = ""

/** A poll being written: a question and two to six options. */
class PollDraft {
    var question by mutableStateOf(EMPTY)
    val options = mutableStateListOf(EMPTY, EMPTY)

    val canAdd: Boolean get() = options.size < MAX_OPTIONS
    val canRemove: Boolean get() = options.size > MIN_OPTIONS
    val ready: Boolean
        get() = question.isNotBlank() && options.count { it.isNotBlank() } >= MIN_OPTIONS

    fun toContent(): PollContent {
        val filled = options.filter { it.isNotBlank() }
        return PollContent(question.trim(), filled.map { PollOption(it.trim(), votes = 0) })
    }
}
