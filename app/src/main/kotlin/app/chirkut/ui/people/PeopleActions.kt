package app.chirkut.ui.people

/** Where a row of the People tab leads. onOpenPerson gets the member key as hex. */
data class PeopleActions(
    val onOpenCommunity: () -> Unit,
    val onOpenPerson: (memberKey: String) -> Unit,
    val onOpenApprovals: () -> Unit,
    val onOpenProfile: () -> Unit
)
