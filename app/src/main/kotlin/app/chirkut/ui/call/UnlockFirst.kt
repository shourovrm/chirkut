package app.chirkut.ui.call

import android.app.KeyguardManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable

/**
 * Wraps [action] so that a locked phone is unlocked before it runs. A call shows over the lock
 * screen, and the chats behind it are only for the phone's owner.
 */
@Composable
fun unlockFirst(action: () -> Unit): () -> Unit {
    val activity = LocalActivity.current ?: return action
    val keyguard = activity.getSystemService(KeyguardManager::class.java)
    val whenUnlocked = object : KeyguardManager.KeyguardDismissCallback() {
        override fun onDismissSucceeded() = action()
    }
    return {
        if (keyguard.isKeyguardLocked) {
            keyguard.requestDismissKeyguard(activity, whenUnlocked)
        } else {
            action()
        }
    }
}
