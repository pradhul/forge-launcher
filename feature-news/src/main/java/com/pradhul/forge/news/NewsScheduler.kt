package com.pradhul.forge.news

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object NewsScheduler {
    const val PERIODIC_NAME = "forge_news_refresh"

    fun sync(context: Context) {
        val manager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        val request = PeriodicWorkRequestBuilder<NewsRefreshWorker>(
            News.WORK_INTERVAL_HOURS,
            TimeUnit.HOURS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()
        manager.enqueueUniquePeriodicWork(
            PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
