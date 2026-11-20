package app.chirkut.ui.people

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.PeopleSizes

/** The app bar of a screen opened from another: a back arrow and an optional title. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(onBack: () -> Unit, title: String = "") {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.action_back)
                )
            }
        }
    )
}

/** A white block the size of a QR code. Real codes come later. */
@Composable
fun QrBlock() {
    // Scanners need dark modules on a light ground in both themes, so these two do not follow it.
    Box(
        modifier = Modifier
            .size(PeopleSizes.qrBlock)
            .background(Color.White, MaterialTheme.shapes.large),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_qr_code),
            contentDescription = stringResource(R.string.people_qr_code),
            modifier = Modifier.size(PeopleSizes.qrIcon),
            tint = Color.Black
        )
    }
}
