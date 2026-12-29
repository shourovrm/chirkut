package app.chirkut.ui.announcements

// Stand-in notices until storage and the community server exist.
object SampleNotices {
    private const val SHAHIDA = "Shahida Begum"
    private const val ANWAR = "আনোয়ার হোসেন"

    val notices = listOf(
        Notice(
            author = SHAHIDA,
            time = "Today, 9:12",
            title = "Water off Friday, 10 to 2",
            body = "WASA is repairing the main line on Road 3. Fill your tanks on Thursday night."
        ),
        Notice(
            author = SHAHIDA,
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
            author = ANWAR,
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
            author = SHAHIDA,
            time = "12 Nov",
            title = "Gate closes at 11 pm",
            body = "From 1 December."
        )
    )
}
