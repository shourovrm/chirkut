package app.chirkut.community

import org.json.JSONObject

private val OctetStream = mapOf("Content-Type" to "application/octet-stream")

class HttpFilesAndRelays(private val endpoint: CommunityEndpoint) : FilesAndRelays {
    override suspend fun uploadFile(encrypted: ByteArray): String {
        val request = ApiRequest("POST", endpoint.path("/files"), encrypted, headers = OctetStream)
        return endpoint.http.send(request).json().getString("id")
    }

    override suspend fun downloadFile(fileId: String, home: CommunityAddress?): ByteArray {
        val there = endpoint.at(home)
        val request = ApiRequest("GET", there.path("/files/$fileId"), signed = false)
        return there.http.send(request).body
    }

    override suspend fun callRelays(): List<CallRelay> {
        val answer = endpoint.http.send(ApiRequest("GET", endpoint.path("/turn"))).json()
        return answer.getJSONArray("iceServers").objects().flatMap { relaysOf(it) }
    }

    // One ice server lists several addresses that share one username and password.
    private fun relaysOf(server: JSONObject): List<CallRelay> {
        val addresses = server.optJSONArray("urls")?.texts() ?: listOf(server.getString("urls"))
        val username = server.optString("username").ifEmpty { null }
        val password = server.optString("credential").ifEmpty { null }
        return addresses.map { CallRelay(it, username, password) }
    }
}
