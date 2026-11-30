package app.chirkut.media

private const val SHORT_VIDEO_MILLIS = 60_000L
private const val BITS_PER_BYTE = 8
private const val MILLIS_PER_SECOND = 1000L

// A video that is cut is cut to 29.9 MB, which leaves room for the container's own bytes.
private const val CUT_TARGET_BYTES = 31_352_422L

private const val RETRY_CUT_MILLIS = 5_000L

/** The bitrate of the sound in every re-encoded video. */
const val AUDIO_BITRATE = 128_000

/** A fixed bitrate for each size, so the output weighs about bitrate times duration. */
enum class VideoSize(val height: Int, val videoBitrate: Int) {
    P720(height = 720, videoBitrate = 2_500_000),
    P480(height = 480, videoBitrate = 1_000_000)
}

/** How a video is re-encoded: to [size], keeping the first [keptMillis]. */
class VideoPlan(val size: VideoSize, val keptMillis: Long, val cut: Boolean) {
    /** The same plan with a few seconds less, for when the result was still too big. */
    fun shorter() = VideoPlan(size, keptMillis - RETRY_CUT_MILLIS, cut = true)
}

/**
 * What to do with a video of [bytes] and [durationMillis]. Null means it is sent as it is.
 * A bigger one is re-encoded as [planEncoding] says.
 */
fun planVideo(bytes: Long, durationMillis: Long): VideoPlan? {
    if (bytes <= MAX_FILE_BYTES) return null
    return planEncoding(durationMillis)
}

/**
 * How to re-encode a video of [durationMillis], whatever its size. A video of up to a minute
 * becomes 720p, a longer one 480p. When the result would still be too big, only the first part
 * that fits is kept; the cut is by time, worked out from the bitrate before encoding.
 */
fun planEncoding(durationMillis: Long): VideoPlan {
    val size = if (durationMillis <= SHORT_VIDEO_MILLIS) VideoSize.P720 else VideoSize.P480
    val bitsPerSecond = size.videoBitrate + AUDIO_BITRATE
    val fitMillis = CUT_TARGET_BYTES * BITS_PER_BYTE * MILLIS_PER_SECOND / bitsPerSecond
    return VideoPlan(size, minOf(durationMillis, fitMillis), cut = durationMillis > fitMillis)
}
