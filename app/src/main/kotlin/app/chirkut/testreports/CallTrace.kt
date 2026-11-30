package app.chirkut.testreports

import android.util.Log

private const val TAG = "CallTrace"
private const val SHORT_ID = 6

/**
 * Writes the steps of a call to the phone's own log, to find out where a call got stuck. It
 * holds no names, keys or content. Temporary, like the rest of the test reports.
 */
fun traceCall(callId: String, event: String) {
    Log.i(TAG, callId.take(SHORT_ID) + " " + event)
}
