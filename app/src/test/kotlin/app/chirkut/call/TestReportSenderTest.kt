package app.chirkut.call

import org.junit.Assert.assertEquals
import org.junit.Test

class TestReportSenderTest {
    private val report = CallQualityReport(
        CallOutcome(durationSeconds = 42, endReason = EndReason.HungUp, reconnects = 1),
        MediaQuality(ConnectionRoute.Relayed, 3, 5.5, 80.0),
        PhoneFacts("Pixel", "16", NetworkKind.Wifi)
    )

    @Test
    fun theJsonUsesOnlyTheKeysTheEndpointAccepts() {
        val allowed = setOf(
            "duration", "connectionKind", "packetsLost", "jitter", "roundTripTime", "reconnects",
            "endReason", "rating", "problems", "phoneModel", "androidVersion", "networkType",
            "appVersion"
        )

        val keys = reportJson(report, "0.0.1").keys().asSequence().toSet()

        assertEquals(emptySet<String>(), keys - allowed)
    }

    @Test
    fun theJsonCarriesTheOutcomeAndTheMedia() {
        val json = reportJson(report, "0.0.1")

        assertEquals(42L, json.getLong("duration"))
        assertEquals("Relayed", json.getString("connectionKind"))
        assertEquals("0.0.1", json.getString("appVersion"))
    }
}
