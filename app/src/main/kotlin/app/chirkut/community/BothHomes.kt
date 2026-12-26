package app.chirkut.community

import android.util.Log

private const val LOG_TAG = "BothHomes"

/**
 * A member's own record and the community's name are kept on both homes of a community that has
 * a backup, so that they are already there when the phone moves. A failure to write the other
 * home is logged: the home in use decides what the caller sees.
 */
class BothHomes(private val home: ServerApi, private val other: ServerApi) : ServerApi by home {
    override suspend fun updateOwnRecord(record: OwnRecord) = onBoth { it.updateOwnRecord(record) }

    override suspend fun rename(name: String) = onBoth { it.rename(name) }

    private suspend fun onBoth(write: suspend (ServerApi) -> Unit) {
        write(home)
        try {
            write(other)
        } catch (failed: ServerException) {
            val status = failed.status
            Log.w(LOG_TAG, "The other home did not take the change, status $status", failed)
        }
    }
}
