package app.chirkut.community

import org.json.JSONArray

private const val NOT_FOUND = 404

class HttpMailboxes(private val endpoint: CommunityEndpoint) : Mailboxes {
    override suspend fun uploadKeyPackages(keyPackages: List<ByteArray>) {
        val body = jsonBody(mapOf("keyPackages" to JSONArray(keyPackages.map { it.toBase64Url() })))
        endpoint.http.send(
            ApiRequest("POST", endpoint.path("/key-packages"), body, headers = JsonHeaders)
        )
    }

    override suspend fun uploadLastResortKeyPackage(keyPackage: ByteArray) {
        val body = jsonBody(mapOf("lastResort" to keyPackage.toBase64Url()))
        endpoint.http.send(
            ApiRequest("POST", endpoint.path("/key-packages"), body, headers = JsonHeaders)
        )
    }

    // The server answers 404 when no package is left, or the member is unknown. Another
    // community does not know this member, so there the delivery token stands for a signature.
    override suspend fun takeKeyPackage(of: MailboxAddress): ByteArray? {
        val there = endpoint.at(of.home)
        val path = there.path("/members/${of.memberKey.toBase64Url()}/key-package")
        val request = if (of.home == null) {
            ApiRequest("POST", path)
        } else {
            ApiRequest("POST", path, signed = false, headers = tokenOf(of))
        }
        return try {
            val answer = there.http.send(request).json()
            answer.getString("keyPackage").fromBase64Url()
        } catch (refused: ServerException) {
            if (refused.status == NOT_FOUND) null else throw refused
        }
    }

    override suspend fun leaveMessage(to: MailboxAddress, message: ByteArray, delivery: Delivery) {
        val there = endpoint.at(to.home)
        val headers = JsonHeaders + tokenOf(to)
        val body = jsonBody(
            mapOf(
                "message" to message.toBase64Url(),
                "wake" to (delivery != Delivery.Quiet),
                "urgent" to (delivery == Delivery.Urgent)
            )
        )
        val path = there.path("/mailboxes/${to.memberKey.toBase64Url()}")
        there.http.send(ApiRequest("POST", path, body, signed = false, headers = headers))
    }

    private fun tokenOf(person: MailboxAddress) =
        mapOf("Delivery-Token" to person.deliveryToken.toBase64Url())

    override suspend fun waitingMessages(): List<WaitingMessage> =
        endpoint.http.send(ApiRequest("GET", endpoint.path("/mailbox"))).waitingMessages()

    override suspend fun acknowledge(messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        endpoint.http.send(acknowledgeRequest(endpoint.path("/mailbox/ack"), messageIds))
    }
}

internal fun acknowledgeRequest(path: String, messageIds: List<String>): ApiRequest {
    val body = jsonBody(mapOf("ids" to JSONArray(messageIds.map { it.toLong() })))
    return ApiRequest("POST", path, body, headers = JsonHeaders)
}

internal fun ApiResponse.waitingMessages(): List<WaitingMessage> {
    val ahead = clockAhead(this)
    return json().getJSONArray("messages").objects().map {
        WaitingMessage(
            it.getLong("id").toString(),
            it.getString("message").fromBase64Url(),
            it.getLong("receivedAt") + ahead
        )
    }
}

// How far this phone's clock is ahead of the server's, so that the age of a message, such
// as a new call, does not depend on either clock being right.
private fun clockAhead(response: ApiResponse): Long =
    if (response.sentAtMillis == 0L) 0 else System.currentTimeMillis() - response.sentAtMillis
