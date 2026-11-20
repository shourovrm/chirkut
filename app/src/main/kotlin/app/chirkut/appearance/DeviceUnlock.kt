package app.chirkut.appearance

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import app.chirkut.R

/**
 * Returns the action that asks for the phone's fingerprint or screen lock and calls
 * [onUnlocked] when the person passed. From Android 11 the system prompt offers both; before
 * that only the screen lock is available.
 */
@Composable
fun rememberUnlock(onUnlocked: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnUnlocked by rememberUpdatedState(onUnlocked)
    val screenLock = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) currentOnUnlocked()
    }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptForUnlock(context, currentOnUnlocked)
        } else {
            confirmScreenLock(context, screenLock, currentOnUnlocked)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun promptForUnlock(context: Context, onUnlocked: () -> Unit) {
    val prompt = BiometricPrompt.Builder(context)
        .setTitle(context.getString(R.string.app_name))
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        .build()
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onUnlocked()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            // A phone without a screen lock has nothing to ask. Any other error, such as
            // Cancel, leaves the app locked and the Unlock button on screen.
            if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL) onUnlocked()
        }
    }
    prompt.authenticate(CancellationSignal(), ContextCompat.getMainExecutor(context), callback)
}

private fun confirmScreenLock(
    context: Context,
    launcher: ManagedActivityResultLauncher<Intent, ActivityResult>,
    onUnlocked: () -> Unit
) {
    val keyguard = context.getSystemService(KeyguardManager::class.java)
    val intent = keyguard.createConfirmDeviceCredentialIntent(
        context.getString(R.string.app_name),
        null
    )
    // No intent means the phone has no screen lock, so there is nothing to ask.
    if (intent == null) onUnlocked() else launcher.launch(intent)
}
