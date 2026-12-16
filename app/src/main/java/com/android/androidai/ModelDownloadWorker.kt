package com.android.androidai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

class ModelDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "ModelDownloadWorker"
        const val CHANNEL_ID = "model"
        const val NOTIFICATION_ID = 42
        const val KEY_PROGRESS = "progress"
        const val KEY_URL = "key_url"
        const val KEY_SHA256 = "key_sha256"
        const val KEY_OUTPUT_FILENAME = "key_output_filename"
    }

    private val notificationManager by lazy {
        applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "doWork started. Attempt: $runAttemptCount")

        val wifiOnly = inputData.getBoolean("wifi_only", false)
        if (wifiOnly && !isConnectedToWifi(applicationContext)) {
            Log.d(TAG, "Wi-Fi only requested but Wi-Fi not connected. Retrying.")
            return Result.retry()
        }

        val target = modelFile(applicationContext)
        if (target.exists()) {
            Log.d(TAG, "Target file already exists: ${target.absolutePath}")
            return Result.success()
        }
        val part = File(target.parentFile, target.name + ".part")
        val needed = MODEL.sizeBytes - part.length() +
                100_000_000L // 100 MB spare
        if (target.parentFile!!.usableSpace < needed) {
            val msg = "Not enough space: free ${needed / 1_000_000} MB"
            Log.e(TAG, msg)
            return Result.failure(workDataOf("error" to msg))
        }

        createNotificationChannel()
        setForeground(createForegroundInfo(part.length()))

        return try {
            download(part)
            setProgress(workDataOf("stage" to "checking"))

            val calculatedHash = sha256(part)
            if (calculatedHash != MODEL.sha256) {
                part.delete()
                val msg = "The file was damaged. Try again."
                Log.e(TAG, "SHA256 mismatch! Expected: ${MODEL.sha256}, Got: $calculatedHash")
                return Result.failure(workDataOf("error" to msg))
            }

            if (!part.renameTo(target)) {
                return Result.failure(workDataOf("error" to "Could not save verified model."))
            }
            Log.d(TAG, "Download completed successfully: ${target.absolutePath}")
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: PermanentDownloadError) {
            Result.failure(workDataOf("error" to e.message))
        } catch (e: Exception) {
            Log.e(TAG, "Download failed with exception: ${e.message}", e)
            if (runAttemptCount < 5) Result.retry()
            else Result.failure(
                workDataOf(
                    "error" to "Network problem: ${e.message}"
                )
            )
        }
    }

    private fun isConnectedToWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Model download",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(done: Long, speedText: String = ""): Notification {
        val total = if (MODEL.sizeBytes > 0) MODEL.sizeBytes else 584_417_280L
        val progressPercent = ((done * 100) / total).toInt().coerceIn(0, 100)
        val contentText = if (speedText.isNotBlank()) {
            "${done / 1_000_000} of ${total / 1_000_000} MB · $speedText"
        } else {
            "${done / 1_000_000} of ${total / 1_000_000} MB"
        }

        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloading the AI model")
            .setContentText(contentText)
            .setProgress(100, progressPercent, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                0, "Cancel", WorkManager.getInstance(applicationContext)
                    .createCancelPendingIntent(id)
            )
            .build()
    }

    private fun createForegroundInfo(done: Long): ForegroundInfo {
        val n = buildNotification(done)
        return if (Build.VERSION.SDK_INT >= 29)
            ForegroundInfo(NOTIFICATION_ID, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(NOTIFICATION_ID, n)
    }

    private fun updateNotification(done: Long, speedText: String = "") {
        notificationManager.notify(NOTIFICATION_ID, buildNotification(done, speedText))
    }

    private class PermanentDownloadError(message: String) : IOException(message)

    private suspend fun download(part: File) =
        withContext(Dispatchers.IO) {
            var have = part.length()
            if (have >= MODEL.sizeBytes) return@withContext

            var currentUrl = MODEL.url
            var activeConn: HttpURLConnection? = null
            var redirects = 0
            val maxRedirects = 5

            // HTTP Cross-Domain Redirect Loop (handling 301, 302, 303, 307, 308)
            while (true) {
                val url = URL(currentUrl)
                val c = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    useCaches = false
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android AI App)")
                    setRequestProperty("Accept-Encoding", "identity")
                    if (have > 0) setRequestProperty("Range", "bytes=$have-")
                }

                val code = c.responseCode
                Log.d(TAG, "Connecting to ${url.host} -> HTTP $code")

                if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == 303 || code == 307 || code == 308
                ) {
                    val location = c.getHeaderField("Location")
                    c.disconnect()
                    if (location != null && redirects < maxRedirects) {
                        val next = URL(url, location)
                        if (next.protocol != "https") throw PermanentDownloadError("Insecure redirect")
                        currentUrl = next.toString()
                        redirects++
                        continue
                    } else {
                        throw IOException("HTTP $code redirect failed")
                    }
                }

                if (code == HttpURLConnection.HTTP_OK && have > 0) {
                    // Range request was ignored by server (HTTP 200 instead of 206), restart file from 0
                    have = 0L
                    part.delete()
                }

                activeConn = c
                break
            }

            val connection = activeConn

            try {
                val code = connection.responseCode
                val append = when (code) {
                    HttpURLConnection.HTTP_PARTIAL -> {
                        val range = connection.getHeaderField("Content-Range")
                        if (range != "bytes $have-${MODEL.sizeBytes - 1}/${MODEL.sizeBytes}") {
                            throw PermanentDownloadError("Invalid download range")
                        }
                        true
                    }
                    408, 429 -> throw IOException("HTTP $code")
                    in 400..499 -> throw PermanentDownloadError("Model unavailable (HTTP $code)")
                    HttpURLConnection.HTTP_OK -> false        // 200 fresh download
                    else -> throw IOException("HTTP $code: ${connection.responseMessage}")
                }

                var done = if (append) have else 0L
                val startTimeMs = SystemClock.elapsedRealtime()
                val sessionStartBytes = done
                var reportedBytes = done
                var reportedTimeMs = startTimeMs

                // Broadcast initial state for current resume/start point immediately
                updateNotification(done)
                setProgress(
                    workDataOf(
                        "done" to done,
                        "total" to MODEL.sizeBytes,
                        "progress" to ((done * 100) / MODEL.sizeBytes).toInt()
                    )
                )

                connection.inputStream.use { input ->
                    FileOutputStream(part, append).use { out ->
                        val buffer = ByteArray(256 * 1024)
                        while (true) {
                            ensureActive()
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            done += n

                            val now = SystemClock.elapsedRealtime()
                            val isTimeThrottled = (now - reportedTimeMs >= 1000 && done - reportedBytes >= 4_000_000)

                            if (isTimeThrottled) {
                                reportedBytes = done
                                reportedTimeMs = now

                                val sessionElapsedSec = (now - startTimeMs) / 1000.0
                                val sessionDownloadedBytes = done - sessionStartBytes
                                val speedMbSec = if (sessionElapsedSec > 0) (sessionDownloadedBytes / 1_000_000.0) / sessionElapsedSec else 0.0
                                val speedText = String.format(Locale.US, "%.1f MB/s", speedMbSec)

                                updateNotification(done, speedText)
                                setProgress(
                                    workDataOf(
                                        "done" to done,
                                        "total" to MODEL.sizeBytes,
                                        "progress" to ((done * 100) / MODEL.sizeBytes).toInt(),
                                        "speed" to speedText
                                    )
                                )
                            }
                        }
                    }
                }
                if (done != MODEL.sizeBytes && MODEL.sizeBytes > 0)
                    throw IOException("Incomplete download: got $done of ${MODEL.sizeBytes} bytes")

                // Ensure final 100% progress update is committed
                val totalElapsedSec = (SystemClock.elapsedRealtime() - startTimeMs) / 1000.0
                val totalDownloadedBytes = done - sessionStartBytes
                val finalSpeedMbSec = if (totalElapsedSec > 0) (totalDownloadedBytes / 1_000_000.0) / totalElapsedSec else 0.0
                val finalSpeedText = String.format(Locale.US, "%.1f MB/s", finalSpeedMbSec)

                updateNotification(done, finalSpeedText)
                setProgress(
                    workDataOf(
                        "done" to done,
                        "total" to MODEL.sizeBytes,
                        "progress" to 100,
                        "speed" to finalSpeedText
                    )
                )
            } finally {
                connection.disconnect()
            }
        }

    private suspend fun sha256(file: File): String =
        withContext(Dispatchers.IO) {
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
}
