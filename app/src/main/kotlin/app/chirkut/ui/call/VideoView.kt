package app.chirkut.ui.call

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack

private const val TAG = "VideoView"

/**
 * Draws a [feed] from the call. It draws nothing until the feed has a track. An [overlay]
 * picture is drawn above the other pictures; by default that is our own.
 */
@Composable
fun VideoView(feed: VideoFeed, modifier: Modifier = Modifier, overlay: Boolean = feed.own) {
    // A surface keeps its layer from when it was made, so a change makes a new one.
    key(overlay, feed.own) {
        var renderer by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
        AndroidView(
            factory = { context -> newRenderer(context, feed, overlay).also { renderer = it } },
            modifier = modifier,
            update = { it.setMirror(feed.mirrored) }
        )
        DisposableEffect(feed.track, renderer) {
            val view = renderer
            val track = feed.track
            if (view != null) track?.addSink(view)
            onDispose { if (view != null) dropSink(track, view) }
        }
        DisposableEffect(Unit) { onDispose { renderer?.release() } }
    }
}

private fun newRenderer(context: Context, feed: VideoFeed, overlay: Boolean): SurfaceViewRenderer {
    val view = SurfaceViewRenderer(context)
    view.init(feed.egl, null)
    view.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
    view.setZOrderMediaOverlay(overlay)
    // Nobody touches the screen while watching, so the phone would turn it off.
    view.keepScreenOn = true
    return view
}

// The call may have let the track go already, and a released track refuses to drop a sink.
private fun dropSink(track: VideoTrack?, view: SurfaceViewRenderer) {
    try {
        track?.removeSink(view)
    } catch (released: IllegalStateException) {
        Log.d(TAG, "The picture was already released", released)
    }
}
