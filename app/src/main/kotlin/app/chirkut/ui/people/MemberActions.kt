package app.chirkut.ui.people

/** Where the buttons and the security code row of a member profile lead. */
data class MemberActions(
    val onBack: () -> Unit,
    val onMessage: () -> Unit,
    val onCall: () -> Unit,
    val onVideo: () -> Unit,
    val onSecurityCode: () -> Unit
)
