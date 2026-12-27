package app.chirkut.ui.people

/** Where a row of the People tab leads. onOpenMember gets the member's id. */
data class PeopleActions(
    val onOpenMember: (Int) -> Unit = {},
    val onOpenApprovals: () -> Unit = {},
    val onOpenAnnouncements: () -> Unit = {}
)
