package app.chirkut.ui.start

/** Where the three buttons of the empty home screen lead. */
data class EmptyHomeActions(
    val onJoin: () -> Unit,
    val onStart: () -> Unit,
    val onHowItWorks: () -> Unit
)
