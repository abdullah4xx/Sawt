package com.example.update

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Version check in the background, ported from Tend: looks at the newest release, downloads the
 * APK, and reports that it is ready without the app being open.
 *
 * All of it is quiet: no notification when there is nothing new, none when a download fails
 * (a failure is not news), and one notification per version rather than one per check.
 */
class UpdateWorker(app: Context, params: WorkerParameters) : Worker(app, params) {
    override fun doWork(): Result {
        val ok = runCatching { Updater.backgroundUpdate(applicationContext) }.getOrDefault(false)
        return if (ok) Result.success() else Result.retry()
    }

    companion object {
        private const val NAME = "sawt_update_check"

        /** The same work without waiting for the cycle: used by the debug probe. */
        fun runNow(c: Context) {
            runCatching {
                val req = OneTimeWorkRequestBuilder<UpdateWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
                WorkManager.getInstance(c.applicationContext).enqueueUniqueWork("sawt_update_now", ExistingWorkPolicy.REPLACE, req)
            }
        }

        fun schedule(c: Context) {
            runCatching {
                val req = PeriodicWorkRequestBuilder<UpdateWorker>(6, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(c.applicationContext)
                    .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
            }
        }
    }
}
