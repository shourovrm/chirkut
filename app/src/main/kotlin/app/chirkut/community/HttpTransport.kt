package app.chirkut.community

import android.util.Log
import app.chirkut.encryption.Identity
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

private const val LOG_TAG = "HttpTransport"
private const val NOT_REACHED = 0
private const val FIRST_REFUSAL = 400
private const val TIMEOUT_MILLIS = 20_000
internal const val MILLIS_PER_SECOND = 1000L

/** [sentAtMillis] is the server's clock when it answered, or 0 when it did not say. */
class ApiResponse(val status: Int, val body: ByteArray, val sentAtMillis: Long) {
    fun json(): JSONObject = JSONObject(body.decodeToString())
}

/**
 * Sends requests to one community server over HTTPS and turns every refusal into a
 * ServerException with the server's own error text. Status 0 means it was not reached.
 */
class HttpTransport(private val origin: String, private val identity: Identity) {
    val memberKey: String = identity.publicKey.toBase64Url()

    fun to(otherOrigin: String) = HttpTransport(otherOrigin, identity)

    suspend fun send(request: ApiRequest): ApiResponse = withContext(Dispatchers.IO) {
        exchange(request)
    }

    private fun exchange(request: ApiRequest): ApiResponse {
        try {
            return connect(request)
        } catch (failure: IOException) {
            throw ServerException(NOT_REACHED, "Cannot reach $origin", failure)
        }
    }

    private fun connect(request: ApiRequest): ApiResponse {
        val connection = URL(origin + request.path).openConnection() as HttpURLConnection
        try {
            prepare(connection, request)
            return answer(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun prepare(connection: HttpURLConnection, request: ApiRequest) {
        connection.requestMethod = request.method
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        for ((name, value) in request.headers) connection.setRequestProperty(name, value)
        if (request.signed) {
            val seconds = System.currentTimeMillis() / MILLIS_PER_SECOND
            connection.setRequestProperty(
                "Authorization",
                authorizationHeader(identity, request, seconds)
            )
        }
        if (request.method != "GET") {
            connection.doOutput = true
            connection.outputStream.use { it.write(request.body) }
        }
    }

    private fun answer(connection: HttpURLConnection): ApiResponse {
        val status = connection.responseCode
        val stream = if (status < FIRST_REFUSAL) connection.inputStream else connection.errorStream
        val body = stream?.use { it.readBytes() } ?: ByteArray(0)
        if (status >= FIRST_REFUSAL) throw ServerException(status, errorText(body))
        return ApiResponse(status, body, connection.date)
    }

    // The server answers a refusal with {"error": "..."}.
    private fun errorText(body: ByteArray): String {
        val text = body.decodeToString()
        return try {
            JSONObject(text).getString("error")
        } catch (notAnError: JSONException) {
            Log.w(LOG_TAG, "The refusal body is not {\"error\": ...}", notAnError)
            text.ifBlank { "no reason given" }
        }
    }
}
