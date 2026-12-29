package com.mohsinsalfi.baharkalam

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Background auto-refresh of kalam from GitHub.
 *
 * Mohsin's rule: 4 times in 24 hours (every 6 hours), even when the app
 * is closed, so new kalam is already in the app when it is opened.
 * Only runs when internet is connected, and never when the phone
 * battery is below 30% — then it retries later instead.
 */
class KalamRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Battery below 30%: do not refresh now, retry later.
        val battery = batteryPercent(applicationContext)
        if (battery in 0 until MIN_BATTERY_PERCENT) {
            return Result.retry()
        }
        // Fetch + cache the newest kalam.json (same code as the
        // in-app Refresh button). Null = offline/failed: retry later.
        val fresh = fetchKalamFromGitHub(applicationContext)
        return if (fresh != null) Result.success() else Result.retry()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "kalam-auto-refresh"
        private const val MIN_BATTERY_PERCENT = 30

        /** Schedule (or update) the every-6-hours background refresh. */
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<KalamRefreshWorker>(
                6, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        /** Current battery level 0-100, or -1 when unknown. */
        private fun batteryPercent(context: Context): Int {
            val intent = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ) ?: return -1
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level < 0 || scale <= 0) return -1
            return level * 100 / scale
        }
    }
}
