package app.chirkut.community

import android.util.Log
import app.chirkut.storage.StoredSetting

private const val LOG_TAG = "HomeRegistration"
private const val KEY_PACKAGES_AT_MOVE = 20

// The addresses where this was done already, in the settings of the community.
private const val KNOWN_AT = "knownAtBackup"
private const val MOVED_INTO = "movedInto"

/**
 * Tells another home of the community what only this phone can. Admins copy the members and the
 * records there, but not what each phone gave the first home: the hash of its delivery token,
 * without which nobody can leave it a message, and its key packages.
 */
class HomeRegistration(
    private val context: CommunityContext,
    private val profile: ProfilePublisher
) {
    private val settings = context.database.settings()

    /** After each look at the member list: does what is not done yet. */
    suspend fun follow() {
        val record = context.state.value ?: return
        record.backup()?.let { registerAt(it) }
        if (record.home.movedTo != null) moveIn(record.address())
    }

    // Done ahead, so that messages reach this member from the moment others move.
    private suspend fun registerAt(backup: CommunityAddress) {
        val session = context.session ?: return
        if (settings.value(KNOWN_AT) == backup.text()) return
        val server = httpServerApi(backup.origin, backup.community, session.self)
        try {
            server.updateOwnRecord(OwnRecord(deliveryTokenHash = tokenHash()))
            settings.save(StoredSetting(KNOWN_AT, backup.text()))
        } catch (refused: ServerException) {
            // The copy may not hold this member yet; the next look tries again.
            Log.w(LOG_TAG, "The backup home did not take it, status ${refused.status}", refused)
        }
    }

    // Files stay behind, so the profile goes out again with its photo. People of other
    // communities learn the new address.
    private suspend fun moveIn(home: CommunityAddress) {
        val session = context.session ?: return
        if (session.home != home || settings.value(MOVED_INTO) == home.text()) return
        session.server.updateOwnRecord(OwnRecord(deliveryTokenHash = tokenHash()))
        session.messenger.publishKeyPackages(KEY_PACKAGES_AT_MOVE)
        session.messenger.keyPackages.republishLastResort()
        profile.publish()
        Departures(context, profile).tellOutsideContacts(session)
        settings.save(StoredSetting(MOVED_INTO, home.text()))
    }

    private fun tokenHash(): ByteArray {
        val record = checkNotNull(context.state.value) { "this phone is in no community" }
        return sha256(record.keys.deliveryToken)
    }
}
