package app.chirkut.call

import android.os.Build

enum class NetworkKind { None, Wifi, Mobile, Other }

data class CallOutcome(
    val durationSeconds: Long,
    val endReason: EndReason,
    val reconnects: Int
)

data class MediaQuality(
    val route: ConnectionRoute,
    val packetsLost: Int,
    val averageJitterMillis: Double,
    val averageRoundTripMillis: Double
)

data class PhoneFacts(val model: String, val androidVersion: String, val network: NetworkKind)

/**
 * What a temporary test report says about one call. It holds no names, addresses or
 * identifiers of people: only how the call went and what kind of phone and network it ran on.
 */
data class CallQualityReport(
    val outcome: CallOutcome,
    val media: MediaQuality,
    val phone: PhoneFacts
)

fun phoneFacts(network: NetworkKind) =
    PhoneFacts(Build.MODEL, Build.VERSION.RELEASE, network)

/** Adds up the live numbers of a call so the report can give averages. */
class QualityRecorder {
    private var samples = 0
    private var jitterTotal = 0.0
    private var roundTripTotal = 0.0
    private var packetsLost = 0
    private var route = ConnectionRoute.Unknown

    fun add(stats: LiveStats) {
        samples += 1
        jitterTotal += stats.jitterMillis
        roundTripTotal += stats.roundTripMillis
        packetsLost = stats.packetsLost
        if (stats.route != ConnectionRoute.Unknown) route = stats.route
    }

    fun mediaQuality() =
        MediaQuality(route, packetsLost, average(jitterTotal), average(roundTripTotal))

    private fun average(total: Double) = if (samples == 0) 0.0 else total / samples
}
