package app.chirkut.ui.conversation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer

private const val MILLIS_PER_SECOND = 1_000

/** A video that is being watched, and what the screen shows of it. */
class VideoPlayback(val player: ExoPlayer) : Player.Listener {
    var playing by mutableStateOf(false)
        private set

    /** Width divided by height. Null until the video is open. */
    var ratio by mutableStateOf<Float?>(null)
        private set
    var position by mutableLongStateOf(0L)
        private set
    var length by mutableLongStateOf(0L)
        private set

    val playedSeconds: Int get() = (position / MILLIS_PER_SECOND).toInt()

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        playing = isPlaying
        readPosition()
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (videoSize.height == 0) return
        ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
    }

    fun readPosition() {
        position = player.currentPosition
        length = player.duration.coerceAtLeast(0L)
    }

    fun seek(millis: Long) {
        player.seekTo(millis)
        position = millis
    }

    /** Pauses or plays. A video that has ended starts again. */
    fun toggle() {
        if (playing) {
            player.pause()
            return
        }
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
        player.play()
    }
}
