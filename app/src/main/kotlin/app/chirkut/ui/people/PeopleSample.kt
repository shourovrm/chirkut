package app.chirkut.ui.people

import app.chirkut.sample.Member
import app.chirkut.sample.SampleData

/** What the member profile shows besides the name. verifiedOn is null until the code is checked. */
data class MemberDetail(val about: String, val verifiedOn: String? = null)

// Stand-in content for the people screens until the community server exists.
// A member's id is its position in everyone; details follow the same order.
object PeopleSample {
    const val VIEWER_IS_ADMIN = true
    const val FOUNDER_ID = 0
    const val INVITE_LINK = "chirkut.app/j/7Qm2xT"
    const val SECURITY_NUMBER =
        "305816294715306882144709023675914380675273129548601924768035"

    val details = listOf(
        MemberDetail("Started this community. Flat 1A, Building 14.", verifiedOn = "3 Nov"),
        MemberDetail("বাড়ি ৩, লেন ৩"),
        MemberDetail("Doctor. Clinic open 5 to 8.", verifiedOn = "12 Nov"),
        MemberDetail("Flat 3C, Building 14"),
        MemberDetail("Caretaker, Building 14"),
        MemberDetail("ফ্ল্যাট ২বি", verifiedOn = "8 Nov"),
        MemberDetail("Flat 2A, Building 14"),
        MemberDetail("Flat 4B, Building 14. Pharmacist.", verifiedOn = "3 Nov"),
        MemberDetail("Flat 5A, Building 14"),
        MemberDetail("বাড়ি ৫, লেন ৩")
    )

    private val waiting = listOf(
        Member(name = "Mahmud Hasan", initials = "M", colorIndex = 1),
        Member(name = "সুমি আক্তার", initials = "সু", colorIndex = 3)
    )

    /** Members first, then the people waiting for approval, so each keeps one id. */
    val everyone = SampleData.members + waiting

    val waitingIds = SampleData.members.size until everyone.size

    fun memberId(member: Member): Int = everyone.indexOf(member)
}
