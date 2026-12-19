package app.chirkut.ui

/** What the buttons of the first screen do. */
data class WelcomeActions(
    val onJoin: () -> Unit,
    val onStart: () -> Unit,
    val onSkip: () -> Unit,
    val onLanguage: () -> Unit
)
