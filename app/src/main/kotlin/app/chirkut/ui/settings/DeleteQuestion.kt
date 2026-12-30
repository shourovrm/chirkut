package app.chirkut.ui.settings

/** What has to be asked before the owner of the home deletes a community. */
internal enum class DeleteQuestion { Alone, OnlyAdmin, EveryoneTold, FromMyHome }

/** [others] and [otherAdmins] do not count the person deleting. */
internal fun deleteQuestion(others: Int, otherAdmins: Int, hasCopy: Boolean): DeleteQuestion =
    when {
        others == 0 -> DeleteQuestion.Alone
        hasCopy -> DeleteQuestion.FromMyHome
        otherAdmins == 0 -> DeleteQuestion.OnlyAdmin
        else -> DeleteQuestion.EveryoneTold
    }
