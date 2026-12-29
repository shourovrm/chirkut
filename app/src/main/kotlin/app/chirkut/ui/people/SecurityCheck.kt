package app.chirkut.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.chirkut.community.CommunityService
import app.chirkut.community.securityNumber
import app.chirkut.community.toBase64Url
import app.chirkut.ui.start.rememberCommunityService
import java.time.LocalDate

/** Whom the security code check is with, and the number both phones show. */
class SecurityCheck(
    val name: String,
    val number: String,
    private val memberKey: ByteArray,
    private val service: CommunityService
) {
    /** Notes that the codes matched today, so the member shows as verified. */
    fun confirm() = service.changeMembers {
        val today = LocalDate.now().toString()
        mark(memberKey) { it.copy(verifiedOn = today) }
    }
}

/** The check with the member who has this key, as hex; null while the members are being read. */
@Composable
fun rememberSecurityCheck(memberKey: String): SecurityCheck? {
    val service = rememberCommunityService()
    val community by service.community.collectAsState()
    val records by service.memberRecords.collectAsState(initial = emptyList())
    val viewer = community
    val key = memberKey.hexToByteArray()
    val record = records.firstOrNull { it.memberKey == key.toBase64Url() }
    if (viewer == null || record == null) return null
    val number = securityNumber(viewer.keys.publicKey, key)
    return SecurityCheck(record.name, number, key, service)
}
