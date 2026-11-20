package app.chirkut.ui.people

/** Where Message on a member's profile leads. It gets the member's id. */
data class MemberLinks(val onMessage: (Int) -> Unit)
