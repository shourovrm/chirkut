package app.chirkut.community

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import app.chirkut.ChirkutApplication
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val TAG = "MailboxCheck"
private const val JOB_ID = 1
private const val PERIOD_MILLIS = 15 * 60 * 1000L

/**
 * Collects the mailbox about every 15 minutes, because a wake-up through Google can fail to
 * arrive. Android may run it later than that while the phone sleeps.
 */
class MailboxCheck : JobService() {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, failure ->
            Log.e(TAG, "The messages could not be checked", failure)
        }
    )
    private var check: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as ChirkutApplication
        check = scope.launch {
            try {
                app.communities.resume()
                app.communities.visitOnce()
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    // The next period comes anyway, so a stopped check is not asked for again.
    override fun onStopJob(params: JobParameters): Boolean {
        check?.cancel()
        return false
    }

    companion object {
        /**
         * Called at every start of the app. A waiting job is left as it is, because
         * scheduling it again would start its period over.
         */
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, MailboxCheck::class.java))
                .setPeriodic(PERIOD_MILLIS)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build()
            if (scheduler.schedule(job) == JobScheduler.RESULT_FAILURE) {
                Log.e(TAG, "The check for messages could not be scheduled")
            }
        }
    }
}
