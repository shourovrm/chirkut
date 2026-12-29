package app.chirkut.community

import app.chirkut.storage.StoredSetting
import app.chirkut.storage.StoredSettingDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val CHOSEN_COMMUNITY = "chosenCommunity"
private const val ALL = ""

/**
 * What the three tabs list: one community, or all of them. It changes only when the person
 * chooses. The community that is shown is another matter: opening a chat shows its community,
 * and leaves the tabs as they were.
 */
class CommunityChoice(private val settings: StoredSettingDao) {
    private val chosen = MutableStateFlow<String?>(null)

    // The choice must be saved even when the screen that made it has gone.
    private val saving = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The id of the chosen community. Null stands for all of them. */
    val id: StateFlow<String?> = chosen

    suspend fun load() {
        chosen.value = settings.value(CHOSEN_COMMUNITY)?.takeIf { it != ALL }
    }

    fun choose(id: String?) {
        chosen.value = id
        saving.launch { settings.save(StoredSetting(CHOSEN_COMMUNITY, id ?: ALL)) }
    }
}
