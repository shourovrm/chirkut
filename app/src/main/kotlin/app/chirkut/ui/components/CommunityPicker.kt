package app.chirkut.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.chirkut.community.JoinedCommunity

/** Asks which community an action is for. [onClose] is given the choice, or null for none. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityPicker(
    @StringRes title: Int,
    communities: List<JoinedCommunity>,
    onClose: (JoinedCommunity?) -> Unit
) {
    ModalBottomSheet(onDismissRequest = { onClose(null) }) {
        SectionHeader(stringResource(title))
        LazyColumn {
            items(communities) { community ->
                val name = community.record.name
                ListItem(
                    headlineContent = { RowName(name) },
                    modifier = Modifier.clickable { onClose(community) },
                    leadingContent = { Avatar(name.take(1).uppercase(), colorIndex = 0) }
                )
            }
        }
    }
}
