package app.chirkut.ui.announcements

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.ui.theme.Spacing

// Keeps the last notice clear of the floating button.
private val ButtonClearance = Spacing.dp64 + Spacing.dp16

/** The notices of the community, newest first. Only an admin gets the New notice button. */
@Composable
fun AnnouncementsScreen(isAdmin: Boolean, onBack: () -> Unit, onNewNotice: () -> Unit) {
    Scaffold(
        topBar = { AnnouncementsTopBar(onBack) },
        floatingActionButton = { if (isAdmin) NewNoticeButton(onNewNotice) }
    ) { padding ->
        NoticeList(Modifier.padding(padding))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnouncementsTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.announcements)) },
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

@Composable
private fun NewNoticeButton(onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = null
            )
        },
        text = { Text(stringResource(R.string.notice_new)) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    )
}

@Composable
private fun NoticeList(modifier: Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = ButtonClearance)) {
        itemsIndexed(NoticeBoard.notices) { index, notice ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            NoticeCard(
                notice = notice,
                onChange = { NoticeBoard.replace(index, it) },
                onReport = {}
            )
        }
    }
}
