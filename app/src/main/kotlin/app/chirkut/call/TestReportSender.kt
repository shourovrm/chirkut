package app.chirkut.call

import android.util.Log
import app.chirkut.settings.AppSettings
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val TAG = "TestReportSender"
private const val REPORTS_URL = "https://chirkut-push-relay.shourovrm.workers.dev/reports"
private const val TIMEOUT_MILLIS = 10_000
private const val FIRST_REFUSAL = 400

/** The JSON the reports endpoint accepts. Temporary, like the rest of the test reports. */
fun reportJson(report: CallQualityReport, appVersion: String): JSONObject = JSONObject()
    .put("duration", report.outcome.durationSeconds)
    .put("endReason", report.outcome.endReason.name)
    .put("reconnects", report.outcome.reconnects)
    .put("connectionKind", report.media.route.name)
    .put("packetsLost", report.media.packetsLost)
    .put("jitter", report.media.averageJitterMillis)
    .put("roundTripTime", report.media.averageRoundTripMillis)
    .put("phoneModel", report.phone.model)
    .put("androidVersion", report.phone.androidVersion)
    .put("networkType", report.phone.network.name)
    .put("appVersion", appVersion)

/** Sends the report of a finished call, only when the person turned test reports on. */
class TestReportSender(
    private val settings: suspend () -> AppSettings,
    private val appVersion: String
) {
    suspend fun send(report: CallQualityReport) {
        if (!settings().sendReports) return
        post(reportJson(report, appVersion).toString())
    }

    private suspend fun post(body: String) = withContext(Dispatchers.IO) {
        val connection = URL(REPORTS_URL).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toByteArray()) }
            if (connection.responseCode >= FIRST_REFUSAL) {
                Log.w(TAG, "The test report was refused with status ${connection.responseCode}")
            }
        } catch (failure: IOException) {
            Log.w(TAG, "The test report could not be sent", failure)
        } finally {
            connection.disconnect()
        }
    }
}
