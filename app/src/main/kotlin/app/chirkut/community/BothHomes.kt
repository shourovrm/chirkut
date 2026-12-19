package app.chirkut.community

import android.util.Log

private const val LOG_TAG = "BothHomes"

/**
 * A member's own record is kept on both homes of a community that has a backup, so that the
 * delivery token and push address are already there when the phone moves. A failure to write
 * the other home is logged: the home in use decides what the caller sees.
 */
class BothHomes(private val home: ServerApi, private val other: ServerApi) : ServerApi by home {
    override suspend fun updateOwnRecord(record: OwnRecord) {
        home.updateOwnRecord(record)
        try {
            other.updateOwnRecord(record)
        } catch (failed: ServerException) {
            val status = failed.status
            Log.w(LOG_TAG, "The other home did not take the record, status $status", failed)
        }
    }
}
