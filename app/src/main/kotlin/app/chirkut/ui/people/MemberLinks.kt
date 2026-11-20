package app.chirkut.ui.people

/** Where Message, Call and Video on a member's profile lead. Each gets the member's id. */
data class MemberLinks(
    val onMessage: (Int) -> Unit,
    val onCall: (Int) -> Unit,
    val onVideo: (Int) -> Unit
)
