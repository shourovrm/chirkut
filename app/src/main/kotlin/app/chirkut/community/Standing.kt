package app.chirkut.community

import androidx.annotation.StringRes
import app.chirkut.R

/** How a person stands in the community. A person who is waiting has not been let in yet. */
enum class Standing { Waiting, Member, Admin }

/** Why joining or starting a community, or a change to it, did not work. */
enum class Problem(@StringRes val message: Int) {
    BadLink(R.string.phone_error_bad_link),
    NoProfile(R.string.phone_error_no_profile),
    AlreadyInCommunity(R.string.phone_error_already_in),
    CodeRefused(R.string.phone_error_code_refused),
    NoCommunity(R.string.contact_error_no_community),
    OwnCode(R.string.contact_error_own_code),
    UpdateNeeded(R.string.phone_error_update_needed),
    NotReached(R.string.phone_error_not_reached),
    Failed(R.string.phone_error_failed)
}

/** Carries a [Problem] to the screen that shows it. */
class CommunityException(val problem: Problem, cause: Throwable? = null) :
    Exception(problem.name, cause)
