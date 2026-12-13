package com.novelune.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import com.novelune.NoveluneApp
import kotlinx.coroutines.flow.firstOrNull
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Periodic auto-export: writes a Markdown snapshot of the most recently opened
 * book into the app's private files directory, once a day. This is a tiny
 * proof-of-concept for WorkManager-backed persistence.
 */
class AutosaveExportWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NoveluneApp ?: return Result.failure()
        val container = app.container
        val bookId = container.repository.prefs.lastOpenedBookId.firstOrNull() ?: return Result.success()
        try {
            val md = container.repository.exportBookMarkdown(bookId)
            if (md.isBlank()) return Result.success()
            val dir = File(applicationContext.filesDir, "exports")
            dir.mkdirs()
            File(dir, "novelune-export-${System.currentTimeMillis()}.md").writeText(md)
            return Result.success()
        } catch (e: Exception) {
            return Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "novelune-export"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequest.Builder(AutosaveExportWorker::class.java, 1, TimeUnit.DAYS)
                .setInitialDelay(2, TimeUnit.HOURS)
                .setConstraints(
                    androidx.work.Constraints.Builder()
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
