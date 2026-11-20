package app.chirkut.community


import app.chirkut.encryption.Identity

/** One request to the community server, before it is sent. */
class ApiRequest(
    val method: String,
    val path: String,
    val body: ByteArray = ByteArray(0),
    val signed: Boolean = true,
    val headers: Map<String, String> = emptyMap()
)

/** The text the server checks a signature against, as auth.ts builds it. */
fun signedText(request: ApiRequest, seconds: Long): String {
    val bodyHash = sha256(request.body).toBase64Url()
    return "${request.method}\n${request.path}\n$seconds\n$bodyHash"
}

/** The Authorization header: the member's key, the time and the signature over both. */
fun authorizationHeader(identity: Identity, request: ApiRequest, seconds: Long): String {
    val signature = identity.sign(signedText(request, seconds).encodeToByteArray())
    return "Chirkut ${identity.publicKey.toBase64Url()}.$seconds.${signature.toBase64Url()}"
}
