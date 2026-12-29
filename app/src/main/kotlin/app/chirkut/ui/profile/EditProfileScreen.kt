package app.chirkut.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.storage.OwnProfile
import app.chirkut.ui.components.PagePhoto
import app.chirkut.ui.people.BackTopBar
import app.chirkut.ui.start.StartField
import app.chirkut.ui.theme.Sizes
import app.chirkut.ui.theme.Spacing

/** Changes the photo, name and about line of the person using this phone. */
@Composable
fun EditProfileScreen(profile: OwnProfile, onBack: () -> Unit, onSave: (OwnProfile) -> Unit) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var about by rememberSaveable { mutableStateOf(profile.about) }
    Scaffold(
        topBar = { BackTopBar(onBack, stringResource(R.string.profile_title)) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(Spacing.dp16),
            verticalArrangement = Arrangement.spacedBy(Spacing.dp16)
        ) {
            PhotoSection(name.trim().take(1).uppercase(), rememberPhotoChoice())
            StartField(name, onChange = { name = it }, label = R.string.field_name)
            StartField(about, onChange = { about = it }, label = R.string.field_about)
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { onSave(profile.copy(name = name.trim(), about = about.trim())) },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(stringResource(R.string.people_save))
            }
        }
    }
}

@Composable
private fun PhotoSection(initials: String, photo: PhotoChoice) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PagePhoto(photo.image) { PhotoAvatar(photo.image, initials, Sizes.largeAvatar) }
        TextButton(onClick = photo.choose) {
            Icon(
                painter = painterResource(R.drawable.ic_add_a_photo),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize)
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.people_add_photo))
        }
        if (photo.image != null) {
            TextButton(onClick = photo.remove) {
                Text(stringResource(R.string.people_remove_photo))
            }
        }
    }
}
