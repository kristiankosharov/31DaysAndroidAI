package com.task.a31daysandroidai.data.repository.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.task.a31daysandroidai.data.models.MODELS
import com.task.a31daysandroidai.data.models.ModelSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** A downloaded model. No-backup folder: gigabytes must never go into a cloud backup. */
fun modelFile(context: Context, model: ModelSpec) = File(context.noBackupFilesDir, model.fileName)

/**
 * Downloads the model named by [KEY_FILE] (one of [MODELS]) into `<name>.part`, resuming from the bytes already there, then checks its SHA-256
 * and renames it only if the hash matches. Network errors retry (up to 5 runs); a wrong hash fails for good.
 */
class ModelDownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val model: ModelSpec = MODELS.first { it.fileName == inputData.getString(KEY_FILE) }

    override suspend fun doWork(): Result {
        val target = modelFile(applicationContext, model)
        if (target.exists()) return Result.success()
        val part = File(target.parentFile, target.name + ".part")
        val needed = model.sizeBytes - part.length() + SPARE_BYTES
        if (target.parentFile!!.usableSpace < needed) {
            return Result.failure(workDataOf(KEY_ERROR to "Not enough space: free ${needed / 1_000_000} MB"))
        }
        showProgress(part.length())
        return try {
            download(part)
            setProgress(workDataOf(KEY_STAGE to STAGE_CHECKING))
            if (sha256(part) != model.sha256) {
                part.delete() // downloading the same wrong file again won't fix it
                return Result.failure(workDataOf(KEY_ERROR to "The file was damaged. Try again."))
            }
            if (!part.renameTo(target)) throw IOException("Rename failed")
            Result.success()
        } catch (e: IOException) {
            if (runAttemptCount < MAX_ATTEMPTS) Result.retry()
            else Result.failure(workDataOf(KEY_ERROR to "Network problem: ${e.message}"))
        }
    }

    private suspend fun download(part: File) = withContext(Dispatchers.IO) {
        val have = part.length()
        if (have >= model.sizeBytes) return@withContext // already complete: just check it
        val conn = (URL(model.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            if (have > 0) setRequestProperty("Range", "bytes=$have-")
        }
        try {
            val append = when (conn.responseCode) {
                206 -> true // resuming
                200 -> false // the server ignored Range: start again
                else -> throw IOException("HTTP ${conn.responseCode}")
            }
            var done = if (append) have else 0L
            var reported = done
            conn.inputStream.use { input ->
                FileOutputStream(part, append).use { out ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        ensureActive() // Wi-Fi lost or Cancel: stop here, the .part stays for the next run
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        done += n
                        if (done - reported >= REPORT_EVERY_BYTES) {
                            reported = done
                            setProgress(workDataOf(KEY_DONE to done))
                            showProgress(done)
                        }
                    }
                }
            }
            if (done != model.sizeBytes) throw IOException("Got $done of ${model.sizeBytes} bytes")
        } finally {
            conn.disconnect()
        }
    }

    // Android 12+ can refuse a foreground service while the app is in the background; the download still runs.
    private suspend fun showProgress(done: Long) {
        try {
            setForeground(foregroundInfo(done))
        } catch (e: IllegalStateException) {
            // No notification this time; the next update tries again.
        }
    }

    private fun foregroundInfo(done: Long): ForegroundInfo {
        val ctx = applicationContext
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Model download", NotificationManager.IMPORTANCE_LOW),
        )
        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloading ${model.name}")
            .setContentText("${done / 1_000_000} of ${model.sizeBytes / 1_000_000} MB")
            .setProgress(100, (done * 100 / model.sizeBytes).toInt(), false)
            .setOngoing(true)
            .addAction(0, "Cancel", WorkManager.getInstance(ctx).createCancelPendingIntent(id))
            .build()
        // minSdk is 29, so the type is always passed; it must match the manifest's dataSync.
        return ForegroundInfo(NOTIFICATION_ID + MODELS.indexOf(model), notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    companion object {
        /** Input: the [ModelSpec.fileName] to download. */
        const val KEY_FILE = "file"
        const val KEY_DONE = "done"
        const val KEY_STAGE = "stage"
        const val KEY_ERROR = "error"
        const val STAGE_CHECKING = "checking"
        private const val CHANNEL_ID = "model"
        private const val NOTIFICATION_ID = 42
        private const val MAX_ATTEMPTS = 5
        private const val SPARE_BYTES = 100_000_000L
        private const val REPORT_EVERY_BYTES = 4_000_000L
    }
}

/** The file's SHA-256 as 64 lowercase hex characters. */
suspend fun sha256(file: File): String = withContext(Dispatchers.IO) {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(1024 * 1024)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
        }
    }
    digest.digest().joinToString("") { "%02x".format(it) }
}
