package app.chirkut.call

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val ONE_SECOND_MILLIS = 1000L

/**
 * Once a second: lets the reconnect grace time run out and reads the live numbers. With
 * several people in the call, the numbers are those of one connection.
 */
class CallMonitor(private val peers: CallPeers, private val state: CallStateHolder) {
    private val sampler = StatsSampler()
    private val recorder = QualityRecorder()
    private val connection = WeakConnection()
    private val current = MutableStateFlow(LiveStats())

    val live: StateFlow<LiveStats> = current.asStateFlow()

    suspend fun run() {
        while (true) {
            delay(ONE_SECOND_MILLIS)
            state.tick()
            val report = peers.all.firstOrNull()?.stats() ?: continue
            val stats = sampler.sample(report)
            current.value = stats
            val weak = connection.isWeakAfter(stats)
            state.change { it.copy(weak = weak) }
            if (state.state.value.phase == CallPhase.Connected) recorder.add(stats)
        }
    }

    fun mediaQuality() = recorder.mediaQuality()
}
