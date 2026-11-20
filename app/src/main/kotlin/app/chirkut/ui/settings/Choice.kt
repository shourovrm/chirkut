package app.chirkut.ui.settings

/** The options of one setting, the chosen one, and what to do when another is picked. */
data class Choice<T : Enum<T>>(val options: List<T>, val selected: T, val onSelect: (T) -> Unit)
