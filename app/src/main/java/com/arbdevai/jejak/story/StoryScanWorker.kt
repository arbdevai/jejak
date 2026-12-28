package com.arbdevai.jejak.story

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.arbdevai.jejak.data.SettingsStore
import java.util.concurrent.TimeUnit

class StoryScanWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val result = StoryScanner.scan(applicationContext)
        return if (result.ok) Result.success() else Result.retry()
    }
}

object StoryScanScheduler {

    private const val PERIODIC_NAME = "jejak-story-periodic"
    private const val ONETIME_NAME = "jejak-story-onetime"

    /** Pindai berkala paling rapat yang diizinkan WorkManager: 15 menit. */
    fun schedulePeriodic(context: Context) {
        val request = PeriodicWorkRequestBuilder<StoryScanWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request
        )
    }

    fun enqueueNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<StoryScanWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            ONETIME_NAME, ExistingWorkPolicy.REPLACE, request
        )
    }

    /** Picu pindai dari aktivitas WhatsApp, maksimal sekali per 2 menit. */
    fun enqueueThrottled(context: Context) {
        val settings = SettingsStore(context)
        if (settings.storyFolderUri == null) return
        val last = settings.lastStoryScanAt
        if (System.currentTimeMillis() - last < 2 * 60 * 1000L) return
        enqueueNow(context)
    }
}
