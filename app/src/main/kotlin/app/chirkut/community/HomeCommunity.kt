package app.chirkut.community

/**
 * A community as the owner of its home sees it. [members] counts admins too, [isCopy] says the
 * home holds a backup of another home's community, [deletesAt] is when a planned deletion
 * happens (0 when none is) and [copyAskedBy] the key of an admin who waits to keep a backup.
 */
data class HomeCommunity(
    val id: String,
    val name: String,
    val members: Int,
    val isCopy: Boolean,
    val deletesAt: Long,
    val copyAskedBy: String?
)
