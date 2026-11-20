package app.chirkut.community

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging

private const val TAG = "PushAddress"

/**
 * Tells the community server where to wake this phone. A failure is logged and the app goes
 * on without wake-ups, as it does on a phone without Google Play services.
 */
suspend fun publishPushAddress(session: Session, address: String) {
    try {
        session.server.updateOwnRecord(OwnRecord(pushAddress = address))
    } catch (failed: ServerException) {
        Log.w(TAG, "The push address was not published, status ${failed.status}", failed)
    }
}

/** Asks Firebase for this phone's address and hands it to [onAddress] when it arrives. */
fun fetchPushAddress(onAddress: (String) -> Unit) {
    try {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener(onAddress)
            .addOnFailureListener { Log.w(TAG, "This phone has no push address", it) }
    } catch (unavailable: IllegalStateException) {
        Log.w(TAG, "Firebase is not available on this phone", unavailable)
    }
}
