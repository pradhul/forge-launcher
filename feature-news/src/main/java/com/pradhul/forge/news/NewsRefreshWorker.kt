package com.pradhul.forge.news

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NewsRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            NewsRepository.get(applicationContext).refresh(force = false)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
