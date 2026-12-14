package com.phoneuse.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Every 15 minutes: repairs the accessibility service when the system dropped it while no task was running, or
 * says so once with a notification. WorkManager wakes the process for this; no model is called.
 */
class AccessibilityKeeperWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        AccessibilityKeeper.check(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "accessibility-keeper"

        /** Booked at app start; keeping an existing booking avoids resetting its 15-minute window. */
        fun ensure(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<AccessibilityKeeperWorker>(15, TimeUnit.MINUTES).build(),
            )
        }
    }
}
