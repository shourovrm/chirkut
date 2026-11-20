package app.chirkut.community

/** One request to the community server, before it is sent. */
class ApiRequest(
    val method: String,
    val path: String,
    val body: ByteArray = ByteArray(0),
    val signed: Boolean = true,
    val headers: Map<String, String> = emptyMap()
)
