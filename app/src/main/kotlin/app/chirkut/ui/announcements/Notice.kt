package app.chirkut.ui.announcements

data class NoticeAuthor(val name: String, val initials: String, val colorIndex: Int)

/** What a notice can carry besides its text. */
sealed interface NoticeAttachment

data class PollOption(val text: String, val votes: Int)

data class NoticePoll(
    val question: String,
    val options: List<PollOption>,
    val votedIndex: Int? = null
) : NoticeAttachment {
    val totalVotes: Int get() = options.sumOf { it.votes }

    fun shareOf(index: Int): Float {
        if (totalVotes == 0) return 0f
        return options[index].votes.toFloat() / totalVotes
    }

    /** Moves the reader's vote to the option at [index]. */
    fun voteFor(index: Int): NoticePoll {
        if (index == votedIndex) return this
        val changed = options.mapIndexed { position, option ->
            when (position) {
                index -> option.copy(votes = option.votes + 1)
                votedIndex -> option.copy(votes = option.votes - 1)
                else -> option
            }
        }
        return copy(options = changed, votedIndex = index)
    }
}

data class NoticeEvent(
    val whenText: String,
    val place: String,
    val going: Int,
    val isGoing: Boolean = false
) : NoticeAttachment {
    fun toggleGoing(): NoticeEvent {
        val change = if (isGoing) -1 else 1
        return copy(isGoing = !isGoing, going = going + change)
    }
}

data class Notice(
    val author: NoticeAuthor,
    val time: String,
    val title: String,
    val body: String,
    val attachment: NoticeAttachment? = null
)
