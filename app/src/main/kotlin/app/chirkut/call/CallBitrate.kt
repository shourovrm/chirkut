package app.chirkut.call

import app.chirkut.settings.LowData

// Speech stays clear in Opus at 24 kbps; 12 kbps still carries a voice and halves the data.
private const val NORMAL_AUDIO_BITRATE = 24_000
private const val LOW_DATA_AUDIO_BITRATE = 12_000

// A small picture is enough on a phone screen and costs a fraction of the data.
private const val LOW_DATA_VIDEO_WIDTH = 320
private const val LOW_DATA_VIDEO_HEIGHT = 240
private const val LOW_DATA_VIDEO_FRAMES = 15
private const val LOW_DATA_VIDEO_BITRATE = 150_000

// Sharp when the picture fills the screen. WebRTC sends less by itself on a slow network.
private const val NORMAL_VIDEO_WIDTH = 1280
private const val NORMAL_VIDEO_HEIGHT = 720
private const val NORMAL_VIDEO_FRAMES = 30
private const val NORMAL_VIDEO_BITRATE = 2_000_000

data class VideoQuality(
    val width: Int,
    val height: Int,
    val framesPerSecond: Int,
    val maxBitrate: Int
)

/** Low data is on for Always, and for On mobile data when the network is metered. */
fun isLowData(setting: LowData, metered: Boolean): Boolean = when (setting) {
    LowData.Always -> true
    LowData.OnMobileData -> metered
    LowData.Never -> false
}

/** The most bits per second the voice may use. */
fun audioBitrateLimit(setting: LowData, metered: Boolean): Int =
    if (isLowData(setting, metered)) LOW_DATA_AUDIO_BITRATE else NORMAL_AUDIO_BITRATE

/** The picture a video call starts with. */
fun videoQuality(lowData: Boolean): VideoQuality = if (lowData) {
    VideoQuality(
        LOW_DATA_VIDEO_WIDTH,
        LOW_DATA_VIDEO_HEIGHT,
        LOW_DATA_VIDEO_FRAMES,
        LOW_DATA_VIDEO_BITRATE
    )
} else {
    VideoQuality(
        NORMAL_VIDEO_WIDTH,
        NORMAL_VIDEO_HEIGHT,
        NORMAL_VIDEO_FRAMES,
        NORMAL_VIDEO_BITRATE
    )
}
