package app.chirkut.community

import org.json.JSONObject

enum class BackupState { None, Waiting, Approved }

/** Where a request for a backup home stands: the owner of the server answers it. */
class BackupStatus(val state: BackupState, val address: String?)

/** What an admin writes to a backup home so that it holds what the first one holds. */
class MirrorCopy(
    val community: String,
    val members: List<ListedMember>,
    val records: List<AdminRecord>,
    val invite: String?
)

/** The requests of docs/server.md for a backup home. */
interface BackupHomes {
    suspend fun requestBackup(address: String)

    suspend fun backupStatus(): BackupStatus

    suspend fun mirror(copy: MirrorCopy)
}

class HttpBackupHomes(private val endpoint: CommunityEndpoint) : BackupHomes {
    override suspend fun requestBackup(address: String) {
        val body = jsonBody(mapOf("address" to address))
        endpoint.http.send(
            ApiRequest("POST", endpoint.path("/backup-requests"), body, headers = JsonHeaders)
        )
    }

    override suspend fun backupStatus(): BackupStatus {
        val answer = endpoint.http.send(ApiRequest("GET", endpoint.path("/backup"))).json()
        val state = when (answer.getString("status")) {
            "approved" -> BackupState.Approved
            "waiting" -> BackupState.Waiting
            else -> BackupState.None
        }
        return BackupStatus(state, answer.optString("address").takeIf { it.isNotEmpty() })
    }

    override suspend fun mirror(copy: MirrorCopy) {
        val fields = mutableMapOf<String, Any>(
            "community" to copy.community,
            "members" to copy.members.map { memberJson(it) },
            "records" to copy.records.map { recordJson(it) }
        )
        copy.invite?.let { fields["invite"] = it }
        endpoint.http.send(
            ApiRequest("POST", endpoint.path("/mirror"), jsonBody(fields), headers = JsonHeaders)
        )
    }

    private fun memberJson(member: ListedMember) = JSONObject(
        mapOf(
            "key" to member.key.toBase64Url(),
            "role" to member.role.name.lowercase(),
            "profile" to member.profile.toBase64Url()
        )
    )
}
