package app.chirkut.ui.call

import app.chirkut.sample.SampleData

// Stand-in values until calling exists.
object CallSample {
    const val ELAPSED = "04:12"
    const val INCOMING_IS_VIDEO = false
    val status = CallStatus(elapsed = ELAPSED, lowData = true)

    /** The sample member at [memberId] in SampleData.members. */
    fun partyOf(memberId: Int): CallParty {
        val member = SampleData.members[memberId]
        return CallParty(member.name, member.initials, member.colorIndex)
    }
}
