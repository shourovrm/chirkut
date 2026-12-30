package app.chirkut.ui

import app.chirkut.ui.settings.DeleteQuestion
import app.chirkut.ui.settings.deleteQuestion
import org.junit.Assert.assertEquals
import org.junit.Test

class DeleteQuestionTest {
    @Test
    fun aCommunityOfOneGoesAtOnce() {
        val question = deleteQuestion(others = 0, otherAdmins = 0, hasCopy = false)

        assertEquals(DeleteQuestion.Alone, question)
    }

    @Test
    fun theOnlyAdminIsOfferedToNameAnother() {
        val question = deleteQuestion(others = 3, otherAdmins = 0, hasCopy = false)

        assertEquals(DeleteQuestion.OnlyAdmin, question)
    }

    @Test
    fun withAnotherAdminEveryoneIsTold() {
        val question = deleteQuestion(others = 3, otherAdmins = 1, hasCopy = false)

        assertEquals(DeleteQuestion.EveryoneTold, question)
    }

    @Test
    fun withACopyOnlyThisHomeLosesIt() {
        val question = deleteQuestion(others = 3, otherAdmins = 1, hasCopy = true)

        assertEquals(DeleteQuestion.FromMyHome, question)
    }
}
