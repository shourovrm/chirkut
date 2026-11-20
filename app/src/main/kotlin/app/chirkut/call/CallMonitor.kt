package app.chirkut.call

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val ONE_SECOND_MILLIS = 1000L

/** Once a second: lets the reconnect grace time run out and reads the live numbers. */
class CallMonitor(private val peer: CallPeer, private val state: CallStateHolder) {
    private val sampler = StatsSampler()
    private val recorder = QualityRecorder()
    private val current = MutableStateFlow(LiveStats())

    val live: StateFlow<LiveStats> = current.asStateFlow()

    suspend fun run() {
        while (true) {
            delay(ONE_SECOND_MILLIS)
            state.tick()
            val stats = sampler.sample(peer.stats())
            current.value = stats
            if (state.state.value.phase == CallPhase.Connected) recorder.add(stats)
        }
    }

    fun mediaQuality() = recorder.mediaQuality()
}
