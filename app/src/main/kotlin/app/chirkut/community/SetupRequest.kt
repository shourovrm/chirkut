package app.chirkut.community

/** What the one-time setup of a server needs besides the new admin's key. */
class SetupRequest(val code: String, val name: String, val profile: ByteArray)
