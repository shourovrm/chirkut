package app.chirkut.community

/**
 * What a community tells anyone who has its address. [firstId] is the id its admin records are
 * signed for, which differs from the one in the address after a move. A server from before
 * moves leaves it out.
 */
data class CommunityInfo(val name: String, val inviteRequired: Boolean, val firstId: String?)

enum class Role { Admin, Member }

private const val HOUR_SECONDS = 3_600L
private const val DAY_SECONDS = 24 * HOUR_SECONDS
private const val WEEK_SECONDS = 7 * DAY_SECONDS

/** How long an invite can be used. The server allows these three. */
enum class InviteLifetime(val seconds: Long) {
    Hour(HOUR_SECONDS),
    Day(DAY_SECONDS),
    Week(WEEK_SECONDS)
}

private const val GROUP_SIZE = 50
private const val WEEK_DAYS = 7
private const val MONTH_DAYS = 30

/** How many people can ask to join with one invite. The server allows these two. */
enum class InvitePeople(val count: Int) {
    One(1),
    Group(GROUP_SIZE)
}

data class InviteTerms(val lifetime: InviteLifetime, val people: InvitePeople)

/** A member as the server lists them. profile is sealed: see docs/messaging.md. */
class ListedMember(val key: ByteArray, val role: Role, val profile: ByteArray)

/** A person who asked to join and waits for an admin. */
class WaitingPerson(val key: ByteArray, val profile: ByteArray)

/**
 * What waits for the owner of the home: a deletion at [deletesAt] (0 when none is planned) by
 * the member [deletedBy], and the admin [copyAskedBy] who asked to keep a backup.
 */
class HomePlans(
    val deletesAt: Long = 0,
    val deletedBy: String? = null,
    val copyAskedBy: String? = null
)

/**
 * [records] are the signed admin decisions in order: see AdminRecord. [communityName] is null
 * from a server that cannot rename a community yet.
 */
class MemberList(
    val members: List<ListedMember>,
    val waiting: List<WaitingPerson>,
    val records: List<AdminRecord>,
    val communityName: String?,
    val plans: HomePlans = HomePlans()
)

/** One sealed message waiting in the mailbox. receivedAt is told in this phone's clock. */
class WaitingMessage(val id: String, val message: ByteArray, val receivedAt: Long)

class CallRelay(val address: String, val username: String?, val password: String?)

/** What the member publishes about themselves. A null field is left unchanged. */
class OwnRecord(
    val profile: ByteArray? = null,
    val deliveryTokenHash: ByteArray? = null,
    val pushAddress: String? = null
)

/** Who is in the community, and this member's own record. */
interface MemberDirectory {
    suspend fun community(): CommunityInfo

    /** Gives the community another name. The server lets only the founder do it. */
    suspend fun rename(name: String)

    suspend fun join(inviteCode: String, profile: ByteArray)

    suspend fun members(): MemberList

    suspend fun approve(memberKey: ByteArray, record: AdminRecord)

    /** [record] is null only for a member who leaves a community without signed records. */
    suspend fun remove(memberKey: ByteArray, record: AdminRecord?)

    suspend fun setRole(memberKey: ByteArray, role: Role, record: AdminRecord)

    /** A record that is not the answer to one decision: the first record, or the backup home. */
    suspend fun addRecord(record: AdminRecord)

    suspend fun newInvite(terms: InviteTerms): String

    suspend fun updateOwnRecord(record: OwnRecord)
}

/**
 * Whether a message wakes the recipient's phone. A message they will see does. A step that
 * starts, answers or ends a call is urgent: it also skips the wait between two wake-ups. A
 * read mark, a vote or a change of chat members does not wake it.
 */
enum class Delivery { Urgent, Wake, Quiet }

/**
 * Where a sealed message goes: the recipient's member key and their delivery token, and the
 * community they are in when it is not this one.
 */
class MailboxAddress(
    val memberKey: ByteArray,
    val deliveryToken: ByteArray,
    val home: CommunityAddress? = null
)

/** Sealed messages and the one-use key packages that start a chat. */
interface Mailboxes {
    suspend fun uploadKeyPackages(keyPackages: List<ByteArray>)

    /** Replaces the member's last-resort key package, which is handed out when no other is left. */
    suspend fun uploadLastResortKeyPackage(keyPackage: ByteArray)

    /** Takes one of that person's key packages. Null when they have none left. */
    suspend fun takeKeyPackage(of: MailboxAddress): ByteArray?

    /** Sealed sending: carries the recipient's delivery token and no sign of the sender. */
    suspend fun leaveMessage(to: MailboxAddress, message: ByteArray, delivery: Delivery)

    suspend fun waitingMessages(): List<WaitingMessage>

    suspend fun acknowledge(messageIds: List<String>)
}

/** How long a guest pass lasts. The server allows these three. */
enum class GuestLifetime(val days: Int) {
    Day(1),
    Week(WEEK_DAYS),
    Month(MONTH_DAYS)
}

/** A guest pass as it was made: [pass] goes into the guest link; [endsAt] is the server's clock. */
class NewGuestPass(val pass: String, val endsAt: Long)

/** One pass of this member. [key] is null until the guest has taken it. */
class ListedGuest(val key: ByteArray?, val endsAt: Long)

/** A member lends a mailbox on their server to a person who is in no community, for a while. */
interface GuestPasses {
    suspend fun newGuestPass(lifetime: GuestLifetime): NewGuestPass

    suspend fun guestPasses(): List<ListedGuest>

    /** Deletes the pass and the guest's mailbox. ServerException 404: not this member's. */
    suspend fun endGuestPass(guestKey: ByteArray)

    /** The guest's side: takes the pass for this phone's key and delivery token. */
    suspend fun redeemGuestPass(pass: String, deliveryTokenHash: ByteArray)
}

/** Encrypted files, and the relay addresses a call may need. */
interface FilesAndRelays {
    suspend fun uploadFile(encrypted: ByteArray): String

    /** [home] is the community that holds the file when it is not this one. */
    suspend fun downloadFile(fileId: String, home: CommunityAddress? = null): ByteArray

    suspend fun callRelays(): List<CallRelay>
}

/**
 * The requests of docs/server.md, for one community on one server. Every function
 * throws ServerException when the server refuses or cannot be reached.
 */
interface ServerApi :
    MemberDirectory,
    Mailboxes,
    FilesAndRelays,
    GuestPasses,
    BackupHomes

class ServerException(val status: Int, message: String, cause: Throwable? = null) :
    Exception(message, cause)
