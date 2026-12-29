package app.chirkut.qr

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import app.chirkut.R
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.theme.Spacing

/** Scans one QR code with the camera and calls [onResult] with its text, once. */
@Composable
fun QrScannerScreen(onResult: (String) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = { BackTopBar(onBack, stringResource(R.string.join_action_scan)) }
    ) { padding ->
        QrScanner(onResult, Modifier.fillMaxSize().padding(padding))
    }
}

/** The camera picture that looks for a code, for a screen that shows more than that. */
@Composable
fun QrScanner(onResult: (String) -> Unit, modifier: Modifier) {
    CameraPermission(modifier) {
        CameraPreview(onFound = onResult, modifier = Modifier.fillMaxSize())
    }
}

/** Shows [content] once the camera may be used; until then asks for it. */
@Composable
private fun CameraPermission(modifier: Modifier, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasCameraPermission(context)) }
    val request = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }
    LaunchedEffect(Unit) {
        if (!granted) request.launch(Manifest.permission.CAMERA)
    }
    if (granted) {
        Box(modifier) { content() }
    } else {
        CameraNeeded(onAllow = { request.launch(Manifest.permission.CAMERA) }, modifier)
    }
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

@Composable
private fun CameraNeeded(onAllow: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.padding(Spacing.dp16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.dp16, Alignment.CenterVertically)
    ) {
        Text(
            text = stringResource(R.string.phone_camera_needed),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Button(onClick = onAllow, shape = MaterialTheme.shapes.medium) {
            Text(stringResource(R.string.phone_allow_camera))
        }
    }
}
