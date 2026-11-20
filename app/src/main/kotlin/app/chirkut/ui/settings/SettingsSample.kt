package app.chirkut.ui.settings

/** Sample content until communities and messages exist. */
data class SampleCommunity(
    val name: String,
    val initials: String,
    val colorIndex: Int,
    val members: Int
)

object SettingsSample {
    val communities = listOf(
        SampleCommunity("Shantibagh Lane 3", "S", colorIndex = 0, members = 86),
        SampleCommunity("Rahman family", "R", colorIndex = 4, members = 14)
    )
    const val INVITE_MADE = "3 Nov"
    const val ADMIN_COUNT = "2"
    const val TEXT_SIZE_BANGLA = "লিফট আবার চালু হয়েছে।"
    const val TEXT_SIZE_ENGLISH = "Thanks. I'll pay my share tonight."
}
