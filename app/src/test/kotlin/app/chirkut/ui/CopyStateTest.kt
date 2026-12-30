package app.chirkut.ui

import app.chirkut.community.BackupState
import app.chirkut.community.BackupStatus
import app.chirkut.community.CommunityAddress
import app.chirkut.ui.settings.CopyState
import app.chirkut.ui.settings.copyState
import org.junit.Assert.assertEquals
import org.junit.Test

private const val COPY_HOME = "https://second.lane14.workers.dev"
private val copy = CommunityAddress(COPY_HOME, "c".repeat(22))

class CopyStateTest {
    private fun originOf(state: CopyState): String? = (state as? CopyState.At)?.origin

    @Test
    fun withoutARecordOrARequestThereIsNoCopy() {
        assertEquals(CopyState.NoCopy, copyState(null, null))
        assertEquals(CopyState.NoCopy, copyState(null, BackupStatus(BackupState.None, null)))
    }

    @Test
    fun aRequestWaitsAlsoWhileAnOlderCopyIsRecorded() {
        val waiting = BackupStatus(BackupState.Waiting, copy.text())

        assertEquals(CopyState.Waiting, copyState(copy, waiting))
    }

    @Test
    fun theRecordedCopyIsShownWhenTheHomeDoesNotAnswer() {
        assertEquals(COPY_HOME, originOf(copyState(copy, null)))
    }

    @Test
    fun anApprovedCopyIsShownBeforeItIsRecorded() {
        val approved = BackupStatus(BackupState.Approved, copy.text())

        assertEquals(COPY_HOME, originOf(copyState(null, approved)))
    }
}
