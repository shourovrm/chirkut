package app.chirkut.community

import org.json.JSONObject

private const val API = "https://api.cloudflare.com"
private const val BOUNDARY = "chirkut-home"

/** The server program as it is shipped with the app, and Cloudflare's settings for it. */
class ServerProgram(val metadata: ByteArray, val module: ByteArray)

/** Cloudflare's API, used with the access [token] the person gave. Throws ServerException. */
class CloudflareApi(
    token: String,
    private val send: suspend (origin: String, request: ApiRequest) -> ApiResponse
) {
    private val authorization = mapOf("Authorization" to "Bearer $token")

    suspend fun get(path: String): JSONObject =
        send(API, ApiRequest("GET", path, signed = false, headers = authorization)).json()

    suspend fun sendJson(method: String, path: String, fields: Map<String, Any>): JSONObject {
        val headers = authorization + JsonHeaders
        return send(API, ApiRequest(method, path, jsonBody(fields), false, headers)).json()
    }

    suspend fun delete(path: String) {
        send(API, ApiRequest("DELETE", path, signed = false, headers = authorization))
    }

    suspend fun upload(path: String, program: ServerProgram) {
        val type = "multipart/form-data; boundary=$BOUNDARY"
        val headers = authorization + ("Content-Type" to type)
        send(API, ApiRequest("PUT", path, uploadBody(program), false, headers))
    }
}

/** The settings and the program as the two parts of one multipart/form-data body. */
internal fun uploadBody(program: ServerProgram): ByteArray =
    part("name=\"metadata\"", "application/json", program.metadata) +
        part(
            "name=\"index.js\"; filename=\"index.js\"",
            "application/javascript+module",
            program.module
        ) +
        "--$BOUNDARY--\r\n".encodeToByteArray()

private fun part(names: String, type: String, content: ByteArray): ByteArray {
    val head = "--$BOUNDARY\r\n" +
        "Content-Disposition: form-data; $names\r\n" +
        "Content-Type: $type\r\n\r\n"
    return head.encodeToByteArray() + content + "\r\n".encodeToByteArray()
}
