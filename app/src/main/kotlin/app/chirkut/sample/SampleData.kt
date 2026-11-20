package app.chirkut.sample

import androidx.annotation.DrawableRes
import app.chirkut.R

// Stand-in content for the screens until storage and the community server exist.

data class ChatSummary(
    val name: String,
    val initials: String,
    val colorIndex: Int,
    val lastLine: String,
    val time: String,
    @DrawableRes val lineIcon: Int? = null,
    val unread: Int = 0
)

enum class CallDirection { Outgoing, Incoming, Missed }

data class CallRecord(
    val name: String,
    val initials: String,
    val colorIndex: Int,
    val direction: CallDirection,
    val time: String,
    val video: Boolean = false
)

data class Member(
    val name: String,
    val initials: String,
    val colorIndex: Int,
    val admin: Boolean = false,
    val verified: Boolean = false
)

object SampleData {
    const val COMMUNITY_NAME = "Shantibagh Lane 3"
    const val COMMUNITY_INITIALS = "S"
    const val LATEST_NOTICE = "Water off Friday, 10 to 2"
    const val LATEST_NOTICE_TIME = "9:12"
    const val WAITING_FOR_APPROVAL = 2

    val chats = listOf(
        ChatSummary(
            name = "Building 14",
            initials = "B",
            colorIndex = 3,
            lastLine = "Rina: লিফট আবার চালু হয়েছে।",
            time = "8:47",
            unread = 3
        ),
        ChatSummary(
            name = "Tareq Hasan",
            initials = "T",
            colorIndex = 2,
            lastLine = "0:42",
            time = "Yesterday",
            lineIcon = R.drawable.ic_mic
        ),
        ChatSummary(
            name = "নাসরিন আপা",
            initials = "না",
            colorIndex = 4,
            lastLine = "কাল সকালে আসবো",
            time = "Yesterday"
        ),
        ChatSummary(
            name = "Mosque committee",
            initials = "M",
            colorIndex = 1,
            lastLine = "Poll: Iftar on the 14th or the 15th?",
            time = "Mon"
        ),
        ChatSummary(
            name = "Dr. Farhana Karim",
            initials = "F",
            colorIndex = 0,
            lastLine = "Missed call",
            time = "Mon",
            lineIcon = R.drawable.ic_call_missed
        ),
        ChatSummary(
            name = "Jubayer",
            initials = "J",
            colorIndex = 1,
            lastLine = "Sent the bill",
            time = "Sun",
            lineIcon = R.drawable.ic_done_all
        ),
        ChatSummary(
            name = "Shahida Begum",
            initials = "S",
            colorIndex = 4,
            lastLine = "Photo",
            time = "Sat",
            lineIcon = R.drawable.ic_image
        )
    )

    val calls = listOf(
        CallRecord(
            name = "Tareq Hasan",
            initials = "T",
            colorIndex = 2,
            direction = CallDirection.Outgoing,
            time = "Today, 9:20"
        ),
        CallRecord(
            name = "Dr. Farhana Karim",
            initials = "F",
            colorIndex = 0,
            direction = CallDirection.Missed,
            time = "Mon, 6:05 pm"
        ),
        CallRecord(
            name = "Building 14",
            initials = "B",
            colorIndex = 3,
            direction = CallDirection.Incoming,
            time = "Sun, 8:30 pm",
            video = true
        ),
        CallRecord(
            name = "নাসরিন আপা",
            initials = "না",
            colorIndex = 4,
            direction = CallDirection.Incoming,
            time = "Sat, 11:12 am"
        ),
        CallRecord(
            name = "Jubayer",
            initials = "J",
            colorIndex = 1,
            direction = CallDirection.Outgoing,
            time = "12 Nov"
        ),
        CallRecord(
            name = "Shahida Begum",
            initials = "S",
            colorIndex = 4,
            direction = CallDirection.Missed,
            time = "10 Nov"
        )
    )

    val members = listOf(
        Member(
            name = "Shahida Begum",
            initials = "S",
            colorIndex = 4,
            admin = true,
            verified = true
        ),
        Member(
            name = "আনোয়ার হোসেন",
            initials = "আ",
            colorIndex = 2,
            admin = true
        ),
        Member(
            name = "Dr. Farhana Karim",
            initials = "F",
            colorIndex = 0,
            verified = true
        ),
        Member(
            name = "Jubayer",
            initials = "J",
            colorIndex = 1
        ),
        Member(
            name = "Kamal Uddin",
            initials = "K",
            colorIndex = 3
        ),
        Member(
            name = "নাসরিন আপা",
            initials = "না",
            colorIndex = 4,
            verified = true
        ),
        Member(
            name = "Rina Akter",
            initials = "R",
            colorIndex = 0
        ),
        Member(
            name = "Tareq Hasan",
            initials = "T",
            colorIndex = 2,
            verified = true
        )
    )
}
