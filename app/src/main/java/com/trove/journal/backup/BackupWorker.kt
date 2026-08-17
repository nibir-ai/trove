package com.trove.journal.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.trove.journal.TroveApplication
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class BackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? TroveApplication ?: return Result.failure()
        val backupService = app.backupService
        val driveManager = app.googleDriveManager
        val preferencesRepo = app.preferencesRepository

        return try {
            val archiveResult = backupService.createBackupArchive()
            if (archiveResult.isFailure) {
                return Result.retry()
            }

            val zipFile = archiveResult.getOrThrow()
            val uploadResult = driveManager.uploadBackupArchive(zipFile)
            if (uploadResult.isSuccess) {
                val nowStr = ZonedDateTime.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy • h:mm a"))
                preferencesRepo.setLastBackupInfo(nowStr)
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "trove_periodic_backup"

        fun schedule(context: Context, frequency: String) {
            val workManager = WorkManager.getInstance(context)
            if (frequency.equals("manual", ignoreCase = true)) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            val repeatIntervalDays = if (frequency.equals("daily", ignoreCase = true)) 1L else 7L
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<BackupWorker>(repeatIntervalDays, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
