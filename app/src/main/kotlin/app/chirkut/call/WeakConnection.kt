package app.chirkut.call

private const val SECONDS_LOOKED_AT = 5
private const val SLOW_ROUND_TRIP_MILLIS = 800.0
private const val WEAK_LOSS = 0.1

/**
 * Tells from the numbers of the last five seconds whether the connection is weak: a tenth of the
 * packets is lost, or every one of those seconds had a slow round trip.
 */
class WeakConnection {
    private val recent = ArrayDeque<LiveStats>()

    fun isWeakAfter(stats: LiveStats): Boolean {
        recent.addLast(stats)
        if (recent.size <= SECONDS_LOOKED_AT) return false
        recent.removeFirst()
        return recent.all { it.roundTripMillis > SLOW_ROUND_TRIP_MILLIS } || losesPackets()
    }

    private fun losesPackets(): Boolean {
        val first = recent.first().arrivals
        val last = recent.last().arrivals
        val lost = last.lost - first.lost
        val sent = lost + last.received - first.received
        return lost > 0 && sent > 0 && lost >= sent * WEAK_LOSS
    }
}
