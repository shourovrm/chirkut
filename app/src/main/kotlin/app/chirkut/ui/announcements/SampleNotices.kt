package app.chirkut.ui.announcements

// Stand-in notices until storage and the community server exist.
object SampleNotices {
    private val shahida = NoticeAuthor(name = "Shahida Begum", initials = "S", colorIndex = 4)
    private val anwar = NoticeAuthor(name = "আনোয়ার হোসেন", initials = "আ", colorIndex = 2)

    /** The reader, who posts new notices. */
    val poster = shahida

    val notices = listOf(
        Notice(
            author = shahida,
            time = "Today, 9:12",
            title = "Water off Friday, 10 to 2",
            body = "WASA is repairing the main line on Road 3. Fill your tanks on Thursday night."
        ),
        Notice(
            author = shahida,
            time = "Yesterday",
            title = "Yearly meeting",
            body = "",
            attachment = NoticeEvent(
                whenText = "Sat 28 Nov, 5:00 pm",
                place = "Community hall, ground floor",
                going = 23
            )
        ),
        Notice(
            author = anwar,
            time = "Mon",
            title = "Night guard fee",
            body = "",
            attachment = NoticePoll(
                question = "Raise the fee to ৳300 a month?",
                options = listOf(PollOption("Yes", votes = 41), PollOption("No", votes = 12)),
                votedIndex = 0
            )
        ),
        Notice(
            author = shahida,
            time = "12 Nov",
            title = "Gate closes at 11 pm",
            body = "From 1 December."
        )
    )
}
