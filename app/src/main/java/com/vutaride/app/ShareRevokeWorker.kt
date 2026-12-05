package com.vutaride.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Durable best-effort server revocation queued when a ride ends, including when the phone is offline. */
class ShareRevokeWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val endpoint = inputData.getString("endpoint")?.trim().orEmpty()
        val sessionId = inputData.getString("session_id")?.trim().orEmpty()
        val token = CloudTokenVault.read(applicationContext)
        if (!endpoint.startsWith("https://") || token.isBlank() || !sessionId.matches(Regex("[A-Za-z0-9_-]{8,80}"))) {
            return@withContext Result.failure()
        }
        var connection: HttpURLConnection? = null
        try {
            val base = endpoint.removeSuffix("/locations").trimEnd('/')
            val conn = (URL("$base/sessions/$sessionId/stop").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 10000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json")
            }
            connection = conn
            conn.outputStream.use { it.write("{}".toByteArray()) }
            val code = conn.responseCode
            when {
                code in 200..299 -> Result.success()
                code == 429 || code >= 500 -> Result.retry()
                else -> Result.failure()
            }
        } catch (_: Exception) {
            Result.retry()
        } finally {
            connection?.disconnect()
        }
    }
}
