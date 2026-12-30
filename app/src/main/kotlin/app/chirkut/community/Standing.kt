package app.chirkut.community

import androidx.annotation.StringRes
import app.chirkut.R
import app.chirkut.sample.Member

/**
 * How a person stands in the community. A person who is waiting has not been let in yet. A
 * guest has a pass for one member's mailbox and is in no community of their own. An
 * unconfirmed person is listed by the server but no signed admin record supports them, so
 * they count as a member and never as an admin.
 */
enum class Standing { Waiting, Member, Admin, Guest, Unconfirmed }

/** A member or an admin: someone with a place in the community, not waiting and not a guest. */
fun Standing.isMember(): Boolean =
    this == Standing.Member || this == Standing.Admin || this == Standing.Unconfirmed

/** Why joining or starting a community, or a change to it, did not work. */
enum class Problem(@StringRes val message: Int) {
    BadLink(R.string.phone_error_bad_link),
    NoProfile(R.string.phone_error_no_profile),
    AlreadyInCommunity(R.string.phone_error_already_in),
    CodeRefused(R.string.phone_error_code_refused),
    OwnerCodeRefused(R.string.home_error_owner_code),
    NoCommunity(R.string.contact_error_no_community),
    OwnCode(R.string.contact_error_own_code),
    SignInStopped(R.string.home_error_sign_in),
    OneAccount(R.string.home_error_one_account),
    OtherHome(R.string.home_error_other),
    CloudflareRefused(R.string.home_error_cloudflare_code),
    EmailNotConfirmed(R.string.home_error_email),
    UpdateNeeded(R.string.phone_error_update_needed),
    CopyNotReady(R.string.community_error_copy_not_ready),
    NotReached(R.string.phone_error_not_reached),
    Failed(R.string.phone_error_failed)
}

/** Carries a [Problem] to the screen that shows it. */
class CommunityException(val problem: Problem, cause: Throwable? = null) :
    Exception(problem.name, cause)
