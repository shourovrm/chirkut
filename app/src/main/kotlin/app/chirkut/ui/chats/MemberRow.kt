package app.chirkut.ui.chats

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.sample.Member
import app.chirkut.ui.components.MemberAvatar
import app.chirkut.ui.components.RowName

/** A member in a list. onClick is the whole row; trailing is for a checkbox. */
@Composable
fun MemberRow(member: Member, onClick: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    ListItem(
        headlineContent = { RowName(member.name) },
        modifier = Modifier.clickable(onClick = onClick),
        supportingContent = if (member.admin) ({ Text(stringResource(R.string.admin)) }) else null,
        leadingContent = { MemberAvatar(member) },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
