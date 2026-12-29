package app.chirkut.ui.conversation

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.annotation.StringRes
import app.chirkut.community.ServerException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

private const val TAG = "ChangeForOthers"

/**
 * Makes a [change] that others see too, also when the person leaves the screen meanwhile, and
 * says whether it worked. They can retry both failures: the server did not answer, or a member
 * has no key package left. Then [failure] is shown.
 */
suspend fun changeForOthers(
    context: Context,
    @StringRes failure: Int,
    change: suspend () -> Unit
): Boolean = withContext(NonCancellable) {
    try {
        change()
        true
    } catch (e: ServerException) {
        failed(context, failure, e)
    } catch (e: IllegalStateException) {
        failed(context, failure, e)
    }
}

private fun failed(context: Context, @StringRes failure: Int, cause: Exception): Boolean {
    Log.w(TAG, "a change for others was not made", cause)
    Toast.makeText(context, failure, Toast.LENGTH_SHORT).show()
    return false
}
