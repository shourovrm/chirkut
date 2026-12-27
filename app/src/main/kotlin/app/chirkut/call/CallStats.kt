package app.chirkut.call

import org.webrtc.RTCStats
import org.webrtc.RTCStatsReport

private const val MILLIS_PER_SECOND = 1000.0
private const val MICROS_PER_SECOND = 1_000_000.0
private const val BITS_PER_BYTE = 8
private const val BITS_PER_KILOBIT = 1000.0

enum class ConnectionRoute { Unknown, Direct, Relayed }

/** The live numbers of a call, as the test call screen shows them each second. */
data class LiveStats(
    val packetsLost: Int = 0,
    val jitterMillis: Double = 0.0,
    val roundTripMillis: Double = 0.0,
    val bitrateKbps: Double = 0.0,
    val route: ConnectionRoute = ConnectionRoute.Unknown,
    val arrivals: Arrivals = Arrivals()
)

/** The packets of sound and pictures since the call began: those that came and those lost. */
data class Arrivals(val received: Long = 0, val lost: Long = 0)

/** Turns each report into LiveStats; the bitrate is the bytes sent since the last report. */
class StatsSampler {
    private var lastBytesSent = 0.0
    private var lastTimestampMicros = 0.0

    fun sample(report: RTCStatsReport): LiveStats {
        val stats = report.statsMap
        val inbound = stats.values.firstOrNull { it.isAudio("inbound-rtp") }
        val outbound = stats.values.firstOrNull { it.isAudio("outbound-rtp") }
        val pair = stats.values.firstOrNull { it.isSelectedPair() }
        return LiveStats(
            packetsLost = inbound.number("packetsLost")?.toInt() ?: 0,
            jitterMillis = (inbound.number("jitter") ?: 0.0) * MILLIS_PER_SECOND,
            roundTripMillis = (pair.number("currentRoundTripTime") ?: 0.0) * MILLIS_PER_SECOND,
            bitrateKbps = bitrate(outbound, report.timestampUs),
            route = routeOf(pair, stats),
            arrivals = arrivalsIn(stats.values)
        )
    }

    private fun bitrate(outbound: RTCStats?, timestampMicros: Double): Double {
        val bytesSent = outbound.number("bytesSent") ?: return 0.0
        val seconds = (timestampMicros - lastTimestampMicros) / MICROS_PER_SECOND
        val bytes = bytesSent - lastBytesSent
        val first = lastTimestampMicros == 0.0
        lastBytesSent = bytesSent
        lastTimestampMicros = timestampMicros
        return if (first || seconds <= 0.0) {
            0.0
        } else {
            bytes * BITS_PER_BYTE / seconds / BITS_PER_KILOBIT
        }
    }
}

/** The sound this connection has played so far. */
fun RTCStatsReport.heardSound(): HeardSound {
    val inbound = statsMap.values.firstOrNull { it.isAudio("inbound-rtp") }
    return HeardSound(
        energy = inbound.number("totalAudioEnergy") ?: 0.0,
        seconds = inbound.number("totalSamplesDuration") ?: 0.0
    )
}

private fun RTCStats.isAudio(type: String) = this.type == type && members["kind"] == "audio"

private fun arrivalsIn(stats: Collection<RTCStats>): Arrivals {
    val inbound = stats.filter { it.type == "inbound-rtp" }
    return Arrivals(
        received = inbound.sumOf { it.number("packetsReceived")?.toLong() ?: 0L },
        lost = inbound.sumOf { it.number("packetsLost")?.toLong() ?: 0L }
    )
}

private fun RTCStats.isSelectedPair() =
    type == "candidate-pair" && members["nominated"] == true && members["state"] == "succeeded"

private fun RTCStats?.number(name: String): Double? =
    (this?.members?.get(name) as? Number)?.toDouble()

// A route is relayed when either end of the chosen pair is a relay address.
private fun routeOf(pair: RTCStats?, stats: Map<String, RTCStats>): ConnectionRoute {
    if (pair == null) return ConnectionRoute.Unknown
    val relayed = listOf("localCandidateId", "remoteCandidateId").any { name ->
        val candidate = (pair.members[name] as? String)?.let { stats[it] }
        candidate?.members?.get("candidateType") == "relay"
    }
    return if (relayed) ConnectionRoute.Relayed else ConnectionRoute.Direct
}
