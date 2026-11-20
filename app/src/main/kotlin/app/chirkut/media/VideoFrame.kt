package app.chirkut.media

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import java.io.File

/** The first picture of the video, for showing it before it plays. Call it off the main thread. */
fun videoPoster(file: File): Bitmap? {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(file.path)
        return retriever.getFrameAtTime(0)
    } finally {
        retriever.release()
    }
}
