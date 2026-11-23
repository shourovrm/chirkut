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

    // The server answers 404 when no package is left, or the member is unknown.
    override suspend fun takeKeyPackage(memberKey: ByteArray): ByteArray? {
        val path = endpoint.path("/members/${memberKey.toBase64Url()}/key-package")
        return try {
            val answer = endpoint.http.send(ApiRequest("POST", path)).json()
            answer.getString("keyPackage").fromBase64Url()
        } catch (refused: ServerException) {
            if (refused.status == NOT_FOUND) null else throw refused
        }
    }

    override suspend fun leaveMessage(to: MailboxAddress, message: ByteArray, delivery: Delivery) {
        val headers = JsonHeaders + ("Delivery-Token" to to.deliveryToken.toBase64Url())
        val body = jsonBody(
            mapOf("message" to message.toBase64Url(), "wake" to (delivery == Delivery.Wake))
        )
        val path = endpoint.path("/mailboxes/${to.memberKey.toBase64Url()}")
        endpoint.http.send(ApiRequest("POST", path, body, signed = false, headers = headers))
    }

    override suspend fun waitingMessages(): List<WaitingMessage> {
        val answer = endpoint.http.send(ApiRequest("GET", endpoint.path("/mailbox"))).json()
        return answer.getJSONArray("messages").objects().map {
            WaitingMessage(
                it.getLong("id").toString(),
                it.getString("message").fromBase64Url(),
                it.getLong("receivedAt")
            )
        }
    }

    override suspend fun acknowledge(messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        val body = jsonBody(mapOf("ids" to JSONArray(messageIds.map { it.toLong() })))
        endpoint.http.send(
            ApiRequest("POST", endpoint.path("/mailbox/ack"), body, headers = JsonHeaders)
        )
    }
}
