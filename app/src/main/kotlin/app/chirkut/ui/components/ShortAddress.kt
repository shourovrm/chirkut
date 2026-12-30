package app.chirkut.ui.components

/** The address of a home as a person reads it. */
fun shortAddress(origin: String): String = origin.removePrefix("https://")
