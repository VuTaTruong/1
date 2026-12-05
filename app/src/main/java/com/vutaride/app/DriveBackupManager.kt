package com.vutaride.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.Scope
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Google Drive backup uses the user's visible Drive space and the drive.file OAuth scope. */
object DriveBackupManager {
    const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val PREFS = "vutaride_drive_backup"
    private const val FOLDER_NAME = "VutaRide Backups"
    private const val MIME_FOLDER = "application/vnd.google-apps.folder"
    private const val API = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD_API = "https://www.googleapis.com/upload/drive/v3/files"

    fun hasGoogleAccount(context: Context): Boolean = GoogleSignIn.getLastSignedInAccount(context) != null

    fun scheduleDaily(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<DailyDriveBackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DailyDriveBackupWorker.UNIQUE_WORK, ExistingPeriodicWorkPolicy.UPDATE, request
        )
        val firstBackup = OneTimeWorkRequestBuilder<DailyDriveBackupWorker>()
            .setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DailyDriveBackupWorker.INITIAL_WORK, ExistingWorkPolicy.KEEP, firstBackup
        )
    }

    fun cancelDaily(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DailyDriveBackupWorker.UNIQUE_WORK)
        WorkManager.getInstance(context).cancelUniqueWork(DailyDriveBackupWorker.INITIAL_WORK)
    }

    suspend fun backupNow(context: Context): String = withContext(Dispatchers.IO) {
        val archive = createArchive(context)
        try {
            val uploaded = DriveApi(context).upload(archive)
            val now = System.currentTimeMillis()
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong("last_backup_at", now).putString("last_backup_name", uploaded.second).apply()
            "Đã sao lưu lên Google Drive: ${uploaded.second}"
        } finally { archive.delete() }
    }

    suspend fun restoreLatest(context: Context): String = withContext(Dispatchers.IO) {
        val archive = File(context.cacheDir, "vutaride_drive_restore.zip")
        DriveApi(context).downloadLatest(archive)
        try {
            restoreArchive(context, archive)
            "Đã tải và khôi phục bản sao lưu mới nhất từ Google Drive. Hãy mở lại ứng dụng."
        } finally { archive.delete() }
    }

    fun lastBackupLabel(context: Context): String {
        val time = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong("last_backup_at", 0L)
        if (time <= 0L) return "Chưa có bản sao lưu trên thiết bị này"
        val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        return "Sao lưu gần nhất: ${formatter.format(Date(time))}"
    }

    internal suspend fun runDaily(context: Context) = withContext(Dispatchers.IO) {
        val archive = createArchive(context)
        try {
            val uploaded = DriveApi(context).upload(archive)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong("last_backup_at", System.currentTimeMillis())
                .putString("last_backup_name", uploaded.second).apply()
        } finally { archive.delete() }
    }

    private fun restoreArchive(context: Context, archive: File) {
        val guard = RideDatabase(context)
        val unfinished = try { guard.getUnfinishedRide() } finally { guard.close() }
        require(unfinished == null) { "Hãy kết thúc chuyến tập đang ghi trước khi khôi phục." }
        val tempDb = File(context.cacheDir, "restore_vutaride_drive.db")
        val tempProfile = File(context.cacheDir, "restore_vutaride_drive_profile.xml")
        tempDb.delete(); tempProfile.delete()
        java.util.zip.ZipInputStream(archive.inputStream().buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                when (entry.name) {
                    "vutaride.db" -> tempDb.outputStream().use { zip.copyTo(it) }
                    "vutaride_profile.xml" -> tempProfile.outputStream().use { zip.copyTo(it) }
                }
                zip.closeEntry()
            }
        }
        require(tempDb.exists() && tempDb.length() > 0L) { "Bản sao lưu không chứa cơ sở dữ liệu VutaRide." }
        val check = SQLiteDatabase.openDatabase(tempDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try { check.rawQuery("PRAGMA quick_check", null).use { c -> require(c.moveToFirst() && c.getString(0) == "ok") { "Cơ sở dữ liệu trong bản sao lưu bị lỗi." } } }
        finally { check.close() }
        val target = context.getDatabasePath("vutaride.db")
        target.parentFile?.mkdirs()
        if (target.exists()) {
            val active = SQLiteDatabase.openDatabase(target.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
            try { active.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() } } finally { active.close() }
        }
        File(target.absolutePath + "-wal").delete(); File(target.absolutePath + "-shm").delete()
        tempDb.copyTo(target, overwrite = true)
        if (tempProfile.exists()) {
            val profile = File(context.applicationInfo.dataDir, "shared_prefs/vutaride_profile.xml")
            profile.parentFile?.mkdirs(); tempProfile.copyTo(profile, overwrite = true)
        }
        tempDb.delete(); tempProfile.delete()
    }

    private fun createArchive(context: Context): File {
        val guard = RideDatabase(context)
        val unfinished = try { guard.getUnfinishedRide() } finally { guard.close() }
        require(unfinished == null) { "Hãy kết thúc chuyến tập đang ghi trước khi sao lưu." }
        val dbFile = context.getDatabasePath("vutaride.db")
        require(dbFile.exists()) { "Chưa có dữ liệu lịch sử để sao lưu." }
        val sqlite = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        try { sqlite.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() } } finally { sqlite.close() }
        val archive = File.createTempFile("vutaride_backup_", ".zip", context.cacheDir)
        val profile = File(context.applicationInfo.dataDir, "shared_prefs/vutaride_profile.xml")
        ZipOutputStream(archive.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry("vutaride.db")); dbFile.inputStream().buffered().use { it.copyTo(zip) }; zip.closeEntry()
            if (profile.exists()) {
                zip.putNextEntry(ZipEntry("vutaride_profile.xml")); profile.inputStream().buffered().use { it.copyTo(zip) }; zip.closeEntry()
            }
        }
        return archive
    }

    private class DriveApi(private val context: Context) {
        private fun accessToken(): String {
            val account = GoogleSignIn.getLastSignedInAccount(context)
                ?: error("Hãy đăng nhập Google trước khi sao lưu Drive.")
            val granted = GoogleSignIn.hasPermissions(account, Scope(DRIVE_SCOPE))
            check(granted) { "Tài khoản chưa được cấp quyền Google Drive. Hãy đăng xuất và đăng nhập lại để cấp quyền." }
            val googleAccount = account.account ?: error("Không lấy được tài khoản Google.")
            return GoogleAuthUtil.getToken(context, googleAccount, "oauth2:$DRIVE_SCOPE")
        }

        private fun request(url: String, method: String = "GET"): HttpURLConnection {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 30_000
                readTimeout = 60_000
                setRequestProperty("Authorization", "Bearer ${accessToken()}")
                setRequestProperty("Accept", "application/json")
            }
            return connection
        }

        private fun responseText(connection: HttpURLConnection): String {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("Google Drive API lỗi HTTP $code: ${body.take(400)}")
            return body
        }

        private fun findOrCreateFolder(): String {
            val query = "name='$FOLDER_NAME' and mimeType='$MIME_FOLDER' and trashed=false"
            val listUrl = "$API?q=${enc(query)}&spaces=drive&fields=files(id,name)&pageSize=100"
            val list = request(listUrl).let { c -> try { JSONObject(responseText(c)).getJSONArray("files") } finally { c.disconnect() } }
            if (list.length() > 0) return list.getJSONObject(0).getString("id")
            val create = request(API, "POST").apply {
                doOutput = true; setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                create.outputStream.use { it.write(JSONObject().put("name", FOLDER_NAME).put("mimeType", MIME_FOLDER).toString().toByteArray()) }
                return JSONObject(responseText(create)).getString("id")
            } finally { create.disconnect() }
        }

        fun upload(file: File): Pair<String, String> {
            val folderId = findOrCreateFolder()
            val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
            val filename = "VutaRide_$stamp.zip"
            val boundary = "vutaride_${System.currentTimeMillis()}"
            val metadata = JSONObject().put("name", filename).put("mimeType", "application/zip")
                .put("parents", org.json.JSONArray().put(folderId)).toString()
            val connection = request("$UPLOAD_API?uploadType=multipart&fields=id,name", "POST").apply {
                doOutput = true
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                setChunkedStreamingMode(256 * 1024)
            }
            try {
                connection.outputStream.buffered().use { out ->
                    out.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n".toByteArray())
                    out.write("--$boundary\r\nContent-Type: application/zip\r\n\r\n".toByteArray())
                    file.inputStream().buffered().use { it.copyTo(out) }
                    out.write("\r\n--$boundary--".toByteArray())
                }
                val result = JSONObject(responseText(connection))
                pruneOldBackups(folderId, keep = 30)
                return result.getString("id") to result.optString("name", filename)
            } finally { connection.disconnect() }
        }

        private fun pruneOldBackups(folderId: String, keep: Int) {
            val q = "'$folderId' in parents and trashed=false"
            val url = "$API?q=${enc(q)}&orderBy=createdTime desc&pageSize=100&fields=files(id,name,createdTime)"
            val files = request(url).let { c -> try { JSONObject(responseText(c)).getJSONArray("files") } finally { c.disconnect() } }
            for (i in keep until files.length()) {
                val id = files.getJSONObject(i).optString("id")
                if (id.isNotBlank()) {
                    val delete = request("$API/${enc(id)}", "DELETE")
                    try { val code = delete.responseCode; if (code !in 200..299 && code != 404) delete.errorStream?.close() } finally { delete.disconnect() }
                }
            }
        }

        fun downloadLatest(destination: File) {
            val folderId = findExistingFolder() ?: error("Chưa tìm thấy thư mục VutaRide Backups trên Google Drive.")
            val q = "'$folderId' in parents and trashed=false"
            val url = "$API?q=${enc(q)}&orderBy=createdTime desc&pageSize=1&fields=files(id,name)"
            val files = request(url).let { c -> try { JSONObject(responseText(c)).getJSONArray("files") } finally { c.disconnect() } }
            require(files.length() > 0) { "Google Drive chưa có bản sao lưu VutaRide." }
            val id = files.getJSONObject(0).getString("id")
            val download = request("$API/${enc(id)}?alt=media")
            try { responseTextToFile(download, destination) } finally { download.disconnect() }
        }

        private fun responseTextToFile(connection: HttpURLConnection, destination: File) {
            val code = connection.responseCode
            if (code !in 200..299) error("Không tải được bản sao lưu từ Drive (HTTP $code).")
            connection.inputStream.buffered().use { input -> destination.outputStream().buffered().use { input.copyTo(it) } }
        }

        private fun findExistingFolder(): String? {
            val query = "name='$FOLDER_NAME' and mimeType='$MIME_FOLDER' and trashed=false"
            val url = "$API?q=${enc(query)}&spaces=drive&fields=files(id)&pageSize=10"
            val files = request(url).let { c -> try { JSONObject(responseText(c)).getJSONArray("files") } finally { c.disconnect() } }
            return if (files.length() > 0) files.getJSONObject(0).optString("id") else null
        }

        private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
    }
}

class DailyDriveBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        DriveBackupManager.runDaily(applicationContext)
        Result.success()
    } catch (e: Exception) {
        if (runAttemptCount < 5) Result.retry() else Result.failure()
    }
    companion object {
        const val UNIQUE_WORK = "vutaride_daily_google_drive_backup"
        const val INITIAL_WORK = "vutaride_initial_google_drive_backup"
    }
}
