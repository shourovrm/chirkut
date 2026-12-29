package app.chirkut.community

import app.chirkut.storage.StoredSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Kept in the community's own database, so each community has its own.
private const val MUTED = "communityMuted"

/** True while no message of the community makes a notification. */
fun CommunityService.observeMuted(): Flow<Boolean> =
    database.settings().observe(MUTED).map { it.toBoolean() }

suspend fun CommunityService.setMuted(muted: Boolean) =
    database.settings().save(StoredSetting(MUTED, muted.toString()))
