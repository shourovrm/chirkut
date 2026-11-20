package app.chirkut

import android.app.Application
import app.chirkut.community.Session
import app.chirkut.storage.ChirkutDatabase
import app.chirkut.storage.openChirkutDatabase

class ChirkutApplication : Application() {
    // Opened on first use, off the main thread, by whichever screen needs it first.
    val database: ChirkutDatabase by lazy { openChirkutDatabase(this) }

    // Set when the person joins or the app finds a saved community at start.
    @Volatile
    var session: Session? = null
}
