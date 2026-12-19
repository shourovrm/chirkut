package app.chirkut.community

private const val NOT_FOUND = 404

/**
 * The mailbox of a guest. A guest pass allows one other person, the member who made it, so
 * the server picks the recipient and the requests name nobody. They are signed, because the
 * pass belongs to this phone's key.
 */
class HttpGuestMailboxes(private val endpoint: CommunityEndpoint) : Mailboxes {
    override suspend fun uploadKeyPackages(keyPackages: List<ByteArray>): Unit =
        throw UnsupportedOperationException("A guest starts chats and is never added to one")

    override suspend fun uploadLastResortKeyPackage(keyPackage: ByteArray): Unit =
        throw UnsupportedOperationException("A guest starts chats and is never added to one")

    override suspend fun takeKeyPackage(of: MailboxAddress): ByteArray? = try {
        val request = ApiRequest("POST", endpoint.path("/guest/key-package"))
        endpoint.http.send(request).json().getString("keyPackage").fromBase64Url()
    } catch (refused: ServerException) {
        if (refused.status == NOT_FOUND) null else throw refused
    }

    override suspend fun leaveMessage(to: MailboxAddress, message: ByteArray, delivery: Delivery) {
        val body = jsonBody(
            mapOf(
                "message" to message.toBase64Url(),
                "wake" to (delivery != Delivery.Quiet),
                "urgent" to (delivery == Delivery.Urgent)
            )
        )
        val request =
            ApiRequest("POST", endpoint.path("/guest/messages"), body, headers = JsonHeaders)
        endpoint.http.send(request)
    }

    override suspend fun waitingMessages(): List<WaitingMessage> =
        endpoint.http.send(ApiRequest("GET", endpoint.path("/guest/mailbox"))).waitingMessages()

    override suspend fun acknowledge(messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        endpoint.http.send(acknowledgeRequest(endpoint.path("/guest/mailbox/ack"), messageIds))
    }
}
