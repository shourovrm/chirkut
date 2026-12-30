package app.chirkut.ui

import app.chirkut.community.toBase64Url
import app.chirkut.storage.CommunityKeys
import app.chirkut.storage.CommunityRecord
import app.chirkut.storage.HomeState
import app.chirkut.ui.chats.CommunityNews
import app.chirkut.ui.chats.NewsViewer
import app.chirkut.ui.chats.communityNews
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val SERVER = "https://home.lane14.workers.dev"
private const val OTHER_HOME = "https://second.lane14.workers.dev"
private val id = "c".repeat(22)
private val asker = ByteArray(32).toBase64Url()

class CommunityNewsTest {
    private val owner = NewsViewer(ownsHome = true, mayKeepCopy = false)
    private val member = NewsViewer(ownsHome = false, mayKeepCopy = false)
    private val admin = NewsViewer(ownsHome = false, mayKeepCopy = true)

    private fun record(home: HomeState): CommunityRecord {
        val keys = CommunityKeys(ByteArray(32), ByteArray(32), ByteArray(32), ByteArray(32))
        val record = CommunityRecord(id, SERVER, "Family", keys, "Member")
        record.home = home
        return record
    }

    @Test
    fun aDeletedCommunityIsToldBeforeAnythingElse() {
        val home = HomeState(gone = true, deletesAt = 1, moveNotice = true)

        assertEquals(CommunityNews.Gone, communityNews(record(home), owner))
    }

    @Test
    fun aPlannedDeletionComesBeforeACopyRequest() {
        val home = HomeState(deletesAt = 1, copyAskedBy = asker)

        assertEquals(CommunityNews.Ending, communityNews(record(home), owner))
    }

    @Test
    fun onlyTheOwnerIsAskedAboutACopy() {
        val home = HomeState(copyAskedBy = asker)

        assertEquals(CommunityNews.CopyAsked, communityNews(record(home), owner))
        assertNull(communityNews(record(home), member))
    }

    @Test
    fun aMoveIsToldBeforeACopyIsSuggested() {
        val home = HomeState(moveNotice = true)

        assertEquals(CommunityNews.Moved, communityNews(record(home), admin))
    }

    @Test
    fun aCopyIsSuggestedToAnAdminWhoCanMakeOne() {
        assertEquals(CommunityNews.CopyHint, communityNews(record(HomeState()), admin))
        assertNull(communityNews(record(HomeState()), member))
    }

    @Test
    fun aCopyIsNotSuggestedTwiceNorWhereOneExists() {
        val closed = HomeState(copyHintSeen = true)
        val copied = HomeState(backupAddress = "$OTHER_HOME/c/$id")

        assertNull(communityNews(record(closed), admin))
        assertNull(communityNews(record(copied), admin))
        assertNull(communityNews(record(HomeState(copyAskedBy = asker)), admin))
    }
}
