package app.chirkut.community

import android.content.Context
import app.chirkut.call.NetworkWatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch

/**
 * "Stay connected": hears of news while the app is off screen, with one quiet line for each
 * community and no polling. StandbyService keeps the process alive meanwhile.
 *
 * The server needs no change for this. It takes a line that has not pinged for 25 seconds as
 * not listening and sends the push signal as well. That is wanted, as a second way in, and
 * harmless when both arrive: CommunityLoop.visit lets one visit run at a time.
 */
class StandbyConnection(private val context: Context, private val communities: Communities) {
    private val wakeLock = StandbyWakeLock(context)

    /**
     * Holds until cancelled, which closes every line and ends the alarm. To be run only while
     * the app is off screen, no call runs and the battery is unrestricted.
     */
    suspend fun run(): Unit = coroutineScope {
        communities.resume()
        val wakes = merge(StandbyAlarm.ticks(context), newNetworks())
            .shareIn(this, SharingStarted.Eagerly)
        communities.all.collectLatest { list ->
            coroutineScope {
                for (service in list) {
                    launch { StandbyCommunity(service, wakeLock).keepConnected(wakes) }
                }
            }
        }
    }

    // A line made on the network before is most likely dead.
    private fun newNetworks(): Flow<Unit> = callbackFlow {
        val watcher = NetworkWatcher(context) {
            wakeLock.forHandover()
            trySend(Unit)
        }
        watcher.start()
        awaitClose { watcher.stop() }
    }
}
