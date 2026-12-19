package app.chirkut.community

import org.json.JSONObject

internal fun recordJson(record: AdminRecord) = JSONObject(
    mapOf(
        "seq" to record.decision.seq,
        "action" to record.decision.action.wire,
        "subject" to record.decision.subject.toBase64Url(),
        "signer" to record.signer.toBase64Url(),
        "data" to record.decision.data,
        "signature" to record.signature.toBase64Url()
    )
)

// A record with an action this app does not know is left out; the gap stops the replay there.
internal fun adminRecord(json: JSONObject): AdminRecord? {
    val action = AdminAction.fromWire(json.getString("action")) ?: return null
    val decision = AdminDecision(
        json.getInt("seq"),
        action,
        json.getString("subject").fromBase64Url(),
        json.optString("data")
    )
    return AdminRecord(
        decision,
        json.getString("signer").fromBase64Url(),
        json.getString("signature").fromBase64Url()
    )
}
