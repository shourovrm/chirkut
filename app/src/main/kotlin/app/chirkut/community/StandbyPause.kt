package app.chirkut.community

/** The pause before the next try to connect, after one of [pause] milliseconds. */
fun pauseAfter(pause: Long, longest: Long): Long = (pause * 2).coerceAtMost(longest)
