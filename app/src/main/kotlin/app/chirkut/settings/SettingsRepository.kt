package app.chirkut.settings

import app.chirkut.storage.StoredSetting
import app.chirkut.storage.StoredSettingDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Reads and writes the phone's settings through the encrypted database. */
class SettingsRepository(private val dao: StoredSettingDao) {
    // Two quick changes each read the old settings first, so they take turns.
    private val writing = Mutex()

    val settings: Flow<AppSettings> = dao.observeAll().map { rows ->
        AppSettings.fromStored(rows.associate { row -> row.name to row.value })
    }

    suspend fun update(change: (AppSettings) -> AppSettings) {
        writing.withLock {
            val before = settings.first()
            val storedBefore = before.toStored()
            for ((name, value) in change(before).toStored()) {
                if (storedBefore[name] != value) dao.save(StoredSetting(name, value))
            }
        }
    }
}
