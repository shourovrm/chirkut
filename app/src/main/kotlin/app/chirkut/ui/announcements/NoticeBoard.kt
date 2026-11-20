package app.chirkut.ui.announcements

import androidx.compose.runtime.mutableStateListOf

/** The notices of the community, newest first. They live in memory until storage exists. */
object NoticeBoard {
    val notices = mutableStateListOf<Notice>().apply { addAll(SampleNotices.notices) }

    fun post(notice: Notice) {
        notices.add(0, notice)
    }

    fun replace(index: Int, notice: Notice) {
        notices[index] = notice
    }
}
